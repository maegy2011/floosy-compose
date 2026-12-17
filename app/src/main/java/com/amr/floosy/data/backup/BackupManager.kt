package com.amr.floosy.data.backup

import android.content.Context
import android.util.Base64
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.data.local.dao.AdminFeeDao
import com.amr.floosy.data.local.dao.BalanceAlertDao
import com.amr.floosy.data.local.dao.BankCardDao
import com.amr.floosy.data.local.dao.BankMovementDao
import com.amr.floosy.data.local.dao.CentralCardDao
import com.amr.floosy.data.local.dao.CentralManualDao
import com.amr.floosy.data.local.dao.CentralRuleDao
import com.amr.floosy.data.local.dao.HomeTileDao
import com.amr.floosy.data.local.dao.InstallmentPlanDao
import com.amr.floosy.data.local.dao.NearMissDao
import com.amr.floosy.data.local.dao.OpeningDao
import com.amr.floosy.data.local.dao.RequestMinDao
import com.amr.floosy.data.local.dao.RequestTemplateDao
import com.amr.floosy.data.local.dao.SalaryPostDao
import com.amr.floosy.data.local.dao.SchedItemDao
import com.amr.floosy.data.local.dao.SmsIgnoreDao
import com.amr.floosy.data.local.dao.SmsRuleDao
import com.amr.floosy.data.local.dao.TransferFeeDao
import com.amr.floosy.data.local.dao.VisaCardDao
import com.amr.floosy.data.local.entity.AdminFeeEntity
import com.amr.floosy.data.local.entity.BalanceAlertEntity
import com.amr.floosy.data.local.entity.BankCardEntity
import com.amr.floosy.data.local.entity.BankMovementEntity
import com.amr.floosy.data.local.entity.CentralCardEntity
import com.amr.floosy.data.local.entity.CentralManualEntity
import com.amr.floosy.data.local.entity.CentralRuleEntity
import com.amr.floosy.data.local.entity.HomeTileEntity
import com.amr.floosy.data.local.entity.InstallmentPlanEntity
import com.amr.floosy.data.local.entity.NearMissEntity
import com.amr.floosy.data.local.entity.OpeningEntity
import com.amr.floosy.data.local.entity.RequestMinEntity
import com.amr.floosy.data.local.entity.RequestTemplateEntity
import com.amr.floosy.data.local.entity.SalaryPostEntity
import com.amr.floosy.data.local.entity.SchedItemEntity
import com.amr.floosy.data.local.entity.SmsIgnoreEntity
import com.amr.floosy.data.local.entity.SmsRuleEntity
import com.amr.floosy.data.local.entity.TransferFeeEntity
import com.amr.floosy.data.local.entity.VisaCardEntity
import com.amr.floosy.data.settings.AppPreferences
import com.amr.floosy.data.settings.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * النسخ الاحتياطي والاسترجاع لكل بيانات التطبيق (Room + الإعدادات) في ملف JSON.
 *
 * البنية:
 * { version:1, timestamp, bankCards, bankMovements, visaCards, installmentPlans,
 *   salaryPosts, schedItems, requestTemplates, requestMin, transferFees, adminFees,
 *   centralCards, centralRules, centralManuals, smsRules, nearMiss, balanceAlerts,
 *   homeTiles, openings, smsIgnores, preferences:{darkTheme,themeMode,pageColors} }
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appPreferences: AppPreferences,
    private val bankCardDao: BankCardDao,
    private val bankMovementDao: BankMovementDao,
    private val visaCardDao: VisaCardDao,
    private val installmentPlanDao: InstallmentPlanDao,
    private val salaryPostDao: SalaryPostDao,
    private val schedItemDao: SchedItemDao,
    private val requestTemplateDao: RequestTemplateDao,
    private val requestMinDao: RequestMinDao,
    private val transferFeeDao: TransferFeeDao,
    private val adminFeeDao: AdminFeeDao,
    private val centralCardDao: CentralCardDao,
    private val centralRuleDao: CentralRuleDao,
    private val centralManualDao: CentralManualDao,
    private val smsRuleDao: SmsRuleDao,
    private val nearMissDao: NearMissDao,
    private val balanceAlertDao: BalanceAlertDao,
    private val homeTileDao: HomeTileDao,
    private val openingDao: OpeningDao,
    private val smsIgnoreDao: SmsIgnoreDao
) {
    companion object {
        const val VERSION = 1
        /** حد حجم الصورة الواحدة في الباك أب (8 ميغابايت زي النسخة القديمة). */
        private const val MAX_IMAGE_BYTES = 8L * 1024L * 1024L
        /** حد إجمالي الصور في الباك أب لمنع تضخّم الملف. */
        private const val MAX_TOTAL_IMAGE_BYTES = 32L * 1024L * 1024L
    }

    // ─── التصدير ───

    /**
     * يبني نص JSON شامل لكل صفوف Room والإعدادات، مع خيارات الصور والرسايل.
     * [scope] يحدد مجموعة الجداول المصدَّرة (الافتراضي الكل للتوافق الخلفي).
     */
    suspend fun exportJson(
        includeImages: Boolean = true,
        includeSms: Boolean = false,
        scope: BackupScope = BackupScope.ALL
    ): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("timestamp", System.currentTimeMillis())
        root.put("deviceTime", System.currentTimeMillis())
        root.put("scope", scope.name)

        val bankCards = bankCardDao.getAll().first()
        val visaCards = visaCardDao.getAll().first()
        val homeTiles = homeTileDao.getAllOnce()
        val centralCards = centralCardDao.getAll().first()

        // الجداول التابعة تُقرأ عبر الكروت لأن الـ DAO بيوفر استعلامات per-card فقط
        val bankMovements = ArrayList<BankMovementEntity>()
        val installmentPlans = ArrayList<InstallmentPlanEntity>()
        val adminFees = ArrayList<AdminFeeEntity>()
        for (card in bankCards) {
            bankMovements.addAll(bankMovementDao.getByCard(card.id).first())
            installmentPlans.addAll(installmentPlanDao.getByCard(card.id).first())
            adminFeeDao.get(card.id)?.let { adminFees.add(it) }
        }

        // معرّفات البنوك المعروفة من الكروت وبلاطات الرئيسية
        val bankIds = LinkedHashSet<String>()
        bankCards.forEach { if (it.bankId.isNotBlank()) bankIds.add(it.bankId) }
        homeTiles.forEach { if (it.refId.isNotBlank()) bankIds.add(it.refId) }

        val transferFees = ArrayList<TransferFeeEntity>()
        for (bankId in bankIds) transferFees.addAll(transferFeeDao.getByBank(bankId).first())

        val centralRules = ArrayList<CentralRuleEntity>()
        val centralManuals = ArrayList<CentralManualEntity>()
        for (card in centralCards) {
            centralRules.addAll(centralRuleDao.getByCard(card.id).first())
            centralManuals.addAll(centralManualDao.getByCard(card.id).first())
        }

        // الافتتاحيات مرتبطة بنطاق (scope) — نجمع كل النطاقات المعروفة
        val scopes = LinkedHashSet<String>()
        scopes.addAll(bankIds)
        bankCards.forEach { scopes.add(it.id) }
        scopes.add("central")
        scopes.add("request")
        val openings = scopes.mapNotNull { openingDao.getOnce(it) }

        val requestMin = listOfNotNull(requestMinDao.getOnce())
        val salaryPosts = salaryPostDao.getAll().first()
        val schedItems = schedItemDao.getAll().first()
        val requestTemplates = requestTemplateDao.getAll().first()
        val smsRules = smsRuleDao.getAll().first()
        val nearMiss = nearMissDao.getAll().first()
        val balanceAlerts = balanceAlertDao.getAll().first()
        val smsIgnores = smsIgnoreDao.getAll().first()

        if (scope.includesTable("bankCards"))
            root.put("bankCards", jsonArrayOf(bankCards.map { it.toJson() }))
        if (scope.includesTable("bankMovements"))
            root.put("bankMovements", jsonArrayOf(bankMovements.map { it.toJson() }))
        if (scope.includesTable("visaCards"))
            root.put("visaCards", jsonArrayOf(visaCards.map { it.toJson() }))
        if (scope.includesTable("installmentPlans"))
            root.put("installmentPlans", jsonArrayOf(installmentPlans.map { it.toJson() }))
        if (scope.includesTable("salaryPosts"))
            root.put("salaryPosts", jsonArrayOf(salaryPosts.map { it.toJson() }))
        if (scope.includesTable("schedItems"))
            root.put("schedItems", jsonArrayOf(schedItems.map { it.toJson() }))
        if (scope.includesTable("requestTemplates"))
            root.put("requestTemplates", jsonArrayOf(requestTemplates.map { it.toJson() }))
        if (scope.includesTable("requestMin"))
            root.put("requestMin", jsonArrayOf(requestMin.map { it.toJson() }))
        if (scope.includesTable("transferFees"))
            root.put("transferFees", jsonArrayOf(transferFees.map { it.toJson() }))
        if (scope.includesTable("adminFees"))
            root.put("adminFees", jsonArrayOf(adminFees.map { it.toJson() }))
        if (scope.includesTable("centralCards"))
            root.put("centralCards", jsonArrayOf(centralCards.map { it.toJson() }))
        if (scope.includesTable("centralRules"))
            root.put("centralRules", jsonArrayOf(centralRules.map { it.toJson() }))
        if (scope.includesTable("centralManuals"))
            root.put("centralManuals", jsonArrayOf(centralManuals.map { it.toJson() }))
        if (scope.includesTable("smsRules"))
            root.put("smsRules", jsonArrayOf(smsRules.map { it.toJson() }))
        if (scope.includesTable("nearMiss"))
            root.put("nearMiss", jsonArrayOf(nearMiss.map { it.toJson() }))
        if (scope.includesTable("balanceAlerts"))
            root.put("balanceAlerts", jsonArrayOf(balanceAlerts.map { it.toJson() }))
        if (scope.includesTable("homeTiles"))
            root.put("homeTiles", jsonArrayOf(homeTiles.map { it.toJson() }))
        if (scope.includesTable("openings"))
            root.put("openings", jsonArrayOf(openings.map { it.toJson() }))
        if (scope.includesTable("smsIgnores"))
            root.put("smsIgnores", jsonArrayOf(smsIgnores.map { it.toJson() }))

        if (scope.includesPreferences) {
            val prefs = JSONObject()
            prefs.put("darkTheme", appPreferences.darkTheme.first())
            prefs.put("themeMode", appPreferences.themeMode.first().stored)
            prefs.put("pageColors", appPreferences.pageColors.first())
            root.put("preferences", prefs)
        }

        // ── الصور الاختيارية: ملفات filesDir كـ Base64 (فقط الأصغر من 8MB وبحد إجمالي) ──
        if (includeImages && scope.includesImages) {
            root.put("images", collectImages(context.filesDir))
        }

        // ── الرسايل الاختيارية: للعرض فقط مثل النسخة القديمة (لا تُسترجع) ──
        if (includeSms && scope.includesSms) {
            root.put("sms", collectSms())
        }

        return root.toString()
    }

    private fun collectImages(dir: File): JSONObject {
        val out = JSONObject()
        val files = dir.listFiles() ?: return out
        var total = 0L
        for (f in files) {
            if (!f.isFile) continue
            val name = f.name
            if (name.isEmpty() || name.contains('/') || name.contains("..")) continue
            val len = f.length()
            if (len <= 0L || len > MAX_IMAGE_BYTES) continue
            if (total + len > MAX_TOTAL_IMAGE_BYTES) break
            val bytes = runCatching { f.readBytes() }.getOrNull() ?: continue
            if (bytes.isEmpty() || bytes.size.toLong() > MAX_IMAGE_BYTES) continue
            if (total + bytes.size.toLong() > MAX_TOTAL_IMAGE_BYTES) break
            out.put(name, Base64.encodeToString(bytes, Base64.NO_WRAP))
            total += bytes.size.toLong()
        }
        return out
    }

    private fun collectSms(): JSONArray {
        val arr = JSONArray()
        // غياب إذن الرسايل لا يفشل الباك أب — ترجع مصفوفة فاضية
        runCatching {
            val list = SmsReader.read(context, 0L)
            for (m in list) {
                val o = JSONObject()
                o.put("address", m.addr)
                o.put("body", m.body)
                o.put("date", m.dt)
                arr.put(o)
            }
        }
        return arr
    }

    /** يقرأ ملف نسخة ويستخرج الملخص دون تعديل أي بيانات. */
    fun summarize(json: String): BackupSummary {
        val root = JSONObject(json)
        val prefs = root.optJSONObject("preferences")
        var prefCount = 0
        if (prefs != null) {
            if (prefs.has("darkTheme")) prefCount++
            if (prefs.has("themeMode")) prefCount++
            if (prefs.has("pageColors")) prefCount++
        }
        return BackupSummary(
            timestamp = root.optLong("timestamp", 0L),
            bankCards = root.countArray("bankCards"),
            bankMovements = root.countArray("bankMovements"),
            visaCards = root.countArray("visaCards"),
            installmentPlans = root.countArray("installmentPlans"),
            salaryPosts = root.countArray("salaryPosts"),
            schedItems = root.countArray("schedItems"),
            requestTemplates = root.countArray("requestTemplates"),
            requestMin = root.countArray("requestMin"),
            transferFees = root.countArray("transferFees"),
            adminFees = root.countArray("adminFees"),
            centralCards = root.countArray("centralCards"),
            centralRules = root.countArray("centralRules"),
            centralManuals = root.countArray("centralManuals"),
            smsRules = root.countArray("smsRules"),
            nearMiss = root.countArray("nearMiss"),
            balanceAlerts = root.countArray("balanceAlerts"),
            homeTiles = root.countArray("homeTiles"),
            openings = root.countArray("openings"),
            smsIgnores = root.countArray("smsIgnores"),
            preferences = prefCount,
            imageCount = root.optJSONObject("images")?.length() ?: 0,
            smsCount = root.optJSONArray("sms")?.length() ?: 0
        )
    }

    // ─── الاستيراد ───

    /**
     * يكتب صفوف النسخة في Room ويضبط الإعدادات.
     * الصفوف ذات المفاتيح الأساسية تُدمج (REPLACE)، والصفوف ذات id تلقائي
     * تُضاف مرة واحدة بتجاهل المكرر. أي صف فاشل يُحسب في skipped دون إسقاط العملية.
     */
    suspend fun importJson(
        json: String,
        scope: BackupScope = BackupScope.ALL
    ): BackupSummary {
        val root = JSONObject(json)
        val version = root.optInt("version", VERSION)
        if (version > VERSION) throw IllegalArgumentException("إصدار النسخة غير مدعوم: $version")

        var skipped = 0

        // ── الكروت أولًا لأن الجداول التابعة تشير إليها بمفتاح أجنبي ──

        var bankCards = 0
        root.listAt("bankCards", scope).forEach { o ->
            runCatching { bankCardDao.insert(o.toBankCard()) }
                .onSuccess { bankCards++ }
                .onFailure { skipped++ }
        }

        var visaCards = 0
        root.listAt("visaCards", scope).forEach { o ->
            runCatching { visaCardDao.insert(o.toVisaCard()) }
                .onSuccess { visaCards++ }
                .onFailure { skipped++ }
        }

        var centralCards = 0
        root.listAt("centralCards", scope).forEach { o ->
            runCatching { centralCardDao.insert(o.toCentralCard()) }
                .onSuccess { centralCards++ }
                .onFailure { skipped++ }
        }

        // ── الحركات والأقساط والأدمن ──

        var bankMovements = 0
        root.listAt("bankMovements", scope).forEach { o ->
            runCatching { bankMovementDao.insert(o.toBankMovement().copy(movementId = 0)) }
                .onSuccess { bankMovements++ }
                .onFailure { skipped++ }
        }

        var installmentPlans = 0
        root.listAt("installmentPlans", scope).forEach { o ->
            runCatching { installmentPlanDao.insert(o.toInstallmentPlan()) }
                .onSuccess { installmentPlans++ }
                .onFailure { skipped++ }
        }

        var adminFees = 0
        root.listAt("adminFees", scope).forEach { o ->
            runCatching { adminFeeDao.upsert(o.toAdminFee()) }
                .onSuccess { adminFees++ }
                .onFailure { skipped++ }
        }

        var transferFees = 0
        root.listAt("transferFees", scope).forEach { o ->
            runCatching { transferFeeDao.upsert(o.toTransferFee()) }
                .onSuccess { transferFees++ }
                .onFailure { skipped++ }
        }

        // ── المرتبات (id تلقائي) — تجاهل المكرر بنفس (المبلغ + التاريخ) ──

        var salaryPosts = 0
        val salaryKeys = HashSet<String>()
        runCatching { salaryPostDao.getAll().first() }.getOrNull().orEmpty()
            .forEach { salaryKeys.add(it.amount.toString() + "|" + it.dateTime) }
        root.listAt("salaryPosts", scope).forEach { o ->
            val entity = o.toSalaryPost()
            val key = entity.amount.toString() + "|" + entity.dateTime
            if (!salaryKeys.add(key)) return@forEach
            runCatching { salaryPostDao.insert(entity.copy(id = 0)) }
                .onSuccess { salaryPosts++ }
                .onFailure { skipped++ }
        }

        // ── التذكيرات ──

        var schedItems = 0
        root.listAt("schedItems", scope).forEach { o ->
            runCatching { schedItemDao.insert(o.toSchedItem()) }
                .onSuccess { schedItems++ }
                .onFailure { skipped++ }
        }

        // ── قوالب الريكوست (id تلقائي) — تجاهل المكرر بنفس النص ──

        var requestTemplates = 0
        val templateTexts = HashSet<String>()
        runCatching { requestTemplateDao.getAll().first() }.getOrNull().orEmpty()
            .forEach { templateTexts.add(it.text) }
        root.listAt("requestTemplates", scope).forEach { o ->
            val entity = o.toRequestTemplate()
            if (!templateTexts.add(entity.text)) return@forEach
            runCatching { requestTemplateDao.insert(entity.copy(id = 0)) }
                .onSuccess { requestTemplates++ }
                .onFailure { skipped++ }
        }

        // ── حد الريكوست (صف واحد id=1) ──

        var requestMin = 0
        root.listAt("requestMin", scope).forEach { o ->
            runCatching { requestMinDao.upsert(o.toRequestMin().copy(id = 1)) }
                .onSuccess { requestMin++ }
                .onFailure { skipped++ }
        }

        // ── قواعد وقيود السنترال ──

        var centralRules = 0
        root.listAt("centralRules", scope).forEach { o ->
            runCatching { centralRuleDao.insert(o.toCentralRule()) }
                .onSuccess { centralRules++ }
                .onFailure { skipped++ }
        }

        // القيود (id تلقائي) — تجاهل المكرر بنفس (الكارت + الطابع + المبلغ + الوقت + الغرض)
        var centralManuals = 0
        val manualKeys = HashSet<String>()
        runCatching {
            centralCardDao.getAll().first().forEach { card ->
                centralManualDao.getByCard(card.id).first().forEach { m ->
                    manualKeys.add(manualKey(m.centralCardId, m.stamp, m.amount, m.dateTime, m.purpose))
                }
            }
        }
        root.listAt("centralManuals", scope).forEach { o ->
            val entity = o.toCentralManual()
            val key = manualKey(entity.centralCardId, entity.stamp, entity.amount, entity.dateTime, entity.purpose)
            if (!manualKeys.add(key)) return@forEach
            runCatching { centralManualDao.insert(entity.copy(id = 0)) }
                .onSuccess { centralManuals++ }
                .onFailure { skipped++ }
        }

        // ── قواعد الرسائل ──

        var smsRules = 0
        root.listAt("smsRules", scope).forEach { o ->
            runCatching { smsRuleDao.insert(o.toSmsRule()) }
                .onSuccess { smsRules++ }
                .onFailure { skipped++ }
        }

        // ── الرسائل القريبة ──

        var nearMiss = 0
        root.listAt("nearMiss", scope).forEach { o ->
            runCatching { nearMissDao.insert(o.toNearMiss()) }
                .onSuccess { nearMiss++ }
                .onFailure { skipped++ }
        }

        // ── تنبيهات الرصيد ──

        var balanceAlerts = 0
        root.listAt("balanceAlerts", scope).forEach { o ->
            runCatching { balanceAlertDao.insert(o.toBalanceAlert()) }
                .onSuccess { balanceAlerts++ }
                .onFailure { skipped++ }
        }

        // ── بلاطات الرئيسية ──

        var homeTiles = 0
        root.listAt("homeTiles", scope).forEach { o ->
            runCatching { homeTileDao.insert(o.toHomeTile()) }
                .onSuccess { homeTiles++ }
                .onFailure { skipped++ }
        }

        // ── الافتتاحيات ──

        var openings = 0
        root.listAt("openings", scope).forEach { o ->
            runCatching { openingDao.upsert(o.toOpening()) }
                .onSuccess { openings++ }
                .onFailure { skipped++ }
        }

        // ── تجاهل الرسائل ──

        var smsIgnores = 0
        root.listAt("smsIgnores", scope).forEach { o ->
            runCatching { smsIgnoreDao.insert(o.toSmsIgnore()) }
                .onSuccess { smsIgnores++ }
                .onFailure { skipped++ }
        }

        // ── الإعدادات ──

        var preferences = 0
        root.optJSONObject("preferences")
            ?.takeIf { scope.includesPreferences }
            ?.let { p ->
            val themeModeRaw = p.optString("themeMode", "")
            if (themeModeRaw.isNotBlank()) {
                // الملفات الحديثة: themeMode الثلاثي (auto/light/dark أو اسم الـenum).
                runCatching { appPreferences.setThemeMode(parseThemeMode(themeModeRaw)) }
                    .onSuccess { preferences++ }
                    .onFailure { skipped++ }
            } else if (p.has("darkTheme")) {
                // توافق للخلف: الملفات القديمة فيها darkTheme فقط.
                runCatching { appPreferences.setDarkTheme(p.optBoolean("darkTheme", false)) }
                    .onSuccess { preferences++ }
                    .onFailure { skipped++ }
            }
            if (p.has("pageColors")) {
                runCatching { appPreferences.setPageColors(p.optString("pageColors", "")) }
                    .onSuccess { preferences++ }
                    .onFailure { skipped++ }
            }
        }

        // ── الصور: تُسترجَع على filesDir مع رفض أي مسار خطير ──

        var imageCount = 0
        root.optJSONObject("images")
            ?.takeIf { scope.includesImages }
            ?.let { images ->
            val names = images.keys()
            while (names.hasNext()) {
                val name = names.next()
                if (name.isEmpty() || name == "." || name == ".." ||
                    name.contains('/') || name.contains('\\') || name.contains("..")
                ) continue
                val ok = runCatching {
                    val b64 = images.optString(name, "")
                    if (b64.isEmpty()) return@runCatching false
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    if (bytes.isEmpty()) return@runCatching false
                    File(context.filesDir, name).writeBytes(bytes)
                    true
                }.getOrDefault(false)
                if (ok) imageCount++
            }
        }

        // الرسايل للعرض فقط — أندرويد يمنع كتابتها، فتُعدّ دون استرجاع
        val smsCount = if (scope.includesSms) {
            root.optJSONArray("sms")?.length() ?: 0
        } else 0

        return BackupSummary(
            timestamp = root.optLong("timestamp", 0L),
            bankCards = bankCards,
            bankMovements = bankMovements,
            visaCards = visaCards,
            installmentPlans = installmentPlans,
            salaryPosts = salaryPosts,
            schedItems = schedItems,
            requestTemplates = requestTemplates,
            requestMin = requestMin,
            transferFees = transferFees,
            adminFees = adminFees,
            centralCards = centralCards,
            centralRules = centralRules,
            centralManuals = centralManuals,
            smsRules = smsRules,
            nearMiss = nearMiss,
            balanceAlerts = balanceAlerts,
            homeTiles = homeTiles,
            openings = openings,
            smsIgnores = smsIgnores,
            preferences = preferences,
            skipped = skipped,
            imageCount = imageCount,
            smsCount = smsCount
        )
    }

    private fun manualKey(cardId: String, stamp: Long, amount: Double, dateTime: String, purpose: String): String =
        "$cardId|$stamp|$amount|$dateTime|$purpose"

    /** يقبل stored (auto/light/dark) أو أسماء الـenum (AUTO/LIGHT/DARK). */
    private fun parseThemeMode(raw: String): ThemeMode {
        val v = raw.trim().lowercase()
        return ThemeMode.values().firstOrNull { it.stored == v || it.name.lowercase() == v }
            ?: ThemeMode.AUTO
    }
}

// ─── مساعدات JSON ───

internal fun JSONArray.putAllObjects(items: List<JSONObject>): JSONArray {
    items.forEach { put(it) }
    return this
}

internal fun jsonArrayOf(items: List<JSONObject>): JSONArray = JSONArray().putAllObjects(items)

internal fun JSONObject.countArray(key: String): Int {
    val arr = optJSONArray(key)
    if (arr != null) return arr.length()
    return if (optJSONObject(key) != null) 1 else 0
}

/** يقبل المصفوفة أو الكائن المفرد في نفس المفتاح. */
internal fun JSONObject.listAt(key: String): List<JSONObject> {
    val arr = optJSONArray(key)
    if (arr != null) {
        val out = ArrayList<JSONObject>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(o)
        }
        return out
    }
    val one = optJSONObject(key)
    return if (one != null) listOf(one) else emptyList()
}

/** نسخة مراعية لنطاق الباك اب: ترجع فاضية لو الجدول خارج النطاق المختار. */
internal fun JSONObject.listAt(key: String, scope: BackupScope): List<JSONObject> =
    if (scope.includesTable(key)) listAt(key) else emptyList()

// ─── Entity → JSON ───

internal fun BankCardEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("accountNo", accountNo)
    put("accountType", accountType)
    put("message", message)
    put("balance", balance)
    put("bankId", bankId)
    put("image", image)
    put("periodStart", periodStart)
    put("periodBalance", periodBalance)
}

internal fun BankMovementEntity.toJson(): JSONObject = JSONObject().apply {
    put("movementId", movementId)
    put("cardId", cardId)
    put("amount", amount)
    put("account", account)
    put("type", type)
    put("dateTime", dateTime)
    put("stamp", stamp)
    put("purpose", purpose)
}

internal fun VisaCardEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("accountNo", accountNo)
    put("accountType", accountType)
    put("message", message)
    put("balance", balance)
    put("bankId", bankId)
    put("image", image)
    put("periodStart", periodStart)
    put("periodBalance", periodBalance)
}

internal fun InstallmentPlanEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("cardId", cardId)
    put("name", name)
    put("accountNo", accountNo)
    put("amount", amount)
    put("count", count)
    put("firstDate", firstDate)
    put("dueDay", dueDay)
    put("kind", kind)
    put("rate", rate)
    put("posted", posted)
    put("dueMode", dueMode)
}

internal fun SalaryPostEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("amount", amount)
    put("dateTime", dateTime)
}

internal fun SchedItemEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("text", text)
    put("mode", mode)
    put("dt", dt)
    put("repeat", repeat)
    put("enabled", enabled)
}

internal fun RequestTemplateEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("text", text)
}

internal fun RequestMinEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("threshold", threshold)
    put("dismissed", dismissed)
    put("hasDismissed", hasDismissed)
    put("snoozedUntil", snoozedUntil)
}

internal fun TransferFeeEntity.toJson(): JSONObject = JSONObject().apply {
    put("bankId", bankId)
    put("targetKey", targetKey)
    put("mode", mode)
    put("value", value)
}

internal fun AdminFeeEntity.toJson(): JSONObject = JSONObject().apply {
    put("cardId", cardId)
    put("amount", amount)
    put("mode", mode)
    put("history", history)
}

internal fun CentralCardEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
}

internal fun CentralRuleEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("centralCardId", centralCardId)
    put("text", text)
    put("kind", kind)
}

internal fun CentralManualEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("centralCardId", centralCardId)
    put("amount", amount)
    put("dateTime", dateTime)
    put("stamp", stamp)
    put("purpose", purpose)
}

internal fun SmsRuleEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("cardId", cardId)
    put("text", text)
    put("kind", kind)
    put("created", created)
}

internal fun NearMissEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("scope", scope)
    put("ruleId", ruleId)
    put("body", body)
    put("stamp", stamp)
}

internal fun BalanceAlertEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("bank", bank)
    put("account", account)
    put("amount", amount)
}

internal fun HomeTileEntity.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("type", type)
    put("title", title)
    put("refId", refId)
    put("iconPath", iconPath)
    put("iconRes", iconRes)
    put("position", position)
    put("locked", locked)
}

internal fun OpeningEntity.toJson(): JSONObject = JSONObject().apply {
    put("scope", scope)
    put("start", start)
    put("balance", balance)
}

internal fun SmsIgnoreEntity.toJson(): JSONObject = JSONObject().apply {
    put("key", key)
    put("stamp", stamp)
}

// ─── JSON → Entity ───

internal fun JSONObject.toBankCard(): BankCardEntity = BankCardEntity(
    id = optString("id", ""),
    name = optString("name", ""),
    accountNo = optString("accountNo", ""),
    accountType = optString("accountType", "حساب Debit"),
    message = optString("message", ""),
    balance = optDouble("balance", 0.0),
    bankId = optString("bankId", ""),
    image = optString("image", ""),
    periodStart = optLong("periodStart", 0L),
    periodBalance = optDouble("periodBalance", 0.0)
)

internal fun JSONObject.toBankMovement(): BankMovementEntity = BankMovementEntity(
    movementId = optLong("movementId", 0L),
    cardId = optString("cardId", ""),
    amount = optDouble("amount", 0.0),
    account = optString("account", ""),
    type = optString("type", "يدوي"),
    dateTime = optString("dateTime", ""),
    stamp = optLong("stamp", 0L),
    purpose = optString("purpose", "")
)

internal fun JSONObject.toVisaCard(): VisaCardEntity = VisaCardEntity(
    id = optString("id", ""),
    name = optString("name", ""),
    accountNo = optString("accountNo", ""),
    accountType = optString("accountType", "Visa"),
    message = optString("message", ""),
    balance = optDouble("balance", 0.0),
    bankId = optString("bankId", ""),
    image = optString("image", ""),
    periodStart = optLong("periodStart", 0L),
    periodBalance = optDouble("periodBalance", 0.0)
)

internal fun JSONObject.toInstallmentPlan(): InstallmentPlanEntity = InstallmentPlanEntity(
    id = optString("id", ""),
    cardId = optString("cardId", ""),
    name = optString("name", ""),
    accountNo = optString("accountNo", ""),
    amount = optDouble("amount", 0.0),
    count = optInt("count", 1),
    firstDate = optString("firstDate", ""),
    dueDay = optInt("dueDay", 1),
    kind = optString("kind", "ثابت"),
    rate = optDouble("rate", 0.0),
    posted = optInt("posted", 0),
    dueMode = optString("dueMode", "ثابت")
)

internal fun JSONObject.toSalaryPost(): SalaryPostEntity = SalaryPostEntity(
    id = optLong("id", 0L),
    amount = optDouble("amount", 0.0),
    dateTime = optString("dateTime", "")
)

internal fun JSONObject.toSchedItem(): SchedItemEntity = SchedItemEntity(
    id = optString("id", ""),
    text = optString("text", ""),
    mode = optInt("mode", 0),
    dt = optString("dt", ""),
    repeat = optBoolean("repeat", false),
    enabled = optBoolean("enabled", true)
)

internal fun JSONObject.toRequestTemplate(): RequestTemplateEntity = RequestTemplateEntity(
    id = optLong("id", 0L),
    text = optString("text", "")
)

internal fun JSONObject.toRequestMin(): RequestMinEntity = RequestMinEntity(
    id = optInt("id", 1),
    threshold = optDouble("threshold", 0.0),
    dismissed = optDouble("dismissed", 0.0),
    hasDismissed = optBoolean("hasDismissed", false),
    snoozedUntil = optLong("snoozedUntil", 0L)
)

internal fun JSONObject.toTransferFee(): TransferFeeEntity = TransferFeeEntity(
    bankId = optString("bankId", ""),
    targetKey = optString("targetKey", ""),
    mode = optInt("mode", 0),
    value = optDouble("value", 0.0)
)

internal fun JSONObject.toAdminFee(): AdminFeeEntity = AdminFeeEntity(
    cardId = optString("cardId", ""),
    amount = optDouble("amount", 0.0),
    mode = optInt("mode", 0),
    history = optString("history", "")
)

internal fun JSONObject.toCentralCard(): CentralCardEntity = CentralCardEntity(
    id = optString("id", ""),
    name = optString("name", "")
)

internal fun JSONObject.toCentralRule(): CentralRuleEntity = CentralRuleEntity(
    id = optString("id", ""),
    centralCardId = optString("centralCardId", ""),
    text = optString("text", ""),
    kind = optString("kind", "خصم")
)

internal fun JSONObject.toCentralManual(): CentralManualEntity = CentralManualEntity(
    id = optLong("id", 0L),
    centralCardId = optString("centralCardId", ""),
    amount = optDouble("amount", 0.0),
    dateTime = optString("dateTime", ""),
    stamp = optLong("stamp", 0L),
    purpose = optString("purpose", "")
)

internal fun JSONObject.toSmsRule(): SmsRuleEntity = SmsRuleEntity(
    id = optString("id", ""),
    cardId = optString("cardId", ""),
    text = optString("text", ""),
    kind = optString("kind", "خصم"),
    created = optLong("created", 0L)
)

internal fun JSONObject.toNearMiss(): NearMissEntity = NearMissEntity(
    id = optString("id", ""),
    scope = optString("scope", ""),
    ruleId = optString("ruleId", ""),
    body = optString("body", ""),
    stamp = optLong("stamp", 0L)
)

internal fun JSONObject.toBalanceAlert(): BalanceAlertEntity = BalanceAlertEntity(
    id = optString("id", ""),
    bank = optString("bank", ""),
    account = optString("account", ""),
    amount = optDouble("amount", 0.0)
)

internal fun JSONObject.toHomeTile(): HomeTileEntity = HomeTileEntity(
    id = optString("id", ""),
    type = optInt("type", 0),
    title = optString("title", ""),
    refId = optString("refId", ""),
    iconPath = optString("iconPath", ""),
    iconRes = optInt("iconRes", 0),
    position = optInt("position", 0),
    locked = optBoolean("locked", false)
)

internal fun JSONObject.toOpening(): OpeningEntity = OpeningEntity(
    scope = optString("scope", ""),
    start = optLong("start", 0L),
    balance = optDouble("balance", 0.0)
)

internal fun JSONObject.toSmsIgnore(): SmsIgnoreEntity = SmsIgnoreEntity(
    key = optString("key", ""),
    stamp = optLong("stamp", 0L)
)
