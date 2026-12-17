package com.amr.floosy.presentation.viewmodel

import android.content.Context
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.HomeTile
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BalanceAlertRepository
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.BankTileRepository
import com.amr.floosy.domain.repository.HomeTileRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import com.amr.floosy.domain.repository.TransferFeeRepository
import com.amr.floosy.domain.repository.VisaCardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val tileRepository: HomeTileRepository,
    private val bankCardRepository: BankCardRepository,
    private val visaCardRepository: VisaCardRepository,
    private val bankMovementRepository: BankMovementRepository,
    private val smsRuleRepository: SmsRuleRepository,
    private val balanceAlertRepository: BalanceAlertRepository,
    private val openingRepository: OpeningRepository,
    private val adminFeeRepository: AdminFeeRepository,
    private val transferFeeRepository: TransferFeeRepository,
    private val bankTileRepository: BankTileRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    val tiles: StateFlow<List<HomeTile>> = tileRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bankCards: StateFlow<List<BankCard>> = bankCardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visaCards: StateFlow<List<VisaCard>> = visaCardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        seedTilesIfNeeded()
    }

    private fun seedTilesIfNeeded() {
        viewModelScope.launch {
            runCatching {
                if (tileRepository.getAllOnce().isEmpty()) {
                    tileRepository.insertAll(defaultTiles())
                }
            }
        }
    }

    /**
     * إضافة بلاطة مخصّصة. iconPath هو اسم أيقونة مدمجة (زي "ic_new_card")
     * أو فاضي للاعتماد على أيقونة النوع الافتراضية.
     * ترجع refId النهائي للبلاطة (بنك جديد = معرّف clone فريد) عشان الواجهة
     * تفتح bank_template/{refId} فورًا؛ فاضي لو العنوان فارغ.
     */
    fun addTile(title: String, type: Int, refId: String = "", iconPath: String = ""): String {
        val clean = title.trim()
        if (clean.isEmpty()) return ""
        // بنك مخصص جديد = استنساخ محرك الأهلي: معرّف فريد + حساب Debit واحد (نظير BankCloneStore.addClone).
        val resolvedRef = if (type == TYPE_BANK && refId.isBlank()) {
            "bank_" + java.util.UUID.randomUUID().toString().take(8)
        } else {
            refId
        }
        viewModelScope.launch {
            runCatching {
                if (type == TYPE_BANK && refId.isBlank()) {
                    bankCardRepository.insert(
                        BankCard(
                            id = resolvedRef,
                            name = clean,
                            accountType = "حساب Debit",
                            bankId = resolvedRef
                        )
                    )
                }
                val current = tileRepository.getAllOnce()
                tileRepository.insert(
                    HomeTile(
                        id = "tile_" + java.util.UUID.randomUUID(),
                        type = type,
                        title = clean,
                        refId = resolvedRef,
                        iconPath = iconPath.trim(),
                        iconRes = 0,
                        position = current.size,
                        locked = false
                    )
                )
            }
        }
        return resolvedRef
    }

    /**
     * حذف بلاطة غير مقفولة ثم إعادة ترقيم المواضع عشان تفضل متسلسلة.
     * لبلاطات البنوك: ينظّف كل ما يتبع البنك أولًا (نظير TilePurge):
     * الكروت وصورها وحركاتها وقواعد رسايلها وتنبيهات أرصدتها والافتتاحي
     * ومصاريفها الإدارية والتحويل.
     */
    fun delete(tile: HomeTile) {
        if (tile.locked) return
        viewModelScope.launch {
            runCatching {
                if (tile.type == TYPE_BANK) purgeBank(tile)
                tileRepository.deleteById(tile.id)
                renumber(tileRepository.getAllOnce())
            }
        }
    }

    /** حذف بيانات بنك كاملة قبل حذف بلاطته (نظير TilePurge.run). */
    private suspend fun purgeBank(tile: HomeTile) {
        val bankKey = tile.refId.trim()
        val cards = runCatching {
            if (bankKey.isBlank()) emptyList() else bankCardRepository.getByBank(bankKey).first()
        }.getOrDefault(emptyList())
        val accounts = cards.mapNotNull { c ->
            val t = c.accountNo.trim()
            if (t.isEmpty()) null else if (t.length <= 4) t else t.takeLast(4)
        }.toSet()
        for (card in cards) {
            // الحركات
            runCatching { bankMovementRepository.deleteByCard(card.id) }
            // قواعد الرسايل
            runCatching { smsRuleRepository.deleteByCard(card.id) }
            // الرصيد الافتتاحي
            runCatching { openingRepository.delete(card.id) }
            // المصاريف الإدارية
            runCatching { adminFeeRepository.delete(card.id) }
            // صورة الكارت
            runCatching { deleteImageFile(card.image) }
        }
        // مصاريف التحويل للبنك
        runCatching {
            if (bankKey.isNotBlank()) transferFeeRepository.deleteByBank(bankKey)
        }
        // تنبيهات الأرصدة المرتبطة بالبنك (بالاسم أو الحساب)
        runCatching {
            val name = tile.title.trim()
            balanceAlertRepository.getAll().first().forEach { alert ->
                val byName = (name.isNotEmpty() && alert.bank == name) || alert.bank == bankKey
                val byAccount = alert.account.isNotBlank() && accounts.contains(alert.account.trim())
                if (byName || byAccount) balanceAlertRepository.deleteById(alert.id)
            }
        }
        // الكروت نفسها
        for (card in cards) {
            runCatching { bankCardRepository.delete(card) }
        }
        // بلاطة البنك المحفوظة (نظير BankTileStore.delete + مسح صورها)
        runCatching {
            if (bankKey.isNotBlank()) {
                bankTileRepository.getOnce(bankKey)?.let { bt ->
                    deleteImageFile(bt.iconPath)
                    deleteImageFile(bt.cardPath)
                    bt.cards.forEach { deleteImageFile(it) }
                    bt.accounts.forEach { deleteImageFile(it.imagePath) }
                }
                bankTileRepository.delete(bankKey)
            }
        }
        // صورة أيقونة البلاطة (لو مسار ملف مطلق)
        runCatching { deleteImageFile(tile.iconPath) }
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

    /** توافق مع الاسم القديم. */
    fun deleteTile(tile: HomeTile) = delete(tile)

    /**
     * تحريك بلاطة خطوة واحدة (±1) بتبديل موضعها مع الجارة.
     * delta = -1 يعني تقديم (يمين في RTL)، +1 يعني تأخير (شمال في RTL).
     */
    fun move(tile: HomeTile, delta: Int) {
        if (delta == 0) return
        viewModelScope.launch {
            runCatching {
                val current = tileRepository.getAllOnce()
                val index = current.indexOfFirst { it.id == tile.id }
                if (index < 0) return@runCatching
                val target = index + delta
                if (target < 0 || target >= current.size) return@runCatching
                val a = current[index]
                val b = current[target]
                val posA = a.position
                val posB = b.position
                if (posA == posB) {
                    // لو المواضع متساوية لأي سبب، نعيد الترقيم وبنكون خلصنا.
                    renumber(current)
                } else {
                    tileRepository.update(a.copy(position = posB))
                    tileRepository.update(b.copy(position = posA))
                }
            }
        }
    }

    /** تعديل عنوان البلاطة مع قراءة أحدث نسخة من المخزن. */
    fun rename(tile: HomeTile, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val fresh = tileRepository.getAllOnce().firstOrNull { it.id == tile.id } ?: tile
                tileRepository.update(fresh.copy(title = clean))
            }
        }
    }

    /** اختيار أيقونة مدمجة للبلاطة (اسم مورد زي "ic_new_card")، أو فاضي للافتراضي. */
    fun setIcon(tile: HomeTile, key: String) {
        val clean = key.trim()
        viewModelScope.launch {
            runCatching {
                val fresh = tileRepository.getAllOnce().firstOrNull { it.id == tile.id } ?: tile
                tileRepository.update(fresh.copy(iconPath = clean, iconRes = 0))
            }
        }
    }

    private suspend fun renumber(items: List<HomeTile>) {
        items.forEachIndexed { index, item ->
            if (item.position != index) {
                tileRepository.update(item.copy(position = index))
            }
        }
    }

    companion object {
        const val TYPE_BANK = 0
        const val TYPE_REQUEST = 1
        const val TYPE_PHONE = 2

        fun defaultTiles(): List<HomeTile> = listOf(
            HomeTile(id = "fix_alahli", type = TYPE_BANK, title = "الأهلي", refId = "ahli", position = 0),
            HomeTile(id = "fix_central", type = TYPE_BANK, title = "البنك المركزي", refId = "central", position = 1),
            HomeTile(id = "fix_we", type = TYPE_PHONE, title = "WE", position = 2),
            HomeTile(id = "fix_etisalat", type = TYPE_PHONE, title = "Etisalat", position = 3),
            HomeTile(id = "fix_vodafone", type = TYPE_PHONE, title = "Vodafone", position = 4),
            HomeTile(id = "fix_request", type = TYPE_REQUEST, title = "ريكوست", position = 5, locked = true)
        )
    }
}
