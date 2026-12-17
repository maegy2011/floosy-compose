package com.amr.floosy.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.sms.SmsCutoff
import com.amr.floosy.data.sms.SmsPerm
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.domain.engine.BadgeEngine
import com.amr.floosy.domain.engine.BankAhliEngine
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.engine.RequestEngine
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SchedItemRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * شارة الريكوست: عدد بنود الإشعارات المجدولة المستحقة (مفعّلة وموعدها جاء)
 * + هل تنبيه الحد الأدنى للمركزي واجب الظهور. مستقلة تمامًا عن RequestViewModel.
 *
 * وأيضًا شارات البنوك لكل مفتاح بنك (نظير BankCardsStore.getBadge/setBadge و
 * getSeen/setSeen): عدد رسايل SMS المحسوبة الأحدث من آخر مشاهدة للبنك.
 */
@HiltViewModel
class BadgeViewModel @Inject constructor(
    private val schedItemRepository: SchedItemRepository,
    private val requestMinRepository: RequestMinRepository,
    private val smsIgnoreRepository: SmsIgnoreRepository,
    private val salaryPostRepository: SalaryPostRepository,
    private val bankCardRepository: BankCardRepository,
    private val smsRuleRepository: SmsRuleRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0)

    val badge: StateFlow<Int> = combine(
        schedItemRepository.getAll(),
        salaryPostRepository.getAll(),
        smsIgnoreRepository.getAll(),
        requestMinRepository.get(),
        refreshTick,
    ) { items, salaries, ignores, min, _ ->
        val now = System.currentTimeMillis()
        val dismissed = ignores.map { it.key }
            .filter { it.startsWith(RequestEngine.SCHED_DONE_PREFIX) }
            .map { it.removePrefix(RequestEngine.SCHED_DONE_PREFIX) }
            .toSet()
        val salStamps = salaries.map {
            RequestEngine.SalaryStamp(it.dateTime, CentralEngine.parseDate(it.dateTime))
        }
        val dueSchedCount = runCatching {
            RequestEngine.due(items, salStamps, now, dismissed).size
        }.getOrDefault(0)
        val minDue = BadgeEngine.minShouldShow(min, now)
        BadgeEngine.total(0, dueSchedCount, minDue)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val bankPrefs =
        appContext.getSharedPreferences("bank_badges", Context.MODE_PRIVATE)

    /** شارات البنوك: مفتاح البنك (ahli أو معرّف البنك المخصص) → عدد الرسايل الجديدة. */
    private val _bankBadges = MutableStateFlow<Map<String, Int>>(emptyMap())
    val bankBadges: StateFlow<Map<String, Int>> = _bankBadges.asStateFlow()

    /** إعادة حساب الشارة (تدفع تدفقًا جديدًا عبر كافة المصادر) + شارات البنوك. */
    fun refresh() {
        refreshTick.value = refreshTick.value + 1
        refreshBankBadges()
    }

    /**
     * عدّ رسايل SMS المحسوبة الأحدث من آخر مشاهدة لكل بنك (نظير newAhliTotal
     * في BankAhliActivity) وحفظها في التفضيلات كما كان BankCardsStore.setBadge.
     */
    fun refreshBankBadges() {
        viewModelScope.launch {
            runCatching {
                val cards = bankCardRepository.getAll().first()
                if (cards.isEmpty()) {
                    _bankBadges.value = prefsBadges(emptySet())
                    return@runCatching
                }
                val keys = cards.map { bankKeyOf(it.bankId) }.toSet()
                if (!SmsPerm.hasSmsPermission(appContext)) {
                    _bankBadges.value = prefsBadges(keys)
                    return@runCatching
                }
                val messages = withContext(Dispatchers.IO) {
                    SmsReader.invalidate()
                    SmsReader.read(appContext, SmsCutoff.ago()).map {
                        BankAhliEngine.MsgData(it.addr, it.body, it.dt)
                    }
                }
                val counts = HashMap<String, Int>()
                val seenMap = HashMap<String, Long>()
                for (card in cards) {
                    val key = bankKeyOf(card.bankId)
                    val seen = seenMap.getOrPut(key) {
                        bankPrefs.getLong("seen_$key", 0L)
                    }
                    val rules = runCatching { smsRuleRepository.getByCardOnce(card.id) }
                        .getOrDefault(emptyList())
                    val build = BankAhliEngine.buildOps(
                        messages = messages,
                        rules = rules,
                        cutoff = SmsCutoff.ago(),
                        accountNo = card.accountNo,
                        accountType = card.accountType
                    )
                    val fresh = build.ops.count {
                        it.type == BankAhliEngine.TYPE_SMS && !it.error && it.stamp > seen
                    }
                    counts[key] = (counts[key] ?: 0) + fresh
                }
                val editor = bankPrefs.edit()
                for (key in keys) {
                    val c = counts[key] ?: 0
                    editor.putInt("badge_$key", c)
                }
                editor.apply()
                _bankBadges.value = counts
            }
        }
    }

    /** آخر مشاهدة لبنك: تصفير شارته (نظير BankCardsStore.setSeen + setBadge(0)). */
    fun markBankSeen(key: String) {
        if (key.isBlank()) return
        bankPrefs.edit()
            .putLong("seen_$key", System.currentTimeMillis())
            .putInt("badge_$key", 0)
            .apply()
        _bankBadges.value = _bankBadges.value + (key to 0)
    }

    private fun prefsBadges(keys: Set<String>): Map<String, Int> =
        keys.associateWith { bankPrefs.getInt("badge_$it", 0) }
            .filterValues { it > 0 }

    private fun bankKeyOf(bankId: String): String =
        bankId.takeIf { it.isNotBlank() } ?: BankAhliEngine.BANK_KEY
}
