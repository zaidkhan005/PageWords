package com.pagewords.app.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlurDetectorTest {

    @Test
    fun flatImageScoresZero() {
        val gray = IntArray(10 * 10) { 128 }
        assertEquals(0f, BlurDetector.varianceOfLaplacian(gray, 10, 10), 0.0001f)
        assertTrue(BlurDetector.isBlurry(0f))
    }

    @Test
    fun sharpCheckerboardScoresHigh() {
        val width = 20
        val height = 20
        val gray = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            if ((x + y) % 2 == 0) 0 else 255
        }
        val score = BlurDetector.varianceOfLaplacian(gray, width, height)
        // Every inner pixel has a Laplacian of +1020 or -1020.
        assertEquals(1020f * 1020f, score, 1f)
        assertFalse(BlurDetector.isBlurry(score))
    }

    @Test
    fun smoothRampScoresZero() {
        val width = 40
        val height = 40
        val gray = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            2 * x + 2 * y
        }
        assertEquals(0f, BlurDetector.varianceOfLaplacian(gray, width, height), 0.0001f)
    }

    @Test
    fun smallImageScoresZero() {
        assertEquals(0f, BlurDetector.varianceOfLaplacian(IntArray(4) { 255 }, 2, 2), 0f)
        assertEquals(0f, BlurDetector.varianceOfLaplacian(IntArray(3) { 255 }, 3, 3), 0f)
        assertEquals(0f, BlurDetector.varianceOfLaplacian(IntArray(5) { 255 }, 10, 10), 0f)
    }

    @Test
    fun thresholdSeparatesBlurryAndSharp() {
        assertTrue(BlurDetector.isBlurry(BlurDetector.DEFAULT_THRESHOLD - 1f))
        assertFalse(BlurDetector.isBlurry(BlurDetector.DEFAULT_THRESHOLD))
        assertFalse(BlurDetector.isBlurry(BlurDetector.DEFAULT_THRESHOLD + 1f))
        assertTrue(BlurDetector.isBlurry(50f, threshold = 100f))
        assertFalse(BlurDetector.isBlurry(150f, threshold = 100f))
    }
}
