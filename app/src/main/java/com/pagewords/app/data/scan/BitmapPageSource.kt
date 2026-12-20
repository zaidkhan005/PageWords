package com.pagewords.app.data.scan

import android.graphics.Bitmap
import com.pagewords.app.scan.PaperStats
import com.pagewords.app.scan.PixelRegionReader
import kotlin.math.roundToInt

/** Reads pixel regions from an upright bitmap for [MarkDetector]. */
class BitmapRegionReader(private val bitmap: Bitmap) : PixelRegionReader {
    override val width: Int get() = bitmap.width
    override val height: Int get() = bitmap.height

    override fun read(left: Int, top: Int, right: Int, bottom: Int, out: IntArray) {
        val regionWidth = right - left
        bitmap.getPixels(out, 0, regionWidth, left, top, regionWidth, bottom - top)
    }
}

/**
 * Estimates the paper color of a bitmap. A small copy (longest side 384 px) is
 * enough, and keeps the work fast on large photos.
 */
object PaperEstimator {
    private const val SAMPLE_MAX_DIMENSION = 384

    fun estimate(bitmap: Bitmap): PaperStats {
        val longest = maxOf(bitmap.width, bitmap.height)
        val scaled = if (longest > SAMPLE_MAX_DIMENSION && longest > 0) {
            val scale = SAMPLE_MAX_DIMENSION.toFloat() / longest
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }
        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        if (scaled !== bitmap) scaled.recycle()
        return PaperStats.estimate(pixels)
    }
}
