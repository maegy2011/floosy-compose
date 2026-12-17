package com.amr.floosy.data.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** فحص أذونات الرسائل والإشعارات والصور. (نسخة Kotlin من SmsPerm.java) */
object SmsPerm {

    const val REQ_SMS = 9101

    fun hasSmsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED

    /** إذن استقبال الرسائل — لازم لوصول البث الجديد لمستقبل SmsReceiver. */
    fun hasReceiveSmsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED

    /** الأذونات الناقصة للرسايل: READ_SMS للقراءة و RECEIVE_SMS لوصول البث الجديد. */
    fun missingSmsPermissions(context: Context): List<String> {
        val out = ArrayList<String>(2)
        if (!hasSmsPermission(context)) out.add(Manifest.permission.READ_SMS)
        if (!hasReceiveSmsPermission(context)) out.add(Manifest.permission.RECEIVE_SMS)
        return out
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasImagesPermission(context: Context): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }
}
