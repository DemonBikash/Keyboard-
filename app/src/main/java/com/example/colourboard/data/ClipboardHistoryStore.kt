package com.example.colourboard.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class ClipboardEntry(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val pinned: Boolean = false
)

/**
 * Unlimited local clipboard history store with pin support, search filtering,
 * and optional auto-clear timer for unpinned sensitive entries.
 */
class ClipboardHistoryStore(
    context: Context,
    private val prefs: ColourBoardPrefs
) {
    private val storeFile = File(context.applicationContext.filesDir, "colourboard_clipboard_history.json")
    private val _entries = MutableStateFlow<List<ClipboardEntry>>(loadFromDisk())
    val entries: StateFlow<List<ClipboardEntry>> = _entries.asStateFlow()

    private val _latestQuickClip = MutableStateFlow<ClipboardEntry?>(null)
    val latestQuickClip: StateFlow<ClipboardEntry?> = _latestQuickClip.asStateFlow()

    fun addClip(rawText: String, showQuickChip: Boolean = true): ClipboardEntry? {
        val text = rawText.trim()
        if (text.isEmpty()) return null
        pruneExpired()
        val current = _entries.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.text == text }
        val entry = if (existingIdx >= 0) {
            val existing = current.removeAt(existingIdx)
            existing.copy(timestampMs = System.currentTimeMillis())
        } else {
            ClipboardEntry(text = text, timestampMs = System.currentTimeMillis(), pinned = false)
        }
        current.add(0, entry)
        val sorted = sortEntries(current)
        _entries.value = sorted
        saveToDisk(sorted)
        if (showQuickChip) {
            _latestQuickClip.value = entry
        }
        return entry
    }

    fun dismissQuickClip() {
        _latestQuickClip.value = null
    }

    fun togglePin(id: String) {
        val updated = sortEntries(
            _entries.value.map { if (it.id == id) it.copy(pinned = !it.pinned) else it }
        )
        _entries.value = updated
        saveToDisk(updated)
    }

    fun deleteEntry(id: String) {
        val updated = _entries.value.filterNot { it.id == id }
        _entries.value = updated
        if (_latestQuickClip.value?.id == id) _latestQuickClip.value = null
        saveToDisk(updated)
    }

    fun clearUnpinned() {
        val remaining = _entries.value.filter { it.pinned }
        _entries.value = remaining
        if (_latestQuickClip.value?.pinned == false) _latestQuickClip.value = null
        saveToDisk(remaining)
    }

    fun pruneExpired(): Int {
        val timer = prefs.readSnapshot().clipboardAutoClear
        if (timer == AutoClearTimer.OFF || timer.durationMs <= 0L) return 0
        val cutoff = System.currentTimeMillis() - timer.durationMs
        val current = _entries.value
        val kept = current.filter { it.pinned || it.timestampMs >= cutoff }
        val removed = current.size - kept.size
        if (removed > 0) {
            _entries.value = kept
            if (_latestQuickClip.value != null && kept.none { it.id == _latestQuickClip.value?.id }) {
                _latestQuickClip.value = null
            }
            saveToDisk(kept)
        }
        return removed
    }

    fun reload() {
        _entries.value = sortEntries(loadFromDisk())
        pruneExpired()
    }

    private fun sortEntries(list: List<ClipboardEntry>): List<ClipboardEntry> =
        list.sortedWith(compareByDescending<ClipboardEntry> { it.pinned }.thenByDescending { it.timestampMs })

    private fun loadFromDisk(): List<ClipboardEntry> {
        if (!storeFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(storeFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        ClipboardEntry(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            text = obj.optString("text", ""),
                            timestampMs = obj.optLong("ts", System.currentTimeMillis()),
                            pinned = obj.optBoolean("pinned", false)
                        )
                    )
                }
            }.filter { it.text.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    private fun saveToDisk(list: List<ClipboardEntry>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("text", entry.text)
                        put("ts", entry.timestampMs)
                        put("pinned", entry.pinned)
                    }
                )
            }
            storeFile.writeText(arr.toString())
        }
    }
}
