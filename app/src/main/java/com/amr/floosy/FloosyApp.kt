package com.amr.floosy

import android.app.Application
import com.amr.floosy.data.migration.MigrationWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FloosyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MigrationWorker.enqueue(this)
    }
}