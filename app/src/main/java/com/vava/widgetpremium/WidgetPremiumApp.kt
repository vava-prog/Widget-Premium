package com.vava.widgetpremium

import android.app.Application

class WidgetPremiumApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
        BatteryWatcher.sync(this)
    }
}
