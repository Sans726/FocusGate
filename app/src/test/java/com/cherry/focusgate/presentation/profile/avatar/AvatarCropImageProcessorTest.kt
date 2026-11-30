package com.cherry.focusgate.presentation.profile.avatar

import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarCropImageProcessorTest {
    @Test
    fun `viewport clamps zoom and pan while keeping crop covered`() {
        val initial = AvatarCropViewport().resized(400f, 600f, 1200f, 800f)
        val zoomedOut = initial.transformed(12f, -8f, 0.1f, 1200f, 800f)
        val zoomedIn = zoomedOut.transformed(-2000f, 3000f, 20f, 1200f, 800f)

        assertEquals(0.2f, zoomedOut.scale, 0.0001f)
        assertEquals(0f, zoomedOut.offsetX, 0.0001f)
        assertEquals(0f, zoomedOut.offsetY, 0.0001f)
        assertEquals(4f, zoomedIn.scale)
        assertEquals(-656f, zoomedIn.offsetX, 0.001f)
        assertEquals(389.3333f, zoomedIn.offsetY, 0.001f)
    }

    @Test
    fun `centered landscape image preserves legacy crop transform`() {
        val transform = calculateAvatarCropTransform(
            bitmapWidth = 1200f,
            bitmapHeight = 800f,
            canvasWidth = 400f,
            canvasHeight = 600f,
            scale = 1f,
            offsetX = 0f,
            offsetY = 0f
        )

        assertEquals(600f, transform.bitmapCenterX)
        assertEquals(400f, transform.bitmapCenterY)
        assertEquals(0.8888889f, transform.renderedScale, 0.00001f)
        assertEquals(384f, transform.outputOffsetX)
        assertEquals(384f, transform.outputOffsetY)
    }

    @Test
    fun `zoom and pan are projected into output coordinates`() {
        val transform = calculateAvatarCropTransform(
            bitmapWidth = 1000f,
            bitmapHeight = 1000f,
            canvasWidth = 500f,
            canvasHeight = 500f,
            scale = 2f,
            offsetX = 36f,
            offsetY = -18f
        )

        assertEquals(2.1333334f, transform.renderedScale, 0.00001f)
        assertEquals(460.8f, transform.outputOffsetX, 0.0001f)
        assertEquals(345.6f, transform.outputOffsetY, 0.0001f)
    }
}
