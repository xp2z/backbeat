package com.xp2z.backbeat

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeDetectorTest {

    private val strong = 9.80665f * 3f
    private val rest = 9.80665f

    @Test
    fun restingPhoneNeverShakes() {
        val d = ShakeDetector()
        for (t in 0L..5_000L step 20) assertFalse(d.onSample(0f, 0f, rest, t))
    }

    @Test
    fun singleJoltIsNotAShake() {
        val d = ShakeDetector()
        // One jolt spread over several samples counts as one peak.
        assertFalse(d.onSample(strong, 0f, 0f, 0))
        assertFalse(d.onSample(strong, 0f, 0f, 20))
        assertFalse(d.onSample(strong, 0f, 0f, 40))
    }

    @Test
    fun twoJoltsInWindowAreAShake() {
        val d = ShakeDetector()
        assertFalse(d.onSample(strong, 0f, 0f, 0))
        assertTrue(d.onSample(-strong, 0f, 0f, 250))
    }

    @Test
    fun joltsTooFarApartAreNotAShake() {
        val d = ShakeDetector()
        assertFalse(d.onSample(strong, 0f, 0f, 0))
        assertFalse(d.onSample(strong, 0f, 0f, 1_000))
    }

    @Test
    fun cooldownPreventsRepeats() {
        val d = ShakeDetector()
        d.onSample(strong, 0f, 0f, 0)
        assertTrue(d.onSample(strong, 0f, 0f, 200))
        assertFalse(d.onSample(strong, 0f, 0f, 400))
        assertFalse(d.onSample(strong, 0f, 0f, 600))
        // After the cooldown, a new shake works again.
        d.onSample(strong, 0f, 0f, 2_000)
        assertTrue(d.onSample(strong, 0f, 0f, 2_200))
    }
}
