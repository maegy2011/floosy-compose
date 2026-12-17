package com.amr.floosy.presentation.screens.sms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.presentation.components.FloosyFormat
import com.amr.floosy.presentation.viewmodel.BalanceAlertViewModel
import kotlin.math.abs

/** شاشة تنبيهات الأرصدة: عرض + إضافة (منتقي بنك/حساب من البطاقات + حد بإشارة) + حذف. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceAlertsScreen(
    onBack: () -> Unit = {},
    viewModel: BalanceAlertViewModel = hiltViewModel(),
) {
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تنبيه الأرصدة", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة تنبيه")
            }
        },
    ) { padding ->
        if (alerts.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("لا توجد تنبيهات أرصدة", style = MaterialTheme.typography.bodyLarge)
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(alerts, key = { it.id }) { alert ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val label = alert.bank.ifBlank { "—" } +
                                (if (alert.account.isBlank()) "" else " · ${alert.account}")
                            Text(
                                label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            val negative = alert.amount < 0
                            val sign = if (negative) "↑" else "↓"
                            val direction = if (negative) {
                                "تنبيه عند الارتفاع فوق الحد"
                            } else {
                                "تنبيه عند النزول تحت الحد"
                            }
                            Text(
                                "$sign ${FloosyFormat.money(abs(alert.amount))} — $direction",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        IconButton(onClick = { viewModel.delete(alert.id) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "حذف",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var bank by remember { mutableStateOf("") }
        var account by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var below by remember { mutableStateOf(true) }
        var bankExpanded by remember { mutableStateOf(false) }
        var accExpanded by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf("") }

        val bankNames = remember(cards) {
            cards.map { it.name.trim() }.filter { it.isNotBlank() }.distinct()
        }
        val accOptions = cards
            .filter { bank.isBlank() || it.name.trim() == bank }
            .map { it.accountNo.trim().takeLast(4) }
            .filter { it.isNotBlank() }
            .distinct()

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة تنبيه رصيد") },
            text = {
                Column {
                    ExposedDropdownMenuBox(
                        expanded = bankExpanded,
                        onExpandedChange = { bankExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = bank,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("البنك") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = bankExpanded)
                            },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                        )
                        DropdownMenu(
                            expanded = bankExpanded,
                            onDismissRequest = { bankExpanded = false },
                        ) {
                            if (bankNames.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("أضف بطاقة بنك أولًا") },
                                    onClick = {},
                                    enabled = false,
                                )
                            } else {
                                bankNames.forEach { name ->
                                    DropdownMenuItem(
                                        text = { Text(name) },
                                        onClick = {
                                            bank = name
                                            bankExpanded = false
                                            val opts = cards
                                                .filter { it.name.trim() == name }
                                                .map { it.accountNo.trim().takeLast(4) }
                                                .filter { it.isNotBlank() }
                                                .distinct()
                                            if (account !in opts) {
                                                account = opts.firstOrNull().orEmpty()
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ExposedDropdownMenuBox(
                        expanded = accExpanded,
                        onExpandedChange = { accExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = account,
                            onValueChange = { account = it },
                            label = { Text("رقم الحساب (آخر 4 أرقام)") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExpanded)
                            },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                        )
                        DropdownMenu(
                            expanded = accExpanded,
                            onDismissRequest = { accExpanded = false },
                        ) {
                            if (accOptions.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("لا توجد حسابات") },
                                    onClick = {},
                                    enabled = false,
                                )
                            } else {
                                accOptions.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt) },
                                        onClick = {
                                            account = opt
                                            accExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "اتجاه التنبيه",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = below,
                            onClick = { below = true },
                            label = { Text("تنبيه عند النزول تحت الحد") },
                        )
                        FilterChip(
                            selected = !below,
                            onClick = { below = false },
                            label = { Text("تنبيه عند الارتفاع فوق الحد") },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("حد الرصيد") },
                        isError = error.isNotBlank(),
                        supportingText = {
                            if (error.isNotBlank()) Text(error)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amount = FloosyFormat.latinDigits(amountText.trim())
                            .replace(",", "")
                            .toDoubleOrNull()
                        if (bank.isBlank()) {
                            error = "اختر البنك أولًا"
                        } else if (amount == null) {
                            error = "اكتب المبلغ بالأرقام"
                        } else {
                            // موجب = تنبيه عند النزول تحت الحد، سالب = عند الارتفاع فوقه.
                            val signed = if (below) abs(amount) else -abs(amount)
                            viewModel.add(bank, account, signed)
                            showAdd = false
                        }
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("إلغاء") }
            },
        )
    }
}
