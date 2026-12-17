package com.amr.floosy.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amr.floosy.data.sms.SmsCutoff
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.domain.engine.CentralEngine
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.model.BalanceAlert
import com.amr.floosy.domain.model.CentralCard
import com.amr.floosy.domain.model.CentralManual
import com.amr.floosy.domain.model.CentralRule
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.domain.model.InstallmentPosted
import com.amr.floosy.domain.model.Opening
import com.amr.floosy.domain.model.RequestTemplate
import com.amr.floosy.domain.model.SalaryPost
import com.amr.floosy.domain.repository.BalanceAlertRepository
import com.amr.floosy.domain.repository.CentralCardRepository
import com.amr.floosy.domain.repository.CentralManualRepository
import com.amr.floosy.domain.repository.CentralRuleRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.InstallmentPostedRepository
import com.amr.floosy.domain.repository.NearMissRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.RequestTemplateRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/**
 * الرصيد اللحظي الحقيقي للمركزي (نظير RequestMinStore.currentBalance القديمة):
 * مرتبات + حركات يدوية + أقساط منزلة + عمليات رسائل المركزي، من مخازن Room.
 */
suspend fun computeCentralBalance(
    context: Context,
    centralCardRepository: CentralCardRepository,
    centralRuleRepository: CentralRuleRepository,
    centralManualRepository: CentralManualRepository,
    salaryPostRepository: SalaryPostRepository,
    installmentPlanRepository: InstallmentPlanRepository,
    installmentPostedRepository: InstallmentPostedRepository,
    openingRepository: OpeningRepository,
    now: Long = System.currentTimeMillis()
): Double = runCatching {
    val cards = centralCardRepository.getAll().first()
    val cardId = cards.firstOrNull { it.id == "main" }
        ?.id
        ?: cards.firstOrNull()?.id
        ?: "main"
    val manuals = centralManualRepository.getByCard(cardId).first()
    val rules = centralRuleRepository.getByCard(cardId).first()
    val posts = salaryPostRepository.getAll().first()
    val plans = installmentPlanRepository.getByCard(CentralEngine.CENTRAL_OWNER).first()
    val planIds = plans.map { it.id }.toSet()
    val posted = installmentPostedRepository.getAll().first()
        .filter { it.cardId == CentralEngine.CENTRAL_OWNER || it.planId in planIds }
    val openingStart = openingRepository.getOnce(CentralEngine.OPENING_SCOPE)?.start ?: 0L
    val cutoff = SmsCutoff.central(openingStart, now)
    val msgs = withContext(Dispatchers.IO) {
        SmsReader.invalidate()
        SmsReader.read(context, cutoff)
    }
    val smsRows = CentralEngine.smsOps(
        rules,
        msgs.map { CentralEngine.SmsMsg(it.addr, it.body, it.dt) }
    )
    CentralEngine.currentBalance(manuals, posts, posted, smsRows, now)
}.getOrDefault(0.0)

@HiltViewModel
class CentralViewModel @Inject constructor(
    private val cardRepository: CentralCardRepository,
    private val ruleRepository: CentralRuleRepository,
    private val manualRepository: CentralManualRepository,
    private val openingRepository: OpeningRepository,
    private val salaryRepository: SalaryPostRepository,
    private val installmentPlanRepository: InstallmentPlanRepository,
    private val installmentPostedRepository: InstallmentPostedRepository,
    private val requestTemplateRepository: RequestTemplateRepository,
    private val balanceAlertRepository: BalanceAlertRepository,
    private val nearMissRepository: NearMissRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    val cards: StateFlow<List<CentralCard>> = cardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<CentralCard>>> = cardRepository.getAll()
        .map { UiState.Success(it) as UiState<List<CentralCard>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<CentralCard>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<CentralCard>>)

    private val _selectedCardId = MutableStateFlow<String?>(null)
    val selectedCardId: StateFlow<String?> = _selectedCardId.asStateFlow()

    val selectedCard: StateFlow<CentralCard?> = _selectedCardId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(null) else cardRepository.getAll().map { list -> list.firstOrNull { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val rules: StateFlow<List<CentralRule>> = _selectedCardId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else ruleRepository.getByCard(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val manuals: StateFlow<List<CentralManual>> = _selectedCardId.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(emptyList()) else manualRepository.getByCard(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val balance: StateFlow<Double> = manuals.map { list -> list.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    /** الرصيد الافتتاحي وتاريخ بدء الاحتساب — النطاق "central". */
    val opening: StateFlow<Opening?> = openingRepository.get(CentralEngine.OPENING_SCOPE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** سجلات المرتب (جدول المرتب) لحساب حالة الراتب لكل شهر. */
    val salaryPosts: StateFlow<List<SalaryPost>> = salaryRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * اسم الشهر المطلوب تسجيل مرتبه اليوم (نظير CentralSalary.needMonth):
     * صف جدول مرتب السنة الحالية اللي تاريخه يطابق اليوم ومبلغه لسه فاضي.
     */
    val needMonthName: StateFlow<String?> = salaryPosts
        .map { posts -> CentralEngine.needMonth(posts) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** خطط التقسيط الخاصة بنطاق المركزي (C_main) — مصدر تحذير الشهور الناقصة. */
    val centralPlans: StateFlow<List<InstallmentPlan>> =
        installmentPlanRepository.getByCard(CentralEngine.CENTRAL_OWNER)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** صفوف الأقساط المنزلة في نطاق المركزي. */
    val postedCentral: StateFlow<List<InstallmentPosted>> = combine(
        installmentPostedRepository.getAll(),
        centralPlans
    ) { list, plans ->
        val ids = plans.map { it.id }.toSet()
        list.filter { it.cardId == CentralEngine.CENTRAL_OWNER || it.planId in ids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** رسالة الشهور الناقصة من جدول المرتب (فاضية لو مفيش نقص). */
    val salaryGapsMessage: StateFlow<String> = combine(
        centralPlans,
        salaryRepository.getAll()
    ) { plans, posts ->
        val cal = Calendar.getInstance()
        InstallmentEngine.gapsMsg(
            InstallmentEngine.salaryGaps(
                plans,
                posts.map { it.dateTime },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH)
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    /** تنبيهات الأرصدة الخاصة بنطاق المركزي فقط (BalanceAlertsView.scoped("central")). */
    val balanceAlerts: StateFlow<List<BalanceAlert>> = balanceAlertRepository.getAll()
        .map { list -> list.filter { CentralEngine.isCentralAlertBank(it.bank) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** عدّاد الرسايل القريبة (near-miss) لكل قاعدة في نطاق المركزي. */
    val centralNearMissByRule: StateFlow<Map<String, Int>> = nearMissRepository.getAll()
        .map { list ->
            list.filter { it.scope == CentralEngine.OPENING_SCOPE }
                .groupingBy { it.ruleId }
                .eachCount()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** عدّاد الرسايل القريبة الإجمالي في نطاق المركزي (🔴 على العنوان). */
    val centralNearMissCount: StateFlow<Int> = nearMissRepository.getAll()
        .map { list -> list.count { it.scope == CentralEngine.OPENING_SCOPE } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _refreshTick = MutableStateFlow(0)

    /**
     * رسائل الـSMS في نطاق المركزي: من تاريخ بدء الاحتساب إن وُجد وإلا آخر 180 يوم.
     * تُقرأ في IO وتُعاد عند تغيير تاريخ البدء أو الضغط على تحديث.
     */
    val smsMessages: StateFlow<List<CentralEngine.SmsMsg>> = combine(
        opening.map { it?.start ?: 0L }.distinctUntilChanged(),
        _refreshTick
    ) { start, _ -> start }
        .flatMapLatest { start ->
            flow {
                val cutoff = if (start > 0L) start else SmsCutoff.ago()
                val msgs = withContext(Dispatchers.IO) {
                    runCatching {
                        SmsReader.invalidate()
                        SmsReader.read(appContext, cutoff)
                    }.getOrDefault(emptyList())
                }
                emit(msgs.map { CentralEngine.SmsMsg(it.addr, it.body, it.dt) })
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // ترحيل أقساط المركزي المستحقة مرة عند الدخول (نظير InstallmentEngine.settleCentral)
        viewModelScope.launch {
            runCatching {
                val plans = installmentPlanRepository.getByCard(CentralEngine.CENTRAL_OWNER).first()
                val dates = salaryRepository.getAll().first().map { it.dateTime }
                val due = InstallmentEngine.settle(plans, dates, System.currentTimeMillis())
                for (after in due) {
                    val before = plans.firstOrNull { it.id == after.id }
                    installmentPlanRepository.update(after)
                    recordPosted(before, after, dates)
                }
            }
        }
    }

    private suspend fun recordPosted(
        before: InstallmentPlan?,
        after: InstallmentPlan,
        dates: List<String>
    ) {
        val from = before?.posted ?: 0
        val to = after.posted
        if (to <= from) return
        val now = System.currentTimeMillis()
        for (seq in (from + 1)..to) {
            val due = InstallmentEngine.dueDate(after, seq - 1, dates)
            val stamp = if (due > 0L) due else now
            runCatching {
                installmentPostedRepository.insert(
                    InstallmentPosted(
                        id = after.id + "#" + seq,
                        planId = after.id,
                        cardId = after.cardId.ifBlank { CentralEngine.CENTRAL_OWNER },
                        seq = seq,
                        amount = InstallmentEngine.amountAt(after, seq - 1),
                        dateTime = SimpleDateFormat(CentralEngine.FMT, Locale.US).format(Date(stamp)),
                        stamp = stamp
                    )
                )
            }
        }
    }

    /** زر التحديث: يمسح كاش الرسايل ويعيد القراءة. */
    fun refresh() {
        _refreshTick.value = _refreshTick.value + 1
    }

    fun selectCard(id: String) { _selectedCardId.value = id }

    fun addCard(card: CentralCard) {
        viewModelScope.launch { runCatching { cardRepository.insert(card) } }
    }

    fun updateCard(card: CentralCard) {
        viewModelScope.launch { runCatching { cardRepository.update(card) } }
    }

    fun deleteCard(id: String) {
        viewModelScope.launch {
            runCatching {
                cardRepository.deleteById(id)
                if (_selectedCardId.value == id) _selectedCardId.value = null
            }
        }
    }

    fun addRule(rule: CentralRule) {
        val clean = rule.copy(
            text = rule.text.trim(),
            kind = rule.kind.ifBlank { CentralEngine.KIND_DEDUCT }
        )
        if (clean.centralCardId.isBlank() || clean.text.isEmpty()) return
        viewModelScope.launch { runCatching { ruleRepository.insert(clean) } }
    }

    /** تعديل قاعدة (نص/نوع) — REPLACE بنفس المعرّف. */
    fun updateRule(rule: CentralRule) {
        val clean = rule.copy(
            text = rule.text.trim(),
            kind = rule.kind.ifBlank { CentralEngine.KIND_DEDUCT }
        )
        if (clean.id.isBlank() || clean.text.isEmpty()) return
        viewModelScope.launch { runCatching { ruleRepository.insert(clean) } }
    }

    fun updateRule(id: String, text: String, kind: String) {
        val clean = text.trim()
        if (id.isBlank() || clean.isEmpty()) return
        val current = rules.value.firstOrNull { it.id == id } ?: return
        updateRule(current.copy(text = clean, kind = kind))
    }

    fun deleteRule(id: String) {
        viewModelScope.launch { runCatching { ruleRepository.deleteById(id) } }
    }

    fun addManual(manual: CentralManual) {
        viewModelScope.launch {
            runCatching {
                val saved = if (manual.stamp > 0L) manual else manual.copy(stamp = System.currentTimeMillis())
                manualRepository.insert(saved)
            }
        }
    }

    /** تعديل حركة يدوية موجودة (نظير CentralManPopUi.manPop) مع الحفاظ على معرّفها وختمها. */
    fun updateManual(id: Long, amount: Double, dateTime: String, purpose: String) {
        viewModelScope.launch {
            runCatching {
                val cardId = _selectedCardId.value
                val candidates = if (!cardId.isNullOrBlank()) {
                    manualRepository.getByCard(cardId).first()
                } else {
                    manuals.value
                }
                val current = candidates.firstOrNull { it.id == id }
                    ?: manuals.value.firstOrNull { it.id == id }
                    ?: return@runCatching
                manualRepository.insert(
                    current.copy(
                        amount = amount,
                        dateTime = CentralEngine.flat(dateTime),
                        purpose = purpose.trim()
                    )
                )
            }
        }
    }

    fun deleteManual(id: Long) {
        viewModelScope.launch { runCatching { manualRepository.deleteById(id) } }
    }

    /** إضافة قالب رسالة «برجاء تسجيل مرتب شهر X» لطلبات الريكوست بدون تكرار. */
    fun ensureSalaryRequest(monthName: String) {
        val clean = monthName.trim()
        if (clean.isEmpty()) return
        val text = "برجاء تسجيل مرتب شهر $clean"
        viewModelScope.launch {
            runCatching {
                val existing = requestTemplateRepository.getAll().first()
                if (existing.none { it.text == text }) {
                    requestTemplateRepository.insert(RequestTemplate(text = text))
                }
            }
        }
    }

    suspend fun calculateBalance(cardId: String): Double {
        return manualRepository.getByCard(cardId).first().sumOf { it.amount }
    }

    // ─── الرصيد الافتتاحي (OpeningRepository، نطاق "central") ───

    fun saveOpeningBalance(balance: Double) {
        viewModelScope.launch {
            runCatching {
                val current = openingRepository.getOnce(CentralEngine.OPENING_SCOPE)
                openingRepository.upsert(
                    Opening(
                        scope = CentralEngine.OPENING_SCOPE,
                        start = current?.start ?: 0L,
                        balance = balance
                    )
                )
            }
        }
    }

    fun saveOpeningStart(start: Long) {
        viewModelScope.launch {
            runCatching {
                val current = openingRepository.getOnce(CentralEngine.OPENING_SCOPE)
                openingRepository.upsert(
                    Opening(
                        scope = CentralEngine.OPENING_SCOPE,
                        start = start,
                        balance = current?.balance ?: 0.0
                    )
                )
            }
        }
    }

    fun clearOpeningBalance() {
        viewModelScope.launch {
            runCatching {
                val current = openingRepository.getOnce(CentralEngine.OPENING_SCOPE)
                openingRepository.upsert(
                    Opening(
                        scope = CentralEngine.OPENING_SCOPE,
                        start = current?.start ?: 0L,
                        balance = 0.0
                    )
                )
            }
        }
    }

    fun clearOpeningStart() {
        viewModelScope.launch {
            runCatching {
                val current = openingRepository.getOnce(CentralEngine.OPENING_SCOPE)
                openingRepository.upsert(
                    Opening(
                        scope = CentralEngine.OPENING_SCOPE,
                        start = 0L,
                        balance = current?.balance ?: 0.0
                    )
                )
            }
        }
    }
}
