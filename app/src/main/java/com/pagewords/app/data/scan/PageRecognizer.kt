package com.pagewords.app.data.scan

import android.graphics.Bitmap
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pagewords.app.scan.BoxF
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * One word found by ML Kit. The box is in pixels of the upright, downsampled bitmap.
 * [highlighted] and [underlined] come from the page photo after text recognition.
 */
data class DetectedWord(
    val text: String,
    val box: BoxF,
    val highlighted: Boolean = false,
    val underlined: Boolean = false,
) {
    val marked: Boolean get() = highlighted || underlined
}

/** Wraps the bundled ML Kit text recognizer (Latin script, works offline). */
class PageRecognizer(
    private val recognizer: TextRecognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS),
) {
    /**
     * Reads all words on an upright bitmap. The bitmap must already have the EXIF
     * rotation applied, so ML Kit gets rotation 0 and its boxes match the bitmap.
     */
    suspend fun recognize(bitmap: Bitmap): List<DetectedWord> {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = recognizer.process(image).await()
        return result.textBlocks
            .flatMap { block -> block.lines }
            .flatMap { line -> line.elements }
            .mapNotNull { element ->
                val box = element.boundingBox ?: return@mapNotNull null
                val text = element.text
                if (text.isBlank()) return@mapNotNull null
                DetectedWord(
                    text = text,
                    box = BoxF(
                        left = box.left.toFloat(),
                        top = box.top.toFloat(),
                        right = box.right.toFloat(),
                        bottom = box.bottom.toFloat(),
                    ),
                )
            }
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result -> if (continuation.isActive) continuation.resume(result) }
    addOnFailureListener { error -> if (continuation.isActive) continuation.resumeWithException(error) }
    addOnCanceledListener { if (continuation.isActive) continuation.cancel() }
}
