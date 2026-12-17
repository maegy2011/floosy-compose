package com.amr.floosy.data.migration

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

// Hilt entry point used to reach MigrationManager from a plain Worker.
@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
interface MigrationEntryPoint {
    fun migrationManager(): MigrationManager
}

class MigrationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            setProgress(workDataOf("progress" to 0))
            showNotification("جاري ترحيل البيانات...", 0)

            val entryPoint = dagger.hilt.android.EntryPointAccessors.fromApplication(
                applicationContext,
                MigrationEntryPoint::class.java
            )
            entryPoint.migrationManager().migrate()

            setProgress(workDataOf("progress" to 100))
            showNotification("تم ترحيل البيانات بنجاح", 100)
            Result.success()
        } catch (t: Throwable) {
            showNotification("فشل ترحيل البيانات", -1)
            Result.failure()
        }
    }

    private fun showNotification(text: String, progress: Int) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "floosy_migration"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "ترحيل البيانات",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
        val builder = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("فلوسي")
            .setContentText(text)
            .setOngoing(progress in 0..99)
            .setOnlyAlertOnce(true)
        if (progress in 0..100) {
            builder.setProgress(100, progress, progress < 0)
        }
        nm.notify(NOTIF_ID, builder.build())
    }

    companion object {
        private const val NOTIF_ID = 4201
        const val UNIQUE_NAME = "floosy_migration_v1"

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<MigrationWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}