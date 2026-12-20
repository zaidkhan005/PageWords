package com.pagewords.app.scan

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageGeometryTest {

    private fun assertBoxEquals(expected: BoxF, actual: BoxF) {
        assertEquals("left", expected.left, actual.left, 0.001f)
        assertEquals("top", expected.top, actual.top, 0.001f)
        assertEquals("right", expected.right, actual.right, 0.001f)
        assertEquals("bottom", expected.bottom, actual.bottom, 0.001f)
    }

    @Test
    fun rotatedSizeSwapsWidthAndHeightForQuarterTurns() {
        assertEquals(SizeI(400, 300), ImageGeometry.rotatedSize(400, 300, 0))
        assertEquals(SizeI(300, 400), ImageGeometry.rotatedSize(400, 300, 90))
        assertEquals(SizeI(400, 300), ImageGeometry.rotatedSize(400, 300, 180))
        assertEquals(SizeI(300, 400), ImageGeometry.rotatedSize(400, 300, 270))
        assertEquals(SizeI(400, 300), ImageGeometry.rotatedSize(400, 300, 360))
    }

    @Test
    fun fullBoxStaysFullAfterRotation() {
        val full = BoxF(0f, 0f, 400f, 300f)
        assertBoxEquals(BoxF(0f, 0f, 300f, 400f), ImageGeometry.rotateBox(full, 400, 300, 90))
        assertBoxEquals(BoxF(0f, 0f, 400f, 300f), ImageGeometry.rotateBox(full, 400, 300, 180))
        assertBoxEquals(BoxF(0f, 0f, 300f, 400f), ImageGeometry.rotateBox(full, 400, 300, 270))
    }

    @Test
    fun rotateBoxMapsCornersClockwise() {
        val box = BoxF(10f, 20f, 30f, 40f)

        // 90 clockwise: (x, y) -> (height - y, x) with width 400, height 300.
        assertBoxEquals(
            BoxF(left = 260f, top = 10f, right = 280f, bottom = 30f),
            ImageGeometry.rotateBox(box, 400, 300, 90),
        )

        // 180: (x, y) -> (width - x, height - y).
        assertBoxEquals(
            BoxF(left = 370f, top = 260f, right = 390f, bottom = 280f),
            ImageGeometry.rotateBox(box, 400, 300, 180),
        )

        // 270 clockwise: (x, y) -> (y, width - x).
        assertBoxEquals(
            BoxF(left = 20f, top = 370f, right = 40f, bottom = 390f),
            ImageGeometry.rotateBox(box, 400, 300, 270),
        )
    }

    @Test
    fun rotateBoxHandlesFullTurnAndNegativeAngles() {
        val box = BoxF(10f, 20f, 30f, 40f)
        assertBoxEquals(box, ImageGeometry.rotateBox(box, 400, 300, 0))
        assertBoxEquals(box, ImageGeometry.rotateBox(box, 400, 300, 360))
        assertBoxEquals(
            ImageGeometry.rotateBox(box, 400, 300, 90),
            ImageGeometry.rotateBox(box, 400, 300, -270),
        )
    }

    @Test
    fun mapBoxToViewLetterboxesTallBitmap() {
        // Bitmap 1000 x 2000 in a 1080 x 1080 view: scale 0.54, drawn at 540 x 1080, centered.
        val full = ImageGeometry.mapBoxToView(
            box = BoxF(0f, 0f, 1000f, 2000f),
            bitmapWidth = 1000,
            bitmapHeight = 2000,
            viewWidth = 1080f,
            viewHeight = 1080f,
        )
        assertBoxEquals(BoxF(270f, 0f, 810f, 1080f), full)

        val word = ImageGeometry.mapBoxToView(
            box = BoxF(100f, 200f, 300f, 400f),
            bitmapWidth = 1000,
            bitmapHeight = 2000,
            viewWidth = 1080f,
            viewHeight = 1080f,
        )
        assertBoxEquals(BoxF(324f, 108f, 432f, 216f), word)
    }

    @Test
    fun mapBoxToViewLetterboxesWideBitmap() {
        // Bitmap 2000 x 1000 in a 1000 x 1000 view: scale 0.5, drawn at 1000 x 500, centered.
        val full = ImageGeometry.mapBoxToView(
            box = BoxF(0f, 0f, 2000f, 1000f),
            bitmapWidth = 2000,
            bitmapHeight = 1000,
            viewWidth = 1000f,
            viewHeight = 1000f,
        )
        assertBoxEquals(BoxF(0f, 250f, 1000f, 750f), full)
    }

    @Test
    fun mapBoxToViewReturnsEmptyBoxForZeroSizes() {
        val box = BoxF(1f, 2f, 3f, 4f)
        assertBoxEquals(BoxF(0f, 0f, 0f, 0f), ImageGeometry.mapBoxToView(box, 0, 100, 100f, 100f))
        assertBoxEquals(BoxF(0f, 0f, 0f, 0f), ImageGeometry.mapBoxToView(box, 100, 100, 0f, 100f))
    }
}
