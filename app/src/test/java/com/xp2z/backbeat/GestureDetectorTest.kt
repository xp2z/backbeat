package com.xp2z.backbeat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GestureDetectorTest {

    private fun press(d: GestureDetector, heldMs: Long, withChange: Boolean = true): GestureAction? {
        assertNull(d.onEvent(ButtonEvent.DOWN, 1_000))
        if (withChange && heldMs >= 500) assertNull(d.onEvent(ButtonEvent.CHANGE, 1_500))
        return d.onEvent(ButtonEvent.UP, 1_000 + heldMs)
    }

    @Test
    fun shortPressIsIgnored() {
        assertNull(press(GestureDetector(), 499))
    }

    @Test
    fun mediumPressIsPlayPause() {
        assertEquals(GestureAction.PLAY_PAUSE, press(GestureDetector(), 500))
        assertEquals(GestureAction.PLAY_PAUSE, press(GestureDetector(), 907))
        assertEquals(GestureAction.PLAY_PAUSE, press(GestureDetector(), 1_499))
    }

    @Test
    fun longPressIsNext() {
        assertEquals(GestureAction.NEXT, press(GestureDetector(), 1_500))
        assertEquals(GestureAction.NEXT, press(GestureDetector(), 5_815))
    }

    @Test
    fun changeNeverTriggersAnAction() {
        val d = GestureDetector()
        d.onEvent(ButtonEvent.DOWN, 0)
        assertNull(d.onEvent(ButtonEvent.CHANGE, 500))
        assertNull(d.onEvent(ButtonEvent.CHANGE, 600))
    }

    @Test
    fun upWithoutDownIsIgnored() {
        assertNull(GestureDetector().onEvent(ButtonEvent.UP, 2_000))
    }

    @Test
    fun secondUpDoesNotRepeatTheAction() {
        val d = GestureDetector()
        assertEquals(GestureAction.PLAY_PAUSE, press(d, 800))
        assertNull(d.onEvent(ButtonEvent.UP, 5_000))
    }

    @Test
    fun resetDropsPressInProgress() {
        val d = GestureDetector()
        d.onEvent(ButtonEvent.DOWN, 0)
        d.reset()
        assertNull(d.onEvent(ButtonEvent.UP, 1_000))
    }

    @Test
    fun repeatedDownRestartsTiming() {
        val d = GestureDetector()
        d.onEvent(ButtonEvent.DOWN, 0)
        d.onEvent(ButtonEvent.DOWN, 2_000)
        assertEquals(GestureAction.PLAY_PAUSE, d.onEvent(ButtonEvent.UP, 2_800))
    }

    @Test
    fun consecutivePressesAreIndependent() {
        val d = GestureDetector()
        assertEquals(GestureAction.NEXT, press(d, 2_000))
        assertEquals(GestureAction.PLAY_PAUSE, press(d, 700))
        assertNull(press(d, 100, withChange = false))
    }
}
