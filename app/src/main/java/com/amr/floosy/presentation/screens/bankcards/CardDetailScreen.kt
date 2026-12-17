package com.amr.floosy.presentation.screens.bankcards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.presentation.components.PagerControls
import com.amr.floosy.domain.engine.OpLineEngine
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.presentation.components.AdminFeeSection
import com.amr.floosy.presentation.components.CardImage
import com.amr.floosy.presentation.components.OpLineMenu
import com.amr.floosy.presentation.components.TransferFeeSection
import com.amr.floosy.domain.engine.InstallmentEngine
import com.amr.floosy.domain.model.InstallmentPlan
import com.amr.floosy.presentation.viewmodel.BankCardViewModel
import com.amr.floosy.presentation.viewmodel.BankFeesViewModel
import com.amr.floosy.presentation.viewmodel.InstallmentViewModel
import com.amr.floosy.presentation.viewmodel.OpModeViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatCardDate(millis: Long): String {
    if (millis <= 0L) return "غير محدد"
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
}

private fun feeKeyOf(card: BankCard?, cardId: String): String {
    val bank = card?.bankId.orEmpty()
    return if (bank.isNotBlank()) bank else cardId
}

/** عدد صفوف الحركات في الصفحة — نفس UiPager.PAGE_SIZE القديم. */
private const val PAGE_SIZE = 20

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(
    cardId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onNavigate: (String) -> Unit = {},
) {
    val vm: BankCardViewModel = hiltViewModel()
    val feesVm: BankFeesViewModel = hiltViewModel()
    val opVm: OpModeViewModel = hiltViewModel()
    val card by vm.selectedCard.collectAsStateWithLifecycle()
    val movements by vm.movementRepository.getByCard(cardId).collectAsStateWithLifecycle(initialValue = emptyList())
    val opModes by opVm.modes.collectAsStateWithLifecycle()
    val modeMap = remember(opModes) { opModes.associate { it.id to it.mode } }
    // الوضع 2 = إخفاء السطر من القائمة؛ الوضع 1 يظل ظاهرًا بدون احتساب.
    val visibleMovements = remember(movements, modeMap, cardId) {
        movements.filter { m ->
            val key = OpLineEngine.opKey(m.dateTime, m.amount, m.type)
            val mode = modeMap[OpLineEngine.modeId(cardId, key)] ?: OpLineEngine.MODE_NORMAL
            OpLineEngine.isVisible(mode)
        }
    }
    var movementPage by remember(cardId) { mutableStateOf(0) }
    val pageCount = if (visibleMovements.isEmpty()) 1
        else (visibleMovements.size + PAGE_SIZE - 1) / PAGE_SIZE
    val safePage = movementPage.coerceIn(0, pageCount - 1)
    val pagedMovements = remember(visibleMovements, safePage) {
        val from = safePage * PAGE_SIZE
        if (from >= visibleMovements.size) emptyList()
        else visibleMovements.subList(from, minOf(from + PAGE_SIZE, visibleMovements.size))
    }
    // صفّح الصفحة لأول صفحة عند تغيّر الكارت أو تغيّر قائمة الحركات.
    LaunchedEffect(cardId, visibleMovements) { movementPage = 0 }
    val adminFee by feesVm.adminFee.collectAsStateWithLifecycle()
    val rules by feesVm.rules.collectAsStateWithLifecycle()
    val transferFees by feesVm.transferFees.collectAsStateWithLifecycle()
    // كارت التقسيط المدمج (نظير InstallmentCardUi القديمة): أقساط الكارت ده فقط
    val installmentsVm: InstallmentViewModel = hiltViewModel()
    val installmentPlans by installmentsVm.plans.collectAsStateWithLifecycle()
    val installmentGaps by installmentsVm.salaryGapsMessage.collectAsStateWithLifecycle()
    val salaryDates by installmentsVm.salaryDates.collectAsStateWithLifecycle()

    LaunchedEffect(cardId) { vm.selectCard(cardId) }
    LaunchedEffect(cardId) { installmentsVm.selectCard(cardId) }
    LaunchedEffect(card) {
        feesVm.load(cardId, feeKeyOf(card, cardId))
    }

    var showAdd by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var purposeText by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf("") }
    var addPositive by remember { mutableStateOf(true) }
    var pendingDeleteCard by remember { mutableStateOf(false) }
    var editingMovement by remember { mutableStateOf<com.amr.floosy.domain.model.BankMovement?>(null) }
    var deletingMovement by remember { mutableStateOf<com.amr.floosy.domain.model.BankMovement?>(null) }
    var installmentExpanded by remember(cardId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(card?.name?.ifBlank { "تفاصيل الكارت" } ?: "تفاصيل الكارت", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { pendingDeleteCard = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف الكارت")
                    }
                    IconButton(onClick = { onEdit(cardId) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "تعديل")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة حركة")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { vectorImage(card) }
            item {
                val c = card
                if (c != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(c.name.ifBlank { "بدون اسم" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text("الحساب: ${c.accountNo}")
                            Text("النوع: ${c.accountType}")
                            if (c.bankId.isNotBlank()) Text("البنك: ${c.bankId}")
                            if (c.message.isNotBlank()) Text("ملاحظة: ${c.message}")
                            Spacer(Modifier.height(8.dp))
                            Text("الرصيد: ${c.balance}", fontWeight = FontWeight.Bold)
                            Text("رصيد الفترة: ${c.periodBalance}")
                            Text("بداية الفترة: ${formatCardDate(c.periodStart)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    Text("جاري تحميل الكارت...", style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onNavigate("sms_rules/$cardId") },
                        modifier = Modifier.weight(1f),
                    ) { Text("قواعد الرسائل") }
                    OutlinedButton(
                        onClick = { onEdit(cardId) },
                        modifier = Modifier.weight(1f),
                    ) { Text("تعديل الكارت") }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("المصاريف", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        AdminFeeSection(
                            amount = adminFee?.amount ?: 0.0,
                            mode = adminFee?.mode ?: 0,
                            onSave = { amount, mode -> feesVm.saveAdminFee(cardId, amount, mode) },
                        )
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(12.dp))
                        TransferFeeSection(
                            rules = rules,
                            fees = transferFees,
                            onSave = { targetKey, mode, value ->
                                feesVm.saveTransferFee(feeKeyOf(card, cardId), targetKey, mode, value)
                            },
                        )
                    }
                }
            }
            // الرصيد الافتتاحي للديبت/المدفوع مقدما فقط؛ الفيزا ليها الفوترة (زي makeEditorCard القديم).
            if (card?.accountType?.contains("Visa") != true) {
                item { CardOpeningSection(scope = cardId) }
            }
            item {
                InstallmentCardSection(
                    plans = installmentPlans,
                    gapMessage = installmentGaps,
                    salaryDates = salaryDates,
                    expanded = installmentExpanded,
                    onToggle = { installmentExpanded = !installmentExpanded },
                    onOpen = { onNavigate("installments?cardId=$cardId") },
                    onDelete = { plan -> installmentsVm.deleteById(plan.id) },
                )
            }
            item {
                Text(
                    "الحركات",
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (visibleMovements.isEmpty()) {
                item {
                    Text(
                        "لا توجد حركات",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(pagedMovements, key = { it.movementId }) { m ->
                val opKey = OpLineEngine.opKey(m.dateTime, m.amount, m.type)
                val mode = modeMap[OpLineEngine.modeId(cardId, opKey)] ?: OpLineEngine.MODE_NORMAL
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.purpose.ifBlank { m.type }, fontWeight = FontWeight.SemiBold)
                            Text(m.dateTime, style = MaterialTheme.typography.bodySmall)
                            if (OpLineEngine.isViewOnly(mode)) {
                                Text(
                                    "بدون احتساب",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${m.amount}",
                                fontWeight = FontWeight.Bold,
                                color = if (m.amount >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                            IconButton(onClick = { editingMovement = m }) {
                                Icon(Icons.Filled.Edit, contentDescription = "تعديل الحركة")
                            }
                            IconButton(onClick = { deletingMovement = m }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "حذف الحركة",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                            OpLineMenu(
                                currentMode = mode,
                                onSelected = { newMode -> opVm.setMode(cardId, opKey, newMode) },
                            )
                        }
                    }
                }
            }
            if (visibleMovements.size > PAGE_SIZE) {
                item {
                    PagerControls(
                        page = safePage,
                        pageCount = pageCount,
                        onPage = { movementPage = it },
                    )
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة حركة يدوية") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { addPositive = !addPositive }) {
                            Text(
                                if (addPositive) "+" else "−",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (addPositive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                            )
                        }
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = {
                                amountText = it
                                addError = ""
                            },
                            label = { Text("المبلغ") },
                            isError = addError.isNotBlank(),
                            supportingText = { if (addError.isNotBlank()) Text(addError) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = purposeText,
                        onValueChange = { purposeText = it },
                        label = { Text("الغرض") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amount = amountText.trim().toDoubleOrNull()
                    if (amount == null) {
                        addError = "اكتب المبلغ بالأرقام"
                    } else {
                        addError = ""
                        val signed = if (addPositive) kotlin.math.abs(amount) else -kotlin.math.abs(amount)
                        vm.addMovement(card, cardId, signed, purposeText)
                        amountText = ""
                        purposeText = ""
                        showAdd = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("إلغاء") }
            },
        )
    }

    if (pendingDeleteCard) {
        AlertDialog(
            onDismissRequest = { pendingDeleteCard = false },
            title = { Text("حذف الكارت") },
            text = {
                Text(
                    "تمسح ${card?.name?.ifBlank { "الكارت ده" } ?: "الكارت ده"} ببياناته وحركاته؟"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteCard = false
                    card?.let { vm.delete(it) }
                    onBack()
                }) { Text("امسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCard = false }) { Text("لأ") }
            },
        )
    }

    val editing = editingMovement
    if (editing != null) {
        var editPositive by remember(editing.movementId) { mutableStateOf(editing.amount >= 0) }
        var editAmount by remember(editing.movementId) {
            mutableStateOf(kotlin.math.abs(editing.amount).toString())
        }
        var editPurpose by remember(editing.movementId) { mutableStateOf(editing.purpose) }
        var editError by remember(editing.movementId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editingMovement = null },
            title = { Text("تعديل المبلغ") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { editPositive = !editPositive }) {
                            Text(
                                if (editPositive) "+" else "−",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (editPositive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                            )
                        }
                        OutlinedTextField(
                            value = editAmount,
                            onValueChange = {
                                editAmount = it
                                editError = ""
                            },
                            label = { Text("المبلغ") },
                            isError = editError.isNotBlank(),
                            supportingText = { if (editError.isNotBlank()) Text(editError) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editPurpose,
                        onValueChange = { editPurpose = it },
                        label = { Text("غرض التحويل (اختياري)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = editAmount.trim().toDoubleOrNull()
                    if (value == null) {
                        editError = "اكتب المبلغ بالأرقام"
                    } else {
                        val signed = if (editPositive) kotlin.math.abs(value) else -kotlin.math.abs(value)
                        scope.launch {
                            runCatching {
                                vm.movementRepository.update(
                                    editing.copy(amount = signed, purpose = editPurpose.trim())
                                )
                            }
                        }
                        editingMovement = null
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingMovement = null }) { Text("إلغاء") }
            },
        )
    }

    val deleting = deletingMovement
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deletingMovement = null },
            title = { Text("حذف الحركة") },
            text = { Text("تمسح الحركة دي؟") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { runCatching { vm.movementRepository.delete(deleting) } }
                    deletingMovement = null
                }) { Text("امسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingMovement = null }) { Text("لأ") }
            },
        )
    }
}

/** صورة الكارت أعلى شاشة التفاصيل (تُخفى لو مفيش صورة). */
@Composable
private fun vectorImage(card: BankCard?) {
    val image = card?.image.orEmpty()
    if (image.isNotBlank()) {
        CardImage(
            image = image,
            contentDescription = card?.name,
            modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(16.dp)),
        )
    }
}

/**
 * كارت التقسيط المطوي المدمج في تفاصيل الكارت — نسخة Compose من InstallmentCardUi.card القديمة:
 * عنوان «كارت التقسيط (n)» يطوي/يفرد، تنبيه شهور المرتب الناقصة، بنود الأقساط
 * (المتبقي + الاستحقاق + التقدم + حذف)، وحالة فراغ «مفيش أقساط لسه».
 * الإضافة والتعديل يفتحان شاشة الأقساط على الكارت ده (installments?cardId=...).
 */
@Composable
private fun InstallmentCardSection(
    plans: List<InstallmentPlan>,
    gapMessage: String,
    salaryDates: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onDelete: (InstallmentPlan) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<InstallmentPlan?>(null) }
    val sorted = remember(plans) { InstallmentEngine.sortedByFirstDate(plans) }
    val now = System.currentTimeMillis()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "كارت التقسيط (${plans.size})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (expanded) "▲" else "▼",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                if (gapMessage.isNotBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                    ) {
                        Text(
                            gapMessage,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(onClick = onOpen) { Text("إضافة أو تعديل قسط") }
                }
                if (sorted.isEmpty()) {
                    Text(
                        "مفيش أقساط لسه",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    for (plan in sorted) {
                        InstallmentMiniRow(
                            plan = plan,
                            salaryDates = salaryDates,
                            now = now,
                            onEdit = onOpen,
                            onDelete = { pendingDelete = plan },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف بند القسط") },
            text = { Text("تمسح بند القسط ده؟") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(toDelete)
                    pendingDelete = null
                }) { Text("امسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("لأ") }
            },
        )
    }
}

/** بند قسط مختصر داخل كارت التقسيط: العنوان والمتبقي فوق ثم الاستحقاق وشريط التقدم. */
@Composable
private fun InstallmentMiniRow(
    plan: InstallmentPlan,
    salaryDates: List<String>,
    now: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val done = plan.count > 0 && plan.posted >= plan.count
    val next = if (done) 0L else InstallmentEngine.nextDue(plan, salaryDates)
    val overdue = !done && next > 0L && next <= now
    val remaining = InstallmentEngine.remaining(plan)
    val progress = if (plan.count > 0) {
        plan.posted.coerceIn(0, plan.count).toFloat() / plan.count.toFloat()
    } else 0f
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    plan.name.ifBlank { "قسط" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    String.format(Locale.US, "%,.2f", remaining),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        done -> MaterialTheme.colorScheme.primary
                        overdue -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            val dueText = when {
                done -> "مكتمل"
                next <= 0L -> "بدون تاريخ استحقاق"
                else -> "الاستحقاق: ${InstallmentEngine.dayStr(next)}"
            }
            val meta = buildString {
                append(plan.posted)
                append(" / ")
                append(plan.count)
                if (InstallmentEngine.isDeclining(plan)) append(" · متناقص")
                if (InstallmentEngine.isSalaryMode(plan)) append(" · مرتب")
            }
            Text(
                "$dueText · $meta",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (plan.count > 0) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onEdit) { Text("تعديل") }
                TextButton(onClick = onDelete) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
