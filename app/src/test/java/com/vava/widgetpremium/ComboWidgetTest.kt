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
        assertTrue(wide <= 50f * ComboWidgetProvider.scale(400, 120) + 0.01f)
        val narrow = ComboWidgetProvider.timeSizeDp(180, 400)
        assertTrue(narrow * 3.375f <= 180f - 40f + 0.01f)
        assertTrue(ComboWidgetProvider.timeSizeDp(10, 10) >= 16f)
    }

    @Test fun everyConditionHasAnIconAndNightClearIsNotSun() {
        Condition.values().forEach { assertTrue(ComboWidgetProvider.iconFor(it, true) != 0) }
        assertTrue(ComboWidgetProvider.iconFor(Condition.CLEAR, false) != ComboWidgetProvider.iconFor(Condition.CLEAR, true))
        assertTrue(ComboWidgetProvider.iconFor(Condition.PARTLY, false) != ComboWidgetProvider.iconFor(Condition.PARTLY, true))
    }

    @Test fun textStaysInsideItsCellAtCommonSizes() {
        listOf(220 to 200, 250 to 200, 320 to 240, 400 to 300).forEach { (w, h) ->
            val m = ComboWidgetProvider.metrics(w, h)
            val inner = h - 28f
            val bottomH = inner * 1.3f / 2.1f
            val lowerH = (bottomH - 16f) * 3.6f / 4.6f // trừ khe trên 6dp và dải đỏ 10dp; thân lịch còn trừ đệm 8dp và hoa sen 16dp
            // Nhãn + số ngày (cao khoảng 1,15 lần cỡ chữ) phải lọt vào phần thân lịch, trừ hoa sen và đệm.
            // Trừ đệm trên/dưới 9dp, hoa sen 16dp + lề 2dp, đệm chữ 3dp: ba dòng của cột Âm không được bị che.
            assertTrue("$w x $h", (m.label + m.number + m.lunarMonth) * 1.2f + 3f <= lowerH - 27f + 0.5f)
            assertTrue(m.month * 1.2f <= (bottomH - 16f) / 4.6f + 6f)
            assertTrue(m.label >= 8.5f && m.cond >= 9f)
        }
    }

    @Test fun calendarIsAbout7PercentWiderAndColumnsFit() {
        listOf(220 to 200, 250 to 200, 320 to 240, 400 to 300).forEach { (w, h) ->
            val cal = ComboWidgetProvider.calWidthDp(w)
            val wx = ComboWidgetProvider.weatherWidthDp(w)
            assertEquals("$w", w - 20f - 8f, cal + wx, 0.01f)
            assertEquals(0.57f, cal / (cal + wx), 0.001f)
            val m = ComboWidgetProvider.metrics(w, h)
            val col = ComboWidgetProvider.columnTextWidthDp(w)
            // Số ngày hai chữ số (ví dụ 28, 30) rộng khoảng 1,3 lần cỡ chữ phải lọt cột, kể cả khi có 1dp mỗi bên.
            assertTrue("$w x $h number", m.number * 1.3f + 2f <= col)
            // "Tháng 12 nhuận" không cần vừa một dòng ở cỡ lớn, nhưng "Tháng 12" (7 ký tự) phải lọt cột.
            assertTrue("$w x $h lunar month", 7 * m.lunarMonth * 0.62f <= col + 0.5f || m.lunarMonth <= 7.5f)
            // "Dương Lịch" (10 ký tự) lọt cột ở cỡ nhãn; widget hẹp hơn 300dp thì nhãn tự co và cắt "…" thay vì tràn.
            if (w >= 300) assertTrue("$w x $h label", 10 * m.label * 0.64f <= col + 0.5f)
            // Khối thời tiết: "26°"/"-12°" và nhãn dài lọt khi xuống 2 dòng.
            val avail = wx - 12f
            assertTrue("$w x $h temp", m.temp * 3.2f <= avail + 0.5f)
            assertTrue("$w x $h cond", m.cond * 5.2f <= avail + 0.5f || m.cond <= 9.5f)
        }
    }
}
