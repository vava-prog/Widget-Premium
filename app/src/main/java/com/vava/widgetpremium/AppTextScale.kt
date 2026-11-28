package com.vava.widgetpremium

import android.content.Context

/** Cỡ chữ trong ứng dụng do người dùng chọn (nhân với cỡ chữ hệ thống). Lưu cục bộ, không gửi đi đâu. */
object AppTextScale {
    const val MIN = 80
    const val MAX = 130
    const val STEP = 5
    const val DEFAULT = 100

    /** Đưa giá trị về khoảng cho phép và làm tròn theo bước. */
    fun clampPercent(p: Int): Int {
        val c = p.coerceIn(MIN, MAX)
        return MIN + ((c - MIN + STEP / 2) / STEP) * STEP
    }

    fun factor(percent: Int): Float = clampPercent(percent) / 100f

    private const val PREFS = "app_text"
    private const val KEY = "percent"

    fun load(context: Context): Int =
        clampPercent(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, DEFAULT))

    fun save(context: Context, percent: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, clampPercent(percent)).apply()
    }
}
