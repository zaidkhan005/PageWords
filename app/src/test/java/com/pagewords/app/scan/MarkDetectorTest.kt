package com.pagewords.app.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkDetectorTest {

    private class FakeReader(
        override val width: Int,
        override val height: Int,
        val pixels: IntArray,
    ) : PixelRegionReader {
        override fun read(left: Int, top: Int, right: Int, bottom: Int, out: IntArray) {
            val regionWidth = right - left
            var outIndex = 0
            for (y in top until bottom) {
                for (x in left until right) {
                    out[outIndex++] = pixels[y * width + x]
                }
            }
            assertEquals(regionWidth * (bottom - top), outIndex)
        }
    }

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()
    private val yellow = 0xFFFFEB3C.toInt()
    private val cream = 0xFFFAF2DC.toInt()
    private val whitePaper = PaperStats(luminance = 240, chroma = 0)

    private fun page(width: Int = 200, height: Int = 120, fill: Int = white) =
        FakeReader(width, height, IntArray(width * height) { fill })

    private fun FakeReader.set(x: Int, y: Int, color: Int) {
        pixels[y * width + x] = color
    }

    private fun FakeReader.fill(left: Int, top: Int, right: Int, bottom: Int, color: Int) {
        for (y in top until bottom) {
            for (x in left until right) set(x, y, color)
        }
    }

    /** Dark marks inside the word box, like printed letters. */
    private fun FakeReader.drawLetters(box: BoxF) {
        for (x in box.left.toInt() until box.right.toInt()) {
            for (y in box.top.toInt() until box.bottom.toInt()) {
                if (x % 3 == 0) set(x, y, black)
            }
        }
    }

    private val wordBox = BoxF(left = 20f, top = 20f, right = 120f, bottom = 50f)

    @Test
    fun plainWordIsNotMarked() {
        val page = page()
        page.drawLetters(wordBox)

        val mark = MarkDetector.detect(listOf(wordBox), page, whitePaper).single()

        assertFalse(mark.highlighted)
        assertFalse(mark.underlined)
        assertFalse(mark.marked)
    }

    @Test
    fun detectsUnderlinedWord() {
        val page = page()
        page.drawLetters(wordBox)
        page.fill(left = 18, top = 53, right = 122, bottom = 56, color = black)

        val mark = MarkDetector.detect(listOf(wordBox), page, whitePaper).single()

        assertTrue(mark.underlined)
        assertFalse(mark.highlighted)
    }

    @Test
    fun shortLineIsNotAnUnderline() {
        val page = page()
        page.drawLetters(wordBox)
        // Only 40% of the word width is dark.
        page.fill(left = 20, top = 53, right = 60, bottom = 55, color = black)

        val mark = MarkDetector.detect(listOf(wordBox), page, whitePaper).single()

        assertFalse(mark.underlined)
    }

    @Test
    fun thickDarkBarIsNotAnUnderline() {
        val page = page()
        page.drawLetters(wordBox)
        // A 20 px tall bar is thicker than a quarter of the 30 px word height.
        page.fill(left = 18, top = 52, right = 122, bottom = 72, color = black)

        val mark = MarkDetector.detect(listOf(wordBox), page, whitePaper).single()

        assertFalse(mark.underlined)
    }

    @Test
    fun detectsHighlightedWord() {
        val page = page()
        page.fill(left = 14, top = 10, right = 126, bottom = 62, color = yellow)
        page.drawLetters(wordBox)

        val mark = MarkDetector.detect(listOf(wordBox), page, whitePaper).single()

        assertTrue(mark.highlighted)
        assertFalse(mark.underlined)
    }

    @Test
    fun darkInkAloneIsNotAHighlight() {
        val page = page()
        page.drawLetters(wordBox)

        val mark = MarkDetector.detect(listOf(wordBox), page, whitePaper).single()

        assertFalse(mark.highlighted)
    }

    @Test
    fun detectsWordWithHighlightAndUnderline() {
        val page = page()
        page.fill(left = 14, top = 10, right = 126, bottom = 62, color = yellow)
        page.drawLetters(wordBox)
        page.fill(left = 18, top = 53, right = 122, bottom = 56, color = black)

        val mark = MarkDetector.detect(listOf(wordBox), page, whitePaper).single()

        assertTrue(mark.highlighted)
        assertTrue(mark.underlined)
        assertTrue(mark.marked)
    }

    @Test
    fun creamPaperIsNotAHighlight() {
        val page = page(fill = cream)
        page.drawLetters(wordBox)
        val paper = PaperStats.estimate(page.pixels)

        val mark = MarkDetector.detect(listOf(wordBox), page, paper).single()

        assertFalse(mark.highlighted)
    }

    @Test
    fun paperStatsIgnoreTextAndFindPaper() {
        val page = page(fill = white)
        page.drawLetters(wordBox)
        // Dark text covers 1/3 of this small page.
        page.fill(left = 0, top = 0, right = 40, bottom = 120, color = black)

        val paper = PaperStats.estimate(page.pixels)

        assertEquals(255, paper.luminance)
        assertEquals(0, paper.chroma)

        val creamPage = page(fill = cream)
        val creamPaper = PaperStats.estimate(creamPage.pixels)
        assertTrue(creamPaper.luminance >= 230)
        assertTrue(creamPaper.chroma >= 25)
    }

    @Test
    fun wordAtPageEdgeDoesNotCrash() {
        val page = page(width = 60, height = 40)
        val edgeBox = BoxF(left = -5f, top = -5f, right = 58f, bottom = 38f)

        val mark = MarkDetector.detect(listOf(edgeBox), page, whitePaper).single()

        assertFalse(mark.marked)
    }
}
