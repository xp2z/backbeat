package com.xp2z.backbeat

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressArtTest {

    private val whole = ProgressStyle.entries.filter { it.wholeMatrix }

    private fun lit(frame: IntArray) = frame.count { it > 400 }

    private fun assertInsideCircle(frame: IntArray) {
        for (i in frame.indices) {
            assertTrue(frame[i] in 0..MatrixRenderer.MAX_BRIGHTNESS)
            if (frame[i] > 0) assertTrue(MatrixRenderer.isWithinCircle(i / 25, i % 25))
        }
    }

    @Test
    fun everyStyleStaysInsideCircle() {
        for (style in ProgressStyle.entries) for (p in listOf(0f, 0.1f, 0.5f, 0.93f, 1f)) for (t in listOf(0L, 777L, 5_000L)) {
            assertInsideCircle(ProgressArt.songFrame(style, p, t, paused = false, cover = null))
            assertInsideCircle(ProgressArt.songFrame(style, p, t, paused = true, cover = null))
            assertInsideCircle(ProgressArt.textFrame(style, p, t, "HI", 20))
        }
    }

    @Test
    fun wholeMatrixStylesStartEmptyAndEndFull() {
        for (style in whole) {
            val empty = lit(ProgressArt.render(style, 0f, 1_000))
            val full = lit(ProgressArt.render(style, 1f, 1_000))
            assertTrue("$style empty=$empty", empty <= 3)
            assertTrue("$style full=$full", full >= 470)
        }
    }

    @Test
    fun wholeMatrixStylesGrowWithProgress() {
        for (style in whole) {
            var previous = -1
            for (step in 0..20) {
                val count = lit(ProgressArt.render(style, step / 20f, 0))
                // Allow a small wobble from waves and twinkles.
                assertTrue("$style step $step: $count < $previous", count >= previous - 12)
                previous = maxOf(previous, count)
            }
        }
    }

    @Test
    fun framesAreDeterministic() {
        for (style in ProgressStyle.entries) {
            assertArrayEquals(
                ProgressArt.songFrame(style, 0.4f, 1234, false, null),
                ProgressArt.songFrame(style, 0.4f, 1234, false, null),
            )
        }
    }

    @Test
    fun animatedStylesMoveOverTime() {
        for (style in listOf(ProgressStyle.LIQUID, ProgressStyle.RIPPLE, ProgressStyle.COMET)) {
            val a = ProgressArt.songFrame(style, 0.5f, 0, false, null)
            val b = ProgressArt.songFrame(style, 0.5f, 600, false, null)
            assertTrue("$style did not move", !a.contentEquals(b))
        }
    }

    @Test
    fun dissolveOrderIsAPermutationOfTheCircle() {
        val order = ProgressArt.DISSOLVE_ORDER
        assertEquals(489, order.size)
        assertEquals(489, order.toSet().size)
        order.forEach { assertTrue(MatrixRenderer.isWithinCircle(it / 25, it % 25)) }
    }

    @Test
    fun pausedWholeMatrixShowsBarsOverDimmedArt() {
        val frame = ProgressArt.songFrame(ProgressStyle.LIQUID, 1f, 0, paused = true, cover = null)
        assertEquals(MatrixRenderer.MAX_BRIGHTNESS, frame[12 * 25 + 9]) // left bar
        assertEquals(0, frame[12 * 25 + 12]) // gap between bars
        assertTrue(frame[2 * 25 + 12] in 1 until MatrixRenderer.MAX_BRIGHTNESS) // dimmed water
    }

    @Test
    fun unknownDurationFallsBackToIconWithoutRing() {
        val frame = ProgressArt.songFrame(ProgressStyle.SWEEP, null, 0, paused = false, cover = null)
        MatrixRenderer.RING.forEach { assertEquals(0, frame[it]) }
        assertTrue(frame.any { it > 0 })
    }

    @Test
    fun classicRingHasNoGradient() {
        val n = MatrixRenderer.RING.size
        val ring = MatrixRenderer.Ring(0.5f, comet = false)
        for (i in 0 until n / 2 - 1) assertEquals(MatrixRenderer.MAX_BRIGHTNESS, MatrixRenderer.ringBrightness(ring, i))
    }
}
