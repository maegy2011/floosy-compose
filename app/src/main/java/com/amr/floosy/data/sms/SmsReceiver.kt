package com.amr.floosy.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsMessage
import com.amr.floosy.data.SmsParser
import com.amr.floosy.data.notification.FloosyNotifications
import com.amr.floosy.domain.model.BalanceAlert
import com.amr.floosy.domain.model.NearMiss
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.repository.BalanceAlertRepository
import com.amr.floosy.domain.repository.NearMissRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * مستقبل رسائل SMS: يطهّر كاش القارئ، يطابق قواعد الرسائل (لكل بطاقة/مركزي)،
 * يفحص تنبيهات الأرصدة ثم ينشر إشعارًا. الجسم كله محمي ضد الانهيار.
 * (نسخة Kotlin من SmsAlertReceiver.java + تسجيل القريبة من RuleNear/NearMissStore)
 */
class SmsReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SmsReceiverEntryPoint {
        fun smsRuleRepository(): SmsRuleRepository
        fun balanceAlertRepository(): BalanceAlertRepository
        fun nearMissRepository(): NearMissRepository
        fun smsIgnoreRepository(): SmsIgnoreRepository
    }

    override fun onReceive(context: Context, intent: Intent) {
        try {
            val messages: Array<SmsMessage>? =
                android.provider.Telephony.Sms.Intents.getMessagesFromIntent(intent)
            // بث مزيّف ممكن يبعت array ضخمة فتجمّد الواجهة — حدّد العدد والطول
            if (messages == null || messages.isEmpty() || messages.size > 20) return
            val sb = StringBuilder()
            var stamp = 0L
            for (m in messages) {
                if (m == null) continue
                if (stamp <= 0L) stamp = m.timestampMillis
                val b = m.messageBody
                if (b != null) sb.append(b)
                if (sb.length > 4096) return
            }
            if (sb.length == 0) return
            val body = sb.toString()
            val at = if (stamp > 0L) stamp else System.currentTimeMillis()
            // رسالة جديدة لازم ترفع كاش القارئ فورًا
            SmsReader.invalidate()
            val app = context.applicationContext

            val pending = goAsync()
            try {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        process(app, body, at)
                    } catch (_: Exception) {
                    } finally {
                        try { pending.finish() } catch (_: Exception) {}
                    }
                }
            } catch (_: Exception) {
                try { pending.finish() } catch (_: Exception) {}
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun process(context: Context, body: String, stamp: Long) {
        val entry = try {
            EntryPointAccessors.fromApplication(context, SmsReceiverEntryPoint::class.java)
        } catch (_: Exception) {
            null
        }
        if (entry == null) return

        // احترام التجاهل (نظير RequestStore.isIgnored بمفتاح الطابع + hashCode النص)
        try {
            val ignoreKey = stamp.toString() + "_" + body.hashCode()
            val ignored = entry.smsIgnoreRepository().getAll().first()
                .any { it.key == ignoreKey }
            if (ignored) return
        } catch (_: Exception) {
        }

        checkRules(entry, context, body)
        checkBalanceAlerts(entry, context, body)
    }

    private suspend fun checkRules(
        entry: SmsReceiverEntryPoint,
        context: Context,
        body: String
    ) {
        try {
            // كل القواعد (قواعد المركزي وكل بطاقة) — كل قاعدة لها cardId
            val rules: List<SmsRule> = entry.smsRuleRepository().getAll().first()
            for (rule in rules) {
                if (rule.text.isBlank()) continue
                if (SmsRuleMatcher.matches(rule.text, body)) {
                    val kind = rule.kind.ifBlank { "خصم" }
                    FloosyNotifications.notifySmsRule(
                        context,
                        "رسالة $kind",
                        body.take(200),
                        rule.id
                    )
                    continue
                }
                // قريبة غير مطابقة (ناقص جزء أو 95%+) تتسجل للمراجعة
                runCatching {
                    if (SmsRuleMatcher.isNearMiss(rule.text, body)) {
                        recordNearMiss(entry, rule, body)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    /** تسجيل رسالة قريبة بلا تكرار: نفس النطاق + نفس القاعدة + نفس النص = مرة واحدة. */
    private suspend fun recordNearMiss(
        entry: SmsReceiverEntryPoint,
        rule: SmsRule,
        body: String
    ) {
        val repo = entry.nearMissRepository()
        val scope = rule.cardId.ifBlank { "central" }
        val existing = runCatching { repo.getAll().first() }.getOrElse { emptyList() }
        if (existing.any { it.scope == scope && it.ruleId == rule.id && it.body == body }) return
        val row = NearMiss(
            id = "m" + UUID.randomUUID().toString().replace("-", ""),
            scope = scope,
            ruleId = rule.id,
            body = body,
            stamp = System.currentTimeMillis()
        )
        repo.insert(row)
        // سقف 50 سجل إجمالي زي NearMissStore.add القديم (الأقدم يُحذف)
        runCatching {
            val rest = repo.getAll().first()
                .filter { it.id != row.id }
                .sortedByDescending { it.stamp }
            for (old in rest.drop(MAX_NEAR_MISS - 1)) {
                repo.deleteById(old.id)
            }
        }
    }

    private suspend fun checkBalanceAlerts(
        entry: SmsReceiverEntryPoint,
        context: Context,
        body: String
    ) {
        try {
            val alerts: List<BalanceAlert> = entry.balanceAlertRepository().getAll().first()
            if (alerts.isEmpty()) return
            val parsedAmount = SmsParser.parse(body).amount
            for (alert in alerts) {
                if (alert.amount == 0.0) continue
                if (!matchesAlert(alert, body)) continue
                val balance = parsedAmount ?: continue
                // موجب = تنبيه عند النزول تحت الحد، سالب = عند الارتفاع فوقه
                val hit = if (alert.amount >= 0) balance < alert.amount
                else balance > -alert.amount
                if (!hit) continue
                val label = "البنك: ${alert.bank}" +
                    (if (alert.account.isBlank()) "" else " · ${alert.account}")
                FloosyNotifications.notifyBalanceAlert(
                    context,
                    "تنبيه الأرصدة",
                    "$label — الحد: ${formatAmount(kotlin.math.abs(alert.amount))} — الحالي: ${formatAmount(balance)}",
                    alert.id
                )
            }
        } catch (_: Exception) {
        }
    }

    /** التنبيه يخص الرسالة لو نصها فيه اسم البنك أو آخر أرقام الحساب. */
    private fun matchesAlert(alert: BalanceAlert, body: String): Boolean {
        val bank = alert.bank.trim()
        if (bank.isNotEmpty() && body.contains(bank, ignoreCase = true)) return true
        val acc = alert.account.replace(Regex("\\D"), "")
        if (acc.isEmpty()) return false
        val digits = SmsRuleMatcher.normalizeArabicDigits(body).replace(Regex("\\D"), "")
        return digits.contains(acc) || (acc.length >= 4 && digits.contains(acc.takeLast(4)))
    }

    private fun formatAmount(v: Double): String =
        String.format(java.util.Locale.US, "%,.2f", v)

    companion object {
        /** سقف سجل الرسايل القريبة (نظير NearMissStore: while (all.size() > 50) remove). */
        const val MAX_NEAR_MISS = 50
    }
}
