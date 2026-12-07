package com.example.colourboard.ime

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class ScreenshotChipEvent(
    val label: String,
    val uriString: String?,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Lightweight in-process bridge between VoiceInputBridgeActivity, MainActivity Studio,
 * and ColourBoardInputMethodService (non-root).
 */
object ColourBoardBridge {
    private val _voiceResults = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val voiceResults: SharedFlow<String> = _voiceResults.asSharedFlow()

    private val _livePillMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val livePillMessages: SharedFlow<String> = _livePillMessages.asSharedFlow()

    private val _latestScreenshot = MutableStateFlow<ScreenshotChipEvent?>(null)
    val latestScreenshot: StateFlow<ScreenshotChipEvent?> = _latestScreenshot.asStateFlow()

    fun emitVoiceResult(text: String) {
        if (text.isNotBlank()) {
            _voiceResults.tryEmit(text)
        }
    }

    fun emitLivePill(message: String) {
        _livePillMessages.tryEmit(message)
    }

    fun notifyScreenshotCaptured(label: String, uriString: String? = null) {
        _latestScreenshot.value = ScreenshotChipEvent(label = label, uriString = uriString)
    }

    fun dismissScreenshotChip() {
        _latestScreenshot.value = null
    }
}
