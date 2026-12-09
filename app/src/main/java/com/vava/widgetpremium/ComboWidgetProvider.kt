package com.vava.widgetpremium

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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

        /** Cỡ số giờ (dp): theo chiều cao, nhưng không vượt quá những gì vừa chiều rộng (khoảng 2,7 lần cỡ chữ cho "HH:mm"). */
        internal fun timeSizeDp(widthDp: Int, heightDp: Int): Float =
            minOf(64f * scale(widthDp, heightDp), (widthDp - 40f) / 2.7f).coerceAtLeast(20f)

        internal fun iconFor(condition: Condition, isDay: Boolean): Int = when (condition) {
            Condition.CLEAR -> if (isDay) R.drawable.wx_clear_day else R.drawable.wx_clear_night
            Condition.PARTLY -> if (isDay) R.drawable.wx_partly_day else R.drawable.wx_partly_night
            Condition.CLOUDY, Condition.UNKNOWN -> R.drawable.wx_cloudy
            Condition.FOG -> R.drawable.wx_fog
            Condition.DRIZZLE, Condition.RAIN -> R.drawable.wx_rain
            Condition.SNOW -> R.drawable.wx_snow
            Condition.THUNDER -> R.drawable.wx_thunder
        }

        fun buildViews(context: Context, w: Int, h: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_combo)
            val k = scale(w, h)
            fun size(id: Int, dp: Float) = views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp)
            size(R.id.combo_time, timeSizeDp(w, h))
            size(R.id.combo_lunar_label, 12f * k)
            size(R.id.combo_solar_label, 12f * k)
            size(R.id.combo_lunar_num, 30f * k)
            size(R.id.combo_solar_num, 30f * k)
            size(R.id.combo_temp, 18f * k)
            size(R.id.combo_cond, 12f * k)

            val today = LocalDate.now()
            views.setTextViewText(R.id.combo_lunar_num, VietCalendar.lunarOf(today).day.toString())
            views.setTextViewText(R.id.combo_solar_num, today.dayOfMonth.toString())

            val weather = WeatherStore.cached(context)
            if (weather != null) {
                val condition = Condition.fromWmo(weather.code)
                val day = WidgetUpdater.isDay(context)
                val label = context.getString(condition.labelRes(day))
                views.setViewVisibility(R.id.combo_icon, View.VISIBLE)
                views.setImageViewResource(R.id.combo_icon, iconFor(condition, day))
                views.setContentDescription(R.id.combo_icon, label)
                views.setTextViewText(R.id.combo_temp, Math.round(weather.tempC).toString() + "°")
                views.setTextViewText(R.id.combo_cond, label)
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
