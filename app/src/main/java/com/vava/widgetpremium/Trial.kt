package com.vava.widgetpremium

import android.content.Context

/** Trạng thái gói dùng thử/trả phí. */
enum class AccessState { FULL_FREE, TRIAL, EXPIRED, PREMIUM }

/**
 * Logic thuần của gói dùng thử. Công tắc [ENABLED] đang TẮT: khi tắt, mọi tính năng luôn mở (FULL_FREE).
 * Chỉ bật khi đã nối thanh toán thật. Ứng dụng này không xử lý giao dịch và không gửi dữ liệu đi đâu.
 */
object Trial {
    const val ENABLED = false
    const val TRIAL_DAYS = 7
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun stateOf(enabled: Boolean, startMs: Long?, nowMs: Long, premium: Boolean, trialDays: Int = TRIAL_DAYS): AccessState = when {
        !enabled -> AccessState.FULL_FREE
        premium -> AccessState.PREMIUM
        startMs == null -> AccessState.TRIAL
        nowMs < startMs + trialDays * DAY_MS -> AccessState.TRIAL
        else -> AccessState.EXPIRED
    }

    /** Số ngày còn lại, làm tròn lên (còn 0,5 ngày vẫn tính 1 ngày); 0 khi đã hết hạn. */
    fun daysLeft(startMs: Long?, nowMs: Long, trialDays: Int = TRIAL_DAYS): Int {
        if (startMs == null) return trialDays
        val remain = startMs + trialDays * DAY_MS - nowMs
        if (remain <= 0) return 0
        return ((remain + DAY_MS - 1) / DAY_MS).toInt()
    }

    /** Tính năng nâng cao có được dùng không. */
    fun allowsPro(state: AccessState): Boolean = state != AccessState.EXPIRED

    private const val PREFS = "trial"
    private const val KEY_START = "start_ms"
    private const val KEY_PREMIUM = "premium"

    /** Ghi mốc bắt đầu dùng thử một lần duy nhất (chỉ cục bộ). */
    fun ensureStarted(context: Context, nowMs: Long = System.currentTimeMillis()): Long {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = p.getLong(KEY_START, 0L)
        if (saved > 0L) return saved
        p.edit().putLong(KEY_START, nowMs).apply()
        return nowMs
    }

    fun current(context: Context, nowMs: Long = System.currentTimeMillis()): AccessState {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val start = p.getLong(KEY_START, 0L).takeIf { it > 0L }
        return stateOf(ENABLED, start, nowMs, p.getBoolean(KEY_PREMIUM, false))
    }
}
