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
import com.amr.floosy.domain.repository.CentralCardRepository
import com.amr.floosy.domain.repository.CentralManualRepository
import com.amr.floosy.domain.repository.CentralRuleRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.InstallmentPostedRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.RequestTemplateRepository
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
    private val requestTemplateRepository: RequestTemplateRepository,
    private val centralCardRepository: CentralCardRepository,
    private val centralRuleRepository: CentralRuleRepository,
    private val centralManualRepository: CentralManualRepository,
    private val installmentPlanRepository: InstallmentPlanRepository,
    private val installmentPostedRepository: InstallmentPostedRepository,
    private val openingRepository: OpeningRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0)
    private val requestNewCount = MutableStateFlow(0)
    private val centralBalance = MutableStateFlow(0.0)
    private val balanceReady = MutableStateFlow(false)

    val badge: StateFlow<Int> = combine(
        combine(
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
            Triple(dueSchedCount, min, now)
        },
        requestNewCount,
        centralBalance,
        balanceReady,
    ) { base, newAlerts, balance, ready ->
        val (dueSchedCount, min, now) = base
        val minDue = ready && min != null && RequestEngine.shouldShow(
            min.threshold, balance, min.dismissed, min.hasDismissed,
            min.snoozedUntil, now
        )
        BadgeEngine.total(newAlerts, dueSchedCount, minDue)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val bankPrefs =
        appContext.getSharedPreferences("bank_badges", Context.MODE_PRIVATE)

    /** شارات البنوك: مفتاح البنك (ahli أو معرّف البنك المخصص) → عدد الرسايل الجديدة. */
    private val _bankBadges = MutableStateFlow<Map<String, Int>>(emptyMap())
    val bankBadges: StateFlow<Map<String, Int>> = _bankBadges.asStateFlow()

    /** إعادة حساب الشارة (تدفع تدفقًا جديدًا عبر كافة المصادر) + شارات البنوك. */
    fun refresh() {
        refreshTick.value = refreshTick.value + 1
        viewModelScope.launch {
            refreshRequestCount()
            refreshCentralBalance()
        }
        refreshBankBadges()
    }

    /** عدد تنبيهات الريكوست الجديدة منذ آخر مشاهدة (نافذة 30 يومًا، قوالب + تجاهل). */
    private suspend fun refreshRequestCount() {
        runCatching {
            val tpl = requestTemplateRepository.getAll().first().map { it.text }
            if (tpl.isEmpty()) {
                requestNewCount.value = 0
                return@runCatching
            }
            val ignores = smsIgnoreRepository.getAll().first().map { it.key }.toSet()
            val seen = appContext.getSharedPreferences("req_meta", Context.MODE_PRIVATE)
                .getLong("seen", 0L)
            val now = System.currentTimeMillis()
            val cutoff = now - RequestEngine.WINDOW_30
            val msgs = withContext(Dispatchers.IO) {
                SmsReader.invalidate()
                SmsReader.read(appContext, cutoff)
            }
            var n = 0
            for (m in msgs) {
                val body = m.body
                if (body.isBlank()) continue
                if (RequestEngine.firstMatch(tpl, body) == null) continue
                val key = m.dt.toString() + "_" + body.hashCode()
                if (key in ignores) continue
                if (m.dt > seen) n++
            }
            requestNewCount.value = n
        }
    }

    /** الرصيد اللحظي الحقيقي للمركزي لتنبيه الحد الأدنى. */
    private suspend fun refreshCentralBalance() {
        centralBalance.value = computeCentralBalance(
            context = appContext,
            centralCardRepository = centralCardRepository,
            centralRuleRepository = centralRuleRepository,
            centralManualRepository = centralManualRepository,
            salaryPostRepository = salaryPostRepository,
            installmentPlanRepository = installmentPlanRepository,
            installmentPostedRepository = installmentPostedRepository,
            openingRepository = openingRepository,
        )
        balanceReady.value = true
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

    /** شارة البنك الحالية قبل تصفيرها (للعنوان في شاشة البنك). */
    fun bankBadge(key: String): Int =
        _bankBadges.value[key] ?: bankPrefs.getInt("badge_$key", 0)

    private fun prefsBadges(keys: Set<String>): Map<String, Int> =
        keys.associateWith { bankPrefs.getInt("badge_$it", 0) }
            .filterValues { it > 0 }

    private fun bankKeyOf(bankId: String): String =
        bankId.takeIf { it.isNotBlank() } ?: BankAhliEngine.BANK_KEY
}
