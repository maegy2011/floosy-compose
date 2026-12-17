package com.amr.floosy.data.sms

import android.content.Context
import android.net.Uri

/**
 * القارئ الموحد للرسايل على مستوى البرنامج: استعلام واحد + كاش واحد.
 * (نسخة Kotlin من SmsReader.java القديم)
 */
object SmsReader {

    data class Msg(
        val addr: String,
        val body: String,
        val dt: Long
    )

    @Volatile
    private var cache: List<Msg>? = null

    @Volatile
    private var cacheSince: Long = 0L

    /** مسح الكاش — يتنادى من كل زر تحديث/إعادة تحميل ومن مستقبل الرسائل. */
    fun invalidate() {
        cache = null
        cacheSince = 0L
    }

    /** كل الرسايل من الحد لحد دلوقتي (الأحدث أولًا) — من الكاش لو صالح. */
    fun read(context: Context, since: Long): List<Msg> {
        val cached = cache
        if (cached != null && since >= cacheSince) return filter(cached, since)

        val out = ArrayList<Msg>()
        try {
            if (!SmsPerm.hasSmsPermission(context)) {
                // إلغاء الإذن لازم يمسح الكاش — ما نرجّعش رسايل قديمة بلا إذن
                invalidate()
                return out
            }
            val cursor = context.contentResolver.query(
                Uri.parse("content://sms/"),
                arrayOf("address", "body", "date"),
                "date>=?",
                arrayOf(since.toString()),
                "date DESC"
            )
            if (cursor != null) {
                try {
                    while (cursor.moveToNext()) {
                        val addr = if (cursor.isNull(0)) "" else cursor.getString(0) ?: ""
                        val body = if (cursor.isNull(1)) "" else cursor.getString(1) ?: ""
                        val dt = if (cursor.isNull(2)) 0L else cursor.getLong(2)
                        out.add(Msg(addr, body, dt))
                    }
                } finally {
                    cursor.close()
                }
            }
        } catch (_: Exception) {
        }
        cache = out
        cacheSince = since
        return filter(out, since)
    }

    private fun filter(src: List<Msg>, since: Long): List<Msg> {
        val out = ArrayList<Msg>(src.size)
        for (m in src) if (m.dt >= since) out.add(m)
        return out
    }
}
