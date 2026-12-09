package com.vava.widgetpremium

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComboWidgetTest {
    @Test fun scaleIsOneAtReferenceSizeAndClamped() {
        assertEquals(1f, ComboWidgetProvider.scale(250, 188), 0.001f)
        assertEquals(0.7f, ComboWidgetProvider.scale(60, 60), 0.001f)
        assertEquals(2.2f, ComboWidgetProvider.scale(2000, 2000), 0.001f)
    }

    @Test fun timeFitsWidthEvenWhenWideAndShort() {
        // Rộng nhưng thấp: cỡ giờ theo chiều cao; hẹp nhưng cao: bị chặn bởi chiều rộng.
        val wide = ComboWidgetProvider.timeSizeDp(400, 120)
        assertTrue(wide <= 64f * ComboWidgetProvider.scale(400, 120) + 0.01f)
        val narrow = ComboWidgetProvider.timeSizeDp(180, 400)
        assertTrue(narrow * 2.7f <= 180f - 40f + 0.01f)
        assertTrue(ComboWidgetProvider.timeSizeDp(10, 10) >= 20f)
    }

    @Test fun everyConditionHasAnIconAndNightClearIsNotSun() {
        Condition.values().forEach { assertTrue(ComboWidgetProvider.iconFor(it, true) != 0) }
        assertTrue(ComboWidgetProvider.iconFor(Condition.CLEAR, false) != ComboWidgetProvider.iconFor(Condition.CLEAR, true))
        assertTrue(ComboWidgetProvider.iconFor(Condition.PARTLY, false) != ComboWidgetProvider.iconFor(Condition.PARTLY, true))
    }
}
