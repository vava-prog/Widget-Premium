package com.vava.widgetpremium

import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay

private fun moonNameRes(p: MoonPhase): Int = when (p) {
    MoonPhase.NEW -> R.string.moon_new
    MoonPhase.WAXING_CRESCENT -> R.string.moon_waxing_crescent
    MoonPhase.FIRST_QUARTER -> R.string.moon_first_quarter
    MoonPhase.WAXING_GIBBOUS -> R.string.moon_waxing_gibbous
    MoonPhase.FULL -> R.string.moon_full
    MoonPhase.WANING_GIBBOUS -> R.string.moon_waning_gibbous
    MoonPhase.LAST_QUARTER -> R.string.moon_last_quarter
    MoonPhase.WANING_CRESCENT -> R.string.moon_waning_crescent
}

/** Màn hình chính sáng: lời chào, thẻ thời tiết, chỉ số, dự báo theo giờ, thông tin trong ngày. Chỉ dùng dữ liệu thật. */
@Composable
fun Dashboard() {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var weather by remember { mutableStateOf(WeatherStore.cached(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            weather = WeatherStore.cached(context)
            delay(60_000L - System.currentTimeMillis() % 60_000L + 200L)
        }
    }
    val today = now.toLocalDate()
    var moonTick by remember { mutableStateOf(0) }
    LaunchedEffect(today, weather != null) {
        WeatherRepository.ensureMoon(context)
        moonTick++
    }
    val lunar = remember(today) { VietCalendar.lunarOf(today) }
    val city = WeatherStore.city(context)
    val w = weather
    val cityIso = w?.let { Astro.cityLocalIso(System.currentTimeMillis(), it.utcOffsetSec) }
    val todayForecast = if (w != null && cityIso != null) w.days.firstOrNull { cityIso.startsWith(it.date) } else null
    val sunrise = Astro.clockOf(todayForecast?.sunrise)
    val sunset = Astro.clockOf(todayForecast?.sunset)
    val dayLength = Astro.dayLengthMinutes(todayForecast?.sunrise, todayForecast?.sunset)
    val moonTimes = if (moonTick >= 0 && city != null && cityIso != null) WeatherStore.moon(context, city, cityIso.substring(0, 10)) else null
    val moon = Astro.moonPhase(lunar.day)
    val weekday = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        .replaceFirstChar { it.titlecase(Locale.getDefault()) }
    val isDay = WidgetUpdater.isDay(context)
    val greeting = when (now.hour) {
        in 5..11 -> R.string.dash_greeting_morning
        in 12..17 -> R.string.dash_greeting_afternoon
        else -> R.string.dash_greeting_evening
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(greeting), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = AppColors.Ink)
                Text(
                    "$weekday, ${today.dayOfMonth}/${today.monthValue}/${today.year}",
                    style = MaterialTheme.typography.bodyMedium, color = AppColors.Muted
                )
            }
            Text(
                "%02d:%02d".format(now.hour, now.minute), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = AppColors.Blue, softWrap = false
            )
        }

        if (w != null && city != null) {
            val condition = Condition.fromWmo(w.code)
            val parts = mutableListOf<String>()
            w.feelsC?.let { parts += stringResource(R.string.dash_feels_like, Math.round(it).toInt()) }
            todayForecast?.let { parts += stringResource(R.string.dash_high_low, Math.round(it.maxC).toInt(), Math.round(it.minC).toInt()) }
            WeatherHero(
                city = city.name, tempC = Math.round(w.tempC).toInt(), condition = condition, isDay = isDay,
                conditionLabel = stringResource(condition.labelRes()), detail = parts.joinToString(" · "),
                modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp)
            )
            // Chữ lớn thì xếp 2x2 để giá trị và đơn vị không bị cắt.
            val bigText = LocalDensity.current.fontScale > 1.1f
            val metricTiles: List<@Composable (Modifier) -> Unit> = listOf(
                { m -> MetricTile(R.drawable.ic_humidity, stringResource(R.string.dash_humidity), w.humidity.toString(), "%", m) },
                { m ->
                    MetricTile(
                        R.drawable.ic_wind, stringResource(R.string.dash_wind),
                        w.windKmh?.let { Math.round(it).toString() } ?: "–", if (w.windKmh != null) "km/h" else null, m
                    )
                },
                { m ->
                    MetricTile(
                        R.drawable.ic_uv, stringResource(R.string.dash_uv),
                        w.uvIndex?.let { "%.1f".format(Locale.US, it) } ?: "–", null, m
                    )
                },
                { m ->
                    MetricTile(
                        R.drawable.ic_pressure, stringResource(R.string.dash_pressure),
                        w.pressureHpa?.let { Math.round(it).toString() } ?: "–", if (w.pressureHpa != null) "hPa" else null, m
                    )
                }
            )
            metricTiles.chunked(if (bigText) 2 else 4).forEach { rowTiles ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowTiles.forEach { tile -> tile(Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        } else {
            SoftCard(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.dash_weather_none), Modifier.padding(20.dp),
                    style = MaterialTheme.typography.bodyMedium, color = AppColors.Muted
                )
            }
        }

        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.dash_hourly_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AppColors.Ink)
                val hours = if (w != null && cityIso != null) Astro.nextHours(w.hourly, cityIso, step = 1, count = 24) else emptyList()
                if (hours.isEmpty()) {
                    Text(stringResource(R.string.dash_hourly_empty), style = MaterialTheme.typography.bodySmall, color = AppColors.Muted)
                } else {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        hours.forEachIndexed { i, h ->
                            val selected = i == 0
                            Column(
                                Modifier.width(64.dp).clip(RoundedCornerShape(18.dp))
                                    .background(if (selected) AppColors.Blue else AppColors.Tile).padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val fg = if (selected) Color.White else AppColors.Ink
                                val sub = if (selected) Color.White.copy(alpha = 0.85f) else AppColors.Muted
                                Text(
                                    if (selected) stringResource(R.string.dash_now) else h.time.substring(11, 13) + ":00",
                                    style = MaterialTheme.typography.labelSmall, color = sub
                                )
                                WeatherIcon(Condition.fromWmo(h.code), Astro.isDayAt(h.time, w!!.days), 32.dp, onDark = selected)
                                Text(Math.round(h.tempC).toString() + "°", fontWeight = FontWeight.Bold, color = fg)
                                Text(
                                    h.rainPercent?.let { "$it%" } ?: (h.windKmh?.let { Math.round(it).toString() + " km/h" } ?: "–"),
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                    color = if (selected) sub else AppColors.Blue, textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        if (w != null && w.days.isNotEmpty()) {
            SoftCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.dash_forecast_days_title, w.days.size), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AppColors.Ink)
                    val bigText = LocalDensity.current.fontScale > 1.3f
                    val lo = w.days.minOf { it.minC }
                    val hi = w.days.maxOf { it.maxC }
                    val span = (hi - lo).coerceAtLeast(1.0)
                    w.days.forEachIndexed { i, d ->
                        val date = runCatching { java.time.LocalDate.parse(d.date) }.getOrNull()
                        val dayName = if (i == 0) stringResource(R.string.dash_day_today)
                        else date?.dayOfWeek?.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            ?.replaceFirstChar { it.titlecase(Locale.getDefault()) } ?: d.date
                        val start = ((d.minC - lo) / span).toFloat().coerceIn(0f, 1f)
                        val width = ((d.maxC - d.minC) / span).toFloat().coerceIn(0.04f, 1f - start)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.width(if (bigText) 84.dp else 72.dp)) {
                                Text(dayName, fontWeight = FontWeight.Bold, color = AppColors.Ink, maxLines = 1)
                                Text(Formats.shortDate(d.date), style = MaterialTheme.typography.bodySmall, color = AppColors.Muted, maxLines = 1)
                            }
                            WeatherIcon(Condition.fromWmo(d.code), true, 32.dp)
                            Text(
                                d.rainPercent?.let { "$it%" } ?: "–", Modifier.width(44.dp),
                                fontWeight = FontWeight.Bold, color = AppColors.Blue, textAlign = TextAlign.End, maxLines = 1
                            )
                            Text(Math.round(d.minC).toString() + "°", Modifier.width(34.dp), color = AppColors.Muted, textAlign = TextAlign.End, maxLines = 1)
                            if (!bigText) {
                                Row(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.Tile)) {
                                    if (start > 0f) androidx.compose.foundation.layout.Spacer(Modifier.weight(start))
                                    androidx.compose.foundation.layout.Box(Modifier.weight(width).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(AppColors.Blue))
                                    val rest = 1f - start - width
                                    if (rest > 0.001f) androidx.compose.foundation.layout.Spacer(Modifier.weight(rest))
                                }
                            } else androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                            Text(Math.round(d.maxC).toString() + "°", Modifier.width(34.dp), fontWeight = FontWeight.Bold, color = AppColors.Ink, textAlign = TextAlign.End, maxLines = 1)
                        }
                    }
                }
            }
        }

        val monthHolidays = remember(today) { VietCalendar.monthEvents(java.time.YearMonth.from(today)) }
        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.dash_holidays_title), style = MaterialTheme.typography.labelLarge, color = AppColors.Muted)
                if (monthHolidays.isEmpty() && OfficialLeave.inMonth(java.time.YearMonth.from(today)).isEmpty())
                    Text(stringResource(R.string.dash_holidays_none), color = AppColors.Muted)
                LeaveRanges(java.time.YearMonth.from(today), AppColors.Orange)
                monthHolidays.forEach { (date, holiday) -> HolidayRow(date, holiday, today) }
                var showMore by remember { mutableStateOf(false) }
                val upcoming = remember(today) { VietCalendar.upcomingMonths(today, 12) }
                androidx.compose.material3.TextButton(onClick = { showMore = !showMore }) {
                    Text(stringResource(if (showMore) R.string.dash_holidays_less else R.string.dash_holidays_more), fontWeight = FontWeight.Bold)
                }
                if (showMore) {
                    if (upcoming.isEmpty()) Text(stringResource(R.string.dash_holidays_none), color = AppColors.Muted)
                    upcoming.forEach { (month, events) ->
                        Text(
                            stringResource(R.string.dash_holidays_month, month.monthValue, month.year),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = AppColors.Ink,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        LeaveRanges(month, AppColors.Orange)
                        events.forEach { (date, holiday) -> HolidayRow(date, holiday, today) }
                    }
                }
            }
        }

        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.dash_lunar_big, lunar.day, lunar.month),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AppColors.Blue
                )
                Text(
                    stringResource(
                        R.string.dash_year_month_day,
                        LunarCalendar.yearName(lunar.year), VietCalendar.lunarMonthName(lunar), VietCalendar.dayName(today)
                    ),
                    style = MaterialTheme.typography.bodyMedium, color = AppColors.Muted
                )
                Text(stringResource(R.string.dash_astro_title), style = MaterialTheme.typography.labelLarge, color = AppColors.Muted, modifier = Modifier.padding(top = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HighlightTile(R.drawable.ic_sunrise, AppColors.Amber, stringResource(R.string.dash_sunrise), sunrise ?: "–", Modifier.weight(1f))
                    HighlightTile(R.drawable.ic_sunset, AppColors.Orange, stringResource(R.string.dash_sunset), sunset ?: "–", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HighlightTile(
                        R.drawable.ic_umbrella, AppColors.Blue, stringResource(R.string.dash_rain_chance),
                        todayForecast?.rainPercent?.let { "$it%" } ?: "–", Modifier.weight(1f)
                    )
                    HighlightTile(
                        R.drawable.ic_daylength, AppColors.Blue, stringResource(R.string.dash_day_length),
                        dayLength?.let { stringResource(R.string.dash_day_length_fmt, it / 60, it % 60) } ?: "–", Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HighlightTile(R.drawable.ic_moon, Color(0xFF7B6FD6), stringResource(R.string.dash_moonrise), moonTimes?.rise ?: "–", Modifier.weight(1f))
                    HighlightTile(R.drawable.ic_moon, Color(0xFF7B6FD6), stringResource(R.string.dash_moonset), moonTimes?.set ?: "–", Modifier.weight(1f))
                }
                HighlightTile(
                    R.drawable.ic_moon, Color(0xFF7B6FD6), stringResource(R.string.dash_moon),
                    moon.emoji + " " + stringResource(moonNameRes(moon)), Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.dash_moon_note), style = MaterialTheme.typography.bodySmall, color = AppColors.Muted)
            }
        }
    }
}

@Composable
private fun HolidayRow(date: java.time.LocalDate, holiday: Holiday, today: java.time.LocalDate) {
    val l = VietCalendar.lunarOf(date)
    val diff = java.time.temporal.ChronoUnit.DAYS.between(today, date).toInt()
    val color = if (diff < 0) AppColors.Muted else AppColors.Blue
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(holidayRes(holiday)) + if (holiday.dayOff) " · " + stringResource(R.string.leave_tag) else "",
                fontWeight = FontWeight.Bold, color = color
            )
            Text(
                "%02d/%02d/%d · %d/%d ÂL".format(date.dayOfMonth, date.monthValue, date.year, l.day, l.month),
                style = MaterialTheme.typography.bodySmall, color = AppColors.Muted
            )
        }
        if (diff >= 0) Text(
            if (diff == 0) stringResource(R.string.dash_holiday_today) else stringResource(R.string.dash_holiday_in_days, diff),
            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = AppColors.Orange
        )
    }
}
