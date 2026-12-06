package com.vava.widgetpremium

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import java.time.LocalDate

/**
 * Widget 4x2 "Lịch tuần": giờ, ngày dương, ngày âm, thời tiết đã lưu và dải bảy ngày của tuần
 * (thứ Hai đến Chủ nhật) kèm ngày âm; hôm nay được tô nền. Giờ do TextClock tự nhảy. Dải tuần
 * cập nhật khi đổi ngày, đổi giờ hoặc múi giờ và theo lịch hệ thống (khoảng 30 phút).
 */
class WeekWidgetProvider : AppWidgetProvider() {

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
        if (intent.action == ACTION_REFRESH_WEATHER) {
            if (WeatherStore.city(context) != null) {
                WeatherScheduler.refreshNow(context)
                android.widget.Toast.makeText(context, R.string.weather_refreshing, android.widget.Toast.LENGTH_SHORT).show()
            }
            return
        }
        if (intent.action in REFRESH_ACTIONS) updateAll(context)
    }

    companion object {
        private const val ACTION_REFRESH_WEATHER = "com.vava.widgetpremium.action.WEEK_REFRESH_WEATHER"
        /** Dưới độ cao này (dp) widget dùng cỡ chữ gọn hơn để khối thời tiết và dải giờ không bị cắt. */
        private const val TIGHT_HEIGHT_DP = 168

        private val REFRESH_ACTIONS = setOf(
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED
        )
        private val NAME_RES = intArrayOf(
            R.string.cal_week_mon, R.string.cal_week_tue, R.string.cal_week_wed, R.string.cal_week_thu,
            R.string.cal_week_fri, R.string.cal_week_sat, R.string.cal_week_sun
        )
        private val TODAY_BG = intArrayOf(
            R.drawable.week_today_bg, R.drawable.week_today_bg1, R.drawable.week_today_bg2,
            R.drawable.week_today_bg3, R.drawable.week_today_bg4, R.drawable.week_today_bg5
        )
        private val CELL = intArrayOf(R.id.wk_cell0, R.id.wk_cell1, R.id.wk_cell2, R.id.wk_cell3, R.id.wk_cell4, R.id.wk_cell5, R.id.wk_cell6)
        private val DIVIDER = intArrayOf(R.id.wk_div0, R.id.wk_div1, R.id.wk_div2, R.id.wk_div3, R.id.wk_div4, R.id.wk_div5)
        private val NAME = intArrayOf(R.id.wk_name0, R.id.wk_name1, R.id.wk_name2, R.id.wk_name3, R.id.wk_name4, R.id.wk_name5, R.id.wk_name6)
        private val DAY = intArrayOf(R.id.wk_day0, R.id.wk_day1, R.id.wk_day2, R.id.wk_day3, R.id.wk_day4, R.id.wk_day5, R.id.wk_day6)
        private val LUNAR = intArrayOf(R.id.wk_lunar0, R.id.wk_lunar1, R.id.wk_lunar2, R.id.wk_lunar3, R.id.wk_lunar4, R.id.wk_lunar5, R.id.wk_lunar6)

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WeekWidgetProvider::class.java))
            for (id in ids) update(context, manager, id)
        }

        private fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val (w, h) = WidgetBackground.sizeDp(context, manager, id, 250, 110)
            val views = try {
                buildViews(context, w, h)
            } catch (t: Throwable) {
                // Dựng lỗi thì hiện widget dự phòng thay vì để launcher báo "không tải được tiện ích".
                android.util.Log.e("WidgetPremium", "Dựng widget week lỗi", t)
                RemoteViews(context.packageName, R.layout.widget_loading)
            }
            manager.updateAppWidget(id, views)
        }

        /** Dựng widget theo kích thước (dp) cho trước; dùng chung cho widget thật và khung xem trước trong app. */
        fun buildViews(context: Context, w: Int, h: Int): RemoteViews =
            StyleStore.withKind(WidgetKind.WEEK) { buildViewsInner(context, w, h) }

        private fun buildViewsInner(context: Context, w: Int, h: Int): RemoteViews {
            WidgetFont.updateSystemScale(context)
            val views = RemoteViews(
                context.packageName, WidgetLayouts.week(StyleStore.load(context).fontFamily, StyleStore.load(context).fontWeight)
            )
            WidgetBackground.apply(context, views, R.id.week_bg, w, h)

            val opts = StyleStore.load(context)
            // Widget thấp (dưới 168 dp) thu nhỏ chữ của khối thời tiết và dải giờ để dải dưới không bị cắt.
            // Chữ càng lớn (do người dùng hoặc hệ thống) thì càng cần nhiều chiều cao: coi widget như nhỏ lại tương ứng.
            val textLoad = WidgetFont.snap(opts.fontScalePercent) / 100f * minOf(WidgetFont.sysScale, WidgetFont.SYS_SCALE_CAP)
            val tight = h < TIGHT_HEIGHT_DP * textLoad
            val cols = WidgetFont.columns(w)
            // Widget cao/rộng hơn kích thước gốc thì phóng chữ để phủ phần trống (widget thấp giữ cỡ gọn).
            val fill = if (tight) 1f else WidgetFont.fillFactor((w / textLoad).toInt(), (h / textLoad).toInt())
            val stripFill = minOf(fill, 1.25f)
            val sp = android.util.TypedValue.COMPLEX_UNIT_SP
            WidgetBackground.setShown(views, R.id.week_date_row, opts.showSolarDate)
            WidgetBackground.setShown(views, R.id.week_lunar_row, opts.showLunar)
            WidgetBackground.setShown(views, R.id.week_weather_box, opts.showWeather)
            val today = LocalDate.now()
            val cachedWeather = WeatherStore.cached(context)
            val forecast = cachedWeather?.days.orEmpty()
            val hourCells = if (opts.weekMode == WeekMode.HOURLY) WeekStrip.hourly(cachedWeather, System.currentTimeMillis()) else emptyList()
            val l = VietCalendar.lunarOf(today)
            val lunarRes = if (l.isLeap) R.string.week_lunar_leap_fmt else R.string.week_lunar_fmt
            views.setTextViewText(R.id.week_lunar, context.getString(lunarRes, l.day, l.month))

            // Cột đầu là hôm nay, các cột sau là +1..+6 ngày; widget hẹp chỉ hiện 5 cột đầu.
            val allDays = VietCalendar.nextDays(today)
            val start = 0
            for (c in 0 until 7) {
                views.setViewVisibility(CELL[c], if (c < cols) android.view.View.VISIBLE else android.view.View.GONE)
                if (c > 0) views.setViewVisibility(DIVIDER[c - 1], if (c < cols) android.view.View.VISIBLE else android.view.View.GONE)
            }
            // Chữ trong ô dải tuần tự co theo độ rộng ô để nhiệt độ/âm lịch không bị cắt.
            val cellAvail = (w - 28f) / cols - 4f
            fun fitCell(id: Int, text: String, base: Float) {
                val wanted = WidgetFont.scaled(base, opts.fontScalePercent)
                views.setTextViewTextSize(id, sp, WidgetFont.fitSp(wanted, cellAvail, text.length.toFloat(), WidgetFont.TEXT_EM))
            }
            allDays.drop(start).take(cols).forEachIndexed { i, date ->
                if (hourCells.isNotEmpty()) {
                    // Dự báo theo giờ: giờ ở trên, biểu tượng ở giữa, nhiệt độ ở dưới; ô đầu là giờ hiện tại.
                    val cell = hourCells.getOrNull(i)
                    views.setTextViewText(NAME[i], cell?.label.orEmpty())
                    WidgetFont.size(context, views, NAME[i], (if (tight) 10f else 11f) * stripFill)
                    views.setTextViewText(DAY[i], cell?.icon.orEmpty())
                    WidgetFont.size(context, views, DAY[i], (if (tight) 15f else 19f) * stripFill)
                    views.setTextViewText(LUNAR[i], cell?.temp.orEmpty())
                    fitCell(LUNAR[i], cell?.temp.orEmpty(), (if (tight) 11f else 12f) * stripFill)
                    views.setInt(CELL[i], "setBackgroundResource", if (i == 0) TODAY_BG[opts.todayColorIndex.coerceIn(0, TODAY_BG.size - 1)] else 0)
                    WidgetTap.bind(context, views, CELL[i], TapTarget.HOME)
                    return@forEachIndexed
                }
                views.setTextViewText(NAME[i], context.getString(NAME_RES[date.dayOfWeek.value - 1]))
                WidgetFont.size(context, views, NAME[i], 11f * stripFill)
                if (opts.weekMode == WeekMode.WEATHER) {
                    // Như app mẫu: biểu tượng thời tiết thay cho số ngày, bên dưới là "thấp° cao°".
                    val icon = WeekStrip.icon(date, forecast)
                    views.setTextViewText(DAY[i], icon.ifEmpty { date.dayOfMonth.toString() })
                    WidgetFont.size(context, views, DAY[i], (if (icon.isEmpty()) 16f else 15f) * stripFill)
                    val rangeText = WeekStrip.range(date, forecast)
                    views.setTextViewText(LUNAR[i], rangeText)
                    fitCell(LUNAR[i], rangeText, 9f * stripFill)
                } else {
                    views.setTextViewText(DAY[i], date.dayOfMonth.toString())
                    WidgetFont.size(context, views, DAY[i], 16f * stripFill)
                    val lunarLabel = VietCalendar.weekLunarLabel(date)
                    views.setTextViewText(LUNAR[i], lunarLabel)
                    fitCell(LUNAR[i], lunarLabel, 10f * stripFill)
                }
                views.setInt(CELL[i], "setBackgroundResource", if (date == today) TODAY_BG[opts.todayColorIndex.coerceIn(0, TODAY_BG.size - 1)] else 0)
                WidgetTap.bind(context, views, CELL[i], TapTarget.CALENDAR)
            }

            val city = WeatherStore.city(context)
            val weather = if (city != null) WeatherStore.cached(context) else null
            val showCity = city != null && opts.showLocation
            views.setViewVisibility(R.id.week_pin, if (showCity) android.view.View.VISIBLE else android.view.View.GONE)
            views.setTextViewText(R.id.week_city, if (showCity) city!!.name else "")
            if (weather != null) {
                val condition = Condition.fromWmo(weather.code)
                val day = WidgetUpdater.widgetIsDay(context)
                views.setTextViewText(R.id.week_temp, Math.round(weather.tempC).toString() + "°")
                views.setTextViewText(R.id.week_icon, condition.emoji(day))
                views.setTextViewText(R.id.week_cond, context.getString(condition.labelRes(day)))
                val today0 = weather.days.firstOrNull()
                views.setTextViewText(
                    R.id.week_range,
                    if (today0 != null) "${Math.round(today0.minC)}°–${Math.round(today0.maxC)}°" else ""
                )
            } else {
                views.setTextViewText(R.id.week_temp, "")
                views.setTextViewText(R.id.week_icon, "")
                views.setTextViewText(
                    R.id.week_cond,
                    context.getString(if (city == null) R.string.week_pick_city else R.string.week_no_data)
                )
                views.setTextViewText(R.id.week_range, "")
            }

            val fontPct = opts.fontScalePercent
            WidgetFont.size(context, views, R.id.week_temp, (if (tight) 26f else 32f) * fill)
            WidgetFont.size(context, views, R.id.week_icon, (if (tight) 22f else 28f) * fill)
            WidgetFont.size(context, views, R.id.week_cond, (if (tight) 13f else 15f) * fill)
            WidgetFont.size(context, views, R.id.week_range, (if (tight) 10f else 12f) * fill)
            // Cột trái (giờ, ngày, âm lịch) rộng bằng nửa widget trừ lề; ngày và âm lịch tự co hoặc rút gọn, không cắt chữ.
            val leftAvail = w * 0.5f - 12f
            val boxAvail = w * 0.5f - 12f
            val cityName = if (showCity) city!!.name else ""
            val citySp = WidgetFont.fitSp(
                WidgetFont.scaled((if (tight) 11f else 13f) * fill, fontPct), boxAvail - 19f - 6f - 62f * fill,
                cityName.length.toFloat(), WidgetFont.TEXT_EM
            )
            views.setTextViewTextSize(R.id.week_city, sp, citySp)
            val nowDate = java.util.Date()
            val patterns = listOf(
                context.getString(R.string.week_date_format),
                context.getString(R.string.week_date_format_mid),
                context.getString(R.string.week_date_format_short)
            )
            val chars = IntArray(patterns.size) {
                java.text.SimpleDateFormat(patterns[it], java.util.Locale.getDefault()).format(nowDate).length
            }
            val wantedDate = WidgetFont.scaled((if (tight) 13f else 16f) * fill, fontPct)
            // Trừ chỗ icon (20dp + 4dp) ở đầu dòng.
            val dateFit = WidgetFont.fitDate(wantedDate, leftAvail - 24f, chars)
            views.setCharSequence(R.id.week_date, "setFormat12Hour", patterns[dateFit.tier])
            views.setCharSequence(R.id.week_date, "setFormat24Hour", patterns[dateFit.tier])
            views.setTextViewTextSize(R.id.week_date, sp, dateFit.sp)
            val lunarText = context.getString(lunarRes, l.day, l.month)
            val lunarSp = WidgetFont.fitSp(
                WidgetFont.scaled((if (tight) 12f else 15f) * fill, fontPct), leftAvail - 24f - 30f,
                lunarText.length.toFloat(), WidgetFont.TEXT_EM
            )
            views.setTextViewTextSize(R.id.week_lunar, sp, lunarSp)

            WidgetBackground.applyText(
                context, views,
                listOf(R.id.week_time, R.id.week_temp) + DAY.toList(),
                listOf(R.id.week_sec, R.id.week_date, R.id.week_lunar, R.id.week_city, R.id.week_cond, R.id.week_range) + NAME.toList() + LUNAR.toList()
            )
            WidgetBackground.applyIconTint(context, views, listOf(R.id.week_lunar_icon, R.id.week_date_icon, R.id.week_refresh))
            // Nút làm mới chỉ hiện khi đã chọn địa điểm thời tiết; chạm để tải dữ liệu mới.
            views.setViewVisibility(R.id.week_refresh, if (city != null) android.view.View.VISIBLE else android.view.View.GONE)
            val refreshIntent = Intent(context, WeekWidgetProvider::class.java).setAction(ACTION_REFRESH_WEATHER)
            views.setOnClickPendingIntent(
                R.id.week_refresh,
                PendingIntent.getBroadcast(context, 21, refreshIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            // Khối giờ chiếm tối đa nửa chiều rộng; cỡ chữ lớn thì tự co để không đè sang khối thời tiết.
            WidgetBackground.applyClockSize(context, views, R.id.week_time, (if (tight) 34f else 40f) * fill, splitSeconds = true, availDp = w * 0.5f - 12f)
            WidgetBackground.applySeconds(context, views, R.id.week_sec, (if (tight) 40f else 48f) * fill)
            WidgetTap.bind(context, views, R.id.week_time, TapTarget.ALARMS)
            WidgetTap.bind(context, views, R.id.week_date_row, TapTarget.CALENDAR)
            WidgetTap.bind(context, views, R.id.week_lunar_row, TapTarget.CALENDAR)
            WidgetTap.bind(context, views, R.id.week_temp, TapTarget.HOME)
            WidgetTap.bind(context, views, R.id.week_cond, TapTarget.HOME)
            return views
        }
    }
}
