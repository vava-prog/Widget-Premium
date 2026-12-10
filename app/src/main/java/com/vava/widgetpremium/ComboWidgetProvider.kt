package com.vava.widgetpremium

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate

/**
 * Widget Combo: giờ lớn + cụm %pin/icon pin trong khung kính ở trên, tờ lịch ngày âm | ngày dương bên trái, thời tiết bên phải.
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
        BatteryWatcher.sync(context)
    }

    override fun onEnabled(context: Context) = BatteryWatcher.sync(context)

    override fun onDisabled(context: Context) = BatteryWatcher.sync(context)

    override fun onDeleted(context: Context, appWidgetIds: IntArray) = BatteryWatcher.sync(context)

    companion object {
        private val REFRESH_ACTIONS = setOf(
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            // ACTION_BATTERY_CHANGED không nhận được qua manifest; cắm/rút sạc và pin yếu thì có.
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_BATTERY_LOW,
            Intent.ACTION_BATTERY_OKAY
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

        /**
         * Cập nhật riêng cụm pin (chữ %, màu, icon) bằng partiallyUpdateAppWidget, không dựng lại cả widget.
         * Lỗi thì vẽ lại toàn bộ.
         */
        fun updateBattery(context: Context, snap: BatterySnapshot) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ComboWidgetProvider::class.java))
            for (id in ids) {
                try {
                    val (w, h) = WidgetBackground.sizeDp(context, manager, id, 250, 188)
                    val partial = RemoteViews(context.packageName, R.layout.widget_combo)
                    applyBattery(context, partial, metrics(w, h), snap.percent, snap.state == ChargeState.CHARGING)
                    manager.partiallyUpdateAppWidget(id, partial)
                } catch (t: Throwable) {
                    android.util.Log.e("WidgetPremium", "Cập nhật riêng pin lỗi, vẽ lại cả widget", t)
                    update(context, manager, id)
                }
            }
        }

        /** Ghi chữ %, màu theo mức pin và icon pin (có tia sét khi đang sạc) vào [views]; không có số liệu thì ẩn cụm pin. */
        private fun applyBattery(context: Context, views: RemoteViews, m: Metrics, pct: Int?, charging: Boolean) {
            if (pct == null) {
                views.setViewVisibility(R.id.combo_battery_box, View.GONE)
                return
            }
            val color = BatteryColors.of(BatteryTier.of(pct), charging)
            views.setViewVisibility(R.id.combo_battery_box, View.VISIBLE)
            views.setTextViewText(R.id.combo_battery, "$pct%")
            views.setTextColor(R.id.combo_battery, color)
            views.setImageViewBitmap(R.id.combo_battery_icon, makeBatteryBitmap(context, pct, charging, m.batteryIconW, m.batteryIconH))
        }

        /** Vẽ bitmap biểu tượng pin ngang động theo % pin (không phụ thuộc file drawable ngoài). */
        internal fun makeBatteryBitmap(context: Context, percent: Int, isCharging: Boolean, widthDp: Float, heightDp: Float): Bitmap {
            val dm = context.resources.displayMetrics
            val wPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, widthDp, dm).toInt().coerceAtLeast(24)
            val hPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, heightDp, dm).toInt().coerceAtLeast(12)
            val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val stroke = (hPx * 0.13f).coerceAtLeast(1.8f)
            val capW = (wPx * 0.10f).coerceAtLeast(2.5f)
            val capH = hPx * 0.36f
            val bodyRight = wPx - capW - stroke * 0.5f
            val radius = (hPx * 0.22f).coerceAtLeast(2f)

            val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                color = Color.WHITE
            }
            val bodyRect = RectF(stroke * 0.5f, stroke * 0.5f, bodyRight, hPx - stroke * 0.5f)
            canvas.drawRoundRect(bodyRect, radius, radius, outlinePaint)

            val capTop = (hPx - capH) / 2f
            val capRect = RectF(bodyRight + stroke * 0.3f, capTop, wPx - stroke * 0.2f, capTop + capH)
            val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.WHITE
            }
            canvas.drawRoundRect(capRect, radius * 0.6f, radius * 0.6f, capPaint)

            val innerPad = stroke + (hPx * 0.10f).coerceAtLeast(1.5f)
            val maxFillW = (bodyRect.width() - innerPad * 2f).coerceAtLeast(0f)
            val fillW = maxFillW * (percent.coerceIn(0, 100) / 100f)
            if (fillW > 0f) {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = BatteryColors.of(BatteryTier.of(percent), isCharging)
                }
                val fillRect = RectF(
                    bodyRect.left + innerPad,
                    bodyRect.top + innerPad,
                    bodyRect.left + innerPad + fillW,
                    bodyRect.bottom - innerPad
                )
                canvas.drawRoundRect(fillRect, (radius * 0.6f).coerceAtLeast(1.5f), (radius * 0.6f).coerceAtLeast(1.5f), fillPaint)
            }
            if (isCharging) drawBolt(canvas, bodyRect)
            return bmp
        }

        /** Tia sét trắng viền tối ở giữa thân pin, báo đang sạc. */
        private fun drawBolt(canvas: Canvas, body: RectF) {
            val cx = body.centerX()
            val cy = body.centerY()
            val bh = body.height() * 0.78f
            val bw = bh * 0.55f
            val path = android.graphics.Path().apply {
                moveTo(cx + bw * 0.15f, cy - bh / 2f)
                lineTo(cx - bw / 2f, cy + bh * 0.08f)
                lineTo(cx - bw * 0.02f, cy + bh * 0.08f)
                lineTo(cx - bw * 0.15f, cy + bh / 2f)
                lineTo(cx + bw / 2f, cy - bh * 0.08f)
                lineTo(cx + bw * 0.02f, cy - bh * 0.08f)
                close()
            }
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = (body.height() * 0.06f).coerceAtLeast(1f); color = 0xAA000000.toInt()
            })
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.WHITE })
        }

        /** Hệ số co giãn theo kích thước widget so với cỡ chuẩn 250x188 dp. */
        internal fun scale(widthDp: Int, heightDp: Int): Float =
            minOf(widthDp / 250f, heightDp / 188f).coerceIn(0.7f, 2.2f)

        // Các hằng số này phải khớp res/layout/widget_combo.xml (đệm ngoài, khe, tỉ lệ weight, dải đỏ, hoa sen).
        private const val PAD = 10f
        private const val GAP = 8f
        private const val TOP_WEIGHT = 0.8f
        private const val BOTTOM_WEIGHT = 1.3f
        private const val TILE_TOP_MARGIN = 6f
        private const val TILE_STRIP = 10f
        private const val LOTUS = 16f
        private const val LOWER_PAD = 9f
        private const val LOTUS_MARGIN = 2f
        // Đệm 1dp dưới nhãn, 1dp trên + 1dp dưới số: tổng đệm dọc của một cột.
        private const val TEXT_PADS = 3f
        private const val BAND_WEIGHT = 1f
        private const val LOWER_WEIGHT = 3.6f
        // Hàng dưới: lịch 1,14 : thời tiết 0,86 (lịch rộng hơn khoảng 7% so với chia đôi), khe giữa GAP = 4dp + 4dp.
        private const val CAL_WEIGHT = 1.14f
        private const val WX_WEIGHT = 0.86f
        // Trong thẻ lịch: đệm ngang 4dp x2, đệm cột 2dp x2 mỗi cột, đường kẻ 2dp + lề 2dp x2.
        private const val CAL_SIDE_PAD = 8f
        private const val COL_PAD = 4f
        private const val DIVIDER_SPACE = 6f
        private const val WX_PAD = 12f

        /** Chiều rộng (dp) khối lịch ở hàng dưới. */
        internal fun calWidthDp(widthDp: Int): Float = (widthDp - 2 * PAD - GAP) * CAL_WEIGHT / (CAL_WEIGHT + WX_WEIGHT)

        /** Chiều rộng (dp) khối thời tiết ở hàng dưới. */
        internal fun weatherWidthDp(widthDp: Int): Float = (widthDp - 2 * PAD - GAP) * WX_WEIGHT / (CAL_WEIGHT + WX_WEIGHT)

        /** Chiều rộng chữ (dp) mà mỗi cột Dương / Âm có được sau khi trừ đệm và đường kẻ. */
        internal fun columnTextWidthDp(widthDp: Int): Float =
            ((calWidthDp(widthDp) - CAL_SIDE_PAD - DIVIDER_SPACE) / 2f - COL_PAD).coerceAtLeast(24f)

        /** Cỡ chữ (dp), kích thước icon pin và chiều cao đường kẻ dọc, tính từ kích thước widget để luôn lọt khung. */
        internal data class Metrics(
            val time: Float,
            val battery: Float,
            val batteryIconW: Float,
            val batteryIconH: Float,
            val month: Float,
            val label: Float,
            val number: Float,
            val lunarMonth: Float,
            val temp: Float,
            val cond: Float,
            val dividerHeightDp: Int,
            val dividerTopMarginDp: Int
        )

        internal fun timeSizeDp(widthDp: Int, heightDp: Int): Float {
            val inner = heightDp - 2 * PAD - GAP
            val pillH = inner * TOP_WEIGHT / (TOP_WEIGHT + BOTTOM_WEIGHT)
            // Nhường ~52dp cho cụm %pin + icon pin bên cạnh "HH:mm"; chiều cao chữ không quá 72% chiều cao khung.
            // Giờ nhỏ hơn bản trước 20% (62 -> 49,6dp), khung giờ thấp hơn tương ứng.
            return minOf(49.6f * scale(widthDp, heightDp), (widthDp - 2 * PAD - 72f) / 3.375f, pillH * 0.65f).coerceAtLeast(16f)
        }

        internal fun batterySizeDp(widthDp: Int, heightDp: Int, timeDp: Float): Float {
            val k = scale(widthDp, heightDp)
            return minOf(16f * k, timeDp * 0.32f).coerceAtLeast(10f)
        }

        internal fun metrics(widthDp: Int, heightDp: Int): Metrics {
            val k = scale(widthDp, heightDp)
            val timeDp = timeSizeDp(widthDp, heightDp)
            val batteryDp = batterySizeDp(widthDp, heightDp, timeDp)
            val inner = heightDp - 2 * PAD - GAP
            val bottomH = inner * BOTTOM_WEIGHT / (TOP_WEIGHT + BOTTOM_WEIGHT)
            val tileBody = bottomH - TILE_TOP_MARGIN - TILE_STRIP
            val bandH = tileBody * BAND_WEIGHT / (BAND_WEIGHT + LOWER_WEIGHT)
            val lowerH = tileBody * LOWER_WEIGHT / (BAND_WEIGHT + LOWER_WEIGHT)
            val textAvail = (lowerH - LOWER_PAD - LOTUS - LOTUS_MARGIN - TEXT_PADS).coerceAtLeast(16f)
            val tileW = calWidthDp(widthDp)
            val colW = columnTextWidthDp(widthDp)
            val wxW = (weatherWidthDp(widthDp) - WX_PAD).coerceAtLeast(30f)

            // Cột Âm có thêm dòng "Tháng N": nhãn + số + dòng tháng chia nhau chiều cao vùng số (textAvail).
            val labelSize = minOf(14.5f * k, textAvail * 0.25f / 1.2f, colW / 6.4f).coerceAtLeast(8.5f)
            val numberSize = minOf(30f * k, textAvail * 0.50f / 1.2f, colW / 1.45f).coerceAtLeast(12f)
            val lunarMonthSize = minOf(14f * k, textAvail * 0.20f / 1.2f, colW / 4.6f).coerceAtLeast(7.5f)
            // Đường kẻ chỉ cao bằng hàng số và bắt đầu dưới hàng nhãn "Âm Lịch/Dương Lịch" (thấp hơn chữ nhãn).
            val dividerH = numberSize.toInt().coerceAtLeast(14)
            val dividerTop = (labelSize * 1.15f).toInt().coerceAtLeast(8)

            return Metrics(
                time = timeDp,
                battery = batteryDp,
                batteryIconW = (batteryDp * 2.0f).coerceIn(22f, 44f),
                batteryIconH = (batteryDp * 0.92f).coerceIn(10f, 20f),
                month = minOf(15f * k, bandH * 0.65f, (tileW - 12f) / 7.2f).coerceAtLeast(9.5f),
                label = labelSize,
                number = numberSize,
                lunarMonth = lunarMonthSize,
                temp = minOf(19f * k, bottomH * 0.21f, wxW / 3.2f).coerceAtLeast(10f),
                cond = minOf(13f * k, bottomH * 0.15f, wxW / 5.2f).coerceAtLeast(9.5f),
                dividerHeightDp = dividerH,
                dividerTopMarginDp = dividerTop
            )
        }

        /** Tự co nhẹ cỡ chữ nhãn nếu chuỗi chữ dài (ví dụ "Dương Lịch" trên cột hẹp) để không mất chữ. */
        private fun fittedLabelSize(baseDp: Float, text: String, colWidthDp: Float): Float {
            if (text.isEmpty()) return baseDp
            val approxWidth = text.length * baseDp * 0.64f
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
            val solarDay: Int, val lunarDay: Int, val lunarMonth: Int, val lunarLeap: Boolean, val month: Int, val year: Int, val monthName: String,
            val batteryPct: Int?, val isCharging: Boolean, val temp: String?, val condition: String?,
            @androidx.annotation.DrawableRes val icon: Int?
        )

        internal fun dataFor(context: Context, today: LocalDate): ComboData {
            val weather = WeatherStore.cached(context)
            val monthName = today.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
            val lunar = VietCalendar.lunarOf(today)
            val snap = BatteryRepository.read(context)
            val pct = snap?.percent
            val charging = snap?.state == ChargeState.CHARGING
            if (weather == null) {
                return ComboData(today.dayOfMonth, lunar.day, lunar.month, lunar.isLeap, today.monthValue, today.year, monthName, pct, charging, null, null, null)
            }
            val condition = Condition.fromWmo(weather.code)
            val day = WidgetUpdater.isDay(context)
            return ComboData(
                today.dayOfMonth, lunar.day, lunar.month, lunar.isLeap, today.monthValue, today.year, monthName, pct, charging,
                Math.round(weather.tempC).toString() + "°", context.getString(condition.labelRes(day)), iconFor(condition, day)
            )
        }

        fun buildViews(context: Context, w: Int, h: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_combo)
            val m = metrics(w, h)
            val d = dataFor(context, LocalDate.now())

            val lunarLabelText = context.getString(R.string.combo_lunar)
            val solarLabelText = context.getString(R.string.combo_solar)
            val colW = columnTextWidthDp(w)

            // Hai nhãn cùng một cỡ chữ (lấy cỡ vừa cho nhãn dài hơn) để nhìn đều nhau.
            val lunarLabelSp = minOf(fittedLabelSize(m.label, lunarLabelText, colW), fittedLabelSize(m.label, solarLabelText, colW))
            val solarLabelSp = lunarLabelSp

            fun size(id: Int, dp: Float) = views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp)
            size(R.id.combo_time, m.time)
            size(R.id.combo_battery, m.battery)
            size(R.id.combo_month, m.month)
            size(R.id.combo_lunar_label, lunarLabelSp)
            size(R.id.combo_solar_label, solarLabelSp)
            size(R.id.combo_lunar_num, m.number)
            size(R.id.combo_lunar_month, m.lunarMonth)
            size(R.id.combo_solar_num, m.number)
            size(R.id.combo_temp, m.temp)
            size(R.id.combo_cond, m.cond)

            applyBattery(context, views, m, d.batteryPct, d.isCharging)

            // setViewLayoutHeight/Margin chỉ có từ Android 12 (API 31); máy cũ giữ kích thước khai báo trong XML.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setViewLayoutHeight(R.id.combo_divider_line, m.dividerHeightDp.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
                views.setViewLayoutMargin(R.id.combo_divider_line, RemoteViews.MARGIN_TOP, m.dividerTopMarginDp.toFloat(), TypedValue.COMPLEX_UNIT_DIP)
            }

            views.setTextViewText(R.id.combo_month, context.getString(R.string.combo_month_year, d.month, d.monthName, d.year))
            views.setTextViewText(R.id.combo_lunar_num, d.lunarDay.toString())
            views.setTextViewText(
                R.id.combo_lunar_month,
                context.getString(if (d.lunarLeap) R.string.combo_lunar_month_leap else R.string.combo_lunar_month, d.lunarMonth)
            )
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
