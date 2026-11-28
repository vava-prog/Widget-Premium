package com.vava.widgetpremium

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrialTest {
    private val day = 24L * 60 * 60 * 1000
    private val t0 = 1_000_000_000L

    @Test
    fun switchIsOffByDefault() {
        assertFalse(Trial.ENABLED)
        assertEquals(AccessState.FULL_FREE, Trial.stateOf(false, t0, t0 + 100 * day, false))
    }

    @Test
    fun trialThenExpired() {
        assertEquals(AccessState.TRIAL, Trial.stateOf(true, null, t0, false))
        assertEquals(AccessState.TRIAL, Trial.stateOf(true, t0, t0 + 6 * day, false))
        assertEquals(AccessState.EXPIRED, Trial.stateOf(true, t0, t0 + 7 * day, false))
    }

    @Test
    fun premiumAlwaysAllowed() {
        val s = Trial.stateOf(true, t0, t0 + 100 * day, true)
        assertEquals(AccessState.PREMIUM, s)
        assertTrue(Trial.allowsPro(s))
        assertFalse(Trial.allowsPro(AccessState.EXPIRED))
    }

    @Test
    fun daysLeftRoundsUp() {
        assertEquals(7, Trial.daysLeft(null, t0))
        assertEquals(7, Trial.daysLeft(t0, t0))
        // Còn 0,5 ngày -> tính 1 ngày.
        assertEquals(1, Trial.daysLeft(t0, t0 + 6 * day + day / 2))
        assertEquals(0, Trial.daysLeft(t0, t0 + 7 * day))
        assertEquals(0, Trial.daysLeft(t0, t0 + 9 * day))
    }
}
