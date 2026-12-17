package com.amr.floosy.presentation.screens.bankahli

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.engine.BankAhliEngine
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.BankMovement
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.domain.model.TransferFee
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
import com.amr.floosy.R
import com.amr.floosy.presentation.screens.home.TileIcons
import com.amr.floosy.presentation.theme.PageColors
import com.amr.floosy.presentation.viewmodel.BadgeViewModel
import com.amr.floosy.presentation.viewmodel.BalanceAlertViewModel
import com.amr.floosy.presentation.viewmodel.BankAhliExtrasViewModel
import com.amr.floosy.presentation.viewmodel.BankAhliViewModel
import com.amr.floosy.presentation.viewmodel.MovementSummary
import com.amr.floosy.presentation.viewmodel.rememberFoldState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatAhliDate(millis: Long): String {
    if (millis <= 0L) return "غير محدد"
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
}

private fun last4(accountNo: String): String {
    val t = accountNo.trim()
    return if (t.length <= 4) t else t.takeLast(4)
}

/**
 * شاشة بنك الأهلي: معرض صور الكروت ثم كل كارت برصيده ورصيد فترته وملخص حركاته،
 * مع محرري المصاريف الإدارية ومصاريف التحويل لكل قاعدة رسائل.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankAhliScreen(
    onBack: () -> Unit,
    onCardClick: (String) -> Unit = {},
    onNavigate: (String) -> Unit = {},
) {
    val vm: BankAhliViewModel = hiltViewModel()
    val extras: BankAhliExtrasViewModel = hiltViewModel()
    val badgeVm: BadgeViewModel = hiltViewModel()
    val balanceViewModel: BalanceAlertViewModel = hiltViewModel()
    val cards by vm.cards.collectAsStateWithLifecycle()
    val adminFees by vm.adminFees.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val transferFees by vm.transferFees.collectAsStateWithLifecycle()
    val summaries by vm.summaries.collectAsStateWithLifecycle()
    val totals by vm.totalsByCard.collectAsStateWithLifecycle()
    val gaps by vm.gapsByCard.collectAsStateWithLifecycle()
    val loading by vm.opsLoading.collectAsStateWithLifecycle()
    val loadError by vm.opsError.collectAsStateWithLifecycle()
    val opsByCard by vm.opsByCard.collectAsStateWithLifecycle()
    val balancesByMonth by extras.balancesByMonth.collectAsStateWithLifecycle()
    val debtByMonth by extras.debtByMonth.collectAsStateWithLifecycle()
    val bankTitle by extras.title.collectAsStateWithLifecycle()
    val bankIconPath by extras.iconPath.collectAsStateWithLifecycle()
    val allAlerts by balanceViewModel.alerts.collectAsStateWithLifecycle()
    var newSmsBadge by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        vm.reloadNow()
        extras.refresh()
        // شارة الرسايل الجديدة تظهر في العنوان قبل التعليم كمشاهدة (نظير newAhliTotal)
        newSmsBadge = badgeVm.bankBadge(BankAhliEngine.BANK_KEY)
        // البنك اتفتح = الرسايل اتشافت (نظير BankCardsStore.setSeen)
        badgeVm.markBankSeen(BankAhliEngine.BANK_KEY)
    }

    val scopedAlerts = remember(allAlerts, cards, totals, bankTitle) {
        val cardBalances = cards.associate { it.id to (totals[it.id] ?: it.balance) }
        val bankBalance = cards.sumOf { totals[it.id] ?: it.balance }
        BankAhliEngine.scopedAlerts(
            alerts = allAlerts,
            scopeKey = BankAhliEngine.BANK_KEY,
            label = bankTitle,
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
                        val iconRes = TileIcons.resFor(bankIconPath)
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
                        Text(bankTitle, fontWeight = FontWeight.Bold)
                        if (newSmsBadge > 0) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (newSmsBadge > 99) "99+" else newSmsBadge.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                // زر الإعدادات ⋮ — يفتح إعدادات صفحة الأهلي (نظير BankHeaderUi.showDots)
                actions = {
                    IconButton(onClick = { onNavigate("page_settings/ahli") }) {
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
            item {
                RefreshRow(
                    key = "ahli",
                    onRefresh = {
                        vm.refresh()
                        extras.refresh()
                    },
                )
            }
            if (scopedAlerts.isNotEmpty()) {
                item(key = "scoped_balance_alerts") {
                    ScopedBalanceAlertsCard(scopedAlerts)
                }
            }
            // ─── حالات التحميل والخطأ العامة (نظير UiState.loading / UiState.error) ───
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
                            subtitle = "رقم الحساب: ****${last4(c.accountNo)}",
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
                            Text("لا توجد كروت بنك", style = MaterialTheme.typography.bodyLarge)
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
                AhliCard(
                    card = card,
                    summary = summaries[card.id] ?: MovementSummary(),
                    currentBalance = totals[card.id] ?: card.balance,
                    gaps = gaps[card.id].orEmpty(),
                    balancesByMonth = balancesByMonth[card.id].orEmpty(),
                    debtByMonth = debtByMonth[card.id].orEmpty(),
                    ops = opsByCard[card.id].orEmpty(),
                    opsTotal = totals[card.id],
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
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AhliCard(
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
                        "رقم الحساب: ****${last4(card.accountNo)}",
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
            InfoRow(label = "رصيد الفترة", value = "${card.periodBalance}")
            InfoRow(label = "بداية الفترة", value = formatAhliDate(card.periodStart))
            InfoRow(label = "نوع الحساب", value = card.accountType)
            if (card.bankId.isNotBlank()) InfoRow(label = "البنك", value = card.bankId)
            // ─── الرصيد السابق/المديونية الشهرية (نظير curByMonth/basePrev/debtByMonth) ───
            if ((BankAhliEngine.isPrepaid(card.accountType) ||
                    BankAhliEngine.isDebit(card.accountType)) && balancesByMonth.isNotEmpty()) {
                val latest = balancesByMonth.keys.maxOrNull()
                if (latest != null) {
                    InfoRow(
                        label = "رصيد شهر $latest",
                        value = BankAhliEngine.formatMoney(balancesByMonth[latest] ?: 0.0),
                    )
                    val prevKey = balancesByMonth.keys.filter { it < latest }.maxOrNull()
                    if (prevKey != null) {
                        InfoRow(
                            label = "الرصيد السابق ($prevKey)",
                            value = BankAhliEngine.formatMoney(balancesByMonth[prevKey] ?: 0.0),
                        )
                    }
                }
            }
            if (BankAhliEngine.isVisa(card.accountType) && debtByMonth.isNotEmpty()) {
                val latest = debtByMonth.keys.maxOrNull()
                if (latest != null) {
                    InfoRow(
                        label = "مديونية شهر $latest",
                        value = BankAhliEngine.formatMoney(debtByMonth[latest] ?: 0.0),
                    )
                    val prevKey = debtByMonth.keys.filter { it < latest }.maxOrNull()
                    if (prevKey != null) {
                        InfoRow(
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
            InfoRow(label = "عدد الحركات", value = "${summary.count}")
            InfoRow(label = "مجموع المبالغ", value = "${summary.total}")
            InfoRow(label = "آخر حركة", value = summary.lastDate.ifBlank { "—" })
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
                    bankKey = BankAhliEngine.BANK_KEY,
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

/** كارت تنبيهات الأرصدة المفلترة لنطاق بنك (نظير BalanceAlertsView.scoped). */
@Composable
fun ScopedBalanceAlertsCard(alerts: List<BankAhliEngine.ScopedAlert>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "تنبيه الأرصدة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
            for (item in alerts) {
                val a = item.alert
                Text(
                    "البنك: ${a.bank.ifBlank { "—" }}" +
                        if (a.account.isNotBlank()) " · ${a.account}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "الحد: ${BankAhliEngine.formatMoney(Math.abs(a.amount))} — الحالي: ${BankAhliEngine.formatMoney(item.balance)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, bold: Boolean = false) {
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
