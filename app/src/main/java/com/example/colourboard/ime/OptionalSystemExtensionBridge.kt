package com.example.colourboard.ime

import com.example.colourboard.root.OcrExtractionResult

/**
 * Extension bridge interface for optional root (`su`) screen capture & OCR.
 * Falls back cleanly to [NoOpExtensionBridge] when Root Mode is off or unavailable.
 */
interface OptionalSystemExtensionBridge {
    val isAvailable: Boolean
    fun requestEnhancedCapture(onResult: (String?) -> Unit)
    fun requestStructuredCapture(onResult: (OcrExtractionResult?) -> Unit)
}

object NoOpExtensionBridge : OptionalSystemExtensionBridge {
    override val isAvailable: Boolean = false
    override fun requestEnhancedCapture(onResult: (String?) -> Unit) {
        onResult(null)
    }
    override fun requestStructuredCapture(onResult: (OcrExtractionResult?) -> Unit) {
        onResult(null)
    }
}
