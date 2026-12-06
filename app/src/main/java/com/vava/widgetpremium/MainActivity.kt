package com.vava.widgetpremium

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.Manifest
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    /** Đổi biểu tượng ngày/đêm khi rời ứng dụng, tránh đổi lúc đang mở. */
    override fun onStop() {
        super.onStop()
        LauncherIcon.apply(this, WidgetUpdater.isDay(this))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Lần trước app dừng đột ngột: hiện báo cáo lỗi (lưu trong máy) trước khi vào giao diện chính.
        CrashReporter.pending(this)?.let { report ->
            CrashReporter.showReport(this, report) {
                CrashReporter.clear(this)
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
            return
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        if (WeatherStore.city(this) != null) WeatherScheduler.schedule(this)
        DayNightScheduler.scheduleNext(this)
        val startTab = intent?.getIntExtra(EXTRA_TAB, 0) ?: 0
        setContent {
            var textPercent by remember { mutableStateOf(AppTextScale.load(this)) }
            WidgetPremiumTheme(textPercent) {
                AppRoot(startTab, textPercent) {
                    textPercent = AppTextScale.clampPercent(it)
                    AppTextScale.save(this, textPercent)
                }
            }
        }
    }

    companion object {
        const val EXTRA_TAB = "open_tab"
    }
}

@Composable
private fun AppRoot(startTab: Int, textPercent: Int, onTextPercent: (Int) -> Unit) {
    var tab by remember { mutableStateOf(startTab) }
    var showSettings by remember { mutableStateOf(false) }
    if (showSettings) SettingsSheet(textPercent, onTextPercent) { showSettings = false }
    Scaffold(
        floatingActionButton = {
            if (tab == 0) {
                FloatingActionButton(
                    onClick = { showSettings = true },
                    containerColor = AppColors.Blue, contentColor = Color.White
                ) {
                    Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings_title))
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = AppColors.Card, tonalElevation = 6.dp) {
                val colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = AppColors.Blue, selectedTextColor = AppColors.Blue,
                    indicatorColor = AppColors.BlueSoft,
                    unselectedIconColor = AppColors.Muted, unselectedTextColor = AppColors.Muted
                )
                NavigationBarItem(
                    selected = tab == 0, onClick = { tab = 0 }, colors = colors,
                    icon = { Icon(painterResource(R.drawable.ic_nav_home), null) },
                    label = { Text(stringResource(R.string.nav_home)) }
                )
                NavigationBarItem(
                    selected = tab == 1, onClick = { tab = 1 }, colors = colors,
                    icon = { Icon(painterResource(R.drawable.ic_nav_calendar), null) },
                    label = { Text(stringResource(R.string.nav_calendar)) }
                )
            }
        }
    ) { padding ->
        Surface(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(), color = MaterialTheme.colorScheme.background) {
            if (tab == 0) HomeScreen()
            else CalendarScreen(Modifier.verticalScroll(rememberScrollState()))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeScreen() {
    val context = LocalContext.current
    var style by remember { mutableStateOf(StyleStore.load(context)) }
    val onStyleChange: (WidgetStyle) -> Unit = { new ->
        style = new.sanitized()
        StyleStore.save(context, style)
        WidgetUpdater.updateWidgets(context)
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            // Chỉ đệm hai bên: khung xem trước được ghim sát mép trên, không cách 24dp.
            contentPadding = PaddingValues(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Box(Modifier.padding(top = 24.dp)) { Dashboard() } }
            item { WeatherSection() }
            item {
                Text(stringResource(R.string.style_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            // Khung xem trước được ghim phía trên khi cuộn qua các thanh chỉnh giao diện.
            stickyHeader {
                Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(vertical = 6.dp)) { StylePreview(style) }
                }
            }
            item { StyleSection(style, onStyleChange) }
            // Tiêu đề rỗng kế tiếp thay thế khung xem trước, để nó không che các phần phía dưới.
            stickyHeader { Spacer(Modifier.height(0.dp)) }
            // Chừa chỗ cho nút cài đặt nổi ở góc dưới bên phải.
            item { Spacer(Modifier.height(88.dp)) }
        }
    }
}

@Composable
private fun IconSwitchRow() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(LauncherIcon.isFeatureEnabled(context)) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.icon_switch_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )
            Switch(checked = enabled, onCheckedChange = {
                enabled = it
                LauncherIcon.setFeatureEnabled(context, it)
            })
        }
        Text(
            stringResource(R.string.icon_switch_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AlertsRow() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(DeviceAlerts.isEnabled(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, R.string.notes_perm_denied, Toast.LENGTH_LONG).show()
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.alert_switch_title), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = enabled, onCheckedChange = {
                enabled = it
                DeviceAlerts.setEnabled(context, it)
                if (it && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderScheduler.hasNotificationPermission(context)) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            })
        }
        Text(
            stringResource(R.string.alert_switch_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Nhờ launcher ghim widget lên màn hình chính (nếu launcher hỗ trợ). */
private fun requestPinWidget(context: Context, provider: Class<*>) {
    val manager = context.getSystemService(AppWidgetManager::class.java)
    if (manager != null && manager.isRequestPinAppWidgetSupported) {
        manager.requestPinAppWidget(ComponentName(context, provider), null, null)
    } else {
        Toast.makeText(context, R.string.add_widget_unsupported, Toast.LENGTH_LONG).show()
    }
}

/** Chỉnh cỡ chữ của cả ứng dụng (80–130%), áp dụng ngay. */
@Composable
private fun AppTextSizeCard(percent: Int, onChange: (Int) -> Unit) {
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.app_text_size, percent), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onChange(AppTextScale.DEFAULT) }, enabled = percent != AppTextScale.DEFAULT) {
                    Text(stringResource(R.string.font_reset))
                }
            }
            Slider(
                value = percent.toFloat(), onValueChange = { onChange(it.toInt()) },
                valueRange = AppTextScale.MIN.toFloat()..AppTextScale.MAX.toFloat(),
                steps = (AppTextScale.MAX - AppTextScale.MIN) / AppTextScale.STEP - 1
            )
            Text(
                stringResource(R.string.app_text_size_note),
                style = MaterialTheme.typography.bodySmall, color = AppColors.Muted
            )
        }
    }
}

/** Gộp các cài đặt ít dùng: cỡ chữ ứng dụng, đổi biểu tượng ngày/đêm, cảnh báo, chẩn đoán, hướng dẫn. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(textPercent: Int, onTextPercent: (Int) -> Unit, onDismiss: () -> Unit) {
    val steps = listOf(R.string.guide_step1, R.string.guide_step2, R.string.guide_step3)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = AppColors.Background) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val context = LocalContext.current
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.home_intro), style = MaterialTheme.typography.bodyMedium, color = AppColors.Muted)
            Button(
                onClick = { requestPinWidget(context, ClockWidgetProvider::class.java) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.btn_add_widget)) }
            Button(
                onClick = { requestPinWidget(context, InfoWidgetProvider::class.java) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.btn_add_info_widget)) }
            Button(
                onClick = { requestPinWidget(context, WeekWidgetProvider::class.java) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.btn_add_week_widget)) }
            AppTextSizeCard(textPercent, onTextPercent)
            IconSwitchRow()
            AlertsRow()
            DiagnosticsCard()
            Text(stringResource(R.string.guide_title), style = MaterialTheme.typography.titleMedium)
            steps.forEachIndexed { index, res ->
                Text("${index + 1}. " + stringResource(res), style = MaterialTheme.typography.bodyMedium)
            }
            NotesCard()
            AboutCard()
        }
    }
}

/** Các chú thích giải thích được gom về đây để màn hình chính gọn hơn. */
@Composable
private fun NotesCard() {
    val notes = listOf(
        R.string.weather_privacy, R.string.weather_attribution, R.string.dash_moon_note,
        R.string.style_hint, R.string.style_glass_hint, R.string.style_weather_hint,
        R.string.style_seconds_hint, R.string.disp_motion_hint
    )
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.explain_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            notes.forEach { Text("• " + stringResource(it), style = MaterialTheme.typography.bodySmall, color = AppColors.Muted) }
        }
    }
}

/** Giới thiệu ứng dụng: phiên bản, thay đổi gần đây, cam kết quyền riêng tư. */
@Composable
private fun AboutCard() {
    val context = LocalContext.current
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
    }
    val changes = listOf(R.string.about_change_1, R.string.about_change_2, R.string.about_change_3, R.string.about_change_4)
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.about_version, version), style = MaterialTheme.typography.bodyMedium, color = AppColors.Blue)
            Text(stringResource(R.string.about_changes_title), style = MaterialTheme.typography.labelLarge, color = AppColors.Muted)
            changes.forEach { Text("• " + stringResource(it), style = MaterialTheme.typography.bodyMedium) }
            Text(
                stringResource(R.string.about_privacy), style = MaterialTheme.typography.bodySmall,
                color = AppColors.Muted, modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
