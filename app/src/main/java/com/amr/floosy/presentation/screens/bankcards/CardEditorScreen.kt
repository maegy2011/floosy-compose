package com.amr.floosy.presentation.screens.bankcards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.CardText
import com.amr.floosy.domain.model.DebtTemplate
import com.amr.floosy.domain.repository.CardTextRepository
import com.amr.floosy.domain.repository.DebtTemplateRepository
import com.amr.floosy.presentation.components.CardPhotoPicker
import com.amr.floosy.presentation.viewmodel.BankCardViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

/** حفظ نص الكارت (اسم البنك، آخر ٤ أرقام، الرصيد) في جدول CardText عند حفظ الكارت. */
@HiltViewModel
class CardEditorViewModel @Inject constructor(
    private val cardTextRepository: CardTextRepository,
    private val debtTemplateRepository: DebtTemplateRepository,
) : ViewModel() {
    fun saveCardText(card: BankCard) {
        viewModelScope.launch {
            runCatching {
                cardTextRepository.upsert(
                    CardText(
                        id = card.id,
                        bank = card.bankId,
                        account4 = card.accountNo.takeLast(4),
                        balance = card.balance,
                    )
                )
            }
        }
    }

    /** قالب رسالة ضبط الفوترة الشهري (المديونية) لنفس الكارت — نفس مخزن DebtTemplate القديم. */
    suspend fun loadDebtTemplate(cardId: String): String =
        runCatching { debtTemplateRepository.getOnce(cardId)?.text.orEmpty() }
            .getOrDefault("")

    /** حفظ القالب؛ النص الفارغ يمسح القالب (نفس زر المسح في كارت الفاتورة القديم). */
    fun saveDebtTemplate(cardId: String, text: String) {
        viewModelScope.launch {
            runCatching {
                val clean = text.trim()
                if (clean.isEmpty()) {
                    debtTemplateRepository.deleteById(cardId)
                } else {
                    debtTemplateRepository.upsert(DebtTemplate(cardId = cardId, text = clean))
                }
            }
        }
    }
}

private val CARD_ACCOUNT_TYPES = listOf("حساب Debit", "حساب Visa", "حساب مدفوع مقدما")

private fun formatPeriodDate(millis: Long): String {
    if (millis <= 0L) return "غير محدد"
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardEditorScreen(
    cardId: String? = null,
    onBack: () -> Unit,
) {
    val vm: BankCardViewModel = hiltViewModel()
    val textVm: CardEditorViewModel = hiltViewModel()
    val selected by vm.selectedCard.collectAsStateWithLifecycle()

    // مسار التنقل "card_editor/null" يمرّر النص "null" لكارت جديد.
    val effectiveCardId = cardId?.takeIf { it.isNotBlank() && it != "null" }

    LaunchedEffect(effectiveCardId) {
        if (effectiveCardId != null) vm.selectCard(effectiveCardId)
    }

    val newId = remember(effectiveCardId) { effectiveCardId ?: UUID.randomUUID().toString() }

    var name by remember { mutableStateOf("") }
    var accountNo by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf(CARD_ACCOUNT_TYPES[0]) }
    var message by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("0") }
    var bankId by remember { mutableStateOf("") }
    var image by remember { mutableStateOf("") }
    var periodStart by remember { mutableStateOf(0L) }
    var periodBalanceText by remember { mutableStateOf("0") }
    var periodPositive by remember { mutableStateOf(true) }
    var debtTemplate by remember { mutableStateOf("") }
    var showClearPeriod by remember { mutableStateOf(false) }

    var typeExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(selected) {
        selected?.let { c ->
            if (effectiveCardId != null && c.id == effectiveCardId) {
                name = c.name
                accountNo = c.accountNo
                accountType = c.accountType
                message = c.message
                balance = c.balance.toString()
                bankId = c.bankId
                image = c.image
                periodStart = c.periodStart
                periodPositive = c.periodBalance >= 0.0
                periodBalanceText = kotlin.math.abs(c.periodBalance).toString()
                debtTemplate = textVm.loadDebtTemplate(c.id)
            }
        }
    }

    val nameError = name.isBlank()
    val balanceValue = balance.toDoubleOrNull()
    val balanceError = balanceValue == null
    val periodBalanceValue = periodBalanceText.toDoubleOrNull()
    val periodBalanceError = periodBalanceValue == null
    val isVisaAccount = accountType.contains("Visa")
    val typeOptions = remember(accountType) {
        if (accountType.isNotBlank() && accountType !in CARD_ACCOUNT_TYPES) {
            CARD_ACCOUNT_TYPES + accountType
        } else CARD_ACCOUNT_TYPES
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (effectiveCardId == null) "إضافة كارت" else "تعديل كارت", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CardPhotoPicker(
                image = image,
                fileName = "card_$newId.jpg",
                onImageChanged = { image = it },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("الاسم") },
                isError = nameError,
                supportingText = { if (nameError) Text("الاسم مطلوب") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = accountNo,
                onValueChange = { accountNo = it },
                label = { Text("رقم الحساب") },
                modifier = Modifier.fillMaxWidth(),
            )
            ExposedDropdownMenuBox(
                expanded = typeExpanded,
                onExpandedChange = { typeExpanded = it },
            ) {
                OutlinedTextField(
                    value = accountType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("نوع الحساب") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                )
                DropdownMenu(
                    expanded = typeExpanded,
                    onDismissRequest = { typeExpanded = false },
                ) {
                    typeOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                accountType = option
                                typeExpanded = false
                            },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = bankId,
                onValueChange = { bankId = it },
                label = { Text("معرّف البنك (اختياري)") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("ملاحظة") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = balance,
                onValueChange = { balance = it },
                label = { Text("الرصيد") },
                isError = balanceError,
                supportingText = { if (balanceError) Text("رقم غير صالح") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = periodBalanceText,
                    onValueChange = { periodBalanceText = it },
                    label = { Text("رصيد الفترة") },
                    isError = periodBalanceError,
                    supportingText = { if (periodBalanceError) Text("رقم غير صالح") },
                    modifier = Modifier.weight(1f),
                )
                // زر الإشارة (+ / -) زي كارت الفاتورة القديم: الرصيد هنا موجب دائمًا والاتجاه من الزر.
                OutlinedButton(onClick = { periodPositive = !periodPositive }) {
                    Text(
                        if (periodPositive) "+" else "−",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (periodPositive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("بداية الفترة: ${formatPeriodDate(periodStart)}")
                }
                if (effectiveCardId != null && (periodStart > 0L || (periodBalanceValue ?: 0.0) != 0.0)) {
                    OutlinedButton(
                        onClick = { showClearPeriod = true },
                        modifier = Modifier.weight(1f),
                    ) { Text("مسح الفوترة") }
                }
            }
            if (isVisaAccount) {
                OutlinedTextField(
                    value = debtTemplate,
                    onValueChange = { debtTemplate = it },
                    label = { Text("رسالة ضبط الفوترة الشهري (المديونية)") },
                    placeholder = { Text("الصق رسالة مثال لفورمة الرسالة") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        val card = BankCard(
                            id = newId,
                            name = name,
                            accountNo = accountNo,
                            accountType = accountType,
                            message = message,
                            balance = balanceValue ?: 0.0,
                            bankId = bankId,
                            image = image,
                            periodStart = periodStart,
                            periodBalance = if (periodPositive) {
                                kotlin.math.abs(periodBalanceValue ?: 0.0)
                            } else {
                                -kotlin.math.abs(periodBalanceValue ?: 0.0)
                            },
                        )
                        if (effectiveCardId == null) vm.add(card) else vm.update(card)
                        textVm.saveCardText(card)
                        if (isVisaAccount) textVm.saveDebtTemplate(newId, debtTemplate)
                        onBack()
                    },
                    enabled = !nameError && !balanceError && !periodBalanceError,
                ) { Text("حفظ") }
                TextButton(onClick = onBack) { Text("إلغاء") }
            }
            AnimatedVisibility(visible = nameError || balanceError || periodBalanceError) {
                Text("يرجى تصحيح الأخطاء", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showClearPeriod) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showClearPeriod = false },
            title = { Text("مسح الفوترة") },
            text = { Text("تمسح الفوترة دي؟ هيتصفّر تاريخ بداية الفترة ورصيدها وقالب رسالة المديونية.") },
            confirmButton = {
                TextButton(onClick = {
                    periodStart = 0L
                    periodBalanceText = "0"
                    periodPositive = true
                    debtTemplate = ""
                    showClearPeriod = false
                }) { Text("امسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearPeriod = false }) { Text("لأ") }
            },
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = periodStart.takeIf { it > 0L },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        periodStart = millis
                    }
                    showDatePicker = false
                }) { Text("تم") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
