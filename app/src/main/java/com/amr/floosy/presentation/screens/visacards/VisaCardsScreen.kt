package com.amr.floosy.presentation.screens.visacards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.presentation.components.CardImage
import com.amr.floosy.presentation.viewmodel.VisaCardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisaCardsScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onMonths: (String) -> Unit = {},
) {
    val vm: VisaCardViewModel = hiltViewModel()
    val cards by vm.cards.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<VisaCard?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("كروت الفيزا", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة كارت فيزا")
            }
        },
    ) { padding ->
        AnimatedVisibility(visible = cards.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text("لا توجد كروت فيزا")
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(cards, key = { it.id }) { card ->
                Card(
                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column {
                        CardImage(
                            image = card.image,
                            contentDescription = card.name,
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                        )
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(card.name.ifBlank { "بدون اسم" }, fontWeight = FontWeight.SemiBold)
                            Text("الحساب: ${card.accountNo}", style = MaterialTheme.typography.bodySmall)
                            Text("الرصيد: ${card.balance}", style = MaterialTheme.typography.bodySmall)
                            Text("النوع: ${card.accountType}", style = MaterialTheme.typography.bodySmall)
                            if (card.periodStart > 0L) {
                                Text("رصيد الفترة: ${card.periodBalance}", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { onEdit(card.id) }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "تعديل")
                                }
                                IconButton(onClick = { pendingDelete = card }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                }
                                IconButton(onClick = { onMonths(card.id) }) {
                                    Icon(Icons.Filled.DateRange, contentDescription = "كشوف الفواتير")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف كارت الفيزا") },
            text = {
                Text(
                    "تمسح ${toDelete.name.ifBlank { "الكارت ده" }} ببياناته وكشوفه؟"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(toDelete)
                    pendingDelete = null
                }) { Text("امسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("لأ") }
            },
        )
    }
}
