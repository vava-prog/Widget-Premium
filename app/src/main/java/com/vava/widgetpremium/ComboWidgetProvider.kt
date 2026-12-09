package com.vava.widgetpremium

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate

/**
 * Widget Combo: giờ lớn trong khung kính ở trên, tờ lịch ngày âm | ngày dương bên trái, thời tiết bên phải.
 * Bố cục chia theo tỉ lệ nên giữ dáng khi đổi kích thước; cỡ chữ tính từ kích thước widget (dp, không phụ thuộc
 * cỡ chữ hệ thống để khỏi tràn). Giờ do TextClock của hệ thống vẽ; ngày đổi qua DATE_CHANGED. Chưa chọn thành phố
 * thì khối thời tiết chỉ nhắc chọn thành phố, không hiện số giả.
 */
class ComboWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) update(context, appWidgetManager, id)
        DayNightScheduler.scheduleNext(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        update(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action in REFRESH_ACTIONS) updateAll(context)
    }

    companion object {
        private val REFRESH_ACTIONS = setOf(
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED
        )

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ComboWidgetProvider::class.java))
            for (id in ids) update(context, manager, id)
        }

        private fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val (w, h) = WidgetBackground.sizeDp(context, manager, id, 250, 188)
            val views = try {
                buildViews(context, w, h)
            } catch (t: Throwable) {
                android.util.Log.e("WidgetPremium", "Dựng widget combo lỗi", t)
                RemoteViews(context.packageName, R.layout.widget_loading)
            }
            manager.updateAppWidget(id, views)
        }

        /** Hệ số co giãn theo kích thước widget so với cỡ chuẩn 250x188 dp. */
        internal fun scale(widthDp: Int, heightDp: Int): Float =
            minOf(widthDp / 250f, heightDp / 188f).coerceIn(0.7f, 2.2f)

        // Các hằng số này phải khớp res/layout/widget_combo.xml (đệm ngoài, khe, tỉ lệ weight, dải đỏ, hoa sen).
        private const val PAD = 10f
        private const val GAP = 8f
        private const val TOP_WEIGHT = 1f
        private const val BOTTOM_WEIGHT = 1.3f
        private const val TILE_TOP_MARGIN = 6f
        private const val TILE_STRIP = 10f
        private const val LOTUS = 18f
        private const val LOWER_PAD = 9f
        private const val BAND_WEIGHT = 1f
        private const val LOWER_WEIGHT = 3f

        /** Cỡ chữ (dp) và chiều cao đường kẻ dọc, tính từ kích thước widget để luôn lọt khung và không mất nội dung. */
        internal data class Metrics(
            val time: Float,
            val month: Float,
            val label: Float,
            val number: Float,
            val temp: Float,
            val cond: Float,
            val dividerHeightDp: Int
        )

        internal fun timeSizeDp(widthDp: Int, heightDp: Int): Float {
            val inner = heightDp - 2 * PAD - GAP
            val pillH = inner * TOP_WEIGHT / (TOP_WEIGHT + BOTTOM_WEIGHT)
            // Khoảng 2,7 lần cỡ chữ cho "HH:mm"; chiều cao chữ không quá 72% chiều cao khung.
            return minOf(64f * scale(widthDp, heightDp), (widthDp - 2 * PAD - 20f) / 2.7f, pillH * 0.72f).coerceAtLeast(20f)
        }

        internal fun metrics(widthDp: Int, heightDp: Int): Metrics {
            val k = scale(widthDp, heightDp)
            val inner = heightDp - 2 * PAD - GAP
            val bottomH = inner * BOTTOM_WEIGHT / (TOP_WEIGHT + BOTTOM_WEIGHT)
            val tileBody = bottomH - TILE_TOP_MARGIN - TILE_STRIP
            val bandH = tileBody * BAND_WEIGHT / (BAND_WEIGHT + LOWER_WEIGHT)
            val lowerH = tileBody * LOWER_WEIGHT / (BAND_WEIGHT + LOWER_WEIGHT)
            val textAvail = (lowerH - LOWER_PAD - LOTUS).coerceAtLeast(16f)
            val tileW = (widthDp - 2 * PAD) / 2f - GAP / 2f
            val colW = ((tileW - 14f) / 2f).coerceAtLeast(24f)

            val labelSize = minOf(14.5f * k, textAvail * 0.28f / 1.15f, colW / 4.5f).coerceAtLeast(8.5f)
            val numberSize = minOf(30f * k, textAvail * 0.58f / 1.15f, colW / 1.45f).coerceAtLeast(12f)
            val dividerH = (labelSize * 1.15f + numberSize * 1.15f + 4f).toInt().coerceIn(24, (textAvail - 4f).toInt().coerceAtLeast(24))

            return Metrics(
                time = timeSizeDp(widthDp, heightDp),
                month = minOf(15f * k, bandH * 0.65f, (tileW - 12f) / 7.2f).coerceAtLeast(9.5f),
                label = labelSize,
                number = numberSize,
                temp = minOf(19f * k, bottomH * 0.21f),
                cond = minOf(13f * k, bottomH * 0.15f).coerceAtLeast(9.5f),
                dividerHeightDp = dividerH
            )
        }

        /** Tự co nhẹ cỡ chữ nhãn nếu chuỗi chữ dài (ví dụ "Dương Lịch" trên cột hẹp) để không mất chữ. */
        private fun fittedLabelSize(baseDp: Float, text: String, colWidthDp: Float): Float {
            if (text.isEmpty()) return baseDp
            val approxWidth = text.length * baseDp * 0.56f
            if (approxWidth <= colWidthDp) return baseDp
            return (baseDp * (colWidthDp / approxWidth)).coerceAtLeast(8f)
        }

        internal fun iconFor(condition: Condition, isDay: Boolean): Int = when (condition) {
            Condition.CLEAR -> if (isDay) R.drawable.wx_clear_day else R.drawable.wx_clear_night
            Condition.PARTLY -> if (isDay) R.drawable.wx_partly_day else R.drawable.wx_partly_night
            Condition.CLOUDY, Condition.UNKNOWN -> R.drawable.wx_cloudy
            Condition.FOG -> R.drawable.wx_fog
            Condition.DRIZZLE, Condition.RAIN -> R.drawable.wx_rain
            Condition.SNOW -> R.drawable.wx_snow
            Condition.THUNDER -> R.drawable.wx_thunder
        }

        /** Dữ liệu hiển thị của widget; đổi giá trị ở đây là đổi chữ trên widget. */
        data class ComboData(
            val solarDay: Int, val lunarDay: Int, val month: Int, val year: Int, val monthName: String,
            val temp: String?, val condition: String?, @androidx.annotation.DrawableRes val icon: Int?
        )

        internal fun dataFor(context: Context, today: LocalDate): ComboData {
            val weather = WeatherStore.cached(context)
            val monthName = today.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
            if (weather == null) {
                return ComboData(today.dayOfMonth, VietCalendar.lunarOf(today).day, today.monthValue, today.year, monthName, null, null, null)
            }
            val condition = Condition.fromWmo(weather.code)
            val day = WidgetUpdater.isDay(context)
            return ComboData(
                today.dayOfMonth, VietCalendar.lunarOf(today).day, today.monthValue, today.year, monthName,
                Math.round(weather.tempC).toString() + "°", context.getString(condition.labelRes(day)), iconFor(condition, day)
            )
        }

        fun buildViews(context: Context, w: Int, h: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_combo)
            val m = metrics(w, h)
            val d = dataFor(context, LocalDate.now())

            val lunarLabelText = context.getString(R.string.combo_lunar)
            val solarLabelText = context.getString(R.string.combo_solar)
            val tileW = (w - 2 * PAD) / 2f - GAP / 2f
            val colW = ((tileW - 16f) / 2f).coerceAtLeast(24f)

            val lunarLabelSp = fittedLabelSize(m.label, lunarLabelText, colW)
            val solarLabelSp = fittedLabelSize(m.label, solarLabelText, colW)

            fun size(id: Int, dp: Float) = views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp)
            size(R.id.combo_time, m.time)
            size(R.id.combo_month, m.month)
            size(R.id.combo_lunar_label, lunarLabelSp)
            size(R.id.combo_solar_label, solarLabelSp)
            size(R.id.combo_lunar_num, m.number)
            size(R.id.combo_solar_num, m.number)
            size(R.id.combo_temp, m.temp)
            size(R.id.combo_cond, m.cond)

            val dividerPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                m.dividerHeightDp.toFloat(),
                context.resources.displayMetrics
            ).toInt().coerceAtLeast(18)
            // setViewLayoutHeight chỉ có từ Android 12 (API 31); máy cũ giữ chiều cao 38dp khai báo trong XML.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) views.setViewLayoutHeight(R.id.combo_divider_line, dividerPx.toFloat(), TypedValue.COMPLEX_UNIT_PX)

            views.setTextViewText(R.id.combo_month, context.getString(R.string.combo_month_year, d.month, d.monthName, d.year))
            views.setTextViewText(R.id.combo_lunar_num, d.lunarDay.toString())
            views.setTextViewText(R.id.combo_solar_num, d.solarDay.toString())
            if (d.icon != null) {
                views.setViewVisibility(R.id.combo_icon, View.VISIBLE)
                views.setImageViewResource(R.id.combo_icon, d.icon)
                views.setContentDescription(R.id.combo_icon, d.condition)
                views.setTextViewText(R.id.combo_temp, d.temp.orEmpty())
                views.setTextViewText(R.id.combo_cond, d.condition.orEmpty())
            } else {
                views.setViewVisibility(R.id.combo_icon, View.GONE)
                views.setTextViewText(R.id.combo_temp, "")
                views.setTextViewText(R.id.combo_cond, context.getString(R.string.weather_pick_city))
            }

            WidgetTap.bind(context, views, R.id.widget_root, TapTarget.HOME)
            WidgetTap.bind(context, views, R.id.combo_pill, TapTarget.ALARMS)
            WidgetTap.bind(context, views, R.id.combo_cal, TapTarget.CALENDAR)
            WidgetTap.bind(context, views, R.id.combo_weather, TapTarget.HOME)
            return views
        }
    }
}
