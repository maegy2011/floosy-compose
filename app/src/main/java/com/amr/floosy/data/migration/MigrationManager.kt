package com.amr.floosy.data.migration

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.CentralCardRepository
import com.amr.floosy.domain.repository.CentralManualRepository
import com.amr.floosy.domain.repository.CentralRuleRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.RequestTemplateRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SchedItemRepository
import com.amr.floosy.domain.repository.TransferFeeRepository
import com.amr.floosy.domain.repository.VisaCardRepository
import com.amr.floosy.domain.repository.VisaMonthOpRepository
import com.amr.floosy.domain.model.VisaMonthOp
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
    private val visaMonthOpRepository: VisaMonthOpRepository
) {
    private val migratedKey = booleanPreferencesKey("migrated_v1")

    suspend fun isMigrated(): Boolean =
        context.migrationDataStore.data.first()[migratedKey] ?: false

    suspend fun migrate() {
        if (isMigrated()) return

        val prefsDir = File(context.filesDir.parentFile, "shared_prefs")
        val files = prefsDir.listFiles { f -> f.name.endsWith(".xml") } ?: emptyArray()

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

        runCatching {
            SmsReader.invalidate()
            LegacyCleanup.runOnce(context)
        }
    }

    private suspend fun dispatch(name: String, prefs: SharedPreferences) {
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