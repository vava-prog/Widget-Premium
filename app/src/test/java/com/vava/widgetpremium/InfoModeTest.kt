package com.vava.widgetpremium

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InfoModeTest {
    @Test
    fun systemShowsEverything() {
        val m = InfoMode.SYSTEM
        assertTrue(m.showsBattery && m.showsTemp && m.showsRam && m.showsStorage)
    }

    @Test
    fun classicKeepsBatteryAndTempOnly() {
        val m = InfoMode.CLASSIC
        assertTrue(m.showsBattery && m.showsTemp)
        assertFalse(m.showsRam || m.showsStorage)
    }

    @Test
    fun simpleHidesAllDeviceStats() {
        val m = InfoMode.SIMPLE
        assertFalse(m.showsBattery || m.showsTemp || m.showsRam || m.showsStorage)
    }
}
