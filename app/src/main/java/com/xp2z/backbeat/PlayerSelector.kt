package com.xp2z.backbeat

/** Which media apps Backbeat follows. */
enum class PlayerSource {
    /** Only Spotify (tested). */
    SPOTIFY,

    /** Whatever media app is playing, e.g. Audible or Apple Music (experimental, untested). */
    ANY,
    ;

    companion object {
        val DEFAULT = SPOTIFY
        const val SPOTIFY_PACKAGE = "com.spotify.music"
    }
}

/** A media session as seen by [PlayerSelector]. [key] identifies the session (its token). */
data class SessionInfo<K>(val key: K, val packageName: String, val playing: Boolean)

/** Pure choice of which media session to follow. */
object PlayerSelector {

    fun eligible(packageName: String, source: PlayerSource): Boolean =
        source == PlayerSource.ANY || packageName == PlayerSource.SPOTIFY_PACKAGE

    /**
     * [sessions] are in the system's priority order. Rules, in order:
     * 1. keep the current session while it is playing (no flicker between two players),
     * 2. otherwise switch to the first playing session,
     * 3. otherwise keep the current one if it still exists, so a paused player stays shown,
     * 4. otherwise the first eligible session.
     */
    fun <K> choose(sessions: List<SessionInfo<K>>, currentKey: K?, source: PlayerSource): SessionInfo<K>? {
        val candidates = sessions.filter { eligible(it.packageName, source) }
        if (candidates.isEmpty()) return null
        val current = candidates.firstOrNull { it.key == currentKey }
        if (current?.playing == true) return current
        candidates.firstOrNull { it.playing }?.let { return it }
        return current ?: candidates.first()
    }
}
