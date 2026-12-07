package com.example.colourboard.engine

import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot
import kotlin.math.min

/**
 * Geometric + key-sequence Glide / Swipe Typing decoder for English QWERTY.
 *
 * Evaluates a continuous finger path across the QWERTY deck against known English & learned
 * vocabulary by combining:
 * 1. Start-key and end-key spatial proximity (strongest Gboard-like anchors)
 * 2. Ordered subsequence coverage along the sampled path (DTW-style monotonic alignment)
 * 3. Path length vs expected word-skeleton length consistency
 */
object SwipeTypingEngine {

    // Normalized QWERTY key centers in [0..1] x [0..1] deck coordinates
    private val qwertyCoords: Map<Char, Offset> = buildMap {
        val r1 = "qwertyuiop"
        r1.forEachIndexed { idx, ch -> put(ch, Offset((idx + 0.5f) / 10f, 0.17f)) }
        val r2 = "asdfghjkl"
        r2.forEachIndexed { idx, ch -> put(ch, Offset((idx + 0.95f) / 10f, 0.50f)) }
        val r3 = "zxcvbnm"
        r3.forEachIndexed { idx, ch -> put(ch, Offset((idx + 1.85f) / 10f, 0.83f)) }
    }

    /**
     * Decodes a list of normalized [0..1] x [0..1] swipe path points into the top ranked words.
     */
    fun decodeNormalizedPath(
        normalizedPoints: List<Offset>,
        learnedWords: Map<String, Int> = emptyMap(),
        limit: Int = 3
    ): List<String> {
        if (normalizedPoints.size < 2) return emptyList()

        val resampled = resamplePath(normalizedPoints, targetCount = 28)
        val startPt = resampled.first()
        val endPt = resampled.last()

        val startChars = nearestKeys(startPt, count = 3)
        val endChars = nearestKeys(endPt, count = 3)
        if (startChars.isEmpty() || endChars.isEmpty()) return emptyList()

        val vocab = LinkedHashSet<String>(learnedWords.size + PrefixPredictor.dictionary.size)
        learnedWords.keys.forEach { if (it.length >= 2) vocab.add(it.lowercase()) }
        PrefixPredictor.dictionary.forEach { if (it.length >= 2) vocab.add(it.lowercase()) }

        val scored = ArrayList<Pair<String, Float>>(64)
        for (word in vocab) {
            val clean = word.filter { it in 'a'..'z' }
            if (clean.length < 2) continue
            val first = clean.first()
            val last = clean.last()
            if (first !in startChars || last !in endChars) continue

            val score = scoreWordAgainstPath(
                word = clean,
                path = resampled,
                startPt = startPt,
                endPt = endPt,
                frequencyBoost = (learnedWords[word] ?: 0)
            )
            if (score < 2.2f) {
                scored.add(word to score)
            }
        }

        return scored
            .sortedBy { it.second }
            .map { it.first }
            .distinct()
            .take(limit)
    }

    private fun scoreWordAgainstPath(
        word: String,
        path: List<Offset>,
        startPt: Offset,
        endPt: Offset,
        frequencyBoost: Int
    ): Float {
        // Deduplicate consecutive identical letters (e.g., "hello" -> "helo") for geometric path matching
        val skeleton = buildString {
            word.forEach { ch ->
                if (isEmpty() || last() != ch) append(ch)
            }
        }
        val keyPoints = skeleton.mapNotNull { qwertyCoords[it] }
        if (keyPoints.size < 2) return 99f

        val startDist = dist(startPt, keyPoints.first())
        val endDist = dist(endPt, keyPoints.last())

        // Monotonic forward alignment: each letter of the word must lie close to the path in order
        var pathIdx = 0
        var totalAlignDist = 0f
        for (kp in keyPoints) {
            var bestD = Float.MAX_VALUE
            var bestI = pathIdx
            val searchEnd = min(path.size - 1, pathIdx + (path.size / keyPoints.size) + 10)
            for (i in pathIdx..searchEnd) {
                val d = dist(path[i], kp)
                if (d < bestD) {
                    bestD = d
                    bestI = i
                }
            }
            totalAlignDist += bestD
            pathIdx = bestI
        }
        val avgAlign = totalAlignDist / keyPoints.size

        // Also check that path doesn't wander far from the word's key hull
        var reversePenalty = 0f
        var sampleCount = 0
        for (i in path.indices step 3) {
            val pt = path[i]
            var nearestKeyDist = Float.MAX_VALUE
            for (kp in keyPoints) {
                val d = dist(pt, kp)
                if (d < nearestKeyDist) nearestKeyDist = d
            }
            reversePenalty += nearestKeyDist
            sampleCount++
        }
        val avgReverse = if (sampleCount > 0) reversePenalty / sampleCount else 0f

        val freqDiscount = (frequencyBoost.coerceAtMost(10) * 0.015f)
        return (startDist * 1.9f) + (endDist * 1.9f) + (avgAlign * 2.4f) + (avgReverse * 1.3f) - freqDiscount
    }

    private fun nearestKeys(point: Offset, count: Int): Set<Char> {
        return qwertyCoords.entries
            .sortedBy { dist(point, it.value) }
            .take(count)
            .map { it.key }
            .toSet()
    }

    private fun resamplePath(points: List<Offset>, targetCount: Int): List<Offset> {
        if (points.size <= 2) return points
        val cumDist = FloatArray(points.size)
        var total = 0f
        for (i in 1 until points.size) {
            total += dist(points[i - 1], points[i])
            cumDist[i] = total
        }
        if (total < 1e-4f) return List(targetCount) { points.first() }

        val out = ArrayList<Offset>(targetCount)
        for (k in 0 until targetCount) {
            val targetD = (k.toFloat() / (targetCount - 1)) * total
            var seg = 1
            while (seg < cumDist.size - 1 && cumDist[seg] < targetD) seg++
            val prevD = cumDist[seg - 1]
            val segLen = (cumDist[seg] - prevD).coerceAtLeast(1e-5f)
            val t = ((targetD - prevD) / segLen).coerceIn(0f, 1f)
            val a = points[seg - 1]
            val b = points[seg]
            out.add(Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
        }
        return out
    }

    private fun dist(a: Offset, b: Offset): Float = hypot(a.x - b.x, a.y - b.y)
}
