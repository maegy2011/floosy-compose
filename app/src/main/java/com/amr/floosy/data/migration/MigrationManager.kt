package com.amr.floosy.data.migration

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BalanceAlertRepository
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.CentralCardRepository
import com.amr.floosy.domain.repository.CentralManualRepository
import com.amr.floosy.domain.repository.CentralRuleRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.NearMissRepository
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.RequestTemplateRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SchedItemRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import com.amr.floosy.domain.repository.TransferFeeRepository
import com.amr.floosy.domain.repository.VisaCardRepository
import com.amr.floosy.domain.repository.VisaMonthOpRepository
import com.amr.floosy.domain.model.SmsIgnore
import com.amr.floosy.domain.model.VisaMonthOp
import com.amr.floosy.data.settings.AppPreferences
import com.amr.floosy.data.settings.ThemeMode
import com.amr.floosy.data.sms.SmsReader
import org.json.JSONArray
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private val Context.migrationDataStore by preferencesDataStore(name = "floosy_migration")

@Singleton
class MigrationManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bankCardRepository: BankCardRepository,
    private val bankMovementRepository: BankMovementRepository,
    private val visaCardRepository: VisaCardRepository,
    private val installmentPlanRepository: InstallmentPlanRepository,
    private val salaryPostRepository: SalaryPostRepository,
    private val schedItemRepository: SchedItemRepository,
    private val requestTemplateRepository: RequestTemplateRepository,
    private val requestMinRepository: RequestMinRepository,
    private val transferFeeRepository: TransferFeeRepository,
    private val adminFeeRepository: AdminFeeRepository,
    private val centralCardRepository: CentralCardRepository,
    private val centralRuleRepository: CentralRuleRepository,
    private val centralManualRepository: CentralManualRepository,
    private val visaMonthOpRepository: VisaMonthOpRepository,
    private val smsRuleRepository: SmsRuleRepository,
    private val nearMissRepository: NearMissRepository,
    private val balanceAlertRepository: BalanceAlertRepository,
    private val smsIgnoreRepository: SmsIgnoreRepository,
    private val appPreferences: AppPreferences
) {
    private val migratedKey = booleanPreferencesKey("migrated_v1")
    private val migratedV2Key = booleanPreferencesKey("migrated_v2")

    suspend fun isMigrated(): Boolean =
        context.migrationDataStore.data.first()[migratedKey] ?: false

    private suspend fun isMigratedV2(): Boolean =
        context.migrationDataStore.data.first()[migratedV2Key] ?: false

    suspend fun migrate() {
        val v1Done = isMigrated()
        val v2Done = isMigratedV2()
        if (v1Done && v2Done) return

        val prefsDir = File(context.filesDir.parentFile, "shared_prefs")
        val files = prefsDir.listFiles { f -> f.name.endsWith(".xml") } ?: emptyArray()

        if (!v1Done) {
            for (file in files) {
                val name = file.name.removeSuffix(".xml")
                val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                try {
                    dispatch(name, prefs)
                } catch (_: Exception) {
                    // keep going; one bad file must not abort migration
                }
            }
            context.migrationDataStore.edit { it[migratedKey] = true }
        }

        // مرحلة ثانية مستقلة: المفاتيح المتبقية (theme, req/sched/nearmiss/balance/rl)
        // حتى تشمل الأجهزة اللي خلّصت الترحيل الأول قبل إضافة الحقول دي.
        if (!v2Done) {
            for (file in files) {
                val name = file.name.removeSuffix(".xml")
                val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                try {
                    dispatchCoverage(name, prefs)
                } catch (_: Exception) {
                    // keep going; one bad file must not abort migration
                }
            }
            context.migrationDataStore.edit { it[migratedV2Key] = true }
        }

        if (!v1Done) {
            runCatching {
                SmsReader.invalidate()
                LegacyCleanup.runOnce(context)
            }
        }
    }

    /**
     * المفاتيح القديمة المتبقية: وضع العرض (ui_theme)، تجاهل الريكوست،
     * شاشة/سجل المجدول، الرسائل القريبة، تنبيهات الرصيد، وقواعد الرسائل القديمة.
     * كل الكتابات بمفتاح أساسي (REPLACE) فإعادة التنفيذ لا تكرر الصفوف.
     */
    private suspend fun dispatchCoverage(name: String, prefs: SharedPreferences) {
        when {
            name == "ui_theme" -> {
                if (prefs.contains("night")) {
                    val mode = when (prefs.getInt("night", 0)) {
                        1 -> ThemeMode.LIGHT
                        2 -> ThemeMode.DARK
                        else -> ThemeMode.AUTO
                    }
                    appPreferences.setThemeMode(mode)
                }
            }
            name == "req_ign" -> {
                val now = System.currentTimeMillis()
                for (key in LegacyParsers.parseStringSet(prefs)) {
                    val stamp = key.substringBefore('_').toLongOrNull() ?: now
                    smsIgnoreRepository.insert(SmsIgnore(key = key, stamp = stamp))
                }
            }
            name == "sched_seen" -> {
                val now = System.currentTimeMillis()
                for (key in LegacyParsers.parseStringSet(prefs)) {
                    val full = if (key.startsWith("sched_done:")) key else "sched_done:" + key
                    val stamp = key.substringBefore('_').toLongOrNull() ?: now
                    smsIgnoreRepository.insert(SmsIgnore(key = full, stamp = stamp))
                }
            }
            name == "sched_done" -> {
                for ((key, at) in LegacyParsers.parseSchedDoneLog(prefs)) {
                    val full = if (key.startsWith("sched_done:")) key else "sched_done:" + key
                    smsIgnoreRepository.insert(SmsIgnore(key = full, stamp = at))
                }
            }
            name == "nearmiss" -> {
                for (m in LegacyParsers.parseNearMiss(prefs)) nearMissRepository.insert(m)
            }
            name == "bal_alerts" -> {
                for (a in LegacyParsers.parseBalanceAlerts(prefs)) balanceAlertRepository.insert(a)
            }
            name.startsWith("rl_") -> {
                val cardId = name.removePrefix("rl_")
                for (rule in LegacyParsers.parseSmsRules(prefs, cardId)) {
                    smsRuleRepository.insert(rule)
                }
            }
            name == "sms_rules" -> {
                val cardId = prefs.getString("card", "") ?: ""
                for (rule in LegacyParsers.parseSmsRules(prefs, cardId, "خصم")) {
                    smsRuleRepository.insert(rule)
                }
            }
            name.startsWith("cnrl_") -> {
                val hint = name.removePrefix("cnrl_")
                val centralCardId = if (hint == "main") CentralEngine.CENTRAL_OWNER else hint
                for (rule in LegacyParsers.parseCentralRulesIndexed(prefs, centralCardId)) {
                    centralRuleRepository.insert(rule)
                }
            }
        }
    }

    private suspend fun dispatch(name: String, prefs: SharedPreferences) {
        // المفاتيح الجديدة تُعالج في dispatchCoverage حتى لا يسقط أي منها داخل branches قديمة
        // (sched_seen كان يدخل على branch الـsched العام).
        if (name == "ui_theme" || name == "req_ign" || name == "sched_seen" ||
            name == "sched_done" || name == "nearmiss" || name == "bal_alerts" ||
            name.startsWith("rl_") || name == "sms_rules" || name.startsWith("cnrl_")
        ) {
            dispatchCoverage(name, prefs)
            return
        }
        when {
            name == "bank_cards" -> {
                for ((card, moves) in LegacyParsers.parseBankCards(prefs)) {
                    bankCardRepository.insert(card)
                    for (m in moves) bankMovementRepository.insert(m)
                }
            }
            name == "visa_cards" -> {
                for (card in LegacyParsers.parseVisaCards(prefs)) visaCardRepository.insert(card)
            }
            name.startsWith("ins_") || name.startsWith("installment") -> {
                val hint = name.removePrefix("ins_").takeIf { it != name }
                for (plan in LegacyParsers.parseInstallmentPlans(prefs, hint)) {
                    installmentPlanRepository.insert(plan)
                }
            }
            name == "cnsal_main" || name.startsWith("cnsal") -> {
                for (post in LegacyParsers.parseSalaryPosts(prefs)) {
                    salaryPostRepository.insert(post)
                }
            }
            name == "sched_C_main" || name.startsWith("sched") -> {
                for (item in LegacyParsers.parseSchedItems(prefs)) {
                    schedItemRepository.insert(item)
                }
            }
            name == "req_tpl" || name.contains("tpl") -> {
                for (tpl in LegacyParsers.parseRequestTemplates(prefs)) {
                    requestTemplateRepository.insert(tpl)
                }
            }
            name == "req_min" || name.contains("min") -> {
                LegacyParsers.parseRequestMin(prefs)?.let { requestMinRepository.upsert(it) }
            }
            name == "central_cards" || name.contains("central") -> {
                for (card in LegacyParsers.parseCentralCards(prefs)) {
                    centralCardRepository.insert(card)
                }
                for (rule in LegacyParsers.parseCentralRules(prefs)) {
                    centralRuleRepository.insert(rule)
                }
                for (manual in LegacyParsers.parseCentralManuals(prefs)) {
                    centralManualRepository.insert(manual)
                }
            }
            name.contains("transfer") -> {
                for (fee in LegacyParsers.parseTransferFees(prefs)) {
                    transferFeeRepository.upsert(fee)
                }
            }
            name.contains("admin") -> {
                for (fee in LegacyParsers.parseAdminFees(prefs)) {
                    adminFeeRepository.upsert(fee)
                }
            }
            name.startsWith("visa_month_") -> {
                val cardId = name.removePrefix("visa_month_")
                for (key in prefs.all.keys.toList()) {
                    if (!key.endsWith("|ops")) continue
                    val monthKey = key.removeSuffix("|ops")
                    val raw = prefs.getString(key, null) ?: continue
                    runCatching {
                        val arr = JSONArray(raw)
                        val rows = ArrayList<VisaMonthOp>()
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            rows.add(
                                VisaMonthOp(
                                    id = "legacy|" + cardId + "|" + monthKey + "|" + i,
                                    cardId = cardId,
                                    monthKey = monthKey,
                                    amount = o.optDouble("a", 0.0),
                                    account = o.optString("ac", ""),
                                    type = o.optString("t", ""),
                                    dateTime = o.optString("d", ""),
                                    stamp = o.optLong("s", 0L),
                                    body = o.optString("b", ""),
                                    ruleId = o.optString("r", ""),
                                    sender = o.optString("snd", "")
                                )
                            )
                        }
                        if (rows.isNotEmpty()) visaMonthOpRepository.insertAll(rows)
                    }
                }
            }
        }
    }
}