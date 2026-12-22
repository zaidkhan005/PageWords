package com.pagewords.app.scan

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/** Reads pixels from a page image. Coordinates are in image pixels. */
interface PixelRegionReader {
    val width: Int
    val height: Int

    /**
     * Copies the ARGB pixels of the rectangle [left, top, right, bottom) into [out],
     * row by row, with [right] - [left] pixels per row.
     * The caller keeps the rectangle inside the image.
     */
    fun read(left: Int, top: Int, right: Int, bottom: Int, out: IntArray)
}

/** What kind of reader mark was found on one word. */
data class WordMark(
    val highlighted: Boolean = false,
    val underlined: Boolean = false,
) {
    val marked: Boolean get() = highlighted || underlined
}

/**
 * Finds highlighted and underlined words on a photographed page.
 *
 * - **Underlined**: a dark, nearly continuous horizontal line in a narrow band just
 *   below the word box. A line must cover at least 60% of the word width and must
 *   not be thicker than a quarter of the word height.
 * - **Highlighted**: many colored pixels (high chroma, not dark ink) in a box
 *   around the word. The color threshold moves with the paper color, so cream
 *   paper is not counted as a highlight.
 *
 * Pure Kotlin: the caller gives the pixels through [PixelRegionReader], so the
 * logic can be unit tested on the JVM.
 */
object MarkDetector {

    // Underline band: start just below the word box and extend downward. Starting below
    // the box avoids counting the bottom strokes of letters as an underline.
    private const val UNDERLINE_BAND_TOP = 0.00f
    private const val UNDERLINE_BAND_BOTTOM = 0.60f
    private const val UNDERLINE_DARK_FRACTION = 0.60f
    private const val UNDERLINE_MAX_THICKNESS = 0.25f

    // Highlight box, padded around the word box as a fraction of the word size.
    private const val HIGHLIGHT_PAD_X = 0.12f
    private const val HIGHLIGHT_PAD_Y = 0.30f
    private const val HIGHLIGHT_FRACTION = 0.22f
    private const val HIGHLIGHT_MIN_CHROMA = 40
    private const val HIGHLIGHT_MIN_LUMINANCE = 70

    fun detect(
        boxes: List<BoxF>,
        reader: PixelRegionReader,
        paper: PaperStats = PaperStats.DEFAULT,
    ): List<WordMark> = boxes.map { box ->
        WordMark(
            highlighted = isHighlighted(box, reader, paper),
            underlined = isUnderlined(box, reader, paper),
        )
    }

    /** Pixels darker than this count as ink (text or a pen line). */
    private fun darkLimit(paper: PaperStats): Int =
        (paper.luminance * 0.60f).toInt().coerceIn(75, 140)

    /** Pixels with this chroma or more count as colored (a highlighter). */
    private fun highlightChromaLimit(paper: PaperStats): Int =
        max(HIGHLIGHT_MIN_CHROMA, paper.chroma + 25)

    /** Pixels darker than this are ink, not highlighter color. */
    private fun highlightLuminanceLimit(paper: PaperStats): Int =
        max(HIGHLIGHT_MIN_LUMINANCE, paper.luminance - 120)

    private fun isUnderlined(box: BoxF, reader: PixelRegionReader, paper: PaperStats): Boolean {
        val wordHeight = box.height
        val wordWidth = box.width
        if (wordHeight < 3f || wordWidth < 4f) return false

        val left = floor(box.left).toInt().coerceIn(0, reader.width)
        val right = ceil(box.right).toInt().coerceIn(0, reader.width)
        val top = floor(box.bottom - wordHeight * UNDERLINE_BAND_TOP).toInt()
            .coerceIn(0, reader.height)
        val bottom = ceil(box.bottom + wordHeight * UNDERLINE_BAND_BOTTOM).toInt()
            .coerceIn(0, reader.height)
        val regionWidth = right - left
        val regionHeight = bottom - top
        if (regionWidth < 4 || regionHeight <= 0) return false

        val pixels = IntArray(regionWidth * regionHeight)
        reader.read(left, top, right, bottom, pixels)
        val dark = darkLimit(paper)
        val maxThickness = max(1, ceil(wordHeight * UNDERLINE_MAX_THICKNESS).toInt())
        val neededColumns = (regionWidth * UNDERLINE_DARK_FRACTION).toInt()

        // An underline is a thin horizontal stroke. Count columns that contain a thin
        // vertical run of dark pixels (1..maxThickness pixels tall). Thick blocks,
        // such as text descenders or shadows, do not count, which avoids false marks.
        // This also tolerates a slightly slanted line, since each column is checked
        // on its own.
        var coveredColumns = 0
        for (column in 0 until regionWidth) {
            var columnDark = 0
            for (row in 0 until regionHeight) {
                if (luminanceOf(pixels[row * regionWidth + column]) < dark) {
                    columnDark++
                }
            }
            if (columnDark in 1..maxThickness) coveredColumns++
        }
        return coveredColumns >= neededColumns
    }

    private fun isHighlighted(box: BoxF, reader: PixelRegionReader, paper: PaperStats): Boolean {
        val wordWidth = box.width
        val wordHeight = box.height
        if (wordWidth < 2f || wordHeight < 2f) return false

        val padX = max(2f, wordWidth * HIGHLIGHT_PAD_X)
        val padY = max(2f, wordHeight * HIGHLIGHT_PAD_Y)
        val left = floor(box.left - padX).toInt().coerceIn(0, reader.width)
        val right = ceil(box.right + padX).toInt().coerceIn(0, reader.width)
        val top = floor(box.top - padY).toInt().coerceIn(0, reader.height)
        val bottom = ceil(box.bottom + padY).toInt().coerceIn(0, reader.height)
        val regionWidth = right - left
        val regionHeight = bottom - top
        if (regionWidth <= 0 || regionHeight <= 0) return false

        val pixels = IntArray(regionWidth * regionHeight)
        reader.read(left, top, right, bottom, pixels)
        val minChroma = highlightChromaLimit(paper)
        val minLuminance = highlightLuminanceLimit(paper)
        var colored = 0
        for (pixel in pixels) {
            if (chromaOf(pixel) >= minChroma && luminanceOf(pixel) >= minLuminance) colored++
        }
        return colored >= pixels.size * HIGHLIGHT_FRACTION
    }
}
