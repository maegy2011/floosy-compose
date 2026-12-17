package com.amr.floosy.presentation.viewmodel

import android.content.Context
import com.amr.floosy.data.sms.SmsCutoff
import com.amr.floosy.data.sms.SmsReader
import com.amr.floosy.domain.engine.BankAhliEngine
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.DebtTemplateRepository
import com.amr.floosy.domain.repository.HomeTileRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.OpModeRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import com.amr.floosy.domain.repository.TransferFeeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

/**
 * نتيجة حساب عمليات بنك كامل لكل كروته: نفس BankAhliEngine.buildCardOps
 * لكن مع الاحتفاظ بالأرصدة الشهرية (curByMonth) والمديونية الشهرية (debtByMonth)
 * بدل رميها كما في الحساب المباشر.
 */
data class BankOpsCalc(
    val opsByCard: Map<String, List<BankAhliEngine.OpRow>> = emptyMap(),
    val totalsByCard: Map<String, Double> = emptyMap(),
    val gapsByCard: Map<String, String> = emptyMap(),
    val balancesByMonth: Map<String, Map<String, Double>> = emptyMap(),
    val debtByMonth: Map<String, Map<String, Double>> = emptyMap()
)

/**
 * حساب كل كروت بنك واحد بمحرك الأهلي الكامل (رسايل + أقساط + مصاريف إدارية
 * وتحويل + إجمالي + شهر ناقص) وإرجاع الأرصدة والمديونية الشهرية كذلك.
 * bankKey = "ahli" للأهلي، أو معرّف البنك المخصص (نظير bankKey() في BankAhliActivity).
 */
suspend fun calculateBankOps(
    context: Context,
    bankKey: String,
    cards: List<BankCard>,
    movementRepository: BankMovementRepository,
    adminFeeRepository: AdminFeeRepository,
    transferFeeRepository: TransferFeeRepository,
    smsRuleRepository: SmsRuleRepository,
    openingRepository: OpeningRepository,
    installmentPlanRepository: InstallmentPlanRepository,
    salaryPostRepository: SalaryPostRepository,
    opModeRepository: OpModeRepository,
    debtTemplateRepository: DebtTemplateRepository,
): BankOpsCalc {
    if (cards.isEmpty()) return BankOpsCalc()
    val salaryDates: List<String> = runCatching {
        salaryPostRepository.getAll().first().map { it.dateTime }
    }.getOrDefault(emptyList())
    val allMessages = withContext(Dispatchers.IO) {
        SmsReader.invalidate()
        SmsReader.read(context, SmsCutoff.ago()).map {
            BankAhliEngine.MsgData(it.addr, it.body, it.dt)
        }
    }
    val opModes: Map<String, Int> = runCatching {
        opModeRepository.getAll().first()
            .filter { it.bank == bankKey }
            .associate { it.opKey to it.mode }
    }.getOrDefault(emptyMap())
    val nowCal = Calendar.getInstance()
    val nowYear = nowCal.get(Calendar.YEAR)
    val nowMonth = nowCal.get(Calendar.MONTH)
    val now = nowCal.timeInMillis
    // المدفوع مقدمًا يُعالج أولًا لأن إيداعاته المحسوبة تُحقن في الديبت
    val ordered = cards.sortedBy { if (BankAhliEngine.isPrepaid(it.accountType)) 0 else 1 }
    val opsMap = HashMap<String, List<BankAhliEngine.OpRow>>()
    val totalsMap = HashMap<String, Double>()
    val gapsMap = HashMap<String, String>()
    val balancesMap = HashMap<String, Map<String, Double>>()
    val debtMap = HashMap<String, Map<String, Double>>()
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
            movementRepository.getByCard(card.id).first()
        }.getOrDefault(emptyList()).map {
            BankAhliEngine.MovRow(it.amount, it.account, it.type, it.dateTime, it.stamp)
        }
        val adminFee = runCatching { adminFeeRepository.get(card.id) }.getOrNull()
        val feeKey = card.bankId.takeIf { it.isNotBlank() } ?: card.id
        val transferFees = runCatching {
            transferFeeRepository.getByBank(feeKey).first()
        }.getOrDefault(emptyList())
        val defaultCutoff = SmsCutoff.card(card.periodStart, openingStart)
        val cutoff = when {
            prepaid -> if (openingStart > 0L) openingStart else startOfMonthMillis(now)
            !visa -> if (openingStart > 0L) openingStart else defaultCutoff
            else -> defaultCutoff
        }
        val gaps = runCatching {
            BankAhliEngine.salaryGaps(plans, salaryDates, nowYear, nowMonth)
        }.getOrDefault("")
        val debtTpl = runCatching { debtTemplateRepository.getOnce(card.id)?.text }
            .getOrNull()
            .orEmpty()
            .ifBlank {
                runCatching {
                    context.getSharedPreferences("dbt_${card.id}", Context.MODE_PRIVATE)
                        .getString("t", "") ?: ""
                }.getOrDefault("")
            }
        val input = BankAhliEngine.CardInput(
            cardId = card.id,
            accountNo = card.accountNo,
            accountType = card.accountType,
            balance = card.balance,
            periodStart = card.periodStart,
            periodBalance = card.periodBalance,
            rules = rules,
            debtTemplate = debtTpl,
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
        balancesMap[card.id] = calc.balancesByMonth
        debtMap[card.id] = calc.debtByMonth
    }
    return BankOpsCalc(
        opsByCard = opsMap,
        totalsByCard = totalsMap,
        gapsByCard = gapsMap,
        balancesByMonth = balancesMap,
        debtByMonth = debtMap
    )
}

/** بداية الشهر الحالي (نفس startOfMonth في BankCardViewModel). */
fun startOfMonthMillis(now: Long): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = now
    c.set(Calendar.DAY_OF_MONTH, 1)
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

/**
 * الامتداد الشهري لشاشة الأهلي: الأرصدة الشهرية والمديونية الشهرية لكل كارت
 * (نظير curByMonth/basePrev/debtByMonth في BankAhliActivity) + عنوان البنك
 * وأيقونته من بلاطة الرئيسية (نظير BankHeaderUi عبر BankTileStore).
 * ملاحظة: BankAhliViewModel نفسه مُعرَّف في BankCardViewModel.kt (خارج نطاق
 * الملفات المسموحة)، فالحقول الجديدة هنا في ViewModel مصاحب يُستخدم معه.
 */
@HiltViewModel
class BankAhliExtrasViewModel @Inject constructor(
    private val bankCardRepository: BankCardRepository,
    private val bankMovementRepository: BankMovementRepository,
    private val adminFeeRepository: AdminFeeRepository,
    private val transferFeeRepository: TransferFeeRepository,
    private val smsRuleRepository: SmsRuleRepository,
    private val openingRepository: OpeningRepository,
    private val installmentPlanRepository: InstallmentPlanRepository,
    private val salaryPostRepository: SalaryPostRepository,
    private val opModeRepository: OpModeRepository,
    private val debtTemplateRepository: DebtTemplateRepository,
    private val homeTileRepository: HomeTileRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    /** أرصدة الديبت/المدفوع مقدمًا الشهرية لكل كارت (شهر → رصيد). */
    private val _balancesByMonth = MutableStateFlow<Map<String, Map<String, Double>>>(emptyMap())
    val balancesByMonth: StateFlow<Map<String, Map<String, Double>>> = _balancesByMonth.asStateFlow()

    /** مديونية الفيزا الشهرية لكل كارت (شهر → مبلغ سالب). */
    private val _debtByMonth = MutableStateFlow<Map<String, Map<String, Double>>>(emptyMap())
    val debtByMonth: StateFlow<Map<String, Map<String, Double>>> = _debtByMonth.asStateFlow()

    /** عنوان البنك من بلاطة الرئيسية (fallback: بنك الأهلي). */
    private val _title = MutableStateFlow("بنك الأهلي")
    val title: StateFlow<String> = _title.asStateFlow()

    /** اسم أيقونة البلاطة المدمجة (ic_new_*) أو مسار صورة. */
    private val _iconPath = MutableStateFlow("")
    val iconPath: StateFlow<String> = _iconPath.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    init {
        loadTileHeader()
        viewModelScope.launch {
            bankCardRepository.getAll().collectLatest { list ->
                recompute(list)
            }
        }
    }

    private fun loadTileHeader() {
        viewModelScope.launch {
            runCatching { homeTileRepository.getAllOnce() }
                .getOrDefault(emptyList())
                .firstOrNull {
                    it.id == "fix_alahli" ||
                        it.refId.equals("ahli", ignoreCase = true) ||
                        it.refId.equals(BankAhliEngine.BANK_KEY, ignoreCase = true)
                }
                ?.let { tile ->
                    if (tile.title.isNotBlank()) _title.value = tile.title
                    _iconPath.value = tile.iconPath
                }
        }
    }

    /** إعادة حساب الأرصدة والمديونية الشهرية من الرسايل الحية (زر التحديث). */
    fun refresh() {
        viewModelScope.launch {
            val list = runCatching { bankCardRepository.getAll().first() }
                .getOrDefault(emptyList())
            recompute(list)
        }
    }

    private suspend fun recompute(list: List<BankCard>) {
        if (list.isEmpty()) {
            _balancesByMonth.value = emptyMap()
            _debtByMonth.value = emptyMap()
            return
        }
        _loading.value = true
        try {
            val calc = calculateBankOps(
                context = appContext,
                bankKey = BankAhliEngine.BANK_KEY,
                cards = list,
                movementRepository = bankMovementRepository,
                adminFeeRepository = adminFeeRepository,
                transferFeeRepository = transferFeeRepository,
                smsRuleRepository = smsRuleRepository,
                openingRepository = openingRepository,
                installmentPlanRepository = installmentPlanRepository,
                salaryPostRepository = salaryPostRepository,
                opModeRepository = opModeRepository,
                debtTemplateRepository = debtTemplateRepository
            )
            _balancesByMonth.value = calc.balancesByMonth
            _debtByMonth.value = calc.debtByMonth
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // فشل الحساب الشهري لا يمنع عرض الكروت الأساسية
        } finally {
            _loading.value = false
        }
    }
}
