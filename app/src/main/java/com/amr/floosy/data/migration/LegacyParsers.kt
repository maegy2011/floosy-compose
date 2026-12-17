package com.amr.floosy.data.migration

import android.content.SharedPreferences
import com.amr.floosy.domain.model.AdminFee
import com.amr.floosy.domain.model.BalanceAlert
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.BankMovement
import com.amr.floosy.domain.model.CentralCard
import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.CentralRule
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.domain.model.NearMiss
import com.amr.floosy.domain.model.RequestMin
import com.amr.floosy.domain.model.RequestTemplate
import com.amr.floosy.domain.model.SalaryPost
import com.amr.floosy.domain.model.SchedItem
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.model.TransferFee
import com.amr.floosy.domain.model.VisaCard
import org.json.JSONArray
import org.json.JSONObject

/**
 * Best-effort parsers for the legacy SharedPreferences layout produced by the
 * original Java app (com.amr.floosy). Each function never throws; on parse
 * failure it returns an empty result so migration can continue.
 */
object LegacyParsers {

    // ---------- Bank cards ----------

    fun parseBankCards(prefs: SharedPreferences): List<Pair<BankCard, List<BankMovement>>> {
        val result = mutableListOf<Pair<BankCard, List<BankMovement>>>()
        try {
            for (key in listOf("bank_cards", "cards", "bankCards", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val card = parseBankCard(o)
                    val moves = parseBankMovements(o.optJSONArray("movements"))
                    result.add(card to moves)
                }
                if (result.isNotEmpty()) return result
            }
            // StringSet variant: each entry is a JSON object
            for (key in listOf("bank_cards", "cards")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(parseBankCard(o) to parseBankMovements(o.optJSONArray("movements")))
                }
                if (result.isNotEmpty()) return result
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun parseBankCard(o: JSONObject): BankCard = BankCard(
        id = o.optString("id", o.optString("cardId", "")),
        name = o.optString("name", ""),
        accountNo = o.optString("accountNo", o.optString("account_no", "")),
        accountType = o.optString("accountType", o.optString("account_type", "حساب Debit")),
        message = o.optString("message", ""),
        balance = o.optDouble("balance", 0.0),
        bankId = o.optString("bankId", o.optString("bank_id", "")),
        image = o.optString("image", ""),
        periodStart = o.optLong("periodStart", o.optLong("period_start", 0L)),
        periodBalance = o.optDouble("periodBalance", o.optDouble("period_balance", 0.0))
    )

    private fun parseBankMovements(arr: JSONArray?): List<BankMovement> {
        val list = mutableListOf<BankMovement>()
        if (arr == null) return list
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                BankMovement(
                    movementId = o.optLong("movementId", o.optLong("movement_id", 0L)),
                    cardId = o.optString("cardId", o.optString("card_id", "")),
                    amount = o.optDouble("amount", 0.0),
                    account = o.optString("account", ""),
                    type = o.optString("type", "يدوي"),
                    dateTime = o.optString("dateTime", o.optString("date_time", "")),
                    stamp = o.optLong("stamp", 0L),
                    purpose = o.optString("purpose", "")
                )
            )
        }
        return list
    }

    // ---------- Visa cards ----------

    fun parseVisaCards(prefs: SharedPreferences): List<VisaCard> {
        val result = mutableListOf<VisaCard>()
        try {
            for (key in listOf("visa_cards", "visas", "visaCards", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(parseVisaCard(o))
                }
                if (result.isNotEmpty()) return result
            }
            for (key in listOf("visa_cards", "visas")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(parseVisaCard(o))
                }
                if (result.isNotEmpty()) return result
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun parseVisaCard(o: JSONObject): VisaCard = VisaCard(
        id = o.optString("id", ""),
        name = o.optString("name", ""),
        accountNo = o.optString("accountNo", o.optString("account_no", "")),
        accountType = o.optString("accountType", o.optString("account_type", "Visa")),
        message = o.optString("message", ""),
        balance = o.optDouble("balance", 0.0),
        bankId = o.optString("bankId", o.optString("bank_id", "")),
        image = o.optString("image", ""),
        periodStart = o.optLong("periodStart", o.optLong("period_start", 0L)),
        periodBalance = o.optDouble("periodBalance", o.optDouble("period_balance", 0.0))
    )

    // ---------- Installment plans ----------

    fun parseInstallmentPlans(prefs: SharedPreferences, cardIdHint: String? = null): List<InstallmentPlan> {
        val result = mutableListOf<InstallmentPlan>()
        try {
            for (key in listOf("installments", "plans", "ins", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(parseInstallmentPlan(o, cardIdHint))
                }
                if (result.isNotEmpty()) return result
            }
            for (key in listOf("installments", "plans")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(parseInstallmentPlan(o, cardIdHint))
                }
                if (result.isNotEmpty()) return result
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun parseInstallmentPlan(o: JSONObject, cardIdHint: String?): InstallmentPlan = InstallmentPlan(
        id = o.optString("id", ""),
        cardId = o.optString("cardId", o.optString("card_id", cardIdHint ?: "")),
        name = o.optString("name", ""),
        accountNo = o.optString("accountNo", o.optString("account_no", "")),
        amount = o.optDouble("amount", 0.0),
        count = o.optInt("count", 1),
        firstDate = o.optString("firstDate", o.optString("first_date", "")),
        dueDay = o.optInt("dueDay", o.optInt("due_day", 1)),
        kind = o.optString("kind", "ثابت"),
        rate = o.optDouble("rate", 0.0),
        posted = o.optInt("posted", 0),
        dueMode = o.optString("dueMode", o.optString("due_mode", "ثابت"))
    )

    // ---------- Salary posts ----------

    fun parseSalaryPosts(prefs: SharedPreferences): List<SalaryPost> {
        val result = mutableListOf<SalaryPost>()
        try {
            for (key in listOf("salary_posts", "posts", "cnsal", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(
                        SalaryPost(
                            id = o.optLong("id", 0L),
                            amount = o.optDouble("amount", 0.0),
                            dateTime = o.optString("dateTime", o.optString("date_time", ""))
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
            for (key in listOf("salary_posts", "posts")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(
                        SalaryPost(
                            id = o.optLong("id", 0L),
                            amount = o.optDouble("amount", 0.0),
                            dateTime = o.optString("dateTime", o.optString("date_time", ""))
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
        } catch (_: Exception) {
        }
        return result
    }

    // ---------- Sched items ----------

    fun parseSchedItems(prefs: SharedPreferences): List<SchedItem> {
        val result = mutableListOf<SchedItem>()
        try {
            for (key in listOf("sched_items", "items", "sched", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(
                        SchedItem(
                            id = o.optString("id", ""),
                            text = o.optString("text", ""),
                            mode = o.optInt("mode", 0),
                            dt = o.optString("dt", ""),
                            repeat = o.optBoolean("repeat", false),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
            for (key in listOf("sched_items", "items")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(
                        SchedItem(
                            id = o.optString("id", ""),
                            text = o.optString("text", ""),
                            mode = o.optInt("mode", 0),
                            dt = o.optString("dt", ""),
                            repeat = o.optBoolean("repeat", false),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
            // صيغة SchedStore القديمة: مفاتيح مفهرسة n / id_i / t_i / m_i / d_i / r_i / e_i
            val n = prefs.getInt("n", 0)
            for (i in 0 until n) {
                val id = prefs.getString("id_$i", "") ?: ""
                if (id.isEmpty()) continue
                result.add(
                    SchedItem(
                        id = id,
                        text = prefs.getString("t_$i", "") ?: "",
                        mode = prefs.getInt("m_$i", 0),
                        dt = prefs.getString("d_$i", "") ?: "",
                        repeat = prefs.getBoolean("r_$i", false),
                        enabled = prefs.getBoolean("e_$i", true)
                    )
                )
            }
            if (result.isNotEmpty()) return result
        } catch (_: Exception) {
        }
        return result
    }

    // ---------- Request templates ----------

    fun parseRequestTemplates(prefs: SharedPreferences): List<RequestTemplate> {
        val result = mutableListOf<RequestTemplate>()
        try {
            for (key in listOf("templates", "req_tpl", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(
                        RequestTemplate(
                            id = o.optLong("id", 0L),
                            text = o.optString("text", "")
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
            // StringSet of plain texts
            for (key in listOf("templates", "req_tpl", "texts")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull()
                    if (o != null) {
                        result.add(RequestTemplate(id = o.optLong("id", 0L), text = o.optString("text", entry)))
                    } else {
                        result.add(RequestTemplate(text = entry))
                    }
                }
                if (result.isNotEmpty()) return result
            }
            // صيغة RequestStore القديمة: n + t_i نصوص خام
            val n = prefs.getInt("n", 0)
            for (i in 0 until n) {
                val text = prefs.getString("t_$i", "") ?: ""
                if (text.isNotEmpty()) result.add(RequestTemplate(text = text))
            }
            if (result.isNotEmpty()) return result
        } catch (_: Exception) {
        }
        return result
    }

    // ---------- Request min ----------

    fun parseRequestMin(prefs: SharedPreferences): RequestMin? {
        return try {
            val o = prefs.getString("data", null)?.let { runCatching { JSONObject(it) }.getOrNull() }
                ?: prefs.all.let { all ->
                    if (all.isEmpty()) null else JSONObject().apply {
                        all.forEach { (k, v) ->
                            when (v) {
                                is Number -> put(k, v)
                                is Boolean -> put(k, v)
                                else -> put(k, v.toString())
                            }
                        }
                    }
                }
            o?.let {
                RequestMin(
                    threshold = it.optDouble("threshold", 0.0),
                    dismissed = it.optDouble("dismissed", 0.0),
                    hasDismissed = it.optBoolean("hasDismissed", it.optBoolean("has_dismissed", false)),
                    snoozedUntil = it.optLong("snoozedUntil", it.optLong("snoozed_until", 0L))
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    // ---------- Central cards ----------

    fun parseCentralCards(prefs: SharedPreferences): List<CentralCard> {
        val result = mutableListOf<CentralCard>()
        try {
            for (key in listOf("central_cards", "cards", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(CentralCard(id = o.optString("id", ""), name = o.optString("name", "")))
                }
                if (result.isNotEmpty()) return result
            }
            for (key in listOf("central_cards", "cards")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(CentralCard(id = o.optString("id", ""), name = o.optString("name", "")))
                }
                if (result.isNotEmpty()) return result
            }
            // صيغة CentralStore القديمة: n / id_i / nm_i
            val n = prefs.getInt("n", 0)
            for (i in 0 until n) {
                val id = prefs.getString("id_$i", "") ?: ""
                if (id.isEmpty()) continue
                result.add(CentralCard(id = id, name = prefs.getString("nm_$i", "") ?: ""))
            }
            if (result.isNotEmpty()) return result
        } catch (_: Exception) {
        }
        return result
    }

    fun parseCentralRules(prefs: SharedPreferences): List<CentralRule> {
        val result = mutableListOf<CentralRule>()
        try {
            for (key in listOf("central_rules", "rules", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(
                        CentralRule(
                            id = o.optString("id", ""),
                            centralCardId = o.optString("centralCardId", o.optString("central_card_id", "")),
                            text = o.optString("text", ""),
                            kind = o.optString("kind", "خصم")
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
            for (key in listOf("central_rules", "rules")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(
                        CentralRule(
                            id = o.optString("id", ""),
                            centralCardId = o.optString("centralCardId", o.optString("central_card_id", "")),
                            text = o.optString("text", ""),
                            kind = o.optString("kind", "خصم")
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun parseCentralManuals(prefs: SharedPreferences): List<CentralManual> {
        val result = mutableListOf<CentralManual>()
        try {
            for (key in listOf("central_manuals", "manuals", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(
                        CentralManual(
                            id = o.optLong("id", 0L),
                            centralCardId = o.optString("centralCardId", o.optString("central_card_id", "")),
                            amount = o.optDouble("amount", 0.0),
                            dateTime = o.optString("dateTime", o.optString("date_time", "")),
                            stamp = o.optLong("stamp", 0L),
                            purpose = o.optString("purpose", "")
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
            for (key in listOf("central_manuals", "manuals")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(
                        CentralManual(
                            id = o.optLong("id", 0L),
                            centralCardId = o.optString("centralCardId", o.optString("central_card_id", "")),
                            amount = o.optDouble("amount", 0.0),
                            dateTime = o.optString("dateTime", o.optString("date_time", "")),
                            stamp = o.optLong("stamp", 0L),
                            purpose = o.optString("purpose", "")
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
        } catch (_: Exception) {
        }
        return result
    }

    // ---------- Transfer fees ----------

    fun parseTransferFees(prefs: SharedPreferences): List<TransferFee> {
        val result = mutableListOf<TransferFee>()
        try {
            for (key in listOf("transfer_fees", "fees", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(
                        TransferFee(
                            bankId = o.optString("bankId", o.optString("bank_id", "")),
                            targetKey = o.optString("targetKey", o.optString("target_key", "")),
                            mode = o.optInt("mode", 0),
                            value = o.optDouble("value", 0.0)
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
            for (key in listOf("transfer_fees", "fees")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(
                        TransferFee(
                            bankId = o.optString("bankId", o.optString("bank_id", "")),
                            targetKey = o.optString("targetKey", o.optString("target_key", "")),
                            mode = o.optInt("mode", 0),
                            value = o.optDouble("value", 0.0)
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
        } catch (_: Exception) {
        }
        return result
    }

    // ---------- Admin fees ----------

    fun parseAdminFees(prefs: SharedPreferences): List<AdminFee> {
        val result = mutableListOf<AdminFee>()
        try {
            for (key in listOf("admin_fees", "fees", "data")) {
                val arr = readJsonArray(prefs, key) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    result.add(
                        AdminFee(
                            cardId = o.optString("cardId", o.optString("card_id", "")),
                            amount = o.optDouble("amount", 0.0),
                            mode = o.optInt("mode", 0),
                            history = o.optString("history", "")
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
            for (key in listOf("admin_fees", "fees")) {
                val set = prefs.getStringSet(key, null) ?: continue
                for (entry in set) {
                    val o = runCatching { JSONObject(entry) }.getOrNull() ?: continue
                    result.add(
                        AdminFee(
                            cardId = o.optString("cardId", o.optString("card_id", "")),
                            amount = o.optDouble("amount", 0.0),
                            mode = o.optInt("mode", 0),
                            history = o.optString("history", "")
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }
        } catch (_: Exception) {
        }
        return result
    }

    // ---------- Legacy indexed stores (rescue keys) ----------

    /** صيغة SchedStore.sched_seen: StringSet بالمفتاح "s". */
    fun parseStringSet(prefs: SharedPreferences, key: String = "s"): List<String> {
        return try {
            prefs.getStringSet(key, emptySet())?.filter { it.isNotEmpty() } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** صيغة SchedStore.sched_done: نص "log" بأسطر key=timestamp. */
    fun parseSchedDoneLog(prefs: SharedPreferences): List<Pair<String, Long>> {
        val out = mutableListOf<Pair<String, Long>>()
        try {
            val log = prefs.getString("log", "") ?: ""
            for (line in log.split("\n")) {
                val eq = line.indexOf('=')
                if (eq <= 0) continue
                val key = line.substring(0, eq).trim()
                if (key.isEmpty()) continue
                val at = line.substring(eq + 1).trim().toLongOrNull() ?: 0L
                out.add(key to at)
            }
        } catch (_: Exception) {
        }
        return out
    }

    /** صيغة NearMissStore: n / id_i / sc_i / rl_i / bd_i / st_i. */
    fun parseNearMiss(prefs: SharedPreferences): List<NearMiss> {
        val out = mutableListOf<NearMiss>()
        try {
            val n = prefs.getInt("n", 0)
            for (i in 0 until n) {
                val id = prefs.getString("id_$i", "") ?: ""
                if (id.isEmpty()) continue
                out.add(
                    NearMiss(
                        id = id,
                        scope = prefs.getString("sc_$i", "") ?: "",
                        ruleId = prefs.getString("rl_$i", "") ?: "",
                        body = prefs.getString("bd_$i", "") ?: "",
                        stamp = prefs.getLong("st_$i", 0L)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    /** صيغة BalanceAlertsStore: n / id_i / bk_i / ac_i / am_i (longBits للـdouble). */
    fun parseBalanceAlerts(prefs: SharedPreferences): List<BalanceAlert> {
        val out = mutableListOf<BalanceAlert>()
        try {
            val n = prefs.getInt("n", 0)
            for (i in 0 until n) {
                val id = prefs.getString("id_$i", "") ?: ""
                if (id.isEmpty()) continue
                val bits = prefs.getLong("am_$i", java.lang.Double.doubleToLongBits(0.0))
                out.add(
                    BalanceAlert(
                        id = id,
                        bank = prefs.getString("bk_$i", "") ?: "",
                        account = prefs.getString("ac_$i", "") ?: "",
                        amount = java.lang.Double.longBitsToDouble(bits)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    /** صيغة BankCardsStore.loadRules (rl_<cardId>): n / id_i / t_i / k_i. */
    fun parseSmsRules(
        prefs: SharedPreferences,
        cardId: String,
        defaultKind: String = "إضافة"
    ): List<SmsRule> {
        val out = mutableListOf<SmsRule>()
        try {
            val n = prefs.getInt("n", 0)
            for (i in 0 until n) {
                val id = prefs.getString("id_$i", "") ?: ""
                if (id.isEmpty()) continue
                val kind = prefs.getString("k_$i", "")?.takeIf { it.isNotEmpty() } ?: defaultKind
                out.add(
                    SmsRule(
                        id = id,
                        cardId = cardId,
                        text = prefs.getString("t_$i", "") ?: "",
                        kind = kind,
                        created = 0L
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    /** صيغة CentralStore.loadRules (cnrl_<id>): n / id_i / t_i / k_i. */
    fun parseCentralRulesIndexed(
        prefs: SharedPreferences,
        centralCardId: String,
        defaultKind: String = "خصم"
    ): List<CentralRule> {
        val out = mutableListOf<CentralRule>()
        try {
            val n = prefs.getInt("n", 0)
            for (i in 0 until n) {
                val id = prefs.getString("id_$i", "") ?: ""
                if (id.isEmpty()) continue
                val kind = prefs.getString("k_$i", "")?.takeIf { it.isNotEmpty() } ?: defaultKind
                out.add(
                    CentralRule(
                        id = id,
                        centralCardId = centralCardId,
                        text = prefs.getString("t_$i", "") ?: "",
                        kind = kind
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    // ---------- helpers ----------

    private fun readJsonArray(prefs: SharedPreferences, key: String): JSONArray? {
        val raw = prefs.getString(key, null) ?: return null
        return runCatching { JSONArray(raw) }.getOrNull()
    }
}