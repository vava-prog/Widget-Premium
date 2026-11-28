package com.vava.widgetpremium

import org.junit.Assert.assertEquals
import org.junit.Test

class AppTextScaleTest {
    @Test
    fun clampsToRange() {
        assertEquals(80, AppTextScale.clampPercent(10))
        assertEquals(130, AppTextScale.clampPercent(500))
        assertEquals(100, AppTextScale.clampPercent(100))
    }

    @Test
    fun roundsToStep() {
        assertEquals(105, AppTextScale.clampPercent(106))
        assertEquals(110, AppTextScale.clampPercent(108))
    }

    @Test
    fun factorIsFraction() {
        assertEquals(1.15f, AppTextScale.factor(115), 0.0001f)
    }
}
