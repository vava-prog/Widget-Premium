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

    /**
     * Hệ số cỡ chữ của hệ thống (Cài đặt > Cỡ chữ) tại lần dựng widget gần nhất. RemoteViews luôn nhân sp với hệ số này
     * nên phải tính vào mọi phép đo chữ, nếu không máy đặt chữ lớn sẽ bị chồng lấn. Đặt bằng [updateSystemScale].
     */
    @Volatile
    var sysScale: Float = 1f
        private set

    /** Phần hệ số cỡ chữ hệ thống được phép tác động lên widget; phần vượt sẽ được bù để chữ không phình quá 15%. */
    const val SYS_SCALE_CAP = 1.15f

    fun updateSystemScale(context: Context) {
        sysScale = context.resources.configuration.fontScale.coerceIn(0.8f, 2f)
    }

    /** Cỡ chữ (sp) cần đặt để chữ hiển thị đúng `baseSp * percent`, đã bù phần hệ số hệ thống vượt ngưỡng. */
    fun scaled(baseSp: Float, percent: Int): Float =
        baseSp * snap(percent) / 100f / maxOf(1f, sysScale / SYS_SCALE_CAP)

    /**
     * Cỡ chữ lớn nhất (sp) để `chars` ký tự rộng ~0,56 lần cỡ chữ vẫn nằm gọn trong `availDp`; không vượt `wantedSp`.
     * Thay cho autoSizeTextType (RemoteViews không bật được): đồng hồ tự co khi khung hẹp hoặc cỡ chữ tăng.
     */
    fun fitSp(wantedSp: Float, availDp: Float, chars: Float, em: Float = 0.56f): Float {
        if (availDp <= 0f || chars <= 0f) return wantedSp
        return minOf(wantedSp, availDp / (chars * em * maxOf(1f, sysScale))).coerceAtLeast(MIN_FIT_SP)
    }

    /** Cỡ chữ nhỏ nhất khi tự co: dưới mức này chữ khó đọc nên chuyển sang dạng ngắn hơn. */
    const val MIN_FIT_SP = 10f

    /** Chữ có dấu tiếng Việt và phông serif rộng hơn trung bình: dùng hệ số rộng hơn khi ước lượng. */
    const val TEXT_EM = 0.64f

    /** Kết quả chọn dạng ngày: chỉ số dạng (0 đầy đủ, 1 vừa, 2 gọn) và cỡ chữ (sp). */
    data class DateFit(val tier: Int, val sp: Float)

    /**
     * Chọn dạng ngày dài nhất mà chỉ cần co chữ không quá 20% (so với cỡ mong muốn) là vừa `availDp`;
     * không dạng nào vừa thì dùng dạng gọn nhất và co tiếp. `chars` xếp từ dài đến ngắn. Không cắt chữ bằng dấu "…".
     */
    fun fitDate(wantedSp: Float, availDp: Float, chars: IntArray): DateFit {
        for ((i, n) in chars.withIndex()) {
            val sp = fitSp(wantedSp, availDp, n.toFloat(), TEXT_EM)
            if (sp >= wantedSp * 0.8f && sp * n * TEXT_EM * maxOf(1f, sysScale) <= availDp + 0.5f) return DateFit(i, sp)
        }
        val last = chars.size - 1
        return DateFit(last, fitSp(wantedSp, availDp, chars[last].toFloat(), TEXT_EM))
    }

    /**
     * Hệ số phóng chữ để nội dung phủ phần trống khi widget cao/rộng hơn kích thước gốc (250x130dp);
     * không thu nhỏ (tối thiểu 1) và không quá 1,4 để bố cục không phình.
     */
    fun fillFactor(widthDp: Int, heightDp: Int): Float =
        minOf(heightDp / 130f, widthDp / 300f).coerceIn(1f, 1.4f)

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
