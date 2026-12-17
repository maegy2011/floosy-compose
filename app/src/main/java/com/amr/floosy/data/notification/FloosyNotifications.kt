package com.amr.floosy.data.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.amr.floosy.data.sms.SmsPerm

/** إشعارات التطبيق: إنشاء القنوات وإرسال التنبيهات بحماية كاملة من الانهيار. */
object FloosyNotifications {

    const val CHANNEL_SMS = "floosy_sms"
    const val CHANNEL_BALANCE = "floosy_balance"

    /** إنشاء قنوات الإشعارات مرة واحدة (API 26+). */
    fun ensureChannels(context: Context) {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val sms = NotificationChannel(
                CHANNEL_SMS,
                "تنبيهات الرسائل",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val balance = NotificationChannel(
                CHANNEL_BALANCE,
                "تنبيهات الأرصدة",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(sms)
            manager.createNotificationChannel(balance)
        } catch (_: Exception) {
        }
    }

    /** إشعار تنبيه رصيد. لا يفعل شيئًا لو إذن الإشعارات مرفوض أو حدث خطأ. */
    fun notifyBalanceAlert(context: Context, title: String, text: String) {
        post(context, CHANNEL_BALANCE, title, text)
    }

    /** إشعار قاعدة رسالة (خصم/إضافة). */
    fun notifySmsRule(context: Context, title: String, text: String) {
        post(context, CHANNEL_SMS, title, text)
    }

    private fun post(context: Context, channelId: String, title: String, text: String) {
        try {
            if (!SmsPerm.hasNotificationPermission(context)) return
            ensureChannels(context)
            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            val id = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }
}
