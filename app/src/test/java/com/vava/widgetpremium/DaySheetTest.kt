package com.vava.widgetpremium

import java.time.LocalDate
import java.time.temporal.IsoFields
import org.junit.Assert.assertEquals
import org.junit.Test

/** Đối chiếu với tờ lịch giấy ngày 25/11/2026 (Thứ Tư, 17 tháng 10 âm lịch, ngày Quý Mão). */
class DaySheetTest {
    private val day = LocalDate.of(2026, 11, 25)

    @Test
    fun lunarAndCanChiMatchPaperSheet() {
        val lunar = VietCalendar.lunarOf(day)
        assertEquals(17, lunar.day)
        assertEquals(10, lunar.month)
        assertEquals("Bính Ngọ", LunarCalendar.yearName(lunar.year))
        assertEquals("Kỷ Hợi", VietCalendar.lunarMonthName(lunar))
        assertEquals("Quý Mão", VietCalendar.dayName(day))
        assertEquals("Nhâm Tý", VietCalendar.hourName(day, 0))
    }

    @Test
    fun goodHoursElementStarAndTrucMatchPaperSheet() {
        assertEquals(listOf("Tý", "Dần", "Mão", "Ngọ", "Mùi", "Dậu"), VietCalendar.goodHours(VietCalendar.dayChiIndex(day)).map { VietCalendar.CHI[it] })
        assertEquals("Kim", VietCalendar.dayElement(day))
        assertEquals("Bích", VietCalendar.mansion(day).name)
        assertEquals("Định", VietCalendar.TRUC[VietCalendar.trucIndex(day)])
    }

    @Test
    fun weekAndDayOfYearMatchPaperSheet() {
        assertEquals(48, day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))
        assertEquals(329, day.dayOfYear)
    }

    @Test
    fun sexagenaryPairsShareElementInTwos() {
        // Giáp Tý và Ất Sửu cùng Hải Trung Kim; Bính Dần là cặp kế tiếp (Hỏa).
        assertEquals(0, VietCalendar.sexagenary(0, 0))
        assertEquals(1, VietCalendar.sexagenary(1, 1))
        assertEquals(2, VietCalendar.sexagenary(2, 2))
    }
}
