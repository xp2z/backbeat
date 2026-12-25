package com.xp2z.backbeat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackProgressTest {

    private val snapshot = PlaybackPosition(positionMs = 10_000, updatedAtMs = 1_000, speed = 1f)

    @Test
    fun playingExtrapolatesFromSnapshot() {
        assertEquals(12_500, PlaybackProgress.currentPositionMs(snapshot, true, 3_500, 200_000))
    }

    @Test
    fun pausedDoesNotAdvance() {
        assertEquals(10_000, PlaybackProgress.currentPositionMs(snapshot, false, 90_000, 200_000))
    }

    @Test
    fun speedScalesElapsedTime() {
        val fast = snapshot.copy(speed = 2f)
        assertEquals(14_000, PlaybackProgress.currentPositionMs(fast, true, 3_000, 200_000))
    }

    @Test
    fun clampsToDuration() {
        assertEquals(11_000, PlaybackProgress.currentPositionMs(snapshot, true, 60_000, 11_000))
    }

    @Test
    fun clockBeforeSnapshotDoesNotGoBackwards() {
        assertEquals(10_000, PlaybackProgress.currentPositionMs(snapshot, true, 500, 200_000))
    }

    @Test
    fun unknownDurationIsNotClamped() {
        assertEquals(69_000, PlaybackProgress.currentPositionMs(snapshot, true, 60_000, null))
    }

    @Test
    fun fractionOfSong() {
        assertEquals(0.25f, PlaybackProgress.fraction(50_000, 200_000)!!, 0.0001f)
    }

    @Test
    fun fractionClampsToOne() {
        assertEquals(1f, PlaybackProgress.fraction(300_000, 200_000)!!, 0.0001f)
    }

    @Test
    fun fractionNullWithoutDuration() {
        assertNull(PlaybackProgress.fraction(1_000, null))
        assertNull(PlaybackProgress.fraction(1_000, 0))
    }
}
