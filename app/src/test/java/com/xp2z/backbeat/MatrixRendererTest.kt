package com.xp2z.backbeat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatrixRendererTest {

    @Test
    fun circularMask_matchesPhone3HardwareLedCount() {
        var activeLedCount = 0
        for (r in 0 until MatrixRenderer.MATRIX_SIZE) {
            for (c in 0 until MatrixRenderer.MATRIX_SIZE) {
                if (MatrixRenderer.isWithinCircle(r, c)) {
                    activeLedCount++
                }
            }
        }
        // Nothing Phone (3) circular 25x25 Glyph Matrix has 489 active micro-LEDs.
        assertEquals(489, activeLedCount)
        assertFalse(MatrixRenderer.isWithinCircle(0, 0))
        assertFalse(MatrixRenderer.isWithinCircle(0, 24))
        assertFalse(MatrixRenderer.isWithinCircle(24, 0))
        assertFalse(MatrixRenderer.isWithinCircle(24, 24))
        assertTrue(MatrixRenderer.isWithinCircle(12, 12))
    }

    @Test
    fun renderIdleIcon_hasExpectedSizeBrightnessAndCircularBounds() {
        val frame = MatrixRenderer.renderIdleIcon()
        assertEquals(MatrixRenderer.MATRIX_CELL_COUNT, frame.size)

        var litPixels = 0
        for (r in 0 until MatrixRenderer.MATRIX_SIZE) {
            for (c in 0 until MatrixRenderer.MATRIX_SIZE) {
                val value = frame[(r * MatrixRenderer.MATRIX_SIZE) + c]
                assertTrue(value in 0..MatrixRenderer.MAX_BRIGHTNESS)
                if (value > 0) {
                    litPixels++
                    assertTrue(
                        "Lit pixel ($r, $c) must be inside circular matrix",
                        MatrixRenderer.isWithinCircle(r, c),
                    )
                }
            }
        }
        assertEquals(78, litPixels)
    }
}
