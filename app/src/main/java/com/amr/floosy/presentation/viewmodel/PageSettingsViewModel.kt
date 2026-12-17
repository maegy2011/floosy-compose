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
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BalanceAlertRepository
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.BankTileRepository
import com.amr.floosy.domain.repository.BankTile as BankTileRecord
import com.amr.floosy.domain.repository.BankTileAccount as BankTileAccountRecord
import com.amr.floosy.domain.repository.CardTextRepository
import com.amr.floosy.domain.repository.HomeTileRepository
import com.amr.floosy.domain.repository.NearMissRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import com.amr.floosy.domain.repository.TransferFeeRepository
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
import java.io.File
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
    private val bankTileRepository: BankTileRepository,
    private val openingRepository: OpeningRepository,
    private val smsRuleRepository: SmsRuleRepository,
    private val nearMissRepository: NearMissRepository,
    private val bankMovementRepository: BankMovementRepository,
    private val adminFeeRepository: AdminFeeRepository,
    private val transferFeeRepository: TransferFeeRepository,
    private val balanceAlertRepository: BalanceAlertRepository,
    private val homeTileRepository: HomeTileRepository,
    private val cardTextRepository: CardTextRepository,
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
            _bankTile.value = loadBankTile(key, filtered)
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

    // ─── بيانات البلاطة: من Room (bank_tiles) مع رجوع لقراءة prefs القديمة للترحيل ───

    private data class LegacyTile(
        val name: String,
        val iconPath: String,
        val accounts: List<BankTileAccount>
    )

    /** تعديل بيانات بلاطة البنك المحفوظة في Room (نظير BankInfoCardParts). */
    private suspend fun editBankTile(transform: (BankTileRecord) -> BankTileRecord) {
        val key = _pageKey.value
        if (key.isBlank()) return
        runCatching {
            val current = bankTileRepository.getOnce(key)
                ?: BankTileRecord(id = key, name = defaultBankName(key))
            val next = transform(current)
            bankTileRepository.upsert(next)
            _bankTile.value = next.toInfo()
        }
    }

    /** حفظ اسم البنك المعدّل (نظير BankInfoCardData.commit للاسم). */
    fun renameBankTile(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { editBankTile { it.copy(name = clean) } }
    }

    /** إضافة سطر حساب فارغ (نظير BankInfoCardParts.addAccount). */
    fun addBankTileAccount() {
        viewModelScope.launch {
            editBankTile { it.copy(accounts = it.accounts + BankTileAccountRecord("", "")) }
        }
    }

    /** حذف حساب من بلاطة البنك (نظير BankInfoCardUi لزر الحذف). */
    fun deleteBankTileAccount(index: Int) {
        viewModelScope.launch {
            editBankTile { tile ->
                if (index !in tile.accounts.indices) tile
                else tile.copy(accounts = tile.accounts.filterIndexed { i, _ -> i != index })
            }
        }
    }

    // ─── حفظ/مسح/حذف بيانات البنك (نظير BankInfoCardBar + BankInfoCardData) ───

    /**
     * حفظ اسم البنك وسطور الحسابات (مع صورها) مرة واحدة.
     * [removedOld] هي أرقام الحسابات القديمة التي اختفت من الإدخال بعد تأكيد
     * المستخدم («الأرقام دي هتتمسح بحساباتها») فيُمسح كارت كل رقم منها.
     */
    fun commitBankTile(
        name: String,
        accounts: List<BankTileAccount>,
        removedOld: List<String> = emptyList(),
    ) {
        val key = _pageKey.value
        if (key.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val cleanName = name.trim().ifBlank { defaultBankName(key) }
                val old = bankTileRepository.getOnce(key)
                    ?: BankTileRecord(id = key, name = cleanName)
                val normalized = accounts.map {
                    BankTileAccountRecord(
                        accountNo = it.accountNo.filter { ch -> ch in '0'..'9' },
                        imagePath = it.imagePath.trim()
                    )
                }
                if (removedOld.isNotEmpty()) deleteOldAccountCards(key, removedOld)
                val firstNo = normalized.firstOrNull { it.accountNo.isNotBlank() }
                    ?.accountNo.orEmpty()
                val next = old.copy(
                    name = cleanName,
                    accounts = normalized,
                    account4 = firstNo
                )
                bankTileRepository.upsert(next)
                syncCardsForTile(key, next.accounts)
                syncHomeTileTitle(key, cleanName)
                _bankTile.value = next.toInfo()
            }
            load(key)
        }
    }

    /** تغيير أيقونة البنك بعد القص (نمط CropStudioActivity mode=1) — مسار ملف محفوظ. */
    fun setBankTileIcon(path: String) {
        val clean = path.trim()
        viewModelScope.launch {
            editBankTile { tile ->
                if (tile.iconPath.isNotBlank() && tile.iconPath != clean) {
                    deleteImageFile(tile.iconPath)
                }
                tile.copy(iconPath = clean)
            }
        }
    }

    /** مسح أيقونة البنك والرجوع للافتراضية (نظير BankInfoCardParts.clearIcon). */
    fun clearBankTileIcon() {
        viewModelScope.launch {
            editBankTile { tile ->
                if (tile.iconPath.isNotBlank()) deleteImageFile(tile.iconPath)
                tile.copy(iconPath = "")
            }
        }
    }

    /**
     * العودة للافتراضي / مسح بيانات البنك (نظير BankInfoCardData.reset):
     * الاسم الافتراضي بلا حسابات ولا أيقونة ولا صور.
     */
    fun resetBankTile() {
        val key = _pageKey.value
        if (key.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val current = bankTileRepository.getOnce(key) ?: BankTileRecord(id = key)
                deleteImageFile(current.iconPath)
                deleteImageFile(current.cardPath)
                current.cards.forEach { deleteImageFile(it) }
                current.accounts.forEach { deleteImageFile(it.imagePath) }
                val next = BankTileRecord(
                    id = key,
                    name = defaultBankName(key),
                    iconPath = "",
                    account4 = "",
                    cardPath = "",
                    cards = emptyList(),
                    accounts = emptyList()
                )
                bankTileRepository.upsert(next)
                syncHomeTileTitle(key, next.name)
                _bankTile.value = next.toInfo()
            }
            load(key)
        }
    }

    /**
     * حذف البنك نهائيًا (نظير BankInfoCardData.deleteClone + TilePurge/HomeViewModel.purgeBank):
     * الكروت وصورها وحركاتها وقواعد رسائلها والرصيد الافتتاحي والمصاريف
     * الإدارية ومصاريف التحويل وتنبيهات الأرصدة وبلاطة البنك وبلاطة الرئيسية.
     */
    fun purgeBankTile(onDone: () -> Unit = {}) {
        val key = _pageKey.value
        viewModelScope.launch {
            runCatching {
                if (key.isBlank()) return@runCatching
                val storedTile = bankTileRepository.getOnce(key)
                val tileName = storedTile?.name?.trim().orEmpty()
                    .ifBlank { _bankTile.value?.name?.trim().orEmpty() }
                val cards = (
                    runCatching { bankCardRepository.getByBank(key).first() }
                        .getOrDefault(emptyList()) + _cards.value
                    ).distinctBy { it.id }
                val accounts = (
                    cards.mapNotNull { c ->
                        val t = c.accountNo.trim()
                        when {
                            t.isEmpty() -> null
                            t.length <= 4 -> t
                            else -> t.takeLast(4)
                        }
                    } + storedTile?.accounts.orEmpty().map { it.accountNo.trim() }
                    ).filter { it.isNotBlank() }.toSet()
                for (card in cards) deleteCardCompletely(card)
                runCatching { transferFeeRepository.deleteByBank(key) }
                runCatching {
                    balanceAlertRepository.getAll().first().forEach { alert ->
                        val byName = (tileName.isNotEmpty() && alert.bank.trim() == tileName) ||
                            alert.bank.trim() == key
                        val byAccount = alert.account.isNotBlank() &&
                            accounts.contains(alert.account.trim())
                        if (byName || byAccount) {
                            balanceAlertRepository.deleteById(alert.id)
                        }
                    }
                }
                runCatching {
                    storedTile?.let { bt ->
                        deleteImageFile(bt.iconPath)
                        deleteImageFile(bt.cardPath)
                        bt.cards.forEach { deleteImageFile(it) }
                        bt.accounts.forEach { deleteImageFile(it.imagePath) }
                    }
                    bankTileRepository.delete(key)
                }
                runCatching {
                    homeTileRepository.getAllOnce()
                        .filter { it.refId == key && it.type == 0 }
                        .forEach { homeTileRepository.deleteById(it.id) }
                }
            }
            _bankTile.value = null
            onDone()
        }
    }

    /** حذف كارت قديم بالكامل بعد تغيير رقم حسابه (نظير deleteOldAccounts). */
    private suspend fun deleteOldAccountCards(key: String, oldNos: List<String>) {
        val wanted = oldNos.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        if (wanted.isEmpty()) return
        val cards = runCatching { bankCardRepository.getByBank(key).first() }
            .getOrDefault(emptyList()) + _cards.value
        for (card in cards.distinctBy { it.id }) {
            val no = card.accountNo.trim()
            if (no.isNotEmpty() && no in wanted) deleteCardCompletely(card)
        }
    }

    private suspend fun deleteCardCompletely(card: BankCard) {
        runCatching { bankMovementRepository.deleteByCard(card.id) }
        runCatching { smsRuleRepository.deleteByCard(card.id) }
        runCatching { openingRepository.delete(card.id) }
        runCatching { adminFeeRepository.delete(card.id) }
        runCatching { cardTextRepository.deleteById(card.id) }
        runCatching { deleteImageFile(card.image) }
        runCatching { bankCardRepository.deleteById(card.id) }
    }

    /** مزامنة الحسابات مع كروت البنك (نظير BankInfoCardData.syncCards). */
    private suspend fun syncCardsForTile(key: String, accounts: List<BankTileAccountRecord>) {
        val fresh = runCatching { bankCardRepository.getByBank(key).first() }
            .getOrDefault(emptyList())
        val pool = (fresh + _cards.value).distinctBy { it.id }
        for (acct in accounts) {
            val no = acct.accountNo.trim()
            if (no.isEmpty()) continue
            val hit = pool.firstOrNull { matchesAccountNo(it.accountNo, no) }
            if (hit == null) {
                runCatching {
                    bankCardRepository.insert(
                        BankCard(
                            id = "c" + UUID.randomUUID().toString().replace("-", ""),
                            name = "",
                            accountNo = no,
                            accountType = "حساب Debit",
                            bankId = key,
                            image = acct.imagePath
                        )
                    )
                }
            } else if (acct.imagePath.isNotBlank() && acct.imagePath != hit.image) {
                runCatching { bankCardRepository.update(hit.copy(image = acct.imagePath)) }
            }
        }
    }

    private fun matchesAccountNo(cardNo: String, acctNo: String): Boolean {
        val c = cardNo.trim()
        if (c.isEmpty()) return false
        return c == acctNo || (acctNo.length <= 4 && c.endsWith(acctNo))
    }

    /** تحديث عنوان بلاطة البنك في الرئيسية بعد تغيير الاسم (نظير commit). */
    private suspend fun syncHomeTileTitle(key: String, title: String) {
        val tiles = runCatching { homeTileRepository.getAllOnce() }.getOrNull() ?: return
        tiles.firstOrNull { it.refId == key && it.type == 0 }?.let { tile ->
            if (tile.title != title) {
                runCatching { homeTileRepository.update(tile.copy(title = title)) }
            }
        }
    }

    /** حذف ملف صورة من filesDir أو مسار مطلق (نظير TilePurge.rm). */
    private fun deleteImageFile(path: String) {
        val raw = path.trim()
        if (raw.isEmpty() || !raw.contains('.')) return
        try {
            val f = if (raw.startsWith("/")) File(raw) else File(appContext.filesDir, raw)
            if (f.exists() && f.isFile) f.delete()
        } catch (_: Exception) {
            // مسار غير قابل للقراءة؛ تجاهله آمن لأن حذف البنك لا يتوقف عليه
        }
    }

    /** قراءة البلاطة من Room؛ أول مرة تُهاجَر من prefs القديمة (وبجوارها كروت الصفحة) وتُكتب. */
    private suspend fun loadBankTile(key: String, cards: List<BankCard>): BankTileInfo {
        val stored = runCatching { bankTileRepository.getOnce(key) }.getOrNull()
        val tile = stored ?: runCatching {
            val legacy = readLegacyTile(key)
            val seeded = BankTileRecord(
                id = key,
                name = legacy?.name?.takeIf { it.isNotBlank() } ?: defaultBankName(key),
                iconPath = legacy?.iconPath.orEmpty(),
                accounts = legacy?.accounts.orEmpty().map { BankTileAccountRecord(it.accountNo, it.imagePath) }
            )
            val withCards = mergeCardAccounts(seeded, cards)
            bankTileRepository.upsert(withCards)
            withCards
        }.getOrNull() ?: BankTileRecord(
            id = key,
            name = defaultBankName(key),
            accounts = cards.filter { it.accountNo.isNotBlank() }
                .map { BankTileAccountRecord(it.accountNo.trim(), it.image) }
        )
        return tile.toInfo()
    }

    private fun mergeCardAccounts(tile: BankTileRecord, cards: List<BankCard>): BankTileRecord {
        val out = tile.accounts.toMutableList()
        val seen = out.map { it.accountNo + "|" + it.imagePath }.toMutableSet()
        for (c in cards) {
            val no = c.accountNo.trim()
            if (no.isEmpty()) continue
            if (seen.add(no + "|" + c.image)) out.add(BankTileAccountRecord(no, c.image))
        }
        return tile.copy(accounts = out)
    }

    private fun BankTileRecord.toInfo(): BankTileInfo = BankTileInfo(
        id = id,
        name = name.ifBlank { defaultBankName(id) },
        iconPath = iconPath,
        accounts = accounts.map { BankTileAccount(it.accountNo, it.imagePath) }
    )

    private fun defaultBankName(bankId: String): String = when (bankId) {
        "central" -> "البنك المركزي المصري"
        "ahli", "alahli", "bank_ahli" -> "الأهلي"
        else -> "بنك جديد"
    }

    /** قراءة بلاطة البنك من مخزن Legacy SharedPreferences("bank_tiles") — رجوع للترحيل فقط. */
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
