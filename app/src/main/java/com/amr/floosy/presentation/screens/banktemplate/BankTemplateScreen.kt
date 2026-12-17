package com.amr.floosy.presentation.screens.banktemplate

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.amr.floosy.R
import com.amr.floosy.domain.engine.BankAhliEngine
import com.amr.floosy.domain.model.AdminFee
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.BankMovement
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.model.TransferFee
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
import com.amr.floosy.presentation.components.AdminFeeSection
import com.amr.floosy.presentation.components.BalanceBox
import com.amr.floosy.presentation.components.CardGalleryItem
import com.amr.floosy.presentation.components.CardGalleryStrip
import com.amr.floosy.presentation.components.CardImage
import com.amr.floosy.presentation.components.RefreshRow
import com.amr.floosy.presentation.components.TransferFeeSection
import com.amr.floosy.presentation.components.pageOnColor
import com.amr.floosy.presentation.components.rememberPageBackground
import com.amr.floosy.presentation.components.rememberPageColor
import com.amr.floosy.presentation.screens.bankahli.BankAhliOpsSection
import com.amr.floosy.presentation.screens.bankahli.ScopedBalanceAlertsCard
import com.amr.floosy.presentation.screens.home.TileIcons
import com.amr.floosy.presentation.theme.PageColors
import com.amr.floosy.presentation.viewmodel.BadgeViewModel
import com.amr.floosy.presentation.viewmodel.BalanceAlertViewModel
import com.amr.floosy.presentation.viewmodel.MovementSummary
import com.amr.floosy.presentation.viewmodel.calculateBankOps
import com.amr.floosy.presentation.viewmodel.rememberFoldState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/**
 * شاشة قالب البنك العام (نظير BankTemplateActivity التي ترث BankAhliActivity):
 * نفس محرك بنك الأهلي بالكامل — مطابقة الرسايل والأقساط والمصاريف الإدارية
 * ومصاريف التحويل والإجمالي والشهور الناقصة والأرصدة الشهرية — والفرق اسم
 * البنك وأيقونته ومفتاحه فقط.
 */
@HiltViewModel
class BankTemplateViewModel @Inject constructor(
    private val bankCardRepository: BankCardRepository,
    private val bankMovementRepository: BankMovementRepository,
    private val adminFeeRepository: AdminFeeRepository,
    private val transferFeeRepository: TransferFeeRepository,
    private val smsRuleRepository: SmsRuleRepository,
    private val homeTileRepository: HomeTileRepository,
    private val openingRepository: OpeningRepository,
    private val installmentPlanRepository: InstallmentPlanRepository,
    private val salaryPostRepository: SalaryPostRepository,
    private val opModeRepository: OpModeRepository,
    private val debtTemplateRepository: DebtTemplateRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _cards = MutableStateFlow<List<BankCard>>(emptyList())
    val cards: StateFlow<List<BankCard>> = _cards.asStateFlow()

    private val _title = MutableStateFlow("بنك")
    val title: StateFlow<String> = _title.asStateFlow()

    /** اسم أيقونة البلاطة المدمجة (ic_new_*) من بلاطة الرئيسية. */
    private val _iconPath = MutableStateFlow("")
    val iconPath: StateFlow<String> = _iconPath.asStateFlow()

    private val _adminFees = MutableStateFlow<Map<String, AdminFee>>(emptyMap())
    val adminFees: StateFlow<Map<String, AdminFee>> = _adminFees.asStateFlow()

    private val _rules = MutableStateFlow<Map<String, List<SmsRule>>>(emptyMap())
    val rules: StateFlow<Map<String, List<SmsRule>>> = _rules.asStateFlow()

    private val _transferFees = MutableStateFlow<Map<String, List<TransferFee>>>(emptyMap())
    val transferFees: StateFlow<Map<String, List<TransferFee>>> = _transferFees.asStateFlow()

    private val _summaries = MutableStateFlow<Map<String, MovementSummary>>(emptyMap())
    val summaries: StateFlow<Map<String, MovementSummary>> = _summaries.asStateFlow()

    /** عمليات كارت من الرسايل + الحركات المحسوبة (نظير ops في BankAhliActivity). */
    private val _opsByCard = MutableStateFlow<Map<String, List<BankAhliEngine.OpRow>>>(emptyMap())
    val opsByCard: StateFlow<Map<String, List<BankAhliEngine.OpRow>>> = _opsByCard.asStateFlow()

    /** الإجمالي المحسوب لكل كارت. */
    private val _totalsByCard = MutableStateFlow<Map<String, Double>>(emptyMap())
    val totalsByCard: StateFlow<Map<String, Double>> = _totalsByCard.asStateFlow()

    /** رسالة الشهور الناقصة من جدول المرتب لكل كارت. */
    private val _gapsByCard = MutableStateFlow<Map<String, String>>(emptyMap())
    val gapsByCard: StateFlow<Map<String, String>> = _gapsByCard.asStateFlow()

    /** أرصدة الديبت/المدفوع مقدمًا الشهرية لكل كارت (curByMonth). */
    private val _balancesByMonth = MutableStateFlow<Map<String, Map<String, Double>>>(emptyMap())
    val balancesByMonth: StateFlow<Map<String, Map<String, Double>>> = _balancesByMonth.asStateFlow()

    /** مديونية الفيزا الشهرية لكل كارت (debtByMonth). */
    private val _debtByMonth = MutableStateFlow<Map<String, Map<String, Double>>>(emptyMap())
    val debtByMonth: StateFlow<Map<String, Map<String, Double>>> = _debtByMonth.asStateFlow()

    private val _opsLoading = MutableStateFlow(false)
    val opsLoading: StateFlow<Boolean> = _opsLoading.asStateFlow()

    private val _opsError = MutableStateFlow<String?>(null)
    val opsError: StateFlow<String?> = _opsError.asStateFlow()

    private var boundBankId: String? = null

    /** ربط الشاشة ببنك محدد: يحمّل الاسم والأيقونة من بلاطة الرئيسية ثم يتابع كروت البنك. */
    fun bind(bankId: String) {
        if (bankId.isBlank()) return
        if (boundBankId == bankId) return
        boundBankId = bankId
        viewModelScope.launch {
            val tile = runCatching {
                homeTileRepository.getAllOnce()
                    .firstOrNull { it.refId == bankId || it.id == bankId }
            }.getOrNull()
            _title.value = tile?.title?.takeIf { it.isNotBlank() } ?: "بنك"
            _iconPath.value = tile?.iconPath.orEmpty()
            runCatching {
                bankCardRepository.getByBank(bankId).collectLatest { list ->
                    _cards.value = list
                    reload(list)
                    computeOps(list)
                }
            }
        }
    }

    /** حساب الرسايل والمصاريف والأقساط بمحرك الأهلي الكامل لكروت البنك. */
    private suspend fun computeOps(list: List<BankCard>) {
        if (list.isEmpty()) {
            _opsByCard.value = emptyMap()
            _totalsByCard.value = emptyMap()
            _gapsByCard.value = emptyMap()
            _balancesByMonth.value = emptyMap()
            _debtByMonth.value = emptyMap()
            _opsError.value = null
            return
        }
        _opsLoading.value = true
        _opsError.value = null
        try {
            val calc = calculateBankOps(
                context = appContext,
                bankKey = bankKey(),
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
            _opsByCard.value = calc.opsByCard
            _totalsByCard.value = calc.totalsByCard
            _gapsByCard.value = calc.gapsByCard
            _balancesByMonth.value = calc.balancesByMonth
            _debtByMonth.value = calc.debtByMonth
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _opsError.value = e.message ?: "تعذر حساب حركات الرسايل"
        } finally {
            _opsLoading.value = false
        }
    }

    private fun bankKey(): String = boundBankId?.takeIf { it.isNotBlank() } ?: "tpl"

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
            val list = _cards.value
            reload(list)
            computeOps(list)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val list = _cards.value
            computeOps(list)
        }
    }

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
            reload(_cards.value)
            computeOps(_cards.value)
        }
    }

    fun saveTransferFee(card: BankCard, targetKey: String, mode: Int, value: Double) {
        viewModelScope.launch {
            runCatching {
                transferFeeRepository.upsert(
                    TransferFee(bankId = feeKeyOf(card), targetKey = targetKey, mode = mode, value = value)
                )
            }
            reload(_cards.value)
            computeOps(_cards.value)
        }
    }

    companion object {
        fun feeKeyOf(card: BankCard): String =
            card.bankId.takeIf { it.isNotBlank() } ?: card.id
    }
}

private fun formatTemplateDate(millis: Long): String {
    if (millis <= 0L) return "غير محدد"
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
}

private fun templateLast4(accountNo: String): String {
    val t = accountNo.trim()
    return if (t.length <= 4) t else t.takeLast(4)
}

/**
 * شاشة بنك بقالب عام: الكروت مرتبطة بمعرّف البنك، مع الأرصدة وملخص الحركات
 * وروابط قواعد الرسائل وتفاصيل الكارت وتعديل المصاريف الإدارية والتحويل
 * وجدول عمليات الرسايل المحسوبة (نفس شاشة الأهلي).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankTemplateScreen(
    bankId: String,
    onBack: () -> Unit,
    onCardClick: (String) -> Unit = {},
    onNavigate: (String) -> Unit = {},
) {
    val vm: BankTemplateViewModel = hiltViewModel()
    val badgeVm: BadgeViewModel = hiltViewModel()
    val balanceViewModel: BalanceAlertViewModel = hiltViewModel()
    val cards by vm.cards.collectAsStateWithLifecycle()
    val title by vm.title.collectAsStateWithLifecycle()
    val iconPath by vm.iconPath.collectAsStateWithLifecycle()
    val adminFees by vm.adminFees.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val transferFees by vm.transferFees.collectAsStateWithLifecycle()
    val summaries by vm.summaries.collectAsStateWithLifecycle()
    val opsByCard by vm.opsByCard.collectAsStateWithLifecycle()
    val totalsByCard by vm.totalsByCard.collectAsStateWithLifecycle()
    val gapsByCard by vm.gapsByCard.collectAsStateWithLifecycle()
    val balancesByMonth by vm.balancesByMonth.collectAsStateWithLifecycle()
    val debtByMonth by vm.debtByMonth.collectAsStateWithLifecycle()
    val loading by vm.opsLoading.collectAsStateWithLifecycle()
    val loadError by vm.opsError.collectAsStateWithLifecycle()
    val allAlerts by balanceViewModel.alerts.collectAsStateWithLifecycle()

    LaunchedEffect(bankId) {
        vm.bind(bankId)
        badgeVm.markBankSeen(bankId)
    }

    val scopedAlerts = remember(allAlerts, cards, totalsByCard, title) {
        val cardBalances = cards.associate { it.id to (totalsByCard[it.id] ?: it.balance) }
        val bankBalance = cards.sumOf { totalsByCard[it.id] ?: it.balance }
        BankAhliEngine.scopedAlerts(
            alerts = allAlerts,
            scopeKey = bankId,
            label = title,
            cards = cards,
            cardBalances = cardBalances,
            bankBalance = bankBalance,
        )
    }

    val pageColor = rememberPageColor(PageColors.AHLI)
    val pageBg = rememberPageBackground(PageColors.AHLI)

    Scaffold(
        containerColor = pageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageColor,
                    titleContentColor = pageOnColor(pageColor),
                    navigationIconContentColor = pageOnColor(pageColor),
                    actionIconContentColor = pageOnColor(pageColor)
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val iconRes = TileIcons.resFor(iconPath)
                        if (iconRes != 0) {
                            Image(
                                painter = painterResource(id = iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                contentScale = ContentScale.Fit,
                                colorFilter = ColorFilter.tint(pageOnColor(pageColor))
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(title, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                // زر الإعدادات ⋮ — يفتح إعدادات صفحة البنك المضافة (نظير BankHeaderUi.showDots)
                actions = {
                    IconButton(onClick = { onNavigate("page_settings/$bankId") }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "إعدادات البنك")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "الكروت والمصاريف",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            // صف التحديث كما في قالب بنك الأهلي (RefreshRowUi.row("ahli_" + bankKey()))
            item {
                RefreshRow(
                    key = "ahli_$bankId",
                    onRefresh = { vm.reloadNow() },
                )
            }
            if (scopedAlerts.isNotEmpty()) {
                item(key = "scoped_balance_alerts") {
                    ScopedBalanceAlertsCard(scopedAlerts)
                }
            }
            if (loading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("جاري تحميل الرسايل...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (!loadError.isNullOrBlank()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "تعذر تحميل البيانات: ${loadError.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { vm.reloadNow() }) { Text("حاول مرة تانية") }
                    }
                }
            }
            item {
                CardGalleryStrip(
                    items = cards.map { c ->
                        CardGalleryItem(
                            id = c.id,
                            name = c.name,
                            subtitle = "رقم الحساب: ****${templateLast4(c.accountNo)}",
                            image = c.image,
                        )
                    },
                    onItemClick = { item -> onCardClick(item.id) },
                )
            }
            if (cards.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("لا توجد كروت لهذا البنك", style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "ضيف كارت من الإعدادات عشان تبدأ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            items(cards, key = { it.id }) { card ->
                val fold = rememberFoldState("card_${card.id}")
                val movementsFlow = remember(card.id) { vm.movementsFor(card.id) }
                val movements by movementsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                TemplateCard(
                    card = card,
                    summary = summaries[card.id] ?: MovementSummary(),
                    currentBalance = totalsByCard[card.id] ?: card.balance,
                    gaps = gapsByCard[card.id].orEmpty(),
                    balancesByMonth = balancesByMonth[card.id].orEmpty(),
                    debtByMonth = debtByMonth[card.id].orEmpty(),
                    ops = opsByCard[card.id].orEmpty(),
                    opsTotal = totalsByCard[card.id],
                    opsLoading = loading,
                    opsError = loadError,
                    adminFeeAmount = adminFees[card.id]?.amount ?: 0.0,
                    adminFeeMode = adminFees[card.id]?.mode ?: 0,
                    cardRules = rules[card.id].orEmpty(),
                    cardTransferFees = transferFees[card.id].orEmpty(),
                    expanded = fold.open,
                    movements = if (fold.open) movements else emptyList(),
                    onToggleExpand = { fold.toggle() },
                    onOpsModeChanged = { vm.refresh() },
                    onSaveAdminFee = { amount, mode -> vm.saveAdminFee(card.id, amount, mode) },
                    onSaveTransferFee = { targetKey, mode, value ->
                        vm.saveTransferFee(card, targetKey, mode, value)
                    },
                    onOpenSmsRules = { onNavigate("sms_rules/${card.id}") },
                    onOpenCard = { onCardClick(card.id) },
                    bankKey = bankId,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplateCard(
    card: BankCard,
    summary: MovementSummary,
    currentBalance: Double,
    gaps: String,
    balancesByMonth: Map<String, Double>,
    debtByMonth: Map<String, Double>,
    ops: List<BankAhliEngine.OpRow>,
    opsTotal: Double?,
    opsLoading: Boolean,
    opsError: String?,
    adminFeeAmount: Double,
    adminFeeMode: Int,
    cardRules: List<SmsRule>,
    cardTransferFees: List<TransferFee>,
    expanded: Boolean,
    movements: List<BankMovement>,
    onToggleExpand: () -> Unit,
    onOpsModeChanged: () -> Unit,
    onSaveAdminFee: (Double, Int) -> Unit,
    onSaveTransferFee: (String, Int, Double) -> Unit,
    onOpenSmsRules: () -> Unit,
    onOpenCard: () -> Unit,
    bankKey: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        card.name.ifBlank { "بدون اسم" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "رقم الحساب: ****${templateLast4(card.accountNo)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                TextButton(onClick = onOpenCard) { Text("التفاصيل") }
            }
            // ─── رسالة الشهور الناقصة من جدول المرتب (cd.gaps القديمة) ───
            if (gaps.isNotBlank()) {
                Text(
                    gaps,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            if (card.image.isNotBlank()) {
                CardImage(
                    image = card.image,
                    contentDescription = card.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.height(8.dp))
            }
            BalanceBox(label = "الرصيد الحالي", value = currentBalance)
            TemplateInfoRow(label = "رصيد الفترة", value = "${card.periodBalance}")
            TemplateInfoRow(label = "بداية الفترة", value = formatTemplateDate(card.periodStart))
            TemplateInfoRow(label = "نوع الحساب", value = card.accountType)
            if (card.bankId.isNotBlank()) TemplateInfoRow(label = "البنك", value = card.bankId)
            // ─── الرصيد السابق/المديونية الشهرية (نظير curByMonth/basePrev/debtByMonth) ───
            if ((BankAhliEngine.isPrepaid(card.accountType) ||
                    BankAhliEngine.isDebit(card.accountType)) && balancesByMonth.isNotEmpty()) {
                val latest = balancesByMonth.keys.maxOrNull()
                if (latest != null) {
                    TemplateInfoRow(
                        label = "رصيد شهر $latest",
                        value = BankAhliEngine.formatMoney(balancesByMonth[latest] ?: 0.0),
                    )
                    val prevKey = balancesByMonth.keys.filter { it < latest }.maxOrNull()
                    if (prevKey != null) {
                        TemplateInfoRow(
                            label = "الرصيد السابق ($prevKey)",
                            value = BankAhliEngine.formatMoney(balancesByMonth[prevKey] ?: 0.0),
                        )
                    }
                }
            }
            if (BankAhliEngine.isVisa(card.accountType) && debtByMonth.isNotEmpty()) {
                val latest = debtByMonth.keys.maxOrNull()
                if (latest != null) {
                    TemplateInfoRow(
                        label = "مديونية شهر $latest",
                        value = BankAhliEngine.formatMoney(debtByMonth[latest] ?: 0.0),
                    )
                    val prevKey = debtByMonth.keys.filter { it < latest }.maxOrNull()
                    if (prevKey != null) {
                        TemplateInfoRow(
                            label = "مديونية الشهر السابق ($prevKey)",
                            value = BankAhliEngine.formatMoney(debtByMonth[prevKey] ?: 0.0),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Text("ملخص الحركات", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            TemplateInfoRow(label = "عدد الحركات", value = "${summary.count}")
            TemplateInfoRow(label = "مجموع المبالغ", value = "${summary.total}")
            TemplateInfoRow(label = "آخر حركة", value = summary.lastDate.ifBlank { "—" })
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenSmsRules) { Text("قواعد الرسائل") }
                OutlinedButton(onClick = onToggleExpand) {
                    Text(if (expanded) "إخفاء المصاريف" else "المصاريف")
                }
            }
            if (expanded) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                AdminFeeSection(
                    amount = adminFeeAmount,
                    mode = adminFeeMode,
                    onSave = onSaveAdminFee,
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                TransferFeeSection(
                    rules = cardRules,
                    fees = cardTransferFees,
                    onSave = onSaveTransferFee,
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                BankAhliOpsSection(
                    cardId = card.id,
                    ops = ops,
                    total = opsTotal,
                    loading = opsLoading,
                    error = opsError,
                    prepaid = BankAhliEngine.isPrepaid(card.accountType),
                    bankKey = bankKey,
                    onModeChanged = onOpsModeChanged,
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text("آخر الحركات", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                if (movements.isEmpty()) {
                    Text(
                        "لا توجد عمليات",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    movements.sortedByDescending { it.stamp }.take(10).forEach { m ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(m.purpose.ifBlank { m.type }, style = MaterialTheme.typography.bodyMedium)
                                Text(m.dateTime, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "${m.amount}",
                                fontWeight = FontWeight.Bold,
                                color = if (m.amount >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateInfoRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
