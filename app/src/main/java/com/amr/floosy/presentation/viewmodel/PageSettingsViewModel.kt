package com.amr.floosy.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.sms.SmsCutoff
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.data.sms.SmsRuleMatcher
import com.amr.floosy.data.settings.AppPreferences
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.Opening
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.NearMissRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID
import javax.inject.Inject

/** حساب بنكي معروض داخل كارت بيانات البنك (نظير BankTileStore.Acct). */
data class BankTileAccount(
    val accountNo: String = "",
    val imagePath: String = ""
)

/** بيانات البنك في صفحة الإعدادات (نظير BankTileStore.Bank / BankInfoCardUi). */
data class BankTileInfo(
    val id: String,
    val name: String = "",
    val iconPath: String = "",
    val accounts: List<BankTileAccount> = emptyList()
)

/** عدّاد معاينة قاعدة رسالة: المطابق والقريب غير المطابق. */
data class RuleStats(
    val matched: Int = 0,
    val near: Int = 0
)

/**
 * شاشة إعدادات الصفحة (نظير PageSettingsActivity): تجمع لون الصفحة وكروت البنك
 * المرتبطة بها والرصيد الافتتاحي وقواعد الرسائل الخاصة بكروتها، مع بيانات
 * البلاطة (الاسم/الأيقونة/الحسابات) وعدّادات المعاينة وعدّاد near-miss.
 */
@HiltViewModel
class PageSettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    private val bankCardRepository: BankCardRepository,
    private val openingRepository: OpeningRepository,
    private val smsRuleRepository: SmsRuleRepository,
    private val nearMissRepository: NearMissRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    val pageColors: StateFlow<String> = appPreferences.pageColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val _pageKey = MutableStateFlow("")
    val pageKey: StateFlow<String> = _pageKey.asStateFlow()

    private val _cards = MutableStateFlow<List<BankCard>>(emptyList())
    val cards: StateFlow<List<BankCard>> = _cards.asStateFlow()

    private val _opening = MutableStateFlow<Opening?>(null)
    val opening: StateFlow<Opening?> = _opening.asStateFlow()

    private val _bankTile = MutableStateFlow<BankTileInfo?>(null)
    val bankTile: StateFlow<BankTileInfo?> = _bankTile.asStateFlow()

    /** نصوص رسائل كل كارت بعد حد الفوترة/الافتتاحي — تُستخدم في معاينة القواعد. */
    private val _smsBodiesByCard = MutableStateFlow<Map<String, List<String>>>(emptyMap())

    /** قواعد الرسائل الخاصة بكروت الصفحة الحالية فقط. */
    val rules: StateFlow<List<SmsRule>> = combine(
        _cards,
        smsRuleRepository.getAll(),
    ) { cards, all ->
        val ids = cards.map { it.id }.toSet()
        if (ids.isEmpty()) emptyList<SmsRule>()
        else all.filter { it.cardId in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** عدّادات المعاينة لكل قاعدة: المطابق والقريب غير المطابق. */
    val ruleStats: StateFlow<Map<String, RuleStats>> = combine(
        rules,
        _smsBodiesByCard,
    ) { rs, bodies ->
        rs.associate { r ->
            val list = bodies[r.cardId].orEmpty()
            r.id to RuleStats(
                matched = SmsRuleMatcher.previewCount(r.text, list),
                near = SmsRuleMatcher.previewNearCount(r.text, list)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** عدد الرسايل القريبة (near-miss) لكل نطاق/كارت — 🔴 في العنوان. */
    val nearMissByScope: StateFlow<Map<String, Int>> = nearMissRepository.getAll()
        .map { list -> list.groupingBy { it.scope }.eachCount() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun load(key: String) {
        _pageKey.value = key
        viewModelScope.launch {
            val pageOpening = runCatching { openingRepository.getOnce(key) }.getOrNull()
            _opening.value = pageOpening
            val all = runCatching { bankCardRepository.getAll().first() }
                .getOrDefault(emptyList())
            val filtered = when (key) {
                "ahli" -> all.filter { it.bankId.isBlank() || it.bankId == "ahli" }
                "bank_cards" -> all
                else -> all.filter { it.bankId == key }
            }
            _cards.value = filtered
            _bankTile.value = buildBankTile(key, filtered)
            _smsBodiesByCard.value = loadSmsBodies(filtered)
        }
    }

    /** زر + في الهيدر: كارت جديد مربوط ببنك الصفحة (نظير BankCardsStore.addForBank). */
    fun addCard(bankId: String) {
        if (bankId.isBlank()) return
        viewModelScope.launch {
            runCatching {
                bankCardRepository.insert(
                    BankCard(
                        id = "c" + UUID.randomUUID().toString().replace("-", ""),
                        name = "",
                        accountNo = "",
                        accountType = "حساب Debit",
                        bankId = bankId
                    )
                )
            }
            load(_pageKey.value)
        }
    }

    /** حذف كارت من الصفحة (بعد تأكيد من الشاشة). */
    fun deleteCard(id: String) {
        if (id.isBlank()) return
        viewModelScope.launch {
            runCatching { bankCardRepository.deleteById(id) }
            load(_pageKey.value)
        }
    }

    fun addRule(cardId: String, text: String, kind: String) {
        val clean = text.trim()
        if (cardId.isEmpty() || clean.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                smsRuleRepository.insert(
                    SmsRule(
                        id = "r" + UUID.randomUUID().toString().replace("-", ""),
                        cardId = cardId,
                        text = clean,
                        kind = kind.ifBlank { "خصم" },
                        created = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    /** تعديل نص/نوع قاعدة موجودة (RulesCardUi: القائمة المنسدلة للنوع + حوار التعديل). */
    fun updateRule(id: String, text: String, kind: String) {
        val clean = text.trim()
        if (id.isBlank() || clean.isEmpty()) return
        val current = rules.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            runCatching {
                smsRuleRepository.update(
                    current.copy(text = clean, kind = kind.ifBlank { "خصم" })
                )
            }
        }
    }

    fun deleteRule(id: String) {
        if (id.isEmpty()) return
        viewModelScope.launch { runCatching { smsRuleRepository.deleteById(id) } }
    }

    // ─── بيانات البلاطة: من prefs القديمة (bank_tiles) + كروت الصفحة ───

    private data class LegacyTile(
        val name: String,
        val iconPath: String,
        val accounts: List<BankTileAccount>
    )

    private fun buildBankTile(key: String, cards: List<BankCard>): BankTileInfo {
        val legacy = readLegacyTile(key)
        val name = legacy?.name?.takeIf { it.isNotBlank() } ?: defaultBankName(key)
        val merged = ArrayList<BankTileAccount>()
        val seen = HashSet<String>()
        legacy?.accounts?.forEach { a ->
            if (seen.add(a.accountNo + "|" + a.imagePath)) merged.add(a)
        }
        for (c in cards) {
            val no = c.accountNo.trim()
            if (no.isNotEmpty() && seen.add(no + "|" + c.image)) {
                merged.add(BankTileAccount(no, c.image))
            }
        }
        return BankTileInfo(
            id = key,
            name = name,
            iconPath = legacy?.iconPath.orEmpty(),
            accounts = merged
        )
    }

    private fun defaultBankName(bankId: String): String = when (bankId) {
        "central" -> "البنك المركزي المصري"
        "ahli", "alahli", "bank_ahli" -> "الأهلي"
        else -> "بنك جديد"
    }

    /** قراءة بلاطة البنك من مخزن Legacy SharedPreferences("bank_tiles"). */
    private fun readLegacyTile(bankId: String): LegacyTile? {
        return runCatching {
            val p = appContext.getSharedPreferences("bank_tiles", Context.MODE_PRIVATE)
            val n = p.getInt("n", 0)
            for (i in 0 until n) {
                if (p.getString("id_$i", "") != bankId) continue
                val name = p.getString("nm_$i", "").orEmpty()
                val icon = p.getString("ic_$i", "").orEmpty()
                val accts = ArrayList<BankTileAccount>()
                val pa = p.getString("pa_$i", "").orEmpty()
                if (pa.isNotEmpty()) {
                    runCatching {
                        val arr = JSONArray(pa)
                        for (q in 0 until arr.length()) {
                            val o = arr.optJSONObject(q) ?: continue
                            val no = o.optString("n", "")
                            val path = o.optString("p", "")
                            if (no.isNotEmpty() || path.isNotEmpty()) {
                                accts.add(BankTileAccount(no, path))
                            }
                        }
                    }
                }
                if (accts.isEmpty()) {
                    val ac = p.getString("ac_$i", "").orEmpty()
                    if (ac.isNotEmpty()) accts.add(BankTileAccount(ac, ""))
                }
                return LegacyTile(name, icon, accts)
            }
            null
        }.getOrNull()
    }

    /** قراءة رسائل كل كارت من حد فوترته (SmsCutoff.card) — في IO. */
    private suspend fun loadSmsBodies(cards: List<BankCard>): Map<String, List<String>> {
        if (cards.isEmpty()) return emptyMap()
        return withContext(Dispatchers.IO) {
            val out = HashMap<String, List<String>>()
            runCatching { SmsReader.invalidate() }
            for (card in cards) {
                runCatching {
                    val op = openingRepository.getOnce(card.id)
                    val cutoff = SmsCutoff.card(card.periodStart, op?.start ?: 0L)
                    out[card.id] = SmsReader.read(appContext, cutoff).map { it.body }
                }
            }
            out
        }
    }
}
