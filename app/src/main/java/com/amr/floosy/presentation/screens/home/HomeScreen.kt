package com.amr.floosy.presentation.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.R
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.HomeTile
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.presentation.viewmodel.HomeViewModel
import kotlinx.coroutines.launch
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val tiles by viewModel.tiles.collectAsStateWithLifecycle()
    val bankCards by viewModel.bankCards.collectAsStateWithLifecycle()
    val visaCards by viewModel.visaCards.collectAsStateWithLifecycle()

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var heroIndex by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newType by remember { mutableIntStateOf(HomeViewModel.TYPE_BANK) }

    val heroCards = remember(bankCards, visaCards) { buildHeroCards(bankCards, visaCards) }
    val safeIndex = if (heroCards.isEmpty()) 0 else heroIndex.coerceIn(0, heroCards.lastIndex)
    val currentHero = heroCards.getOrNull(safeIndex)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("فلوسي فين", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            scrollState.animateScrollTo(
                                minOf(scrollState.maxValue, scrollState.value + 420)
                            )
                        }
                    }) {
                        Icon(Icons.Filled.GridView, contentDescription = "الأقسام")
                    }
                    IconButton(onClick = { onNavigate("settings") }) {
                        Icon(Icons.Filled.Settings, contentDescription = "الإعدادات")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // كارت البطل: معاينة الكروت أو دعوة لإضافة كارت.
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    if (currentHero == null) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onNavigate("card_editor/null") }
                                    .padding(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Add,
                                    contentDescription = "إضافة كارت",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "اضغط لإضافة الكارت",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Text(
                                "مرحباً بك",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate("bank_cards") },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentHero.name.ifBlank { "كارت البنك" },
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentHero.bank,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = currentHero.balance,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = currentHero.line3,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            if (heroCards.size > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    heroCards.indices.forEach { i ->
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 3.dp)
                                                .size(if (i == safeIndex) 10.dp else 8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (i == safeIndex) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f)
                                                )
                                                .clickable { heroIndex = i }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // سطر الأقسام
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "الأقسام",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "تقرير الشهر",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // شبكة الأقسام ٣ أعمدة
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (tiles.isEmpty()) {
                        Text(
                            "لا توجد أقسام",
                            modifier = Modifier.padding(8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        tiles.chunked(3).forEach { rowTiles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowTiles.forEach { tile ->
                                    HomeTileCard(
                                        tile = tile,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val route = routeForTile(tile)
                                            if (route != null) {
                                                onNavigate(route)
                                            } else {
                                                scope.launch { snackbarHostState.showSnackbar("قريبًا") }
                                            }
                                        }
                                    )
                                }
                                repeat(3 - rowTiles.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // زر إضافة خدمة
            OutlinedButton(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("إضافة خدمة")
            }

            Text(
                "AmrAdel@2026 · V2.0.0",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة خدمة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("اسم الخدمة") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = newType == HomeViewModel.TYPE_BANK,
                            onClick = { newType = HomeViewModel.TYPE_BANK },
                            label = { Text("بنك") }
                        )
                        FilterChip(
                            selected = newType == HomeViewModel.TYPE_REQUEST,
                            onClick = { newType = HomeViewModel.TYPE_REQUEST },
                            label = { Text("ريكوست") }
                        )
                        FilterChip(
                            selected = newType == HomeViewModel.TYPE_PHONE,
                            onClick = { newType = HomeViewModel.TYPE_PHONE },
                            label = { Text("اتصالات") }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addTile(newTitle, newType)
                    newTitle = ""
                    showAddDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun HomeTileCard(
    tile: HomeTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val container = when (tile.type) {
        HomeViewModel.TYPE_REQUEST -> MaterialTheme.colorScheme.tertiaryContainer
        HomeViewModel.TYPE_BANK -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val sub = subtitleFor(tile)
    Box(
        modifier = modifier
            .height(88.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Image(
                painter = painterResource(id = iconForTile(tile)),
                contentDescription = tile.title,
                modifier = Modifier
                    .height(34.dp)
                    .widthIn(max = 56.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = tile.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun iconForTile(tile: HomeTile): Int = when (tile.id) {
    "fix_alahli" -> R.drawable.icon_bank_alahli
    "fix_central" -> R.drawable.icon_central_bank
    "fix_we" -> R.drawable.icon_we
    "fix_etisalat" -> R.drawable.icon_etisalat
    "fix_vodafone" -> R.drawable.icon_vodafone
    "fix_request" -> R.drawable.icon_request
    else -> when (tile.type) {
        HomeViewModel.TYPE_REQUEST -> R.drawable.icon_request
        HomeViewModel.TYPE_PHONE -> R.drawable.icon_we
        else -> R.drawable.icon_bank_united
    }
}

private fun subtitleFor(tile: HomeTile): String {
    val sub = when {
        tile.locked -> "ثابت"
        tile.type == HomeViewModel.TYPE_BANK -> "حساب"
        tile.type == HomeViewModel.TYPE_REQUEST -> "طلبات"
        tile.type == HomeViewModel.TYPE_PHONE -> "اتصالات"
        else -> ""
    }
    return if (tile.title.trim().equals(sub.trim(), ignoreCase = true)) "" else sub
}

private fun routeForTile(tile: HomeTile): String? = when (tile.id) {
    "fix_alahli" -> "bank_cards"
    "fix_central" -> "central"
    "fix_request" -> "requests"
    "fix_we", "fix_etisalat", "fix_vodafone" -> null
    else -> when (tile.type) {
        HomeViewModel.TYPE_REQUEST -> "requests"
        HomeViewModel.TYPE_BANK -> "bank_cards"
        else -> null
    }
}

private data class HeroCard(
    val id: String,
    val name: String,
    val bank: String,
    val balance: String,
    val line3: String
)

private fun buildHeroCards(bankCards: List<BankCard>, visaCards: List<VisaCard>): List<HeroCard> {
    val fmt = DecimalFormat("#,##0.##")
    return bankCards.map { c ->
        HeroCard(
            id = c.id,
            name = c.name,
            bank = c.accountType,
            balance = fmt.format(c.balance),
            line3 = "رقم الحساب: ****" + c.accountNo.takeLast(4)
        )
    } + visaCards.map { c ->
        HeroCard(
            id = c.id,
            name = c.name,
            bank = "فيزا",
            balance = fmt.format(c.balance),
            line3 = "رقم الحساب: ****" + c.accountNo.takeLast(4)
        )
    }
}
