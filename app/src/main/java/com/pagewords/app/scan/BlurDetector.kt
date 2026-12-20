package com.pagewords.app.scan

import android.graphics.Bitmap
import kotlin.math.roundToInt

/**
 * Blur check based on the variance of the Laplacian.
 *
 * The photo is scaled down to a small copy (so noise and megapixels do not matter),
 * converted to gray, and the Laplacian response is computed for every inner pixel.
 * A sharp image has strong edges, so the variance is high. A blurry image has soft
 * edges, so the variance is low.
 */
object BlurDetector {

    /**
     * Scores below this value count as blurry. Calibrated for the 384 px analysis copy.
     * Adjust after testing on a real device with bright and dim light.
     */
    const val DEFAULT_THRESHOLD = 100f

    /** Longest side of the copy used for the blur check. */
    const val ANALYSIS_MAX_DIMENSION = 384

    /** Returns the variance of the Laplacian of [bitmap] (higher = sharper). */
    fun computeBlurScore(bitmap: Bitmap): Float {
        val scaled = downscale(bitmap, ANALYSIS_MAX_DIMENSION)
        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        if (scaled !== bitmap) scaled.recycle()
        val gray = IntArray(pixels.size) { index ->
            val p = pixels[index]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            (299 * r + 587 * g + 114 * b) / 1000
        }
        return varianceOfLaplacian(gray, width, height)
    }

    fun isBlurry(score: Float, threshold: Float = DEFAULT_THRESHOLD): Boolean =
        score < threshold

    /**
     * Variance of the Laplacian of an 8-bit gray image.
     *
     * [gray] holds [width] * [height] luminance values (0..255), row by row.
     * Returns 0 when the image has no inner pixels (smaller than 3 x 3).
     */
    fun varianceOfLaplacian(gray: IntArray, width: Int, height: Int): Float {
        if (width < 3 || height < 3 || gray.size < width * height) return 0f
        var sum = 0.0
        var sumOfSquares = 0.0
        var count = 0
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val i = row + x
                // Kernel [0, 1, 0; 1, -4, 1; 0, 1, 0]. The sign does not change the variance.
                val value = 4 * gray[i] - gray[i - 1] - gray[i + 1] - gray[i - width] - gray[i + width]
                sum += value
                sumOfSquares += value.toDouble() * value
                count++
            }
        }
        val mean = sum / count
        val variance = sumOfSquares / count - mean * mean
        return variance.toFloat().coerceAtLeast(0f)
    }

    private fun downscale(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxDimension || longest <= 0) return bitmap
        val scale = maxDimension.toFloat() / longest
        val width = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
