package com.vava.widgetpremium

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.appwidget.AppWidgetManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager

enum class ChargeState { CHARGING, DISCHARGING, FULL, UNKNOWN }

/** Mức pin để chọn màu: đầy / cao / vừa / thấp / rất thấp. */
enum class BatteryTier {
    FULL, HIGH, MEDIUM, LOW, VERY_LOW;

    companion object {
        fun of(percent: Int): BatteryTier = when {
            percent >= 100 -> FULL
            percent >= 80 -> HIGH
            percent >= 30 -> MEDIUM
            percent >= 15 -> LOW
            else -> VERY_LOW
        }
    }
}

/** Ảnh chụp trạng thái pin tại một thời điểm. [readAtMs] dùng để loại sự kiện cũ đến muộn. */
data class BatterySnapshot(
    val percent: Int,
    val state: ChargeState,
    val plugged: Int,
    val tempC: Float?,
    val voltageMv: Int?,
    val readAtMs: Long
) {
    /** Đang sạc hoặc đã đầy (giữ nghĩa cũ của `BatteryInfo.charging`). */
    val charging: Boolean get() = state == ChargeState.CHARGING || state == ChargeState.FULL
    val tier: BatteryTier get() = BatteryTier.of(percent)
}

/** Phần thuần (không cần Android) của việc đọc pin, có unit test. */
object BatteryParser {
    /** level*100/scale, scale <= 0 hoặc level < 0 là dữ liệu hỏng nên trả null; kết quả kẹp 0..100. */
    fun percentOf(level: Int, scale: Int): Int? {
        if (level < 0 || scale <= 0) return null
        return (level.toLong() * 100 / scale).toInt().coerceIn(0, 100)
    }

    fun stateOf(status: Int): ChargeState = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> ChargeState.CHARGING
        BatteryManager.BATTERY_STATUS_FULL -> ChargeState.FULL
        BatteryManager.BATTERY_STATUS_DISCHARGING, BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargeState.DISCHARGING
        else -> ChargeState.UNKNOWN
    }

    /** Nhiệt độ máy báo theo phần mười độ C; không hợp lý thì bỏ. */
    fun tempOf(raw: Int): Float? = if (raw in 1..1500) raw / 10f else null

    fun voltageOf(raw: Int): Int? = if (raw in 1..20_000) raw else null

    fun snapshot(level: Int, scale: Int, status: Int, plugged: Int, rawTemp: Int, rawVolt: Int, nowMs: Long): BatterySnapshot? {
        val percent = percentOf(level, scale) ?: return null
        return BatterySnapshot(percent, stateOf(status), plugged.coerceAtLeast(0), tempOf(rawTemp), voltageOf(rawVolt), nowMs)
    }
}

/** Nguồn đọc pin duy nhất của ứng dụng: widget, cảnh báo và chẩn đoán đều đi qua đây. */
object BatteryRepository {
    fun fromIntent(intent: Intent, nowMs: Long = System.currentTimeMillis()): BatterySnapshot? = BatteryParser.snapshot(
        level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
        scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1),
        status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1),
        plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0),
        rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0),
        rawVolt = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0),
        nowMs = nowMs
    )

    /** Đọc giá trị mới nhất qua sticky intent; không dùng bản lưu cũ. Hỏng thì thử BatteryManager. */
    fun read(context: Context): BatterySnapshot? {
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sticky?.let { fromIntent(it) }?.let { return it }
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return null
        val cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        if (cap !in 0..100) return null
        val state = when {
            bm.isCharging -> ChargeState.CHARGING
            else -> ChargeState.UNKNOWN
        }
        return BatterySnapshot(cap, state, 0, null, null, System.currentTimeMillis())
    }
}

/** Những phần nào của giao diện cần vẽ lại. */
data class BatteryChange(val percent: Boolean, val charging: Boolean, val temp: Boolean) {
    val any: Boolean get() = percent || charging || temp
    val batteryUi: Boolean get() = percent || charging

    companion object {
        val NONE = BatteryChange(false, false, false)
        val ALL = BatteryChange(true, true, true)
    }
}

object BatteryChangeDetector {
    /** So sánh với lần trước. Dữ liệu hỏng (null) hoặc cũ hơn lần trước thì không có thay đổi. */
    fun diff(prev: BatterySnapshot?, next: BatterySnapshot?): BatteryChange {
        if (next == null) return BatteryChange.NONE
        if (prev == null) return BatteryChange.ALL
        if (next.readAtMs < prev.readAtMs) return BatteryChange.NONE
        return BatteryChange(
            percent = next.percent != prev.percent,
            charging = next.state != prev.state || (next.plugged > 0) != (prev.plugged > 0),
            temp = tempKey(next.tempC) != tempKey(prev.tempC)
        )
    }

    /** Nhiệt độ chỉ tính là đổi khi nhảy sang độ nguyên khác, để khỏi vẽ lại liên tục. */
    private fun tempKey(t: Float?): Int? = t?.let { Math.round(it) }
}

/** Giữ ảnh chụp gần nhất đã xử lý. Sự kiện cũ đến muộn hoặc hỏng không ghi đè dữ liệu mới. */
class BatteryTracker {
    private var last: BatterySnapshot? = null

    @Synchronized
    fun accept(next: BatterySnapshot?): BatteryChange {
        val change = BatteryChangeDetector.diff(last, next)
        if (next != null && (last == null || next.readAtMs >= last!!.readAtMs)) last = next
        return change
    }

    @Synchronized
    fun reset() {
        last = null
    }
}

/** Màu theo mức pin, dùng chung cho chữ và icon của widget. */
object BatteryColors {
    const val CHARGING = 0xFF69F0AE.toInt()

    fun of(tier: BatteryTier, charging: Boolean): Int = when {
        charging && tier != BatteryTier.VERY_LOW -> CHARGING
        tier == BatteryTier.FULL -> CHARGING
        tier == BatteryTier.HIGH -> 0xFFFFFFFF.toInt()
        tier == BatteryTier.MEDIUM -> 0xFFFFE082.toInt()
        tier == BatteryTier.LOW -> 0xFFFFAB40.toInt()
        else -> 0xFFFF5252.toInt()
    }
}

/**
 * Nhận thay đổi pin khi tiến trình đang sống và cập nhật widget, không cần mở ứng dụng.
 * ACTION_BATTERY_CHANGED chỉ nhận được qua receiver đăng ký động nên receiver này được
 * đăng ký khi có widget và gỡ khi không còn widget nào. Không dùng vòng lặp Handler hay dịch vụ nền.
 * Màn hình tắt thì bỏ qua việc vẽ; bật lại màn hình sẽ vẽ giá trị mới nhất.
 */
object BatteryWatcher {
    private val tracker = BatteryTracker()
    private var receiver: BroadcastReceiver? = null

    private fun hasWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return listOf(ComboWidgetProvider::class.java, InfoWidgetProvider::class.java).any {
            manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty()
        }
    }

    /** Gọi khi khởi động ứng dụng và khi widget được thêm, xóa hay cập nhật. Gọi nhiều lần vẫn an toàn. */
    @Synchronized
    fun sync(context: Context) {
        val app = context.applicationContext
        if (hasWidgets(app)) register(app) else unregister(app)
    }

    private fun register(app: Context) {
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                try {
                    handle(context.applicationContext, intent)
                } catch (t: Throwable) {
                    android.util.Log.e("WidgetPremium", "Cập nhật pin lỗi", t)
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            app.registerReceiver(r, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            app.registerReceiver(r, filter)
        }
        receiver = r
        tracker.reset()
    }

    private fun unregister(app: Context) {
        val r = receiver ?: return
        try {
            app.unregisterReceiver(r)
        } catch (_: IllegalArgumentException) {
        }
        receiver = null
        tracker.reset()
    }

    private fun handle(context: Context, intent: Intent) {
        val interactive = context.getSystemService(PowerManager::class.java)?.isInteractive != false
        // Với ACTION_BATTERY_CHANGED dùng chính dữ liệu của sự kiện; các sự kiện khác thì đọc lại giá trị mới nhất.
        val snap = if (intent.action == Intent.ACTION_BATTERY_CHANGED) BatteryRepository.fromIntent(intent) else BatteryRepository.read(context)
        if (snap == null) return
        if (!interactive && intent.action != Intent.ACTION_SCREEN_ON) return
        val forced = intent.action == Intent.ACTION_SCREEN_ON
        val change = tracker.accept(snap).let { if (forced) BatteryChange.ALL else it }
        if (!change.any) return
        if (change.batteryUi) ComboWidgetProvider.updateBattery(context, snap)
        InfoWidgetProvider.updateAll(context)
    }
}
