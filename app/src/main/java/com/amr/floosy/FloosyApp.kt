package com.amr.floosy

import android.app.Application
import com.amr.floosy.data.migration.MigrationWorker
import com.amr.floosy.data.notification.SchedWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FloosyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MigrationWorker.enqueue(this)
        runCatching { SchedWorker.enqueue(this) }
    }
}