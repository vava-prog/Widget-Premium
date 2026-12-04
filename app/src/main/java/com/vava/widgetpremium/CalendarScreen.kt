@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.vava.widgetpremium

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

private const val PAGES = 2400
private const val BASE_PAGE = PAGES / 2
private val CELL_HEIGHT = 54.dp

internal fun holidayRes(h: Holiday): Int = when (h) {
    Holiday.NEW_YEAR -> R.string.holiday_new_year
    Holiday.PARTY_FOUNDING -> R.string.holiday_party_founding
    Holiday.VALENTINE -> R.string.holiday_valentine
    Holiday.WOMEN_INTL -> R.string.holiday_women_intl
    Holiday.LIBERATION -> R.string.holiday_liberation
    Holiday.LABOUR -> R.string.holiday_labour
    Holiday.CHILDREN -> R.string.holiday_children
    Holiday.NATIONAL -> R.string.holiday_national
    Holiday.WOMEN_VN -> R.string.holiday_women_vn
    Holiday.TEACHERS -> R.string.holiday_teachers
    Holiday.CHRISTMAS -> R.string.holiday_christmas
    Holiday.TET -> R.string.holiday_tet
    Holiday.TET_2 -> R.string.holiday_tet_2
    Holiday.TET_3 -> R.string.holiday_tet_3
    Holiday.FIRST_FULL_MOON -> R.string.holiday_first_full_moon
    Holiday.HAN_THUC -> R.string.holiday_han_thuc
    Holiday.HUNG_KINGS -> R.string.holiday_hung_kings
    Holiday.BUDDHA -> R.string.holiday_buddha
    Holiday.DOAN_NGO -> R.string.holiday_doan_ngo
    Holiday.VU_LAN -> R.string.holiday_vu_lan
    Holiday.MID_AUTUMN -> R.string.holiday_mid_autumn
    Holiday.KITCHEN_GODS -> R.string.holiday_kitchen_gods
    Holiday.PRESS -> R.string.holiday_press
    Holiday.FAMILY_VN -> R.string.holiday_family_vn
    Holiday.WAR_MARTYRS -> R.string.holiday_war_martyrs
    Holiday.ENTREPRENEURS -> R.string.holiday_entrepreneurs
    Holiday.ARMY -> R.string.holiday_army
    Holiday.NEW_YEAR_EVE -> R.string.holiday_new_year_eve
}

private fun directionRes(d: Direction): Int = when (d) {
    Direction.N -> R.string.dir_n
    Direction.NE -> R.string.dir_ne
    Direction.E -> R.string.dir_e
    Direction.SE -> R.string.dir_se
    Direction.S -> R.string.dir_s
    Direction.SW -> R.string.dir_sw
    Direction.W -> R.string.dir_w
    Direction.NW -> R.string.dir_nw
}

private fun toMillis(t: LocalDateTime): Long = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
private fun fromMillis(ms: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault())
private val REMIND_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")

@Composable
fun CalendarScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val notes by remember { NoteRepository.observe(context) }.collectAsState(initial = emptyList())
    val pagerState = rememberPagerState(initialPage = BASE_PAGE) { PAGES }
    var selected by remember { mutableStateOf(today) }
    var editing by remember { mutableStateOf<Note?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Note?>(null) }

    val month = YearMonth.from(today).plusMonths((pagerState.currentPage - BASE_PAGE).toLong())
    LaunchedEffect(pagerState.currentPage) {
        selected = if (YearMonth.from(selected) == month) selected
        else if (YearMonth.from(today) == month) today else month.atDay(1)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, R.string.notes_perm_denied, Toast.LENGTH_LONG).show()
    }

    val daysWithNotes = remember(notes) { notes.map { it.dateKey }.toSet() }
    val dayNotes = notes.filter { it.dateKey == ReminderRules.dateKey(selected) }

    Column(modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } }) {
                Text("‹", fontSize = 24.sp)
            }
            Text(
                stringResource(R.string.cal_month_fmt, month.monthValue, month.year),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } }) {
                Text("›", fontSize = 24.sp)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf(
                R.string.cal_week_mon, R.string.cal_week_tue, R.string.cal_week_wed, R.string.cal_week_thu,
                R.string.cal_week_fri, R.string.cal_week_sat, R.string.cal_week_sun
            ).forEach {
                Text(
                    stringResource(it), modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().heightIn(min = CELL_HEIGHT * 6)) { page ->
            val pageMonth = YearMonth.from(today).plusMonths((page - BASE_PAGE).toLong())
            MonthGrid(pageMonth, today, selected, daysWithNotes) { selected = it }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.cal_swipe_hint), modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = {
                scope.launch { pagerState.animateScrollToPage(BASE_PAGE) }
                selected = today
            }) { Text(stringResource(R.string.cal_today)) }
        }

        MonthEvents(month)
        YearEvents(month.year)
        DaySheetCard(selected, today)
        DayDetail(selected, today)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.notes_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (dayNotes.isEmpty()) {
                    Text(stringResource(R.string.notes_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(stringResource(R.string.notes_gesture_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                dayNotes.forEach { note ->
                    NoteRow(
                        note,
                        onToggle = { scope.launch { NoteRepository.toggleDone(context, note) } },
                        onEdit = { editing = note; showDialog = true },
                        onDelete = { deleting = note }
                    )
                }
                Button(onClick = { editing = null; showDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.notes_add))
                }
                ReminderStatus()
            }
        }

    }

    if (showDialog) {
        NoteDialog(
            day = selected,
            initial = editing,
            onDismiss = { showDialog = false },
            onSave = { note ->
                showDialog = false
                scope.launch { NoteRepository.save(context, note) }
                if (note.remindAtMs != null) {
                    Toast.makeText(context, R.string.notes_saved_reminder, Toast.LENGTH_SHORT).show()
                    if (!ReminderScheduler.hasNotificationPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    Toast.makeText(context, R.string.notes_saved, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    deleting?.let { note ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.notes_delete_title)) },
            text = { Text(note.text) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    scope.launch { NoteRepository.delete(context, note) }
                }) { Text(stringResource(R.string.notes_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.notes_cancel)) } }
        )
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth, today: LocalDate, selected: LocalDate, daysWithNotes: Set<String>, onPick: (LocalDate) -> Unit
) {
    val cells = remember(month) { VietCalendar.monthCells(month) }
    Column(Modifier.fillMaxWidth()) {
        cells.chunked(7).forEach { week ->
            // Chiều cao hàng co giãn theo nội dung (tối thiểu CELL_HEIGHT) để chỉnh cỡ chữ không cắt số âm lịch.
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                week.forEach { date ->
                    if (date == null) {
                        Box(Modifier.weight(1f).heightIn(min = CELL_HEIGHT))
                    } else {
                        DayCell(
                            date, date == selected, date == today,
                            ReminderRules.dateKey(date) in daysWithNotes,
                            Modifier.weight(1f).fillMaxHeight().heightIn(min = CELL_HEIGHT)
                        ) { onPick(date) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, selected: Boolean, isToday: Boolean, hasNote: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val lunar = remember(date) { VietCalendar.lunarOf(date) }
    val special = remember(date) { VietCalendar.holidays(date, lunar).isNotEmpty() }
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .padding(2.dp)
            .clip(shape)
            .background(if (selected) scheme.primaryContainer else Color.Transparent)
            .then(if (isToday) Modifier.border(BorderStroke(2.dp, scheme.primary), shape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Cả hai dòng căn giữa theo trục ngang của ô, kể cả khi đổi cỡ chữ; padding dọc giữ số âm lịch cách viền.
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                date.dayOfMonth.toString(),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                fontWeight = FontWeight.SemiBold,
                color = if (special) scheme.error else scheme.onSurface
            )
            Text(
                if (lunar.day == 1) "1/${lunar.month}" else lunar.day.toString(),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                fontSize = 12.sp,
                // Mùng 1 và rằm là ngày quan trọng: đậm và màu nhấn; ngày thường dùng xám đậm, dễ đọc hơn nhãn mờ.
                fontWeight = if (lunar.day == 1 || lunar.day == 15) FontWeight.Bold else FontWeight.Medium,
                color = if (lunar.day == 1 || lunar.day == 15) scheme.primary else AppColors.LunarText
            )
        }
        if (hasNote) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(6.dp).clip(CircleShape).background(scheme.tertiary)
            )
        }
    }
}

@Composable
private fun DayDetail(date: LocalDate, today: LocalDate) {
    val lunar = remember(date) { VietCalendar.lunarOf(date) }
    val holidays = remember(date) { VietCalendar.holidays(date, lunar) }
    val chi = VietCalendar.dayChiIndex(date)
    val good = VietCalendar.isHoangDao(lunar.month, chi)
    val goodHours = remember(date) { VietCalendar.goodHours(chi) }
    val nowChi = if (date == today) VietCalendar.hourChi(LocalDateTime.now().hour) else -1
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.cal_detail_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(if (good) R.string.cal_good_day else R.string.cal_bad_day),
                fontWeight = FontWeight.SemiBold,
                color = if (good) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            holidays.forEach { Text("★ " + stringResource(holidayRes(it)), color = MaterialTheme.colorScheme.error) }
            // Tiết khí hiện tại và kế tiếp đã có ở thẻ tờ lịch phía trên; ở đây chỉ nhắc khi tiết bắt đầu đúng hôm nay.
            val termStart = remember(date) { VietCalendar.solarTermStartingOn(date) }
            if (termStart != null) Text(stringResource(R.string.cal_term_today, VietCalendar.TERMS[termStart]))
            Text(stringResource(R.string.cal_clash, VietCalendar.CHI[VietCalendar.clashChi(date)]))
            Text(stringResource(R.string.cal_luc_dieu, VietCalendar.LUC_DIEU[VietCalendar.lucDieuIndex(lunar)]))
            if (VietCalendar.isNguyetKy(lunar)) Text(stringResource(R.string.cal_nguyet_ky), color = MaterialTheme.colorScheme.error)
            if (VietCalendar.isTamNuong(lunar)) Text(stringResource(R.string.cal_tam_nuong), color = MaterialTheme.colorScheme.error)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                HourDial(
                    good = goodHours,
                    currentChi = nowChi,
                    centerLines = listOf(stringResource(R.string.cal_good_hours))
                )
            }
            Text(
                stringResource(R.string.cal_dial_legend),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            (0..11).chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { h ->
                        val (from, to) = VietCalendar.hourRange(h)
                        val isGood = h in goodHours
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (h == nowChi) Modifier.border(BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary), RoundedCornerShape(8.dp))
                                    else Modifier
                                )
                                .background(if (isGood) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(VietCalendar.hourName(date, h), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("$from–$to", fontSize = 13.sp)
                            Text(
                                stringResource(if (isGood) R.string.cal_hour_good else R.string.cal_hour_bad),
                                fontSize = 12.sp,
                                color = if (isGood) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            val next = remember(date) { VietCalendar.nextTerm(date) }
            if (next != null) {
                Text(
                    stringResource(
                        R.string.cal_next_term, VietCalendar.TERMS[next.first],
                        "%02d/%02d".format(next.second.dayOfMonth, next.second.monthValue),
                        java.time.temporal.ChronoUnit.DAYS.between(date, next.second).toInt()
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteRow(note: Note, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = note.done, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f).combinedClickable(onClick = onEdit, onLongClick = onDelete)) {
            Text(
                note.text,
                textDecoration = if (note.done) TextDecoration.LineThrough else null,
                color = if (note.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
            note.remindAtMs?.let {
                Text(
                    "⏰ " + stringResource(R.string.notes_remind_at, REMIND_FORMAT.format(fromMillis(it))),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TextButton(onClick = onEdit) { Text(stringResource(R.string.notes_edit_btn)) }
        TextButton(onClick = onDelete) { Text(stringResource(R.string.notes_delete)) }
    }
}

internal fun leaveNameRes(k: LeaveKind): Int = when (k) {
    LeaveKind.TET -> R.string.leave_tet
    LeaveKind.NATIONAL_DAY -> R.string.leave_national_day
}

@Composable
internal fun LeaveRanges(month: YearMonth, color: androidx.compose.ui.graphics.Color) {
    OfficialLeave.inMonth(month).forEach { r ->
        val f = java.time.format.DateTimeFormatter.ofPattern("dd/MM")
        Text(
            stringResource(leaveNameRes(r.kind)) + ": " +
                stringResource(R.string.leave_range_fmt, f.format(r.start), f.format(r.end)),
            fontWeight = FontWeight.Bold, color = color
        )
    }
}

internal fun observanceRes(o: Observance): Int = when (o) {
    Observance.AIDS -> R.string.obs_aids
    Observance.DISABILITY -> R.string.obs_disability
    Observance.VOLUNTEER -> R.string.obs_volunteer
    Observance.HUMAN_RIGHTS -> R.string.obs_human_rights
    Observance.WATER -> R.string.obs_water
    Observance.HEALTH -> R.string.obs_health
    Observance.EARTH -> R.string.obs_earth
    Observance.RED_CROSS -> R.string.obs_red_cross
    Observance.NO_TOBACCO -> R.string.obs_no_tobacco
    Observance.ENVIRONMENT -> R.string.obs_environment
    Observance.BLOOD -> R.string.obs_blood
    Observance.YOUTH -> R.string.obs_youth
    Observance.LITERACY -> R.string.obs_literacy
    Observance.PEACE -> R.string.obs_peace
    Observance.ELDERLY -> R.string.obs_elderly
    Observance.MENTAL -> R.string.obs_mental
    Observance.FOOD -> R.string.obs_food
    Observance.MEN -> R.string.obs_men
    Observance.VIOLENCE_WOMEN -> R.string.obs_violence_women
}

/** Một mục trong danh sách ngày lễ: ngày lễ chính thức hoặc ngày quốc tế. */
internal data class DayEntry(val date: LocalDate, val nameRes: Int, val dayOff: Boolean, val international: Boolean)

internal fun dayEntries(date: LocalDate): List<DayEntry> {
    val lunar = VietCalendar.lunarOf(date)
    return VietCalendar.holidays(date, lunar).map { DayEntry(date, holidayRes(it), it.dayOff, false) } +
        VietCalendar.observances(date).map { DayEntry(date, observanceRes(it), false, true) }
}

internal fun monthEntries(month: YearMonth): List<DayEntry> =
    (1..month.lengthOfMonth()).flatMap { dayEntries(month.atDay(it)) }

@Composable
private fun EntryRow(e: DayEntry) {
    val lunar = remember(e.date) { VietCalendar.lunarOf(e.date) }
    val scheme = MaterialTheme.colorScheme
    val chipBg = if (e.dayOff) scheme.errorContainer else if (e.international) Color(0xFFE3F3E6) else scheme.primaryContainer
    val chipFg = if (e.dayOff) scheme.error else if (e.international) Color(0xFF2E7D32) else scheme.primary
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = chipBg, shape = RoundedCornerShape(10.dp)) {
            Text(
                "%02d/%02d".format(e.date.dayOfMonth, e.date.monthValue),
                Modifier.padding(horizontal = 8.dp, vertical = 6.dp), fontWeight = FontWeight.Bold, softWrap = false, color = chipFg
            )
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(e.nameRes), fontWeight = FontWeight.Bold, color = scheme.onSurface)
            Text(
                stringResource(R.string.cal_lunar_short, lunar.day, lunar.month) +
                    if (e.international) " · " + stringResource(R.string.cal_events_intl) else "",
                style = MaterialTheme.typography.bodySmall, color = AppColors.LunarText
            )
        }
        if (e.dayOff) Text(stringResource(R.string.leave_tag), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = scheme.error)
    }
}

@Composable
private fun MonthEvents(month: YearMonth) {
    val events = remember(month) { monthEntries(month) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.cal_events_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (events.isEmpty()) Text(stringResource(R.string.cal_no_events), color = MaterialTheme.colorScheme.onSurfaceVariant)
            events.forEach { EntryRow(it) }
            LeaveRanges(month, MaterialTheme.colorScheme.error)
            if (OfficialLeave.inMonth(month).isNotEmpty() || events.any { it.dayOff })
                Text(stringResource(R.string.leave_source), style = MaterialTheme.typography.bodySmall, color = AppColors.LunarText)
        }
    }
}

/** Danh sách ngày lễ cả năm của năm đang xem, thu gọn mặc định. */
@Composable
private fun YearEvents(year: Int) {
    var open by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.cal_year_events_title, year), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (open) {
                val months = remember(year) { (1..12).map { YearMonth.of(year, it) to monthEntries(YearMonth.of(year, it)) } }
                months.filter { it.second.isNotEmpty() }.forEach { (m, list) ->
                    Text(
                        stringResource(R.string.dash_holidays_month, m.monthValue, m.year),
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp)
                    )
                    list.forEach { EntryRow(it) }
                }
            }
            TextButton(onClick = { open = !open }) {
                Text(stringResource(if (open) R.string.cal_year_events_hide else R.string.cal_year_events_show), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NoteDialog(day: LocalDate, initial: Note?, onDismiss: () -> Unit, onSave: (Note) -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(initial?.text.orEmpty()) }
    var remind by remember { mutableStateOf(initial?.remindAtMs != null) }
    var time by remember {
        mutableStateOf(
            initial?.remindAtMs?.let { fromMillis(it) } ?: ReminderRules.defaultTime(day, LocalDateTime.now())
        )
    }
    var error by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.notes_new else R.string.notes_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it; error = null },
                    placeholder = { Text(stringResource(R.string.notes_hint)) },
                    modifier = Modifier.fillMaxWidth(), minLines = 3,
                    keyboardOptions = KeyboardOptions.Default
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.notes_remind_switch), Modifier.weight(1f))
                    Switch(checked = remind, onCheckedChange = { remind = it; error = null })
                }
                if (remind) {
                    Text(stringResource(R.string.notes_remind_at, REMIND_FORMAT.format(time)))
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = {
                            DatePickerDialog(context, { _, y, m, d ->
                                time = time.withYear(y).withMonth(m + 1).withDayOfMonth(d); error = null
                            }, time.year, time.monthValue - 1, time.dayOfMonth).show()
                        }) { Text(stringResource(R.string.notes_pick_date)) }
                        OutlinedButton(onClick = {
                            TimePickerDialog(context, { _, h, min ->
                                time = time.withHour(h).withMinute(min); error = null
                            }, time.hour, time.minute, true).show()
                        }) { Text(stringResource(R.string.notes_pick_time)) }
                    }
                }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmed = text.trim()
                val at = if (remind) toMillis(time) else null
                when {
                    trimmed.isEmpty() -> error = R.string.notes_err_empty
                    at != null && !ReminderRules.isValid(at, System.currentTimeMillis()) -> error = R.string.notes_err_past
                    else -> onSave(
                        (initial ?: Note(dateKey = ReminderRules.dateKey(day), text = trimmed))
                            .copy(text = trimmed, remindAtMs = at)
                    )
                }
            }) { Text(stringResource(R.string.notes_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.notes_cancel)) } }
    )
}

/** Cho người dùng thấy vì sao nhắc có thể không hiện và cách khắc phục; có nút gửi thông báo thử. */
@Composable
private fun ReminderStatus() {
    val context = LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    DisposableEffect(context) {
        val lifecycle = (context as? ComponentActivity)?.lifecycle
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh++ }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    val notifOk = refresh >= 0 && ReminderScheduler.hasNotificationPermission(context)
    val exactOk = refresh >= 0 && ReminderScheduler.canExact(context)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!notifOk) {
            Text(stringResource(R.string.rs_notif_off), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rs_open_notif)) }
        }
        if (!exactOk) {
            Text(stringResource(R.string.rs_exact_off), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rs_allow_exact)) }
        }
        if (notifOk && exactOk) {
            Text(stringResource(R.string.rs_ok), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(stringResource(R.string.rs_oem_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rs_open_app_settings)) }
        OutlinedButton(onClick = {
            ReminderNotifier.show(context, 0L, context.getString(R.string.rs_test_text))
            refresh++
        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rs_test)) }
    }
}

/** Tờ lịch bóc: số ngày dương lớn, ngày âm, can chi năm/tháng/ngày/giờ, giờ hoàng đạo, hành, sao, trực, tiết khí, tuần. */
@Composable
private fun DaySheetCard(date: LocalDate, today: LocalDate) {
    val lunar = remember(date) { VietCalendar.lunarOf(date) }
    val chi = VietCalendar.dayChiIndex(date)
    val goodNames = remember(date) { VietCalendar.goodHours(chi).joinToString(", ") { VietCalendar.CHI[it] } }
    val hourChi = if (date == today) VietCalendar.hourChi(LocalDateTime.now().hour) else 0
    val weekdayVi = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
    val weekdayEn = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    val monthEn = date.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    val week = date.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
    val current = remember(date) { VietCalendar.currentTermStart(date) }
    val next = remember(date) { VietCalendar.nextTerm(date) }
    val mansion = remember(date) { VietCalendar.mansion(date) }
    fun short(d: LocalDate) = "${d.dayOfMonth}/${d.monthValue}"
    // Quy ước màu: Chủ Nhật xanh dương, các ngày còn lại đỏ.
    val dayColor = if (date.dayOfWeek == java.time.DayOfWeek.SUNDAY) Color(0xFF2F5FD0) else Color(0xFFD32F2F)
    val paper = Color(0xFFFFFBF2)
    val ink = Color(0xFF2B2118)
    val perforation = Color(0xFFB9AC96)
    Column(Modifier.fillMaxWidth()) {
        Card(
            Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = paper, contentColor = ink),
            elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            // Mép xé: hai lỗ đóng gáy và đường đục lỗ như tờ lịch bóc thật.
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(26.dp)) {
                val r = 5.dp.toPx()
                listOf(0.18f, 0.82f).forEach { fx ->
                    val c = androidx.compose.ui.geometry.Offset(size.width * fx, size.height * 0.45f)
                    drawCircle(Color(0xFFE6DCC8), r, c)
                    drawCircle(perforation, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                }
                drawLine(
                    perforation, androidx.compose.ui.geometry.Offset(0f, size.height - 1.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(size.width, size.height - 1.dp.toPx()), strokeWidth = 1.5.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx()))
                )
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Ảnh nền phong cảnh tự vẽ theo mùa của tháng, số ngày nằm trên nền trắng để luôn dễ đọc.
                Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                    SheetBackground(date.monthValue, Modifier.fillMaxSize())
                    Surface(
                        color = Color.White.copy(alpha = 0.88f), shape = RoundedCornerShape(50),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
                    ) {
                        Text(
                            stringResource(R.string.sheet_month_year, date.monthValue, date.year, monthEn),
                            Modifier.padding(horizontal = 14.dp, vertical = 5.dp), fontWeight = FontWeight.Bold, color = dayColor,
                            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.9f), shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
                    ) {
                        Text(
                            "${date.dayOfMonth}", Modifier.padding(horizontal = 26.dp), fontSize = 84.sp, lineHeight = 96.sp,
                            fontWeight = FontWeight.Bold, color = dayColor, softWrap = false
                        )
                    }
                }
                Text(
                    weekdayVi.uppercase(Locale.getDefault()) + " - " + weekdayEn.uppercase(Locale.ENGLISH),
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp, textAlign = TextAlign.Center, color = ink
                )
                dayEntries(date).forEach {
                    Text(
                        "★ " + stringResource(it.nameRes) + if (it.dayOff) " · " + stringResource(R.string.leave_tag) else "",
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        color = if (it.international) Color(0xFF2E7D32) else Color(0xFFD32F2F)
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.cal_year_line, LunarCalendar.yearName(lunar.year)), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.cal_month_line, VietCalendar.lunarMonthName(lunar)), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.cal_day_name, VietCalendar.dayName(date)), fontWeight = FontWeight.SemiBold)
                    }
                    // Ngày âm lớn ở giữa, dưới là tháng âm kèm số ngày của tháng (đủ 30, thiếu 29) như tờ lịch giấy.
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(64.dp).border(BorderStroke(2.dp, Color(0xFFD32F2F)), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${lunar.day}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F), softWrap = false)
                        }
                        Text(
                            stringResource(R.string.sheet_lunar_month, lunar.month, VietCalendar.lunarMonthDays(date)) +
                                if (lunar.isLeap) stringResource(R.string.cal_leap_suffix) else "",
                            fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Text(stringResource(R.string.sheet_hour_line, VietCalendar.hourName(date, hourChi)), color = AppColors.LunarText, textAlign = TextAlign.Center)
                Text(stringResource(R.string.sheet_good_hours, goodNames), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(
                    stringResource(R.string.sheet_element_truc_star, VietCalendar.dayElement(date), VietCalendar.TRUC[VietCalendar.trucIndex(date)], mansion.name),
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                )
                Text(
                    stringResource(
                        R.string.sheet_directions,
                        stringResource(directionRes(VietCalendar.hyThan(date))), stringResource(directionRes(VietCalendar.taiThan(date)))
                    ),
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                )
                if (current != null && next != null) {
                    val daysLeft = java.time.temporal.ChronoUnit.DAYS.between(date, next.second).toInt()
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.sheet_term_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(
                                stringResource(R.string.sheet_term_current, VietCalendar.TERMS[current.first], short(current.second)),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                stringResource(R.string.sheet_term_next, VietCalendar.TERMS[next.first], short(next.second), daysLeft),
                                fontWeight = FontWeight.SemiBold, color = AppColors.LunarText
                            )
                        }
                    }
                }
                Text(
                    stringResource(R.string.sheet_week_day, week, date.dayOfYear),
                    style = MaterialTheme.typography.bodySmall, color = AppColors.LunarText, textAlign = TextAlign.Center
                )
                // Dải 7 ngày của tuần như hàng ngày cuối tờ lịch giấy; ngày đang xem được tô đậm.
                val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        R.string.cal_week_mon, R.string.cal_week_tue, R.string.cal_week_wed, R.string.cal_week_thu,
                        R.string.cal_week_fri, R.string.cal_week_sat, R.string.cal_week_sun
                    ).forEachIndexed { i, label ->
                        val d = monday.plusDays(i.toLong())
                        val on = d == date
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (on) dayColor else Color(0xFFF3EBDA)).padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(stringResource(label), fontSize = 11.sp, maxLines = 1, softWrap = false, color = if (on) Color.White else AppColors.LunarText)
                            Text(
                                "%02d".format(d.dayOfMonth), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                                color = if (on) Color.White else if (i == 6) Color(0xFFD32F2F) else ink
                            )
                        }
                    }
                }
            }
        }
        // Các tờ lịch phía sau, lộ mép dưới.
        listOf(0.95f to Color(0xFFEFE5D0), 0.90f to Color(0xFFE3D7BD)).forEach { (w, c) ->
            Box(
                Modifier.fillMaxWidth(w).height(5.dp).align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)).background(c)
            )
        }
    }
}
