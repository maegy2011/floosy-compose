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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.presentation.viewmodel.BankCardViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardEditorScreen(
    cardId: String?,
    onBack: () -> Unit,
) {
    val vm: BankCardViewModel = hiltViewModel()
    val selected by vm.selectedCard.collectAsStateWithLifecycle()

    LaunchedEffect(cardId) {
        if (cardId != null) vm.selectCard(cardId)
    }

    var name by remember { mutableStateOf("") }
    var accountNo by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf("حساب Debit") }
    var message by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("0") }
    var periodStart by remember { mutableStateOf("0") }

    LaunchedEffect(selected) {
        selected?.let { c ->
            name = c.name
            accountNo = c.accountNo
            accountType = c.accountType
            message = c.message
            balance = c.balance.toString()
            periodStart = c.periodStart.toString()
        }
    }

    val nameError = name.isBlank()
    val balanceValue = balance.toDoubleOrNull()
    val balanceError = balanceValue == null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (cardId == null) "إضافة كارت" else "تعديل كارت", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
            OutlinedTextField(
                value = accountType,
                onValueChange = { accountType = it },
                label = { Text("نوع الحساب") },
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
            OutlinedTextField(
                value = periodStart,
                onValueChange = { periodStart = it },
                label = { Text("بداية الفترة (timestamp)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        val card = BankCard(
                            id = cardId ?: UUID.randomUUID().toString(),
                            name = name,
                            accountNo = accountNo,
                            accountType = accountType,
                            message = message,
                            balance = balanceValue ?: 0.0,
                            periodStart = periodStart.toLongOrNull() ?: 0L,
                        )
                        if (cardId == null) vm.add(card) else vm.update(card)
                        onBack()
                    },
                    enabled = !nameError && !balanceError,
                ) { Text("حفظ") }
                TextButton(onClick = onBack) { Text("إلغاء") }
            }
            AnimatedVisibility(visible = nameError || balanceError) {
                Text("يرجى تصحيح الأخطاء", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
