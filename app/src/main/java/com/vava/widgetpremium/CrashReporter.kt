package com.vava.widgetpremium

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Date

/**
 * Ghi lỗi làm app dừng đột ngột vào một tệp trong máy để lần mở sau xem và gửi lại được.
 * Không tự gửi đi đâu, không thu thập dữ liệu: người dùng tự sao chép hoặc chia sẻ (xem PRIVACY.md).
 */
object CrashReporter {
    private const val FILE = "last_crash.txt"
    private const val MAX_CHARS = 16000

    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                File(app.filesDir, FILE).writeText(build(app, thread, error))
            } catch (_: Throwable) {
                // Không để việc ghi báo cáo gây thêm lỗi.
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun pending(context: Context): String? =
        runCatching { File(context.filesDir, FILE).takeIf { it.exists() }?.readText() }.getOrNull()

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE).delete() }
    }

    private fun build(context: Context, thread: Thread, error: Throwable): String {
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
        val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
        return buildString {
            appendLine("Widget Premium $version")
            appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Thời điểm: ${Date()}")
            appendLine("Luồng: ${thread.name}")
            appendLine()
            append(trace)
        }.take(MAX_CHARS)
    }

    /** Màn báo cáo bằng View thuần, không phụ thuộc Compose để vẫn hiện được nếu lỗi nằm ở giao diện. */
    fun showReport(activity: Activity, report: String, onContinue: () -> Unit) {
        fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), activity.resources.displayMetrics).toInt()
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        root.addView(TextView(activity).apply {
            text = activity.getString(R.string.crash_title)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(typeface, Typeface.BOLD)
        })
        root.addView(TextView(activity).apply {
            text = activity.getString(R.string.crash_hint)
            setPadding(0, dp(8), 0, dp(8))
        })
        root.addView(ScrollView(activity).apply {
            addView(TextView(activity).apply {
                text = report
                typeface = Typeface.MONOSPACE
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextIsSelectable(true)
            })
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(Button(activity).apply {
            text = activity.getString(R.string.crash_copy)
            setOnClickListener {
                activity.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("crash", report))
                Toast.makeText(activity, R.string.crash_copied, Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(Button(activity).apply {
            text = activity.getString(R.string.crash_share)
            setOnClickListener {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report)
                activity.startActivity(Intent.createChooser(send, null))
            }
        })
        root.addView(Button(activity).apply {
            text = activity.getString(R.string.crash_continue)
            setOnClickListener { onContinue() }
        })
        activity.setContentView(root)
    }
}
