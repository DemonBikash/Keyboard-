package com.example.colourboard.root

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.colourboard.data.ClipboardHistoryStore
import com.example.colourboard.data.ColourBoardPrefs
import com.example.colourboard.ime.OptionalSystemExtensionBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Concrete opt-in implementation of [OptionalSystemExtensionBridge] backed by [RootManager]
 * and [OnDeviceOcrEngine], supporting both one-tap screen OCR copy and long-press structured
 * block selection overlay with automatic safe fallback when Root Mode is disabled.
 */
class RootSystemExtensionBridge(
    private val context: Context,
    private val prefs: ColourBoardPrefs,
    private val clipboardStore: ClipboardHistoryStore,
    private val scope: CoroutineScope
) : OptionalSystemExtensionBridge {

    override val isAvailable: Boolean
        get() {
            val snap = prefs.readSnapshot()
            return snap.rootFeaturesEnabled && snap.rootGranted
        }

    override fun requestEnhancedCapture(onResult: (String?) -> Unit) {
        requestStructuredCapture { result ->
            onResult(if (result?.success == true) result.extractedText else null)
        }
    }

    override fun requestStructuredCapture(onResult: (OcrExtractionResult?) -> Unit) {
        if (!isAvailable) {
            onResult(null)
            return
        }
        scope.launch(Dispatchers.Main.immediate) {
            val (file, captureMessage) = RootManager.captureScreenForOcr(context)
            if (file == null) {
                onResult(
                    OcrExtractionResult(
                        success = false,
                        extractedText = "",
                        textBlocks = emptyList(),
                        message = captureMessage
                    )
                )
                return@launch
            }
            val ocr = OnDeviceOcrEngine.extractTextFromFile(context, file, deleteAfter = true)
            if (ocr.success && ocr.extractedText.isNotBlank()) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("ColourBoard OCR", ocr.extractedText))
                clipboardStore.addClip(ocr.extractedText, showQuickChip = true)
                onResult(ocr)
            } else {
                onResult(ocr)
            }
        }
    }
}
