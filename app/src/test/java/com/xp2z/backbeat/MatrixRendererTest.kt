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

    private fun assertInsideCircle(frame: IntArray) {
        assertEquals(MatrixRenderer.MATRIX_CELL_COUNT, frame.size)
        for (i in frame.indices) {
            assertTrue(frame[i] in 0..MatrixRenderer.MAX_BRIGHTNESS)
            if (frame[i] > 0) {
                assertTrue("pixel $i outside circle", MatrixRenderer.isWithinCircle(i / 25, i % 25))
            }
        }
    }

    @Test
    fun ring_isPerimeterClockwiseFromTop() {
        val ring = MatrixRenderer.RING
        assertEquals(ring.size, ring.toSet().size)
        assertTrue("ring size ${ring.size}", ring.size in 60..90)
        assertEquals(12, ring.first()) // row 0, col 12 = 12 o'clock
        // A quarter of the way round is 3 o'clock (row 12, rightmost column).
        val quarter = ring[ring.size / 4]
        assertEquals(12, quarter / 25)
        assertTrue(quarter % 25 >= 23)
        ring.forEach { assertTrue(MatrixRenderer.isWithinCircle(it / 25, it % 25)) }
    }

    @Test
    fun litRingCount_matchesProgress() {
        val n = MatrixRenderer.RING.size
        assertEquals(0, MatrixRenderer.litRingCount(0f))
        assertEquals(n, MatrixRenderer.litRingCount(1f))
        assertEquals(n, MatrixRenderer.litRingCount(1.5f))
        assertEquals(0, MatrixRenderer.litRingCount(-1f))
        assertEquals(Math.round(n / 2f), MatrixRenderer.litRingCount(0.5f))
    }

    @Test
    fun ringShowsPlayedAndUnplayedParts() {
        val frame = MatrixRenderer.renderPause(0.5f)
        val ring = MatrixRenderer.RING
        val lit = MatrixRenderer.litRingCount(0.5f)
        assertEquals(MatrixRenderer.MAX_BRIGHTNESS, frame[ring[0]])
        assertEquals(MatrixRenderer.MAX_BRIGHTNESS, frame[ring[lit - 1]])
        assertEquals(MatrixRenderer.RING_TRACK_BRIGHTNESS, frame[ring[lit]])
        assertEquals(MatrixRenderer.RING_TRACK_BRIGHTNESS, frame[ring.last()])
    }

    @Test
    fun noRingWithoutProgress() {
        val frame = MatrixRenderer.renderPause(null)
        MatrixRenderer.RING.forEach { assertEquals(0, frame[it]) }
    }

    @Test
    fun allFramesStayInsideCircle() {
        val gradient = IntArray(21 * 21) { (it % 21) * 12 }
        assertInsideCircle(MatrixRenderer.renderCover(gradient, 0.3f))
        assertInsideCircle(MatrixRenderer.renderPause(0.7f))
        assertInsideCircle(MatrixRenderer.renderNoteWithRing(0.1f))
        val text = MatrixFont.normalize("Dear Santa")
        for (offset in 0..MatrixRenderer.scrollLength(text)) {
            assertInsideCircle(MatrixRenderer.renderText(text, offset, 0.4f))
        }
    }

    @Test
    fun coverContentStaysOffTheRing() {
        val white = IntArray(21 * 21) { 255 }
        val frame = MatrixRenderer.renderCover(white, null)
        MatrixRenderer.RING.forEach { assertEquals(0, frame[it]) }
        assertTrue(frame[12 * 25 + 12] > 0)
    }

    @Test
    fun simplifyCover_stretchesContrastToFewLevels() {
        // Low-contrast gradient 100..140 still uses the full range of levels.
        val lum = IntArray(21 * 21) { 100 + (it % 21) * 2 }
        val levels = MatrixRenderer.simplifyCover(lum)
        val distinct = levels.toSet()
        assertTrue("levels $distinct", distinct.size in 2..4)
        assertTrue(distinct.contains(0))
        assertTrue(distinct.max() < MatrixRenderer.MAX_BRIGHTNESS)
    }

    @Test
    fun simplifyCover_flatCoverIsNotBlank() {
        val levels = MatrixRenderer.simplifyCover(IntArray(21 * 21) { 200 })
        assertTrue(levels[10 * 21 + 10] > 0)
    }

    @Test
    fun textScroll_entersFromRightAndLeavesLeft() {
        val text = MatrixFont.normalize("A")
        val blankStart = MatrixRenderer.renderText(text, 0, null)
        assertTrue(blankStart.all { it == 0 })
        val middle = MatrixRenderer.renderText(text, 15, null)
        assertTrue(middle.any { it > 0 })
        val end = MatrixRenderer.renderText(text, MatrixRenderer.scrollLength(text), null)
        assertTrue(end.all { it == 0 })
    }
}
