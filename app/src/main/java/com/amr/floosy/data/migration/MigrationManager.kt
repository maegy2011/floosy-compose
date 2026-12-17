package com.amr.floosy.data.migration

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.model.CentralCard
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BalanceAlertRepository
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.BankTileRepository
import com.amr.floosy.domain.repository.CardTextRepository
import com.amr.floosy.domain.repository.CentralCardRepository
import com.amr.floosy.domain.repository.CentralManualRepository
import com.amr.floosy.domain.repository.CentralRuleRepository
import com.amr.floosy.domain.repository.HomeTileRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.InstallmentPostedRepository
import com.amr.floosy.domain.repository.NearMissRepository
import com.amr.floosy.domain.repository.OpModeRepository
import com.amr.floosy.domain.repository.OpMonthRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.RequestTemplateRepository
import com.amr.floosy.domain.repository.SalaryNoteRepository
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
import java.util.Calendar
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
    private val appPreferences: AppPreferences,
    private val homeTileRepository: HomeTileRepository,
    private val bankTileRepository: BankTileRepository,
    private val opModeRepository: OpModeRepository,
    private val opMonthRepository: OpMonthRepository,
    private val cardTextRepository: CardTextRepository,
    private val openingRepository: OpeningRepository,
    private val installmentPostedRepository: InstallmentPostedRepository,
    private val salaryNoteRepository: SalaryNoteRepository
) {
    private val migratedKey = booleanPreferencesKey("migrated_v1")
    private val migratedV2Key = booleanPreferencesKey("migrated_v2")
    private val migratedV3Key = booleanPreferencesKey("migrated_v3")

    private val coverageNames = setOf(
        "ui_theme", "req_ign", "sched_seen", "sched_done",
        "nearmiss", "bal_alerts", "sms_rules"
    )

    suspend fun isMigrated(): Boolean =
        context.migrationDataStore.data.first()[migratedKey] ?: false

    private suspend fun isMigratedV2(): Boolean =
        context.migrationDataStore.data.first()[migratedV2Key] ?: false

    suspend fun isMigratedV3(): Boolean =
        context.migrationDataStore.data.first()[migratedV3Key] ?: false

    suspend fun migrate() {
        val v1Done = isMigrated()
        val v2Done = isMigratedV2()
        val v3Done = isMigratedV3()
        if (v3Done) return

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

        // المرحلة الثالثة: إعادة تشغيل كل المخازن الأساسية بصيغها المفهرسة الحقيقية
        // (n / id_i / ... و Long bits) للأجهزة اللي خلّصت v1/v2 قبل إضافة المحلّلات.
        // تعمل قبل LegacyCleanup حتى لا تُمحى rl_/cnrl_ قبل قراءتها.
        if (!v3Done) {
            // المفاتيح القديمة للافتتاحي (po_/central_range) أولاً ثم op_ حتى يفوز الأحدث
            val ordered = files.sortedBy { f ->
                val nm = f.name.removeSuffix(".xml")
                if (nm.startsWith("op_") && !nm.startsWith("opmode_") && !nm.startsWith("opmonth_")) 1 else 0
            }
            for (file in ordered) {
                val name = file.name.removeSuffix(".xml")
                val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                try {
                    dispatchV3(name, prefs)
                } catch (_: Exception) {
                    // keep going; one bad file must not abort migration
                }
            }
            context.migrationDataStore.edit { it[migratedV3Key] = true }
        }

        if (!v3Done) {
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
                if (hint == "main") ensureCentralMain()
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
                handleVisaMonth(name, prefs)
            }
        }
    }

    /**
     * المرحلة الثالثة: كل المخازن القديمة بصيغتها المفهرسة الحقيقية.
     * idempotent: المفاتيح الأساسية REPLACE والجداول ذات المفتاح التلقائي
     * (salary_posts / installments posted / central_manuals / request_templates /
     * bank_movements) تُفحص قبل الإدراج.
     */
    private suspend fun dispatchV3(name: String, prefs: SharedPreferences) {
        val map: Map<String, Any?> = prefs.all.entries.associate { it.key to it.value }
        when {
            name in coverageNames || name.startsWith("rl_") || name.startsWith("cnrl_") -> {
                dispatchCoverage(name, prefs)
            }

            // ─── كروت البنك ───
            name == "bank_cards" -> {
                val indexed = LegacyIndexedParsers.parseBankCards(map)
                if (indexed.isNotEmpty()) {
                    for (card in indexed) bankCardRepository.insert(card)
                } else {
                    for ((card, moves) in LegacyParsers.parseBankCards(prefs)) {
                        bankCardRepository.insert(card)
                        for (m in moves) bankMovementRepository.insert(m)
                    }
                }
            }

            // ─── حركات الكارت ───
            name.startsWith("mov_") -> {
                val cardId = name.removePrefix("mov_")
                val moves = LegacyIndexedParsers.parseBankMovements(map, cardId)
                if (moves.isEmpty()) return
                val existing = runCatching { bankMovementRepository.getByCard(cardId).first() }
                    .getOrDefault(emptyList())
                for (m in moves) {
                    val dup = existing.any {
                        it.stamp == m.stamp && it.amount == m.amount &&
                            it.dateTime == m.dateTime && it.type == m.type &&
                            it.purpose == m.purpose
                    }
                    if (!dup) bankMovementRepository.insert(m)
                }
            }

            // ─── أقساط المركزي (insp_ قبل ins_ لأن البادئات مختلفة) ───
            name.startsWith("insp_") -> {
                val owner = name.removePrefix("insp_")
                val cardId = installmentCardId(owner)
                for (row in LegacyIndexedParsers.parseInstallmentPosted(map, cardId)) {
                    installmentPostedRepository.insert(row)
                }
            }
            name.startsWith("ins_") || name.startsWith("installment") -> {
                val owner = name.removePrefix("ins_").takeIf { it != name } ?: ""
                val cardId = installmentCardId(owner)
                val indexed = LegacyIndexedParsers.parseInstallmentPlans(map, cardId)
                if (indexed.isNotEmpty()) {
                    for (plan in indexed) installmentPlanRepository.insert(plan)
                } else {
                    for (plan in LegacyParsers.parseInstallmentPlans(prefs, cardId)) {
                        installmentPlanRepository.insert(plan)
                    }
                }
            }

            // ─── مرتب ───
            name == "cnsal_main" || name.startsWith("cnsal") -> {
                val posts = LegacyIndexedParsers.parseSalaryPosts(map)
                if (posts.isNotEmpty()) {
                    val existing = runCatching { salaryPostRepository.getAll().first() }
                        .getOrDefault(emptyList())
                    for (p in posts) {
                        if (existing.none { sameSalaryMonth(it.dateTime, p.dateTime) }) {
                            salaryPostRepository.insert(p)
                        }
                    }
                } else {
                    for (post in LegacyParsers.parseSalaryPosts(prefs)) {
                        salaryPostRepository.insert(post)
                    }
                }
            }

            // ─── المركزي: حركات يدوية / قواعد / دورة ───
            name.startsWith("cnmn_") -> {
                val hint = name.removePrefix("cnmn_")
                val cid = if (hint == "main") CentralEngine.CENTRAL_OWNER else hint
                if (hint == "main") ensureCentralMain()
                val manuals = LegacyIndexedParsers.parseCentralManuals(map, cid)
                if (manuals.isEmpty()) return
                val existing = runCatching { centralManualRepository.getByCard(cid).first() }
                    .getOrDefault(emptyList())
                for (m in manuals) {
                    val dup = existing.any { it.stamp == m.stamp && it.amount == m.amount }
                    if (!dup) centralManualRepository.insert(m)
                }
            }
            name.startsWith("cncy_") -> {
                // cncy_<id>: cy (long) — لا يوجد كيان Kotlin للدورة حاليًا (فجوة موثقة)
                LegacyIndexedParsers.parseCentralCycle(map)
            }

            // ─── جدول المرتب السنوي ───
            name == "central_one" -> {
                for (note in LegacyIndexedParsers.parseCentralSalaryNotes(map)) {
                    salaryNoteRepository.upsert(note)
                }
                val existing = runCatching { salaryPostRepository.getAll().first() }
                    .getOrDefault(emptyList())
                for (p in LegacyIndexedParsers.parseCentralSalaryPosts(map)) {
                    if (existing.none { sameSalaryMonth(it.dateTime, p.dateTime) }) {
                        salaryPostRepository.insert(p)
                    }
                }
            }

            // ─── قوالب الريكوست / الحد الأدنى ───
            name == "req_tpl" || name.contains("tpl") -> {
                val existing = runCatching { requestTemplateRepository.getAll().first() }
                    .getOrDefault(emptyList())
                for (tpl in LegacyParsers.parseRequestTemplates(prefs)) {
                    if (existing.none { it.text == tpl.text }) {
                        requestTemplateRepository.insert(tpl)
                    }
                }
            }
            name == "req_min" -> {
                val min = LegacyIndexedParsers.parseRequestMin(map)
                    ?: LegacyParsers.parseRequestMin(prefs)
                min?.let { requestMinRepository.upsert(it) }
            }

            // ─── جدول المجدول ───
            name == "sched_C_main" || name.startsWith("sched") -> {
                for (item in LegacyParsers.parseSchedItems(prefs)) {
                    schedItemRepository.insert(item)
                }
            }

            // ─── مصاريف التحويل والإدارية ───
            name.startsWith("trf_") -> {
                val cardId = name.removePrefix("trf_")
                for (fee in LegacyIndexedParsers.parseTransferFees(map, cardId)) {
                    transferFeeRepository.upsert(fee)
                }
            }
            name.startsWith("adm_") -> {
                val cardId = name.removePrefix("adm_")
                LegacyIndexedParsers.parseAdminFee(map, cardId)?.let {
                    adminFeeRepository.upsert(it)
                }
            }

            // ─── الافتتاحي ───
            name == "central_range" -> {
                LegacyIndexedParsers.parseOpening(map, "central")?.let {
                    openingRepository.upsert(it)
                }
            }
            name.startsWith("po_") -> {
                val cardId = name.removePrefix("po_")
                LegacyIndexedParsers.parseOpening(map, cardId)?.let {
                    openingRepository.upsert(it)
                }
            }
            name.startsWith("op_") -> {
                val scope = name.removePrefix("op_")
                LegacyIndexedParsers.parseOpening(map, scope)?.let {
                    openingRepository.upsert(it)
                }
            }

            // ─── أوضاع/شهور العمليات ───
            name.startsWith("opmode_") -> {
                val bank = name.removePrefix("opmode_")
                for (mode in LegacyIndexedParsers.parseOpModes(map, bank)) {
                    if (mode.mode != 0) opModeRepository.upsert(mode)
                }
            }
            name.startsWith("opmonth_") -> {
                val cardId = name.removePrefix("opmonth_")
                for (month in LegacyIndexedParsers.parseOpMonths(map, cardId)) {
                    opMonthRepository.upsert(month)
                }
            }

            // ─── الرئيسية والبلاطات ───
            name == "home_grid" -> {
                val tiles = LegacyIndexedParsers.parseHomeTiles(map)
                if (tiles.isNotEmpty()) homeTileRepository.insertAll(tiles)
            }
            name == "bank_tiles" -> {
                for (tile in LegacyIndexedParsers.parseBankTiles(map)) {
                    bankTileRepository.upsert(tile)
                }
            }

            // ─── ألوان الصفحات ───
            name == "page_colors_v1" -> {
                val json = LegacyIndexedParsers.parsePageColorsJson(map)
                if (json.isNotEmpty()) appPreferences.setPageColors(json)
            }

            // ─── نصوص الكروت ───
            name == "card_texts" -> {
                for (row in LegacyIndexedParsers.parseCardTexts(map)) {
                    cardTextRepository.upsert(row)
                }
            }

            // ─── فيزا شهرية ───
            name.startsWith("visa_month_") -> {
                handleVisaMonth(name, prefs)
                // debt/dstamp/sum: لا يوجد كيان Kotlin لها حاليًا (فجوة موثقة)
                LegacyIndexedParsers.parseVisaMonthSummaries(map)
            }

            // ─── كروت المركزي (central_cards) ───
            name == "central_cards" -> {
                for (card in LegacyParsers.parseCentralCards(prefs)) {
                    centralCardRepository.insert(card)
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
            name == "visa_cards" -> {
                for (card in LegacyParsers.parseVisaCards(prefs)) visaCardRepository.insert(card)
            }
        }
    }

    private suspend fun handleVisaMonth(name: String, prefs: SharedPreferences) {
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

    /** "A_<cardId>" (أقساط كارت البنك) → cardId؛ "C_main" (المركزي) تفضل كما هي. */
    private fun installmentCardId(owner: String): String =
        if (owner.startsWith("A_")) owner.removePrefix("A_") else owner

    /** يضمن وجود صف الكارت المركزي C_main قبل إدراج قواعد/حركات مرتبطة بمفتاح أجنبي. */
    private suspend fun ensureCentralMain() {
        if (centralCardRepository.getById(CentralEngine.CENTRAL_OWNER) == null) {
            centralCardRepository.insert(
                CentralCard(id = CentralEngine.CENTRAL_OWNER, name = "المركزي")
            )
        }
    }

    private fun sameSalaryMonth(a: String, b: String): Boolean {
        val ta = InstallmentEngine.parseDate(a)
        val tb = InstallmentEngine.parseDate(b)
        if (ta <= 0L || tb <= 0L) return a == b
        val ca = Calendar.getInstance().apply { timeInMillis = ta }
        val cb = Calendar.getInstance().apply { timeInMillis = tb }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.MONTH) == cb.get(Calendar.MONTH)
    }
}
