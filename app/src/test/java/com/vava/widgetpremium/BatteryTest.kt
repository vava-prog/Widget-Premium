package com.vava.widgetpremium

import android.os.BatteryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryTest {
    private fun snap(p: Int, state: ChargeState = ChargeState.DISCHARGING, plugged: Int = 0, temp: Float? = 30f, t: Long = 1000) =
        BatterySnapshot(p, state, plugged, temp, 4000, t)

    @Test fun percentFromLevelAndScale() {
        assertEquals(100, BatteryParser.percentOf(100, 100))
        assertEquals(99, BatteryParser.percentOf(99, 100))
        assertEquals(50, BatteryParser.percentOf(128, 255))
        assertEquals(49, BatteryParser.percentOf(127, 255))
        assertEquals(0, BatteryParser.percentOf(0, 100))
        assertEquals(1, BatteryParser.percentOf(1, 100))
    }

    @Test fun invalidDataIsRejectedAndClamped() {
        assertNull(BatteryParser.percentOf(-1, 100))
        assertNull(BatteryParser.percentOf(50, 0))
        assertNull(BatteryParser.percentOf(50, -5))
        assertEquals(100, BatteryParser.percentOf(150, 100))
        assertNull(BatteryParser.snapshot(-1, 100, 2, 0, 300, 4000, 1))
    }

    @Test fun statesAndTemperature() {
        assertEquals(ChargeState.CHARGING, BatteryParser.stateOf(BatteryManager.BATTERY_STATUS_CHARGING))
        assertEquals(ChargeState.DISCHARGING, BatteryParser.stateOf(BatteryManager.BATTERY_STATUS_DISCHARGING))
        assertEquals(ChargeState.FULL, BatteryParser.stateOf(BatteryManager.BATTERY_STATUS_FULL))
        assertEquals(ChargeState.UNKNOWN, BatteryParser.stateOf(-1))
        assertEquals(31.5f, BatteryParser.tempOf(315)!!, 0.001f)
        assertNull(BatteryParser.tempOf(0))
        assertNull(BatteryParser.tempOf(-20))
    }

    @Test fun tiers() {
        assertEquals(BatteryTier.FULL, BatteryTier.of(100))
        assertEquals(BatteryTier.HIGH, BatteryTier.of(99))
        assertEquals(BatteryTier.HIGH, BatteryTier.of(80))
        assertEquals(BatteryTier.MEDIUM, BatteryTier.of(79))
        assertEquals(BatteryTier.MEDIUM, BatteryTier.of(30))
        assertEquals(BatteryTier.LOW, BatteryTier.of(29))
        assertEquals(BatteryTier.LOW, BatteryTier.of(15))
        assertEquals(BatteryTier.VERY_LOW, BatteryTier.of(14))
        assertEquals(BatteryTier.VERY_LOW, BatteryTier.of(0))
    }

    @Test fun detectorIgnoresIdenticalValues() {
        assertFalse(BatteryChangeDetector.diff(snap(50, t = 1), snap(50, t = 2)).any)
    }

    @Test fun detectorSeesPercentChargingAndTemp() {
        assertTrue(BatteryChangeDetector.diff(snap(50), snap(49, t = 2000)).percent)
        val plug = BatteryChangeDetector.diff(snap(50), snap(50, ChargeState.CHARGING, 1, t = 2000))
        assertTrue(plug.charging)
        assertFalse(plug.percent)
        assertTrue(BatteryChangeDetector.diff(snap(50, temp = 30f), snap(50, temp = 32f, t = 2000)).temp)
        assertFalse(BatteryChangeDetector.diff(snap(50, temp = 30.1f), snap(50, temp = 30.3f, t = 2000)).any)
    }

    @Test fun detectorFirstReadIsAChangeAndInvalidIsNot() {
        assertTrue(BatteryChangeDetector.diff(null, snap(50)).batteryUi)
        assertFalse(BatteryChangeDetector.diff(snap(50), null).any)
    }

    @Test fun staleEventDoesNotOverwriteNewData() {
        val tracker = BatteryTracker()
        assertTrue(tracker.accept(snap(50, t = 2000)).any)
        // Sự kiện cũ (đọc trước) đến muộn với % khác: bị bỏ.
        assertFalse(tracker.accept(snap(60, t = 1000)).any)
        // Giá trị mới vẫn so với 50, không phải 60.
        assertFalse(tracker.accept(snap(50, t = 3000)).any)
        assertTrue(tracker.accept(snap(49, t = 4000)).percent)
    }

    @Test fun trackerSequencePlugUnplugFullAndReset() {
        val tracker = BatteryTracker()
        tracker.accept(snap(99, t = 1))
        assertTrue(tracker.accept(snap(99, ChargeState.CHARGING, 2, t = 2)).charging)
        assertTrue(tracker.accept(snap(100, ChargeState.FULL, 2, t = 3)).percent)
        assertTrue(tracker.accept(snap(100, ChargeState.DISCHARGING, 0, t = 4)).charging)
        tracker.reset()
        assertTrue(tracker.accept(snap(100, t = 5)).any)
    }

    @Test fun chargingFlagKeepsOldMeaning() {
        assertTrue(snap(100, ChargeState.FULL).charging)
        assertFalse(snap(50, ChargeState.DISCHARGING).charging)
    }

    @Test fun colorsFollowTierAndChargingOverrides() {
        assertEquals(BatteryColors.CHARGING, BatteryColors.of(BatteryTier.MEDIUM, true))
        assertEquals(0xFFFF5252.toInt(), BatteryColors.of(BatteryTier.VERY_LOW, true))
        assertEquals(0xFFFF5252.toInt(), BatteryColors.of(BatteryTier.VERY_LOW, false))
        assertEquals(5, BatteryTier.values().size)
        assertEquals(5, BatteryTier.values().map { BatteryColors.of(it, false) }.toSet().size.coerceAtMost(5))
    }
}
