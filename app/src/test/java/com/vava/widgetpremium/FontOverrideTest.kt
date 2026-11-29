package com.vava.widgetpremium

import org.junit.Assert.assertEquals
import org.junit.Test

class FontOverrideTest {
    @Test
    fun noOverrideKeepsGlobalStyle() {
        val base = WidgetStyle(fontFamily = FontFamilyChoice.SERIF, fontScalePercent = 110)
        assertEquals(base, StyleStore.mergeFont(base, null))
    }

    @Test
    fun overrideReplacesOnlyFontFields() {
        val base = WidgetStyle(opacityPercent = 70, fontFamily = FontFamilyChoice.SERIF, fontScalePercent = 110)
        val merged = StyleStore.mergeFont(base, FontConfig(FontFamilyChoice.MONO, FontWeightChoice.BOLD, 90))
        assertEquals(FontFamilyChoice.MONO, merged.fontFamily)
        assertEquals(FontWeightChoice.BOLD, merged.fontWeight)
        assertEquals(90, merged.fontScalePercent)
        assertEquals(70, merged.opacityPercent)
    }
}
