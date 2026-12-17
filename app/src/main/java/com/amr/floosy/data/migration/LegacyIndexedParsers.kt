package com.amr.floosy.data.migration

import com.amr.floosy.domain.model.AdminFee
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.BankMovement
import com.amr.floosy.domain.model.CardText
import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.HomeTile
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.domain.model.InstallmentPosted
import com.amr.floosy.domain.model.OpMode
import com.amr.floosy.domain.model.OpMonth
import com.amr.floosy.domain.model.Opening
import com.amr.floosy.domain.model.RequestMin
import com.amr.floosy.domain.model.SalaryNote
import com.amr.floosy.domain.model.SalaryPost
import com.amr.floosy.domain.model.TransferFee
import com.amr.floosy.domain.repository.BankTile
import com.amr.floosy.domain.repository.BankTileAccount
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * محلّلات نقية (JVM) لصيغ SharedPreferences المفهرسة القديمة:
 * n / id_i / name_i / bal_i (Long bits للـ double) ...
 *
 * كل الدوال تستقبل خريطة [SharedPreferences.all] بدل Android SharedPreferences
 * حتى تعمل على JVM في الاختبارات، ولا ترمي استثناءً أبدًا.
 */
object LegacyIndexedParsers {

    // ─── أدوات قراءة الخريطة ───

    private fun Map<String, Any?>.str(key: String, def: String = ""): String {
        val v = this[key]
        return if (v is String) v else def
    }

    private fun Map<String, Any?>.int(key: String, def: Int = 0): Int = when (val v = this[key]) {
        is Int -> v
        is Long -> v.toInt()
        is String -> v.toIntOrNull() ?: def
        else -> def
    }

    private fun Map<String, Any?>.long(key: String, def: Long = 0L): Long = when (val v = this[key]) {
        is Long -> v
        is Int -> v.toLong()
        is String -> v.toLongOrNull() ?: def
        else -> def
    }

    private fun Map<String, Any?>.bool(key: String, def: Boolean = false): Boolean = when (val v = this[key]) {
        is Boolean -> v
        is String -> v.equals("true", ignoreCase = true)
        else -> def
    }

    /** فكّ الـ double المخزّن كـ Long bits (Double.doubleToLongBits) مع افتراضي 0.0. */
    private fun Map<String, Any?>.doubleBits(key: String): Double = when (val v = this[key]) {
        is Long -> java.lang.Double.longBitsToDouble(v)
        is Int -> java.lang.Double.longBitsToDouble(v.toLong())
        else -> 0.0
    }

    // ─── bank_cards ───

    fun parseBankCards(map: Map<String, Any?>): List<BankCard> {
        val out = ArrayList<BankCard>()
        try {
            val n = map.int("n", 0)
            for (i in 0 until n) {
                val id = map.str("id_$i")
                if (id.isEmpty()) continue
                out.add(
                    BankCard(
                        id = id,
                        name = map.str("name_$i"),
                        accountNo = map.str("acc_$i"),
                        accountType = map.str("type_$i", "حساب Debit"),
                        message = map.str("msg_$i"),
                        balance = map.doubleBits("bal_$i"),
                        bankId = map.str("bk_$i"),
                        image = map.str("im_$i"),
                        periodStart = map.long("ps_$i"),
                        periodBalance = map.doubleBits("pb_$i")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── mov_<cardId> ───

    fun parseBankMovements(map: Map<String, Any?>, cardId: String): List<BankMovement> {
        val out = ArrayList<BankMovement>()
        try {
            val n = map.int("n", 0)
            for (i in 0 until n) {
                out.add(
                    BankMovement(
                        movementId = 0L,
                        cardId = cardId,
                        amount = map.doubleBits("a_$i"),
                        account = map.str("ac_$i"),
                        type = map.str("t_$i", "يدوي"),
                        dateTime = map.str("d_$i"),
                        stamp = map.long("s_$i"),
                        purpose = map.str("pu_$i")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── ins_<owner> ───

    fun parseInstallmentPlans(map: Map<String, Any?>, cardId: String): List<InstallmentPlan> {
        val out = ArrayList<InstallmentPlan>()
        try {
            val n = map.int("n", 0)
            for (i in 0 until n) {
                val id = map.str("id_$i")
                if (id.isEmpty()) continue
                out.add(
                    InstallmentPlan(
                        id = id,
                        cardId = cardId,
                        name = map.str("nm_$i"),
                        accountNo = map.str("ac_$i"),
                        amount = map.doubleBits("am_$i"),
                        count = map.int("c_$i", 1),
                        firstDate = map.str("fd_$i"),
                        dueDay = map.int("dd_$i", 1),
                        kind = map.str("k_$i", "ثابت"),
                        rate = map.doubleBits("r_$i"),
                        posted = map.int("p_$i", 0),
                        dueMode = map.str("dm_$i", "ثابت")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── insp_<owner> ───

    fun parseInstallmentPosted(map: Map<String, Any?>, cardId: String): List<InstallmentPosted> {
        val out = ArrayList<InstallmentPosted>()
        try {
            val n = map.int("n", 0)
            val seqByPlan = HashMap<String, Int>()
            for (i in 0 until n) {
                val pid = map.str("pid_$i")
                if (pid.isEmpty()) continue
                val seq = (seqByPlan[pid] ?: 0) + 1
                seqByPlan[pid] = seq
                out.add(
                    InstallmentPosted(
                        id = "$pid#$seq",
                        planId = pid,
                        cardId = cardId,
                        seq = seq,
                        amount = map.doubleBits("am_$i"),
                        dateTime = map.str("dt_$i"),
                        stamp = map.long("st_$i")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── cnsal_main ───

    fun parseSalaryPosts(map: Map<String, Any?>): List<SalaryPost> {
        val out = ArrayList<SalaryPost>()
        try {
            val n = map.int("n", 0)
            for (i in 0 until n) {
                val amount = map.doubleBits("a_$i")
                val dt = map.str("d_$i")
                if (dt.isEmpty() && amount == 0.0) continue
                out.add(SalaryPost(id = 0L, amount = amount, dateTime = dt))
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── cnmn_<id> ───

    fun parseCentralManuals(map: Map<String, Any?>, centralCardId: String): List<CentralManual> {
        val out = ArrayList<CentralManual>()
        try {
            val n = map.int("n", 0)
            for (i in 0 until n) {
                val dt = normalizeLegacyManualDate(map.str("d_$i"))
                out.add(
                    CentralManual(
                        id = 0L,
                        centralCardId = centralCardId,
                        amount = map.doubleBits("a_$i"),
                        dateTime = dt,
                        stamp = map.long("s_$i"),
                        purpose = map.str("p_$i")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    /** التاريخ القديم dd-MM-yyyy يُعاد تنسيقه yyyy-MM-dd HH:mm مثل CentralStore.loadMan. */
    private fun normalizeLegacyManualDate(raw: String): String {
        if (!Regex("^\\d{2}-\\d{2}-\\d{4}.*").matches(raw)) return raw
        val t = parseAnyDate(raw)
        if (t <= 0L) return raw
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(t)
    }

    // ─── cncy_<id> ───

    /** دورة المركزي القديمة cncy_<id>: مفتاح "cy" (میلي ثانية). لا يوجد لها كيان Kotlin حاليًا. */
    fun parseCentralCycle(map: Map<String, Any?>): Long? {
        return if (map.containsKey("cy")) map.long("cy", 0L) else null
    }

    // ─── trf_<cardId> ───

    fun parseTransferFees(map: Map<String, Any?>, cardId: String): List<TransferFee> {
        val out = ArrayList<TransferFee>()
        try {
            val ruleIds = LinkedHashSet<String>()
            for (k in map.keys) {
                if (k.startsWith("m_")) ruleIds.add(k.removePrefix("m_"))
                else if (k.startsWith("v_")) ruleIds.add(k.removePrefix("v_"))
            }
            for (ruleId in ruleIds) {
                if (ruleId.isEmpty()) continue
                out.add(
                    TransferFee(
                        bankId = cardId,
                        targetKey = ruleId,
                        mode = map.int("m_$ruleId", 0),
                        value = map.doubleBits("v_$ruleId")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── adm_<cardId> ───

    fun parseAdminFee(map: Map<String, Any?>, cardId: String): AdminFee? {
        return try {
            if (!map.containsKey("amt") && !map.containsKey("mode") && !map.containsKey("hist")) return null
            AdminFee(
                cardId = cardId,
                amount = map.doubleBits("amt"),
                mode = map.int("mode", 0),
                history = map.str("hist")
            )
        } catch (_: Exception) {
            null
        }
    }

    // ─── op_<scope> / central_range / po_<cardId> ───

    fun parseOpening(map: Map<String, Any?>, scope: String): Opening? {
        return try {
            val start = map.long("start", 0L)
            val hasOpen = map.containsKey("open")
            if (start <= 0L && !hasOpen) return null
            Opening(scope = scope, start = start, balance = map.doubleBits("open"))
        } catch (_: Exception) {
            null
        }
    }

    // ─── opmode_<bank> ───

    fun parseOpModes(map: Map<String, Any?>, bank: String): List<OpMode> {
        val out = ArrayList<OpMode>()
        try {
            for ((opKey, raw) in map) {
                if (opKey.isEmpty()) continue
                val mode = when (raw) {
                    is Int -> raw
                    is Long -> raw.toInt()
                    else -> continue
                }
                out.add(
                    OpMode(
                        id = "$bank|$opKey",
                        bank = bank,
                        opKey = opKey,
                        mode = mode
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── opmonth_<cardId> ───

    fun parseOpMonths(map: Map<String, Any?>, cardId: String): List<OpMonth> {
        val out = ArrayList<OpMonth>()
        try {
            for ((opKey, raw) in map) {
                if (opKey.isEmpty()) continue
                val month = (raw as? String)?.trim().orEmpty()
                if (month.isEmpty()) continue
                out.add(
                    OpMonth(
                        id = "$cardId|$opKey",
                        cardId = cardId,
                        opKey = opKey,
                        month = month
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── home_grid ───

    fun parseHomeTiles(map: Map<String, Any?>): List<HomeTile> {
        val out = ArrayList<HomeTile>()
        try {
            val n = map.int("n", 0)
            for (i in 0 until n) {
                val id = map.str("id_$i")
                if (id.isEmpty()) continue
                out.add(
                    HomeTile(
                        id = id,
                        type = map.int("type_$i", 2),
                        title = map.str("title_$i"),
                        refId = map.str("ref_$i"),
                        iconPath = "",
                        iconRes = 0,
                        position = i,
                        locked = map.bool("lock_$i", false)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── bank_tiles ───

    fun parseBankTiles(map: Map<String, Any?>): List<BankTile> {
        val out = ArrayList<BankTile>()
        try {
            val n = map.int("n", 0)
            for (i in 0 until n) {
                val id = map.str("id_$i")
                if (id.isEmpty()) continue
                val name = map.str("nm_$i")
                val account4 = map.str("ac_$i")
                val iconPath = map.str("ic_$i")
                val cardPath = map.str("cd_$i")
                val cards = map.str("cds_$i")
                    .split('|')
                    .filter { it.isNotEmpty() }
                val accounts = parseBankTileAccounts(map.str("pa_$i")).toMutableList()
                if (accounts.isEmpty() && (account4.isNotEmpty() || cards.isNotEmpty())) {
                    val firstPath = cards.firstOrNull() ?: ""
                    accounts.add(BankTileAccount(account4, firstPath))
                    for (q in 1 until cards.size) {
                        accounts.add(BankTileAccount("", cards[q]))
                    }
                }
                out.add(
                    BankTile(
                        id = id,
                        name = name,
                        iconPath = iconPath,
                        account4 = account4,
                        cardPath = cardPath,
                        cards = cards,
                        accounts = accounts
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    private val ACCT_JSON_REGEX =
        Regex("\"n\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"\\s*,\\s*\"p\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")

    private fun parseBankTileAccounts(raw: String): List<BankTileAccount> {
        if (raw.isEmpty()) return emptyList()
        val out = ArrayList<BankTileAccount>()
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) {
            for (m in ACCT_JSON_REGEX.findAll(trimmed)) {
                out.add(
                    BankTileAccount(
                        accountNo = m.groupValues[1].replace("\\\"", "\"").replace("\\\\", "\\"),
                        imagePath = m.groupValues[2].replace("\\\"", "\"").replace("\\\\", "\\")
                    )
                )
            }
            if (out.isNotEmpty()) return out
        }
        // الصيغة القديمة: no|path||no2|path2
        for (part in raw.split("||")) {
            if (part.isEmpty()) continue
            val k = part.indexOf('|')
            if (k < 0) out.add(BankTileAccount(part, ""))
            else out.add(BankTileAccount(part.substring(0, k), part.substring(k + 1)))
        }
        return out
    }

    // ─── page_colors_v1 ───

    /** hd_<page> → hex → JSON بنفس صيغة AppPreferences.pageColors. */
    fun parsePageColorsJson(map: Map<String, Any?>): String {
        try {
            val entries = ArrayList<Pair<String, String>>()
            for ((k, v) in map) {
                if (!k.startsWith("hd_")) continue
                val page = k.removePrefix("hd_")
                val hex = (v as? String)?.trim().orEmpty()
                if (page.isEmpty() || hex.isEmpty()) continue
                entries.add(page to hex)
            }
            if (entries.isEmpty()) return ""
            entries.sortBy { it.first }
            val body = entries.joinToString(",") { (p, h) ->
                "\"${escapeJson(p)}\":\"${escapeJson(h)}\""
            }
            return "{$body}"
        } catch (_: Exception) {
            return ""
        }
    }

    private fun escapeJson(s: String): String =
        s.replace("\\", "\\\\").replace("\"", "\\\"")

    // ─── card_texts ───

    /** b_<path> → نص الرصيد؛ المعرّف في الجدول الحديث هو المسار نفسه. */
    fun parseCardTexts(map: Map<String, Any?>): List<CardText> {
        val out = ArrayList<CardText>()
        try {
            for ((k, v) in map) {
                if (!k.startsWith("b_")) continue
                val path = k.removePrefix("b_")
                if (path.isEmpty()) continue
                val balance = (v as? String)?.trim()?.toDoubleOrNull() ?: continue
                out.add(CardText(id = path, bank = "", account4 = "", balance = balance))
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── req_min ───

    fun parseRequestMin(map: Map<String, Any?>): RequestMin? {
        return try {
            if (!map.containsKey("th") && !map.containsKey("dis") && !map.containsKey("snoozedUntil")) return null
            RequestMin(
                threshold = map.doubleBits("th"),
                dismissed = map.doubleBits("dis"),
                hasDismissed = map.containsKey("dis"),
                snoozedUntil = map.long("snoozedUntil", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    // ─── central_one ───

    data class CentralSalaryRow(
        val year: Int,
        val monthIndex: Int,
        val date: String,
        val amount: String,
        val note: String
    )

    private val CENTRAL_ROW_REGEX = Regex("^([dan])_(\\d{4})_(\\d{1,2})$")

    fun parseCentralSalaryRows(map: Map<String, Any?>): List<CentralSalaryRow> {
        val rows = HashMap<Pair<Int, Int>, Array<String>>()
        try {
            for ((k, v) in map) {
                val m = CENTRAL_ROW_REGEX.matchEntire(k) ?: continue
                val year = m.groupValues[2].toIntOrNull() ?: continue
                val idx = m.groupValues[3].toIntOrNull() ?: continue
                if (idx !in 0..11) continue
                val key = year to idx
                val arr = rows.getOrPut(key) { arrayOf("", "", "") }
                val s = v as? String ?: continue
                when (m.groupValues[1]) {
                    "d" -> arr[0] = s
                    "a" -> arr[1] = s
                    "n" -> arr[2] = s
                }
            }
        } catch (_: Exception) {
        }
        val out = ArrayList<CentralSalaryRow>()
        for ((key, arr) in rows) {
            out.add(CentralSalaryRow(key.first, key.second, arr[0], arr[1], arr[2]))
        }
        out.sortWith(compareBy({ it.year }, { it.monthIndex }))
        return out
    }

    /** ملاحظات أشهر الجدول → SalaryNote بمفتاح yyyy-MM وشهر بصفر-الأساس. */
    fun parseCentralSalaryNotes(map: Map<String, Any?>): List<SalaryNote> {
        val out = ArrayList<SalaryNote>()
        for (row in parseCentralSalaryRows(map)) {
            if (row.note.isBlank()) continue
            val key = String.format(Locale.US, "%04d-%02d", row.year, row.monthIndex + 1)
            out.add(
                SalaryNote(
                    key = key,
                    year = row.year,
                    month = row.monthIndex,
                    note = row.note.trim()
                )
            )
        }
        return out
    }

    /** صفوف جدول المرتب المكتملة (تاريخ ومبلغ) → SalaryPost بتاريخ موحّد yyyy-MM-dd HH:mm. */
    fun parseCentralSalaryPosts(map: Map<String, Any?>): List<SalaryPost> {
        val out = ArrayList<SalaryPost>()
        for (row in parseCentralSalaryRows(map)) {
            val amount = row.amount.trim().toDoubleOrNull() ?: continue
            val dt = normalizeCentralSalaryDate(row.date, row.year, row.monthIndex) ?: continue
            out.add(SalaryPost(id = 0L, amount = amount, dateTime = dt))
        }
        return out
    }

    private fun normalizeCentralSalaryDate(raw: String, year: Int, monthIndex: Int): String? {
        val s = raw.trim().replace('/', '-')
        if (s.isEmpty()) return null
        val parts = s.split(' ')
        val dateParts = parts[0].split('-').map { it.trim() }
        val day = dateParts.getOrNull(0)?.toIntOrNull() ?: return null
        val month = dateParts.getOrNull(1)?.toIntOrNull() ?: (monthIndex + 1)
        val yy = dateParts.getOrNull(2)?.toIntOrNull() ?: year
        var hh = 12
        var mi = 0
        val time = parts.getOrNull(1)
        if (time != null) {
            val tp = time.split(':')
            hh = tp.getOrNull(0)?.toIntOrNull() ?: 12
            mi = tp.getOrNull(1)?.toIntOrNull() ?: 0
        }
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(yy, month - 1, day, hh, mi, 0)
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(cal.time)
    }

    // ─── visa_month_<cardId> (debt / dstamp / sum) ───

    data class VisaMonthSummary(
        val monthKey: String,
        val debitStamp: Long,
        val debt: Double,
        val sum: Double
    )

    /** ملخصات شهور الفيزا المحفوظة بجانب العمليات (لا يوجد كيان Kotlin لها حاليًا). */
    fun parseVisaMonthSummaries(map: Map<String, Any?>): List<VisaMonthSummary> {
        val out = ArrayList<VisaMonthSummary>()
        try {
            val months = LinkedHashSet<String>()
            for (k in map.keys) {
                val bar = k.indexOf('|')
                if (bar != 7) continue
                months.add(k.substring(0, 7))
            }
            for (mk in months) {
                val dstamp = map.long("$mk|dstamp", 0L)
                val debt = if (map.containsKey("$mk|debt")) map.doubleBits("$mk|debt") else Double.NaN
                val sum = when (val v = map["$mk|sum"]) {
                    is Float -> v.toDouble()
                    is Double -> v
                    is Long -> v.toDouble()
                    is Int -> v.toDouble()
                    else -> 0.0
                }
                out.add(VisaMonthSummary(mk, dstamp, debt, sum))
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ─── أدوات تاريخ ───

    private fun parseAnyDate(raw: String): Long {
        val formats = arrayOf(
            "dd-MM-yyyy HH:mm", "dd-MM-yyyy", "yyyy-MM-dd HH:mm", "yyyy-MM-dd"
        )
        for (f in formats) {
            try {
                val sf = SimpleDateFormat(f, Locale.US)
                sf.isLenient = false
                val d = sf.parse(raw.trim())
                if (d != null) return d.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }
}
