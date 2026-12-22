package com.pagewords.app.scan

import kotlin.math.ceil

/** Estimated colors of the unmarked paper on the page. Pure Kotlin, easy to unit test. */
data class PaperStats(
    val luminance: Int,
    val chroma: Int,
) {
    companion object {
        /** Fallback for a plain white page when there are no pixels. */
        val DEFAULT = PaperStats(luminance = 230, chroma = 10)

        /**
         * Estimates the paper color from ARGB pixels of the page.
         *
         * Paper is the bright part of a book page. The luminance is the 80th percentile,
         * so text and shadows do not pull it down. The chroma (max - min color channel)
         * is the median of the brighter half, so cream or yellowed paper is known.
         */
        fun estimate(pixels: IntArray): PaperStats {
            if (pixels.isEmpty()) return DEFAULT
            val luminanceHistogram = IntArray(256)
            val luminances = IntArray(pixels.size)
            for (index in pixels.indices) {
                val luminance = luminanceOf(pixels[index])
                luminances[index] = luminance
                luminanceHistogram[luminance]++
            }
            val paperLuminance = percentile(luminanceHistogram, pixels.size, 0.80f)
            val brightCut = percentile(luminanceHistogram, pixels.size, 0.50f)
            val chromaHistogram = IntArray(256)
            var brightCount = 0
            for (index in pixels.indices) {
                if (luminances[index] >= brightCut) {
                    chromaHistogram[chromaOf(pixels[index])]++
                    brightCount++
                }
            }
            return PaperStats(
                luminance = paperLuminance,
                chroma = percentile(chromaHistogram, brightCount, 0.50f),
            )
        }

        private fun percentile(histogram: IntArray, count: Int, fraction: Float): Int {
            if (count <= 0) return 0
            val target = ceil(count * fraction).toInt().coerceIn(1, count)
            var seen = 0
            for (value in histogram.indices) {
                seen += histogram[value]
                if (seen >= target) return value
            }
            return histogram.size - 1
        }
    }
}

/** Brightness of an ARGB color from 0 to 255. */
internal fun luminanceOf(argb: Int): Int {
    val red = (argb shr 16) and 0xFF
    val green = (argb shr 8) and 0xFF
    val blue = argb and 0xFF
    return (299 * red + 587 * green + 114 * blue) / 1000
}

/** Color strength of an ARGB color: 0 for gray, up to 255 for a pure color. */
internal fun chromaOf(argb: Int): Int {
    val red = (argb shr 16) and 0xFF
    val green = (argb shr 8) and 0xFF
    val blue = argb and 0xFF
    return maxOf(red, green, blue) - minOf(red, green, blue)
}
