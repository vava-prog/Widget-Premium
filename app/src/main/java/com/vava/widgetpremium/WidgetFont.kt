package com.vava.widgetpremium

import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import kotlin.math.roundToInt

/**
 * Cỡ chữ, phông và độ đậm của widget. RemoteViews không đổi được phông lúc chạy, nên phông và độ đậm chọn
 * bộ layout đã sinh sẵn (tools/gen_font_layouts.py, bảng tra WidgetLayouts); cỡ chữ nhân theo tỉ lệ ở đây.
 * Phần thuần (snap, scaled, fitSp, columns) có test.
 */
object WidgetFont {
    const val MIN_SCALE = 80
    const val MAX_SCALE = 130
    const val STEP = 5
    const val DEFAULT_SCALE = 100

    /** Làm tròn về bước 5% trong khoảng cho phép. */
    fun snap(percent: Int): Int = ((percent.coerceIn(MIN_SCALE, MAX_SCALE) / STEP.toFloat()).roundToInt() * STEP).coerceIn(MIN_SCALE, MAX_SCALE)

    fun scaled(baseSp: Float, percent: Int): Float = baseSp * snap(percent) / 100f

    /**
     * Cỡ chữ lớn nhất (sp) để `chars` ký tự rộng ~0,56 lần cỡ chữ vẫn nằm gọn trong `availDp`; không vượt `wantedSp`.
     * Thay cho autoSizeTextType (RemoteViews không bật được): đồng hồ tự co khi khung hẹp hoặc cỡ chữ tăng.
     */
    fun fitSp(wantedSp: Float, availDp: Float, chars: Float, em: Float = 0.56f): Float {
        if (availDp <= 0f || chars <= 0f) return wantedSp
        return minOf(wantedSp, availDp / (chars * em)).coerceAtLeast(MIN_FIT_SP)
    }

    /** Cỡ chữ nhỏ nhất khi tự co: dưới mức này chữ khó đọc nên chuyển sang dạng ngắn hơn. */
    const val MIN_FIT_SP = 10f

    /** Chữ có dấu tiếng Việt và phông serif rộng hơn trung bình: dùng hệ số rộng hơn khi ước lượng. */
    const val TEXT_EM = 0.64f

    /** Kết quả chọn dạng ngày: dùng bản ngắn hay đầy đủ, và cỡ chữ (sp). */
    data class DateFit(val useShort: Boolean, val sp: Float)

    /**
     * Ngày đầy đủ (vd "Chủ Nhật, 29 tháng 11") nếu co chữ không quá 80% cỡ mong muốn vẫn vừa `availDp`,
     * ngược lại dùng dạng ngắn (vd "CN, 29/11") và co tiếp nếu cần. Không cắt chữ bằng dấu "…".
     */
    fun fitDate(wantedSp: Float, availDp: Float, fullChars: Int, shortChars: Int): DateFit {
        val full = fitSp(wantedSp, availDp, fullChars.toFloat(), TEXT_EM)
        if (full >= wantedSp * 0.8f && full * fullChars * TEXT_EM <= availDp + 0.5f) return DateFit(false, full)
        return DateFit(true, fitSp(wantedSp, availDp, shortChars.toFloat(), TEXT_EM))
    }

    /** Số cột dải dự báo: 7 khi đủ rộng, 5 khi widget hẹp (theo độ rộng tối thiểu launcher cấp). */
    fun columns(widthDp: Int): Int = if (widthDp < 300) 5 else 7

    fun size(context: Context, views: RemoteViews, id: Int, baseSp: Float) {
        views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, scaled(baseSp, StyleStore.load(context).fontScalePercent))
    }

    fun sizes(context: Context, views: RemoteViews, bases: Map<Int, Float>) {
        val pct = StyleStore.load(context).fontScalePercent
        for ((id, sp) in bases) views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, scaled(sp, pct))
    }
}
