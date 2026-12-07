package com.example.colourboard.engine

import android.content.Context
import com.example.colourboard.data.AnalysisWindow
import com.example.colourboard.data.ColourBoardPrefs
import org.json.JSONObject
import java.io.File

data class AnalysisStatus(
    val window: AnalysisWindow = AnalysisWindow.ONE_HOUR,
    val startTimestampMs: Long = 0L,
    val elapsedMs: Long = 0L,
    val remainingMs: Long = AnalysisWindow.ONE_HOUR.durationMs,
    val isPredictionsUnlocked: Boolean = false,
    val progressFraction: Float = 0f,
    val wordsAnalyzed: Int = 0,
    val uniqueWordsLearned: Int = 0
) {
    fun formatRemainingCompact(): String {
        if (isPredictionsUnlocked || remainingMs <= 0L) return "Ready"
        val totalSec = (remainingMs / 1000L).coerceAtLeast(1L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0L -> "${hours}h ${mins}m left"
            mins > 0L -> "${mins}m ${secs}s left"
            else -> "${secs}s left"
        }
    }

    fun statusStripLabel(): String =
        "Analyzing typing pattern (${window.shortLabel}) · ${formatRemainingCompact()}"
}

/**
 * Local typing pattern analyzer enforcing the Analysis-First Suggestion Bar Rule (1h or 5h).
 *
 * - During the active 1-hour or 5-hour analysis period (anchored to a persistent start timestamp
 *   in SharedPreferences), predictive suggestions are strictly withheld from the suggestion bar
 *   while typed words, prefixes, and bigram pairs are learned locally.
 * - Once the selected analysis period elapses, predictions automatically unlock, combining the
 *   user's locally learned frequencies with the built-in English PrefixPredictor.
 */
class TypingPatternAnalyzer(
    context: Context,
    private val prefs: ColourBoardPrefs
) {
    private val profileFile = File(context.applicationContext.filesDir, "colourboard_typing_profile.json")
    private val wordFreq = LinkedHashMap<String, Int>()
    private val bigramFreq = LinkedHashMap<String, LinkedHashMap<String, Int>>()
    private var totalWordsAnalyzed = 0

    init {
        loadProfile()
    }

    fun getStatus(nowMs: Long = System.currentTimeMillis()): AnalysisStatus {
        val snapshot = prefs.readSnapshot()
        val startMs = snapshot.analysisStartTimestampMs
        val durationMs = snapshot.analysisWindow.durationMs
        val elapsed = (nowMs - startMs).coerceAtLeast(0L)
        val remaining = (durationMs - elapsed).coerceAtLeast(0L)
        val unlocked = elapsed >= durationMs
        val progress = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

        return AnalysisStatus(
            window = snapshot.analysisWindow,
            startTimestampMs = startMs,
            elapsedMs = elapsed,
            remainingMs = remaining,
            isPredictionsUnlocked = unlocked,
            progressFraction = progress,
            wordsAnalyzed = totalWordsAnalyzed,
            uniqueWordsLearned = wordFreq.size
        )
    }

    /**
     * Records a completed word (and optional previous word bigram) locally.
     * Runs continuously both during the 1h/5h analysis window and after predictions unlock.
     */
    fun recordTypedWord(word: String, previousWord: String = "") {
        val clean = word.trim()
        if (clean.length !in 2..28 || !clean.all { it.isLetter() || it == '\'' }) return

        val key = clean.lowercase()
        wordFreq[key] = (wordFreq[key] ?: 0) + 1
        totalWordsAnalyzed += 1
        PrefixPredictor.learnWord(clean)

        val prevKey = previousWord.trim().lowercase()
        if (prevKey.length in 1..24 && prevKey.all { it.isLetter() || it == '\'' }) {
            val followers = bigramFreq.getOrPut(prevKey) { LinkedHashMap() }
            followers[key] = (followers[key] ?: 0) + 1
        }
        saveProfile()
    }

    /**
     * Returns prefix predictions ONLY after the 1-hour or 5-hour analysis period has elapsed.
     * Returns an empty list while analysis is still active.
     */
    fun getGatedSuggestions(
        currentPrefix: String,
        previousWord: String = "",
        limit: Int = 3,
        nowMs: Long = System.currentTimeMillis()
    ): List<String> {
        val status = getStatus(nowMs)
        if (!status.isPredictionsUnlocked) {
            return emptyList()
        }

        val trimmed = currentPrefix.trim()
        val candidates = LinkedHashSet<String>()

        if (trimmed.isEmpty()) {
            val prevLower = previousWord.trim().lowercase()
            bigramFreq[prevLower]
                ?.entries
                ?.sortedByDescending { it.value }
                ?.take(limit)
                ?.forEach { candidates.add(it.key) }
        } else {
            val lower = trimmed.lowercase()
            val isAllCaps = trimmed.length > 1 && trimmed.all { it.isUpperCase() }
            val isCapitalized = trimmed.first().isUpperCase()

            wordFreq.entries
                .asSequence()
                .filter { it.key.startsWith(lower) }
                .sortedByDescending { it.value }
                .take(limit)
                .forEach { (word, _) ->
                    val formatted = when {
                        isAllCaps -> word.uppercase()
                        isCapitalized -> word.replaceFirstChar { c ->
                            if (c.isLowerCase()) c.titlecase() else c.toString()
                        }
                        else -> word
                    }
                    candidates.add(formatted)
                }
        }

        // Fill remaining slots with built-in English prefix/greeting predictor (e.g. "H" -> Hi, Hello, Hey)
        val fallback = PrefixPredictor.predict(
            currentPrefix = currentPrefix,
            previousWord = previousWord,
            limit = limit + 3
        )
        for (word in fallback) {
            if (candidates.size >= limit) break
            if (candidates.none { it.equals(word, ignoreCase = true) }) {
                candidates.add(word)
            }
        }
        return candidates.take(limit)
    }

    /**
     * Resets the analysis timer back to zero (and optionally clears learned counts)
     * so the 1h or 5h analysis window restarts cleanly.
     */
    fun resetAnalysis(clearLearnedPatterns: Boolean = false, nowMs: Long = System.currentTimeMillis()) {
        if (clearLearnedPatterns) {
            wordFreq.clear()
            bigramFreq.clear()
            totalWordsAnalyzed = 0
            saveProfile()
        }
        prefs.resetAnalysisTimer(nowMs)
    }

    fun reload() {
        loadProfile()
    }

    private fun loadProfile() {
        if (!profileFile.exists()) return
        runCatching {
            val root = JSONObject(profileFile.readText())
            totalWordsAnalyzed = root.optInt("totalWords", 0)

            wordFreq.clear()
            val wordsObj = root.optJSONObject("words")
            if (wordsObj != null) {
                val keys = wordsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    wordFreq[k] = wordsObj.optInt(k, 1)
                }
            }

            bigramFreq.clear()
            val biObj = root.optJSONObject("bigrams")
            if (biObj != null) {
                val keys = biObj.keys()
                while (keys.hasNext()) {
                    val prev = keys.next()
                    val inner = biObj.optJSONObject(prev) ?: continue
                    val map = LinkedHashMap<String, Int>()
                    val innerKeys = inner.keys()
                    while (innerKeys.hasNext()) {
                        val nextW = innerKeys.next()
                        map[nextW] = inner.optInt(nextW, 1)
                    }
                    bigramFreq[prev] = map
                }
            }
        }
    }

    private fun saveProfile() {
        runCatching {
            val root = JSONObject()
            root.put("totalWords", totalWordsAnalyzed)

            val wordsObj = JSONObject()
            wordFreq.forEach { (k, v) -> wordsObj.put(k, v) }
            root.put("words", wordsObj)

            val biObj = JSONObject()
            bigramFreq.forEach { (prev, nextMap) ->
                val inner = JSONObject()
                nextMap.forEach { (nextW, count) -> inner.put(nextW, count) }
                biObj.put(prev, inner)
            }
            root.put("bigrams", biObj)

            profileFile.writeText(root.toString())
        }
    }
}
