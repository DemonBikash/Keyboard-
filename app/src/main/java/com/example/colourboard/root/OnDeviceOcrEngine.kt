package com.example.colourboard.root

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

data class OcrExtractionResult(
    val success: Boolean,
    val extractedText: String,
    val textBlocks: List<String> = emptyList(),
    val message: String
)

/**
 * Fully on-device ML Kit Text Recognition (OCR) engine returning both full text and individual
 * selectable text blocks/lines for the long-press OCR selection overlay.
 */
object OnDeviceOcrEngine {

    suspend fun extractTextFromFile(
        context: Context,
        imageFile: File,
        deleteAfter: Boolean = true
    ): OcrExtractionResult = withContext(Dispatchers.IO) {
        try {
            if (!imageFile.exists() || imageFile.length() == 0L) {
                return@withContext OcrExtractionResult(false, "", emptyList(), "Capture image is empty")
            }
            val image = InputImage.fromFilePath(context.applicationContext, Uri.fromFile(imageFile))
            recognizeInputImage(image)
        } catch (t: Throwable) {
            OcrExtractionResult(false, "", emptyList(), "OCR failed: ${t.message ?: "unknown error"}")
        } finally {
            if (deleteAfter) {
                runCatching { if (imageFile.exists()) imageFile.delete() }
            }
        }
    }

    suspend fun extractTextFromUri(
        context: Context,
        imageUri: Uri
    ): OcrExtractionResult = withContext(Dispatchers.IO) {
        try {
            val image = InputImage.fromFilePath(context.applicationContext, imageUri)
            recognizeInputImage(image)
        } catch (t: Throwable) {
            OcrExtractionResult(false, "", emptyList(), "Photo OCR failed: ${t.message ?: "unknown error"}")
        }
    }

    private suspend fun recognizeInputImage(image: InputImage): OcrExtractionResult =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val cleaned = visionText.text.trim()
                    val blocks = visionText.textBlocks
                        .flatMap { block ->
                            val lines = block.lines.map { it.text.trim() }.filter { it.isNotEmpty() }
                            if (lines.size > 1) listOf(block.text.trim()) + lines else lines
                        }
                        .distinct()
                    runCatching { recognizer.close() }
                    if (cont.isActive) {
                        if (cleaned.isEmpty()) {
                            cont.resume(OcrExtractionResult(false, "", emptyList(), "No readable text detected"))
                        } else {
                            cont.resume(
                                OcrExtractionResult(
                                    success = true,
                                    extractedText = cleaned,
                                    textBlocks = blocks.ifEmpty { listOf(cleaned) },
                                    message = "Extracted ${blocks.size} text block${if (blocks.size == 1) "" else "s"}"
                                )
                            )
                        }
                    }
                }
                .addOnFailureListener { err ->
                    runCatching { recognizer.close() }
                    if (cont.isActive) {
                        cont.resume(
                            OcrExtractionResult(
                                success = false,
                                extractedText = "",
                                textBlocks = emptyList(),
                                message = "OCR error: ${err.message ?: "unavailable"}"
                            )
                        )
                    }
                }
        }
}
