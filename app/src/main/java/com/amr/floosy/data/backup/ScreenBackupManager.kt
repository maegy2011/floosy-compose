package com.amr.floosy.data.backup

import android.content.Context
import android.os.Environment
import com.amr.floosy.data.local.dao.AdminFeeDao
import com.amr.floosy.data.local.dao.BalanceAlertDao
import com.amr.floosy.data.local.dao.BankCardDao
import com.amr.floosy.data.local.dao.BankMovementDao
import com.amr.floosy.data.local.dao.CentralCardDao
import com.amr.floosy.data.local.dao.CentralManualDao
import com.amr.floosy.data.local.dao.CentralRuleDao
import com.amr.floosy.data.local.dao.HomeTileDao
import com.amr.floosy.data.local.dao.OpeningDao
import com.amr.floosy.data.local.dao.RequestMinDao
import com.amr.floosy.data.local.dao.RequestTemplateDao
import com.amr.floosy.data.local.dao.SchedItemDao
import com.amr.floosy.data.local.dao.SmsRuleDao
import com.amr.floosy.data.local.dao.TransferFeeDao
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/**
 * نسخة احتياطية مستقلة لكل صفحة/أيقونة (نظير BackupScopeIo + BackupCardUi القديمين):
 * تصدير واستيراد واستعراض في ملف JSON باسم النطاق — بيانات الصفحة بس.
 */
@Singleton
class ScreenBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bankCardDao: BankCardDao,
    private val bankMovementDao: BankMovementDao,
    private val adminFeeDao: AdminFeeDao,
    private val transferFeeDao: TransferFeeDao,
    private val balanceAlertDao: BalanceAlertDao,
    private val smsRuleDao: SmsRuleDao,
    private val centralCardDao: CentralCardDao,
    private val centralRuleDao: CentralRuleDao,
    private val centralManualDao: CentralManualDao,
    private val requestTemplateDao: RequestTemplateDao,
    private val requestMinDao: RequestMinDao,
    private val schedItemDao: SchedItemDao,
    private val openingDao: OpeningDao,
    private val homeTileDao: HomeTileDao
) {

    /** نطاق صفحة واحدة — bankId غير فارغ لصفحات البنوك. */
    data class Scope(val id: String, val title: String, val bankId: String? = null)

    companion object {
        /** نطاق من مفتاح صفحة إعدادات الصفحة (نظير BackupScope.of). */
        fun scopeOf(pageKey: String, title: String, bankIds: List<String> = emptyList()): Scope? {
            val k = pageKey.trim()
            if (k.isEmpty()) return null
            return when {
                k == "central" -> Scope("central", "البنك المركزي")
                k == "request" -> Scope("request", "ريكوست")
                k == "home" || k == "settings" || k == "bank_cards" || k == "visa_cards" ||
                    k == "installments" || k == "salary" || k == "sms" || k == "page_colors" -> null
                else -> Scope(k, title.ifBlank { "بنك" }, bankId = k)
            }
        }
    }

    private fun prefs() = context.getSharedPreferences("floosy_ui", Context.MODE_PRIVATE)

    private fun dirFor(scope: Scope): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: context.filesDir
        val dir = File(File(base, "floosy"), scope.id)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun lastPath(scope: Scope): String =
        prefs().getString("last_backup_" + scope.id, "لا يوجد باك اب بعد").orEmpty()

    fun newest(scope: Scope): File? {
        val fs = dirFor(scope).listFiles() ?: return null
        var best: File? = null
        for (f in fs) {
            if (!f.name.endsWith(".json")) continue
            if (best == null || f.name > best!!.name) best = f
        }
        return best
    }

    // ─── التصدير ───

    suspend fun export(scope: Scope): String {
        val root = collect(scope)
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date())
        val out = File(dirFor(scope), scope.id + "-backup-" + stamp + ".json")
        val tmp = File(dirFor(scope), out.name + ".tmp")
        tmp.writeText(root.toString(), Charsets.UTF_8)
        if (!tmp.renameTo(out)) throw IllegalStateException("تعذر حفظ الباك أب")
        prefs().edit().putString("last_backup_" + scope.id, out.absolutePath).apply()
        return out.absolutePath
    }

    private suspend fun collect(scope: Scope): JSONObject {
        val root = JSONObject()
        root.put("app", "floosy")
        root.put("v", 1)
        root.put("scope", scope.id)
        root.put("time", System.currentTimeMillis())

        val bankId = scope.bankId
        if (bankId != null) {
            val cards = bankCardDao.getByBank(bankId).first()
            root.put("cards", jsonArrayOf(cards.map { it.toJson() }))
            val cardIds = cards.map { it.id }.toSet()
            val moves = ArrayList<JSONObject>()
            val fees = ArrayList<JSONObject>()
            for (c in cards) {
                bankMovementDao.getByCard(c.id).first().forEach { moves.add(it.toJson()) }
                adminFeeDao.get(c.id)?.let { fees.add(it.toJson()) }
            }
            root.put("bankMovements", jsonArrayOf(moves))
            root.put("adminFees", jsonArrayOf(fees))
            root.put("transferFees", jsonArrayOf(
                transferFeeDao.getByBank(bankId).first().map { it.toJson() }
            ))
            root.put("balanceAlerts", jsonArrayOf(
                balanceAlertDao.getAll().first()
                    .filter { it.bank == bankId || it.account in cardIds }
                    .map { it.toJson() }
            ))
            root.put("smsRules", jsonArrayOf(
                smsRuleDao.getAll().first()
                    .filter { it.cardId in cardIds || it.cardId == bankId }
                    .map { it.toJson() }
            ))
        }

        if (scope.id == "central") {
            val cards = centralCardDao.getAll().first()
            root.put("centralCards", jsonArrayOf(cards.map { it.toJson() }))
            val rules = ArrayList<JSONObject>()
            val manuals = ArrayList<JSONObject>()
            for (c in cards) {
                centralRuleDao.getByCard(c.id).first().forEach { rules.add(it.toJson()) }
                centralManualDao.getByCard(c.id).first().forEach { manuals.add(it.toJson()) }
            }
            root.put("centralRules", jsonArrayOf(rules))
            root.put("centralManuals", jsonArrayOf(manuals))
        }

        if (scope.id == "request") {
            root.put("requestTemplates", jsonArrayOf(
                requestTemplateDao.getAll().first().map { it.toJson() }
            ))
            requestMinDao.getOnce()?.let { root.put("requestMin", it.toJson()) }
            root.put("schedItems", jsonArrayOf(
                schedItemDao.getAll().first().map { it.toJson() }
            ))
        }

        openingDao.getOnce(scope.id)?.let { root.put("opening", it.toJson()) }
        homeTileDao.getAllOnce()
            .firstOrNull { it.id == scope.id || it.refId == scope.id }
            ?.let { root.put("tile", it.toJson()) }
        return root
    }

    // ─── الاستعراض ───

    /** ملخص قصير لمحتوى ملف نسخة نطاق (للعرض في نافذة «استعراض»). */
    fun describe(file: File): String {
        return try {
            if (file.length() > 20L * 1024 * 1024) return "الملف كبير جدًا"
            val o = JSONObject(file.readText(Charsets.UTF_8))
            val sb = StringBuilder()
            sb.append("الملف: ").append(file.name)
            o.optJSONArray("cards")?.let { sb.append("\nكروت: ").append(it.length()) }
            o.optJSONArray("bankMovements")?.let { sb.append("\nحركات: ").append(it.length()) }
            o.optJSONArray("smsRules")?.let { sb.append("\nقواعد رسائل: ").append(it.length()) }
            o.optJSONArray("balanceAlerts")?.let { sb.append("\nتنبيهات أرصدة: ").append(it.length()) }
            o.optJSONArray("centralCards")?.let { sb.append("\nكروت السنترال: ").append(it.length()) }
            o.optJSONArray("centralRules")?.let { sb.append("\nقواعد السنترال: ").append(it.length()) }
            o.optJSONArray("centralManuals")?.let { sb.append("\nقيود السنترال: ").append(it.length()) }
            o.optJSONArray("requestTemplates")?.let { sb.append("\nقوالب ريكوست: ").append(it.length()) }
            o.optJSONArray("schedItems")?.let { sb.append("\nتنبيهات مجدولة: ").append(it.length()) }
            o.optJSONObject("opening")?.let { sb.append("\nالرصيد الافتتاحي: ").append(it.optDouble("balance", 0.0)) }
            o.optJSONObject("tile")?.let { sb.append("\nالبلاطة: ").append(it.optString("title", "")) }
            sb.toString()
        } catch (e: Exception) {
            "تعذر القراءة: " + e.message
        }
    }

    // ─── الاستيراد ───

    suspend fun restore(scope: Scope, json: String): String {
        val root = JSONObject(json)
        val savedScope = root.optString("scope", "")
        if (savedScope.isEmpty() || savedScope != scope.id) {
            throw IllegalArgumentException("backup scope mismatch")
        }

        var cardsCount = 0
        var movesCount = 0
        var misc = 0

        val bankId = scope.bankId
        if (bankId != null) {
            // حذف كروت النطاق الحالية وحركاتها قبل الاسترجاع
            val old = bankCardDao.getByBank(bankId).first()
            for (c in old) {
                bankMovementDao.deleteByCard(c.id)
                bankCardDao.delete(c)
            }
            root.listAt("cards").forEach { o ->
                runCatching { bankCardDao.insert(o.toBankCard().copy(bankId = bankId)) }
                    .onSuccess { cardsCount++ }
            }
            root.listAt("bankMovements").forEach { o ->
                runCatching { bankMovementDao.insert(o.toBankMovement().copy(movementId = 0)) }
                    .onSuccess { movesCount++ }
            }
            root.listAt("adminFees").forEach { o ->
                runCatching { adminFeeDao.upsert(o.toAdminFee()) }
                    .onSuccess { misc++ }
            }
            root.listAt("transferFees").forEach { o ->
                runCatching { transferFeeDao.upsert(o.toTransferFee()) }
                    .onSuccess { misc++ }
            }
            root.listAt("smsRules").forEach { o ->
                runCatching { smsRuleDao.insert(o.toSmsRule()) }
                    .onSuccess { misc++ }
            }
            root.listAt("balanceAlerts").forEach { o ->
                runCatching { balanceAlertDao.insert(o.toBalanceAlert()) }
                    .onSuccess { misc++ }
            }
        }

        if (scope.id == "central") {
            val old = centralCardDao.getAll().first()
            for (c in old) {
                centralRuleDao.getByCard(c.id).first().forEach { centralRuleDao.deleteById(it.id) }
                centralManualDao.getByCard(c.id).first().forEach { centralManualDao.deleteById(it.id) }
                centralCardDao.deleteById(c.id)
            }
            root.listAt("centralCards").forEach { o ->
                runCatching { centralCardDao.insert(o.toCentralCard()) }
                    .onSuccess { cardsCount++ }
            }
            root.listAt("centralRules").forEach { o ->
                runCatching { centralRuleDao.insert(o.toCentralRule()) }
                    .onSuccess { misc++ }
            }
            root.listAt("centralManuals").forEach { o ->
                runCatching { centralManualDao.insert(o.toCentralManual().copy(id = 0)) }
                    .onSuccess { misc++ }
            }
        }

        if (scope.id == "request") {
            val oldT = requestTemplateDao.getAll().first()
            for (t in oldT) requestTemplateDao.deleteById(t.id)
            val oldS = schedItemDao.getAll().first()
            for (s in oldS) schedItemDao.deleteById(s.id)
            root.listAt("requestTemplates").forEach { o ->
                runCatching { requestTemplateDao.insert(o.toRequestTemplate().copy(id = 0)) }
                    .onSuccess { misc++ }
            }
            root.optJSONObject("requestMin")?.let { o ->
                runCatching { requestMinDao.upsert(o.toRequestMin().copy(id = 1)) }.onSuccess { misc++ }
            }
            root.listAt("schedItems").forEach { o ->
                runCatching { schedItemDao.insert(o.toSchedItem()) }
                    .onSuccess { misc++ }
            }
        }

        root.optJSONObject("opening")?.let { o ->
            runCatching { openingDao.upsert(o.toOpening().copy(scope = scope.id)) }
                .onSuccess { misc++ }
        }
        root.optJSONObject("tile")?.let { o ->
            val tile = o.toHomeTile()
            val existing = homeTileDao.getAllOnce().firstOrNull { it.id == tile.id }
            runCatching {
                if (existing == null) homeTileDao.insert(tile) else homeTileDao.update(tile)
            }.onSuccess { misc++ }
        }

        return "تم استرجاع $cardsCount كارت و$movesCount حركة و$misc عنصر"
    }
}
