package com.vava.widgetpremium

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs

data class BatteryInfo(val percent: Int, val charging: Boolean, val tempC: Float?)
data class UsageInfo(val usedBytes: Long, val totalBytes: Long)

/** Đọc thông số máy. Mục nào máy không cung cấp thì trả null để widget ẩn đi, không hiện số giả. */
object DeviceStats {
    fun battery(context: Context): BatteryInfo? =
        BatteryRepository.read(context)?.let { BatteryInfo(it.percent, it.charging, it.tempC) }

    fun ram(context: Context): UsageInfo? {
        val manager = context.getSystemService(ActivityManager::class.java) ?: return null
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        if (info.totalMem <= 0) return null
        return UsageInfo(info.totalMem - info.availMem, info.totalMem)
    }

    fun storage(): UsageInfo? = try {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        if (total <= 0) null else UsageInfo(total - stat.availableBytes, total)
    } catch (e: IllegalArgumentException) {
        null
    }
}
