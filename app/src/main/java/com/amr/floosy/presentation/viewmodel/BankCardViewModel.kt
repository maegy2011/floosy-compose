package com.amr.floosy.presentation.viewmodel

import android.content.Context
import com.amr.floosy.domain.model.AdminFee
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.BankMovement
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.model.TransferFee
import com.amr.floosy.data.sms.SmsCutoff
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.domain.engine.BankAhliEngine
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.DebtTemplateRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.InstallmentPostedRepository
import com.amr.floosy.domain.repository.OpModeRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import com.amr.floosy.domain.repository.TransferFeeRepository
import com.amr.floosy.domain.repository.VisaMonthOpRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

@HiltViewModel
class BankCardViewModel @Inject constructor(
    private val repository: BankCardRepository,
    val movementRepository: BankMovementRepository,
    private val smsRuleRepository: SmsRuleRepository? = null,
    private val adminFeeRepository: AdminFeeRepository? = null,
    private val transferFeeRepository: TransferFeeRepository? = null,
    private val openingRepository: OpeningRepository? = null,
    private val installmentPlanRepository: InstallmentPlanRepository? = null,
    private val installmentPostedRepository: InstallmentPostedRepository? = null,
    private val visaMonthOpRepository: VisaMonthOpRepository? = null,
    private val debtTemplateRepository: DebtTemplateRepository? = null,
    @ApplicationContext private val appContext: Context? = null,
) : ViewModel() {

    val cards: StateFlow<List<BankCard>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<UiState<List<BankCard>>> = repository.getAll()
        .map { UiState.Success(it) as UiState<List<BankCard>> }
        .catch { emit(UiState.Error(it.message ?: "خطأ") as UiState<List<BankCard>>) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading as UiState<List<BankCard>>)

    private val _selectedCard = MutableStateFlow<BankCard?>(null)
    val selectedCard: StateFlow<BankCard?> = _selectedCard.asStateFlow()

    fun selectCard(id: String) {
        viewModelScope.launch {
            _selectedCard.value = repository.getById(id)
        }
    }

    fun add(card: BankCard) {
        viewModelScope.launch { runCatching { repository.insert(card) } }
    }

    fun update(card: BankCard) {
        viewModelScope.launch { runCatching { repository.update(card) } }
    }

    fun delete(card: BankCard) {
        viewModelScope.launch { runCatching { cascadeDelete(card) } }
    }

    fun deleteById(id: String) {
        viewModelScope.launch {
            runCatching {
                val card = repository.getById(id)
                if (card != null) cascadeDelete(card) else repository.deleteById(id)
            }
        }
    }

    /** حذف الكارت وكل ما يتبعه (نظير BankCardsStore.delete القديمة). */
    private suspend fun cascadeDelete(card: BankCard) {
        val id = card.id
        runCatching { movementRepository.deleteByCard(id) }
        runCatching { smsRuleRepository?.deleteByCard(id) }
        runCatching { adminFeeRepository?.delete(id) }
        val feeKey = card.bankId.takeIf { it.isNotBlank() } ?: id
        runCatching { transferFeeRepository?.deleteByBank(feeKey) }
        runCatching { openingRepository?.delete(id) }
        // خطط الأقساط للكارت: A_<id> (المفتاح القديم) وكذلك <id> (المفتاح الحالي)
        for (owner in listOf("A_$id", id)) {
            val plans = runCatching {
                installmentPlanRepository?.getByCard(owner)?.first()
            }.getOrNull().orEmpty()
            for (plan in plans) {
                runCatching { installmentPostedRepository?.deleteByPlan(plan.id) }
                runCatching { installmentPlanRepository?.deleteById(plan.id) }
            }
        }
        runCatching { visaMonthOpRepository?.deleteByCard(id) }
        runCatching { debtTemplateRepository?.deleteById(id) }
        runCatching { deleteImageFile(card.image) }
        runCatching {
            appContext?.getSharedPreferences("dbt_$id", Context.MODE_PRIVATE)
                ?.edit()?.clear()?.apply()
        }
        repository.delete(card)
    }

    /** حذف صورة الكارت من filesDir أو مسار مطلق. */
    private fun deleteImageFile(path: String) {
        val ctx = appContext ?: return
        val raw = path.trim()
        if (raw.isEmpty() || !raw.contains('.')) return
        try {
            val f = if (raw.startsWith("/")) File(raw) else File(ctx.filesDir, raw)
            if (f.exists() && f.isFile) f.delete()
        } catch (_: Exception) {
            // مسار غير قابل للقراءة؛ تجاهله آمن
        }
    }

    /** إضافة حركة يدوية على الكارت بتاريخ ووقت الآن (توقيت الجهاز). */
    fun addMovement(card: BankCard?, cardId: String, amount: Double, purpose: String) {
        viewModelScope.launch {
            runCatching {
                movementRepository.insert(
                    BankMovement(
                        cardId = cardId,
                        amount = amount,
                        account = card?.accountNo ?: "",
                        type = "يدوي",
                        dateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                        stamp = System.currentTimeMillis(),
                        purpose = purpose,
                    )
                )
            }
        }
    }
}

/** ملخص حركات كارت: العدد والمجموع وآخر تاريخ. */
data class MovementSummary(
    val count: Int = 0,
    val total: Double = 0.0,
    val lastDate: String = "",
)

/**
 * مصاريف الكارت لشاشة التفاصيل: المصاريف الإدارية ومصاريف التحويل لكل قاعدة رسائل.
 * مفتاح مصاريف التحويل = bankId لو الكارت مربوط ببنك، وإلا معرّف الكارت نفسه.
 */
@HiltViewModel
class BankFeesViewModel @Inject constructor(
    private val adminFeeRepository: AdminFeeRepository,
    private val transferFeeRepository: TransferFeeRepository,
    private val smsRuleRepository: SmsRuleRepository,
) : ViewModel() {

    private val _adminFee = MutableStateFlow<AdminFee?>(null)
    val adminFee: StateFlow<AdminFee?> = _adminFee.asStateFlow()

    private val _rules = MutableStateFlow<List<SmsRule>>(emptyList())
    val rules: StateFlow<List<SmsRule>> = _rules.asStateFlow()

    private val _transferFees = MutableStateFlow<List<TransferFee>>(emptyList())
    val transferFees: StateFlow<List<TransferFee>> = _transferFees.asStateFlow()

    fun load(cardId: String, feeKey: String) {
        viewModelScope.launch {
            _adminFee.value = runCatching { adminFeeRepository.get(cardId) }.getOrNull()
            val cardRules = runCatching { smsRuleRepository.getByCardOnce(cardId) }.getOrDefault(emptyList())
            _rules.value = cardRules
            _transferFees.value = runCatching {
                transferFeeRepository.getByBank(feeKey).first()
            }.getOrDefault(emptyList())
        }
    }

    fun saveAdminFee(cardId: String, amount: Double, mode: Int) {
        viewModelScope.launch {
            val history = _adminFee.value?.history ?: ""
            val fee = AdminFee(cardId = cardId, amount = amount, mode = mode, history = history)
            runCatching { adminFeeRepository.upsert(fee) }
            _adminFee.value = runCatching { adminFeeRepository.get(cardId) }.getOrNull() ?: fee
        }
    }

    fun saveTransferFee(feeKey: String, targetKey: String, mode: Int, value: Double) {
        viewModelScope.launch {
            runCatching {
                transferFeeRepository.upsert(
                    TransferFee(bankId = feeKey, targetKey = targetKey, mode = mode, value = value)
                )
            }
            _transferFees.value = runCatching {
                transferFeeRepository.getByBank(feeKey).first()
            }.getOrDefault(emptyList())
        }
    }
}

/**
 * شاشة بنك الأهلي: الكروت مع أرصدتها وملخص حركاتها ومصاريفها الإدارية
 * ومصاريف التحويل لكل قاعدة — تجميع مباشر فوق المستودعات الموجودة.
 */
@HiltViewModel
class BankAhliViewModel @Inject constructor(
    private val bankCardRepository: BankCardRepository,
    private val bankMovementRepository: BankMovementRepository,
    private val adminFeeRepository: AdminFeeRepository,
    private val transferFeeRepository: TransferFeeRepository,
    private val smsRuleRepository: SmsRuleRepository,
    @ApplicationContext private val appContext: Context,
    private val openingRepository: OpeningRepository,
    private val installmentPlanRepository: InstallmentPlanRepository,
    private val salaryPostRepository: SalaryPostRepository,
    private val opModeRepository: OpModeRepository,
    private val debtTemplateRepository: DebtTemplateRepository,
) : ViewModel() {

    val cards: StateFlow<List<BankCard>> = bankCardRepository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _adminFees = MutableStateFlow<Map<String, AdminFee>>(emptyMap())
    val adminFees: StateFlow<Map<String, AdminFee>> = _adminFees.asStateFlow()

    private val _rules = MutableStateFlow<Map<String, List<SmsRule>>>(emptyMap())
    val rules: StateFlow<Map<String, List<SmsRule>>> = _rules.asStateFlow()

    private val _transferFees = MutableStateFlow<Map<String, List<TransferFee>>>(emptyMap())
    val transferFees: StateFlow<Map<String, List<TransferFee>>> = _transferFees.asStateFlow()

    private val _summaries = MutableStateFlow<Map<String, MovementSummary>>(emptyMap())
    val summaries: StateFlow<Map<String, MovementSummary>> = _summaries.asStateFlow()

    /** عمليات كارت من الرسايل + الحركات المحسوبة (بعد مطابقة القواعد). */
    private val _opsByCard = MutableStateFlow<Map<String, List<BankAhliEngine.OpRow>>>(emptyMap())
    val opsByCard: StateFlow<Map<String, List<BankAhliEngine.OpRow>>> = _opsByCard.asStateFlow()

    /** الإجمالي المحسوب لكل كارت. */
    private val _totalsByCard = MutableStateFlow<Map<String, Double>>(emptyMap())
    val totalsByCard: StateFlow<Map<String, Double>> = _totalsByCard.asStateFlow()

    /** رسالة الشهور الناقصة من جدول المرتب لكل كارت (فاضية لو مفيش نقص). */
    private val _gapsByCard = MutableStateFlow<Map<String, String>>(emptyMap())
    val gapsByCard: StateFlow<Map<String, String>> = _gapsByCard.asStateFlow()

    private val _opsLoading = MutableStateFlow(false)
    val opsLoading: StateFlow<Boolean> = _opsLoading.asStateFlow()

    private val _opsError = MutableStateFlow<String?>(null)
    val opsError: StateFlow<String?> = _opsError.asStateFlow()

    init {
        viewModelScope.launch {
            bankCardRepository.getAll().collectLatest { list ->
                reload(list)
                computeOps(list)
            }
        }
    }

    /** إعادة حساب عمليات الرسايل والإجماليات من الرسايل الحية (زر التحديث). */
    fun refresh() {
        viewModelScope.launch {
            val list = runCatching { bankCardRepository.getAll().first() }
                .getOrDefault(cards.value)
            computeOps(list)
        }
    }

    private suspend fun computeOps(list: List<BankCard>) {
        if (list.isEmpty()) {
            _opsByCard.value = emptyMap()
            _totalsByCard.value = emptyMap()
            _gapsByCard.value = emptyMap()
            _opsError.value = null
            return
        }
        _opsLoading.value = true
        _opsError.value = null
        try {
            val salaryDates: List<String> = runCatching {
                salaryPostRepository.getAll().first().map { it.dateTime }
            }.getOrDefault(emptyList())
            val allMessages = withContext(Dispatchers.IO) {
                SmsReader.invalidate()
                SmsReader.read(appContext, SmsCutoff.ago()).map {
                    BankAhliEngine.MsgData(it.addr, it.body, it.dt)
                }
            }
            val opModes: Map<String, Int> = runCatching {
                opModeRepository.getAll().first()
                    .filter { it.bank == BankAhliEngine.BANK_KEY }
                    .associate { it.opKey to it.mode }
            }.getOrDefault(emptyMap())
            val nowCal = Calendar.getInstance()
            val nowYear = nowCal.get(Calendar.YEAR)
            val nowMonth = nowCal.get(Calendar.MONTH)
            val now = nowCal.timeInMillis
            // المدفوع مقدمًا يُعالج أولًا لأن إيداعاته المحسوبة تُحقن في الديبت
            val ordered = list.sortedBy { if (BankAhliEngine.isPrepaid(it.accountType)) 0 else 1 }
            val opsMap = HashMap<String, List<BankAhliEngine.OpRow>>()
            val totalsMap = HashMap<String, Double>()
            val gapsMap = HashMap<String, String>()
            val deposits = ArrayList<BankAhliEngine.Deposit>()

            for (card in ordered) {
                val prepaid = BankAhliEngine.isPrepaid(card.accountType)
                val visa = BankAhliEngine.isVisa(card.accountType)
                val rules = runCatching { smsRuleRepository.getByCardOnce(card.id) }
                    .getOrDefault(emptyList())
                val opening = runCatching { openingRepository.getOnce(card.id) }.getOrNull()
                val openingStart = opening?.start ?: 0L
                val plans = runCatching { installmentPlanRepository.getByCard(card.id).first() }
                    .getOrDefault(emptyList())
                val posted = ArrayList<BankAhliEngine.OpRow>()
                for (plan in plans) {
                    val postedCount = plan.posted.coerceAtLeast(0).coerceAtMost(plan.count)
                    for (k in 0 until postedCount) {
                        val due = InstallmentEngine.dueDate(plan, k, salaryDates)
                        if (due <= 0L) continue
                        posted.add(
                            BankAhliEngine.OpRow(
                                amount = InstallmentEngine.amountAt(plan, k),
                                account = card.accountNo,
                                type = InstallmentEngine.typeAt(plan, k),
                                dateTime = InstallmentEngine.fmt(due),
                                stamp = due
                            )
                        )
                    }
                }
                val movements = runCatching {
                    bankMovementRepository.getByCard(card.id).first()
                }.getOrDefault(emptyList()).map {
                    BankAhliEngine.MovRow(it.amount, it.account, it.type, it.dateTime, it.stamp)
                }
                val adminFee = runCatching { adminFeeRepository.get(card.id) }.getOrNull()
                val transferFees = runCatching {
                    transferFeeRepository.getByBank(feeKeyOf(card)).first()
                }.getOrDefault(emptyList())
                val defaultCutoff = SmsCutoff.card(card.periodStart, openingStart)
                val cutoff = when {
                    prepaid -> if (openingStart > 0L) openingStart else startOfMonth(now)
                    !visa -> if (openingStart > 0L) openingStart else defaultCutoff
                    else -> defaultCutoff
                }
                val gaps = runCatching {
                    BankAhliEngine.salaryGaps(plans, salaryDates, nowYear, nowMonth)
                }.getOrDefault("")
                val input = BankAhliEngine.CardInput(
                    cardId = card.id,
                    accountNo = card.accountNo,
                    accountType = card.accountType,
                    balance = card.balance,
                    periodStart = card.periodStart,
                    periodBalance = card.periodBalance,
                    rules = rules,
                    debtTemplate = debtTemplateFor(card.id),
                    cutoff = cutoff,
                    openingHas = opening != null,
                    openingValue = opening?.balance ?: 0.0,
                    openingSavedAt = 0L,
                    movements = movements,
                    posted = posted,
                    adminFeeAmount = adminFee?.amount ?: 0.0,
                    adminFeeMode = adminFee?.mode ?: 0,
                    adminFeeHistory = adminFee?.history ?: "",
                    transferFees = transferFees,
                    prepaidDeposits = if (prepaid) emptyList() else deposits.toList(),
                    opModes = opModes,
                    gaps = gaps,
                    now = now
                )
                val calc = BankAhliEngine.buildCardOps(input, allMessages)
                if (prepaid) deposits.addAll(calc.deposits)
                opsMap[card.id] = calc.ops
                totalsMap[card.id] = calc.total
                gapsMap[card.id] = calc.gaps
            }
            _opsByCard.value = opsMap
            _totalsByCard.value = totalsMap
            _gapsByCard.value = gapsMap
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _opsError.value = e.message ?: "تعذر حساب حركات الرسايل"
        } finally {
            _opsLoading.value = false
        }
    }

    private fun startOfMonth(now: Long): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = now
        c.set(Calendar.DAY_OF_MONTH, 1)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private suspend fun debtTemplateFor(cardId: String): String {
        val fromRepo = runCatching { debtTemplateRepository.getOnce(cardId)?.text }
            .getOrNull()
            .orEmpty()
        if (fromRepo.isNotBlank()) return fromRepo
        return runCatching {
            appContext.getSharedPreferences("dbt_$cardId", Context.MODE_PRIVATE)
                .getString("t", "") ?: ""
        }.getOrDefault("")
    }

    private suspend fun reload(list: List<BankCard>) {
        val feeMap = mutableMapOf<String, AdminFee>()
        val rulesMap = mutableMapOf<String, List<SmsRule>>()
        val transferMap = mutableMapOf<String, List<TransferFee>>()
        val summaryMap = mutableMapOf<String, MovementSummary>()
        for (card in list) {
            feeMap[card.id] = runCatching { adminFeeRepository.get(card.id) }.getOrNull()
                ?: AdminFee(cardId = card.id)
            rulesMap[card.id] = runCatching { smsRuleRepository.getByCardOnce(card.id) }
                .getOrDefault(emptyList())
            transferMap[card.id] = runCatching {
                transferFeeRepository.getByBank(feeKeyOf(card)).first()
            }.getOrDefault(emptyList())
            val movements = runCatching { bankMovementRepository.getByCard(card.id).first() }
                .getOrDefault(emptyList())
            summaryMap[card.id] = MovementSummary(
                count = movements.size,
                total = movements.sumOf { it.amount },
                lastDate = movements.maxByOrNull { it.stamp }?.dateTime.orEmpty(),
            )
        }
        _adminFees.value = feeMap
        _rules.value = rulesMap
        _transferFees.value = transferMap
        _summaries.value = summaryMap
    }

    fun reloadNow() {
        viewModelScope.launch {
            reload(cards.value)
            computeOps(cards.value)
        }
    }

    /** حركات كارت واحد لعرضها عند فتح الكارت؛ كارت غير محدد = قائمة فارغة. */
    fun movementsFor(cardId: String?): Flow<List<BankMovement>> =
        if (cardId.isNullOrBlank()) flowOf(emptyList()) else bankMovementRepository.getByCard(cardId)

    fun saveAdminFee(cardId: String, amount: Double, mode: Int) {
        viewModelScope.launch {
            val history = _adminFees.value[cardId]?.history ?: ""
            runCatching {
                adminFeeRepository.upsert(
                    AdminFee(cardId = cardId, amount = amount, mode = mode, history = history)
                )
            }
            reload(cards.value)
            computeOps(cards.value)
        }
    }

    fun saveTransferFee(card: BankCard, targetKey: String, mode: Int, value: Double) {
        viewModelScope.launch {
            runCatching {
                transferFeeRepository.upsert(
                    TransferFee(bankId = feeKeyOf(card), targetKey = targetKey, mode = mode, value = value)
                )
            }
            reload(cards.value)
            computeOps(cards.value)
        }
    }

    companion object {
        fun feeKeyOf(card: BankCard): String =
            card.bankId.takeIf { it.isNotBlank() } ?: card.id
    }
}
