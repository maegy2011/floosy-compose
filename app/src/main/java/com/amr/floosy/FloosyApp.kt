package com.amr.floosy

import android.app.Application
import com.amr.floosy.data.migration.LegacyCleanup
import com.amr.floosy.data.migration.MigrationWorker
import com.amr.floosy.data.notification.FloosyNotifications
import com.amr.floosy.data.notification.SchedWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FloosyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // قنوات الإشعارات جاهزة من أول تشغيل (نظير إنشاء قناة RequestNotify)
        runCatching { FloosyNotifications.ensureChannels(this) }
        // مسح قواعد الرسايل القديمة مرة واحدة (IslandsWipe.run في FloosyApp القديم)
        runCatching { LegacyCleanup.runOnce(this) }
        MigrationWorker.enqueue(this)
        runCatching { SchedWorker.enqueue(this) }
    }
}
