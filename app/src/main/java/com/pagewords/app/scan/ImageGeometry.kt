package com.pagewords.app.scan

import kotlin.math.min

/** A rectangle in image or view pixel coordinates. Pure Kotlin so it is easy to unit test. */
data class BoxF(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

data class SizeI(val width: Int, val height: Int)

/**
 * Coordinate helpers for page photos.
 *
 * - [rotateBox] maps a box on the raw (camera) bitmap to the upright bitmap after
 *   a clockwise rotation of 0, 90, 180 or 270 degrees.
 * - [mapBoxToView] maps a box on a bitmap to the screen for an image drawn with
 *   ContentScale.Fit (uniform scale, centered).
 */
object ImageGeometry {

    fun normalizedDegrees(rotationDegrees: Int): Int =
        ((rotationDegrees % 360) + 360) % 360

    /** Size of the bitmap after a clockwise rotation. */
    fun rotatedSize(width: Int, height: Int, rotationDegrees: Int): SizeI =
        when (normalizedDegrees(rotationDegrees)) {
            90, 270 -> SizeI(height, width)
            else -> SizeI(width, height)
        }

    /**
     * Maps [box] from a bitmap of size [bitmapWidth] x [bitmapHeight] to the upright
     * bitmap after a clockwise rotation of [rotationDegrees].
     */
    fun rotateBox(
        box: BoxF,
        bitmapWidth: Int,
        bitmapHeight: Int,
        rotationDegrees: Int,
    ): BoxF {
        val w = bitmapWidth.toFloat()
        val h = bitmapHeight.toFloat()
        return when (normalizedDegrees(rotationDegrees)) {
            // Clockwise 90: (x, y) -> (h - y, x)
            90 -> BoxF(
                left = h - box.bottom,
                top = box.left,
                right = h - box.top,
                bottom = box.right,
            )
            // 180: (x, y) -> (w - x, h - y)
            180 -> BoxF(
                left = w - box.right,
                top = h - box.bottom,
                right = w - box.left,
                bottom = h - box.top,
            )
            // Clockwise 270: (x, y) -> (y, w - x)
            270 -> BoxF(
                left = box.top,
                top = w - box.right,
                right = box.bottom,
                bottom = w - box.left,
            )
            else -> box
        }
    }

    /**
     * Maps [box] on a bitmap of size [bitmapWidth] x [bitmapHeight] to a view of size
     * [viewWidth] x [viewHeight] when the bitmap is drawn with ContentScale.Fit
     * (uniform scale, centered in the view).
     */
    fun mapBoxToView(
        box: BoxF,
        bitmapWidth: Int,
        bitmapHeight: Int,
        viewWidth: Float,
        viewHeight: Float,
    ): BoxF {
        if (bitmapWidth <= 0 || bitmapHeight <= 0 || viewWidth <= 0f || viewHeight <= 0f) {
            return BoxF(0f, 0f, 0f, 0f)
        }
        val scale = min(viewWidth / bitmapWidth, viewHeight / bitmapHeight)
        val offsetX = (viewWidth - bitmapWidth * scale) / 2f
        val offsetY = (viewHeight - bitmapHeight * scale) / 2f
        return BoxF(
            left = box.left * scale + offsetX,
            top = box.top * scale + offsetY,
            right = box.right * scale + offsetX,
            bottom = box.bottom * scale + offsetY,
        )
    }
}
