package com.xp2z.backbeat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerSelectorTest {

    private val spotify = "com.spotify.music"
    private val audible = "com.audible.application"
    private val apple = "com.apple.android.music"

    private fun s(key: Int, pkg: String, playing: Boolean) = SessionInfo(key, pkg, playing)

    @Test
    fun spotifyModeIgnoresOtherApps() {
        val sessions = listOf(s(1, audible, true), s(2, spotify, false))
        assertEquals(2, PlayerSelector.choose(sessions, null, PlayerSource.SPOTIFY)?.key)
        assertNull(PlayerSelector.choose(listOf(s(1, audible, true)), null, PlayerSource.SPOTIFY))
    }

    @Test
    fun anyModePrefersThePlayingApp() {
        val sessions = listOf(s(1, spotify, false), s(2, audible, true))
        assertEquals(2, PlayerSelector.choose(sessions, null, PlayerSource.ANY)?.key)
    }

    @Test
    fun keepsCurrentWhileItPlays() {
        // Two apps playing: don't jump to the higher-priority one.
        val sessions = listOf(s(1, apple, true), s(2, audible, true))
        assertEquals(2, PlayerSelector.choose(sessions, 2, PlayerSource.ANY)?.key)
    }

    @Test
    fun switchesWhenAnotherAppStartsAndCurrentIsPaused() {
        val sessions = listOf(s(1, apple, true), s(2, audible, false))
        assertEquals(1, PlayerSelector.choose(sessions, 2, PlayerSource.ANY)?.key)
    }

    @Test
    fun keepsPausedCurrentWhenNothingPlays() {
        val sessions = listOf(s(1, apple, false), s(2, audible, false))
        assertEquals(2, PlayerSelector.choose(sessions, 2, PlayerSource.ANY)?.key)
    }

    @Test
    fun fallsBackToFirstSessionInSystemOrder() {
        val sessions = listOf(s(1, apple, false), s(2, audible, false))
        assertEquals(1, PlayerSelector.choose(sessions, null, PlayerSource.ANY)?.key)
        assertEquals(1, PlayerSelector.choose(sessions, 99, PlayerSource.ANY)?.key) // current vanished
    }

    @Test
    fun noSessionsMeansNothing() {
        assertNull(PlayerSelector.choose(emptyList<SessionInfo<Int>>(), null, PlayerSource.ANY))
    }
}
