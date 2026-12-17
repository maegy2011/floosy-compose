package com.amr.floosy.presentation.screens.pagesettings

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.R
import com.amr.floosy.data.backup.ScreenBackupManager
import com.amr.floosy.domain.model.BankCard
import com.amr.floosy.domain.model.SmsRule
import com.amr.floosy.presentation.components.CardImage
import com.amr.floosy.presentation.components.CardImageStore
import com.amr.floosy.presentation.components.CardPhotoPicker
import com.amr.floosy.presentation.components.CropStudio
import com.amr.floosy.presentation.screens.bankcards.CardOpeningSection
import com.amr.floosy.presentation.theme.PageColors
import com.amr.floosy.presentation.viewmodel.BankTileAccount
import com.amr.floosy.presentation.viewmodel.BankTileInfo
import com.amr.floosy.presentation.viewmodel.PageSettingsViewModel
import com.amr.floosy.presentation.viewmodel.ScreenBackupViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** اسم الصفحة: أسماء خاصة بالصفحات غير الملونة ثم الرجوع لمكتبة ألوان الصفحات. */
private fun pageTitle(key: String): String = when (key) {
    "bank_cards" -> "كروت البنوك"
    "bank_ahli" -> "بنك الأهلي"
    "visa_cards" -> "كروت الفيزا"
    "installments" -> "الأقساط"
    "salary" -> "المرتب"
    "requests" -> "الريكوست"
    "request_settings" -> "إعدادات الريكوست"
    "backup" -> "النسخ الاحتياطي"
    "page_colors" -> "ألوان الصفحات"
    "balance_alerts" -> "تنبيهات الرصيد"
    else -> if (key in PageColors.pages()) PageColors.label(key) else key
}

/** أزرار الاختصارات المتاحة لكل صفحة — كلها مسارات موجودة فعلًا في Navigation.kt. */
private fun shortcutsFor(pageKey: String, firstCardId: String?): List<Pair<String, String>> {
    val out = ArrayList<Pair<String, String>>()
    when (pageKey) {
        "central" -> out.add("البنك المركزي" to "central")
        "request", "requests" -> {
            out.add("الريكوست" to "requests")
            out.add("إعدادات الريكوست" to "request_settings")
            out.add("تنبيهات الرصيد" to "balance_alerts")
        }
        "home" -> {
            out.add("الرئيسية" to "home")
            out.add("الإعدادات" to "settings")
        }
        "settings" -> {
            out.add("الإعدادات" to "settings")
            out.add("النسخ الاحتياطي" to "backup")
            out.add("تنبيهات الرصيد" to "balance_alerts")
        }
        "ahli", "bank_cards", "bank_ahli" -> {
            out.add("كروت البنوك" to "bank_cards")
            out.add("بنك الأهلي" to "bank_ahli")
            out.add("إضافة كارت" to "card_editor/null")
        }
        "visa_cards" -> {
            out.add("كروت الفيزا" to "visa_cards")
            out.add("إضافة كارت فيزا" to "visa_card_editor/null")
        }
        "installments" -> out.add("الأقساط" to "installments")
        "salary" -> out.add("المرتب" to "salary")
        "we", "etisalat", "vodafone" -> out.add("الريكوست" to "requests")
    }
    if (firstCardId != null) {
        out.add("قواعد الرسائل" to "sms_rules/$firstCardId")
        out.add("تفاصيل الكارت" to "card_detail/$firstCardId")
        out.add("تعديل الكارت" to "card_editor/$firstCardId")
    }
    out.add("ألوان الصفحات" to "page_colors")
    return out
}

/**
 * مركز إعدادات الصفحة: اسم الصفحة ولونها، كروت الصفحة (تعديل/إضافة)،
 * قواعد الرسائل الخاصة بكروتها (عرض/إضافة/حذف)، الرصيد الافتتاحي،
 * واختصارات للوجهات المرتبطة بها.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSettingsScreen(
    pageKey: String,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
) {
    val viewModel: PageSettingsViewModel = hiltViewModel()
    val colorsJson by viewModel.pageColors.collectAsStateWithLifecycle()
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val opening by viewModel.opening.collectAsStateWithLifecycle()
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val bankTile by viewModel.bankTile.collectAsStateWithLifecycle()
    val ruleStats by viewModel.ruleStats.collectAsStateWithLifecycle()
    val nearMissByScope by viewModel.nearMissByScope.collectAsStateWithLifecycle()

    LaunchedEffect(pageKey) { viewModel.load(pageKey) }

    val title = pageTitle(pageKey)
    val pageNearMiss = cards.sumOf { nearMissByScope[it.id] ?: 0 }
    val hex = PageColors.hex(colorsJson, pageKey)
    val swatch = PageColors.color(hex)
    val shortcuts = shortcutsFor(pageKey, cards.firstOrNull()?.id)

    // ─── باك اب الصفحة (نظير BackupCardUi + BackupScopeIo) ───
    val backupVm: ScreenBackupViewModel = hiltViewModel()
    val backupPath by backupVm.lastPath.collectAsStateWithLifecycle()
    val backupMsg by backupVm.message.collectAsStateWithLifecycle()
    val backupPreview by backupVm.preview.collectAsStateWithLifecycle()
    val pendingRestore by backupVm.pendingFile.collectAsStateWithLifecycle()
    val backupBusy by backupVm.busy.collectAsStateWithLifecycle()
    val backupScope = remember(pageKey, title) { ScreenBackupManager.scopeOf(pageKey, title) }
    LaunchedEffect(backupScope?.id) { backupScope?.let { backupVm.load(it) } }

    // نطاق الرصيد الافتتاحي: كارت الصفحة نفسه أو أول كارت لصفحة الأهلي؛
    // المركزي له شاشة مستقلة فيها رصيده الافتتاحي.
    val openingScope: String? = when {
        pageKey == "central" -> null
        cards.any { it.id == pageKey } -> pageKey
        pageKey == "ahli" -> cards.firstOrNull()?.id
        else -> null
    }

    var showAddRule by remember { mutableStateOf(false) }
    var ruleText by remember { mutableStateOf("") }
    var ruleKind by remember { mutableStateOf("خصم") }
    var ruleCardId by remember { mutableStateOf("") }
    // تأكيد حذف القاعدة (نظير RulesCardUi: «تمسح الرسالة دي؟») — (id to text)
    var pendingRuleDelete by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingCardDelete by remember { mutableStateOf<BankCard?>(null) }
    var editingRule by remember { mutableStateOf<SmsRule?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("إعدادات الصفحة", fontWeight = FontWeight.Bold) },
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
            // ─── الهيدر: اسم الصفحة ولونها ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                hex + if (PageColors.isCustom(colorsJson, pageKey)) " · مخصص" else " · افتراضي",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { viewModel.addCard(pageKey) }) {
                            Icon(Icons.Filled.Add, contentDescription = "إضافة كارت")
                        }
                    }
                    if (cards.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "عدد الكروت المرتبطة: ${cards.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // ─── بيانات البنك: الاسم والأيقونة والحسابات (نظير BankInfoCardUi) ───
            bankTile?.let { tile ->
                val fixedBank = pageKey == "central" || pageKey == "ahli" ||
                    pageKey == "alahli" || pageKey == "bank_ahli"
                BankTileCard(
                    tile = tile,
                    pageKey = pageKey,
                    fixedBank = fixedBank,
                    onSave = { name, accounts, removedOld ->
                        viewModel.commitBankTile(name, accounts, removedOld)
                    },
                    onSetIcon = { viewModel.setBankTileIcon(it) },
                    onClearIcon = { viewModel.clearBankTileIcon() },
                    onReset = { viewModel.resetBankTile() },
                    onClearData = { viewModel.resetBankTile() },
                    onPurge = { viewModel.purgeBankTile(onDone = onBack) },
                )
            }

            // ─── كروت الصفحة: قائمة + تعديل + إضافة ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "كروت الصفحة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { viewModel.addCard(pageKey) }) {
                            Text("إضافة كارت")
                        }
                    }
                    if (cards.isEmpty()) {
                        Text(
                            "لا توجد كروت مرتبطة بهذه الصفحة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        for (card in cards) {
                            val nearCount = nearMissByScope[card.id] ?: 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        card.name.ifBlank { "كارت بدون اسم" } +
                                            if (nearCount > 0) "  🔴 $nearCount" else "",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    val sub = listOf(card.accountType, card.accountNo)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · ")
                                    if (sub.isNotEmpty()) {
                                        Text(
                                            sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                OutlinedButton(onClick = { onNavigate("card_editor/${card.id}") }) {
                                    Text("تعديل")
                                }
                                IconButton(onClick = { pendingCardDelete = card }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "حذف الكارت",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ─── الرصيد الافتتاحي ───
            if (opening != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "الرصيد الافتتاحي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("${opening?.balance ?: 0.0}", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            if (openingScope != null) {
                CardOpeningSection(scope = openingScope)
            } else if (pageKey == "central") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "الرصيد الافتتاحي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "الرصيد الافتتاحي للمركزي يُدار من شاشة البنك المركزي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { onNavigate("central") },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("فتح البنك المركزي")
                        }
                    }
                }
            }

            // ─── قواعد رسائل كروت الصفحة: عرض + حذف + إضافة ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "قواعد الرسائل (${rules.size})" +
                                if (pageNearMiss > 0) "  🔴 $pageNearMiss" else "",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                if (cards.isNotEmpty()) {
                                    ruleCardId = cards.first().id
                                    ruleText = ""
                                    ruleKind = "خصم"
                                    showAddRule = true
                                }
                            },
                            enabled = cards.isNotEmpty(),
                        ) {
                            Text("إضافة قاعدة")
                        }
                    }
                    when {
                        cards.isEmpty() -> Text(
                            "أضف كارتًا أولًا لإضافة قواعد رسائل",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        rules.isEmpty() -> Text(
                            "لا توجد قواعد رسائل لهذه الصفحة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        else -> for (rule in rules) {
                            val nearCount = nearMissByScope[rule.cardId] ?: 0
                            val stats = ruleStats[rule.id]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        (if (nearCount > 0) "🔴 " else "") + rule.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    val cardName = cards.firstOrNull { it.id == rule.cardId }
                                        ?.name
                                        ?.takeIf { it.isNotBlank() }
                                    Text(
                                        "النوع: ${rule.kind}" + if (cardName != null) " · $cardName" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (stats != null) {
                                        Text(
                                            "مطابق ${stats.matched} / غير مطابق ${stats.near}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (stats.near > 0) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                IconButton(onClick = { editingRule = rule }) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "تعديل القاعدة",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = { pendingRuleDelete = rule.id to rule.text }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "حذف",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ─── باك اب الصفحة: تصدير / استيراد / استعراض ───
            if (backupScope != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "باك اب — ${backupScope.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            backupPath.ifBlank { "لا يوجد باك اب بعد" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { backupVm.export(backupScope) },
                                modifier = Modifier.weight(1f),
                                enabled = !backupBusy,
                            ) { Text("تصدير") }
                            OutlinedButton(
                                onClick = { backupVm.prepareRestore(backupScope) },
                                modifier = Modifier.weight(1f),
                            ) { Text("استيراد") }
                            OutlinedButton(
                                onClick = { backupVm.view(backupScope) },
                                modifier = Modifier.weight(1f),
                            ) { Text("استعراض") }
                        }
                    }
                }
            }

            // ─── الوجهات المرتبطة (الاختصارات) ───
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "الوجهات المرتبطة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    for ((label, route) in shortcuts) {
                        OutlinedButton(
                            onClick = { onNavigate(route) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        }
    }

    if (showAddRule) {
        AlertDialog(
            onDismissRequest = { showAddRule = false },
            title = { Text("إضافة قاعدة رسالة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (cards.size > 1) {
                        Text(
                            "اختر الكارت",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        for (card in cards) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = ruleCardId == card.id,
                                        onClick = { ruleCardId = card.id },
                                        role = Role.RadioButton,
                                    ),
                            ) {
                                RadioButton(
                                    selected = ruleCardId == card.id,
                                    onClick = null,
                                )
                                Text(
                                    card.name.ifBlank {
                                        card.accountNo.ifBlank { card.id }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = ruleText,
                        onValueChange = { ruleText = it },
                        label = { Text("نص الرسالة أو القالب (# بين الأجزاء)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.selectable(
                                selected = ruleKind == "خصم",
                                onClick = { ruleKind = "خصم" },
                                role = Role.RadioButton,
                            ),
                        ) {
                            RadioButton(selected = ruleKind == "خصم", onClick = null)
                            Text("خصم")
                        }
                        Spacer(Modifier.width(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.selectable(
                                selected = ruleKind == "إضافة",
                                onClick = { ruleKind = "إضافة" },
                                role = Role.RadioButton,
                            ),
                        ) {
                            RadioButton(selected = ruleKind == "إضافة", onClick = null)
                            Text("إضافة")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = ruleCardId.ifBlank { cards.firstOrNull()?.id ?: "" }
                    if (ruleText.isNotBlank() && target.isNotEmpty()) {
                        viewModel.addRule(target, ruleText, ruleKind)
                        showAddRule = false
                    }
                }) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRule = false }) { Text("إلغاء") }
            },
        )
    }

    if (pendingRestore.isNotEmpty() && backupScope != null) {
        AlertDialog(
            onDismissRequest = { backupVm.cancelRestore() },
            title = { Text("استرجاع ${backupScope.title}") },
            text = {
                Text("استرجاع من ${pendingRestore.substringAfterLast('/')}؟\nهيتم استبدال بيانات الفرع ده بس.")
            },
            confirmButton = {
                TextButton(onClick = { backupVm.confirmRestore(backupScope) }) { Text("استرجاع") }
            },
            dismissButton = {
                TextButton(onClick = { backupVm.cancelRestore() }) { Text("إلغاء") }
            },
        )
    }

    if (backupPreview.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { backupVm.dismissPreview() },
            title = { Text("محتوى باك اب ${backupScope?.title ?: ""}") },
            text = { Text(backupPreview) },
            confirmButton = {
                TextButton(onClick = { backupVm.dismissPreview() }) { Text("تمام") }
            },
        )
    }

    if (backupMsg.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { backupVm.dismissMessage() },
            title = { Text("باك اب") },
            text = { Text(backupMsg) },
            confirmButton = {
                TextButton(onClick = { backupVm.dismissMessage() }) { Text("تمام") }
            },
        )
    }

    // ─── تعديل قاعدة (نظير RulesCardEdit) ───
    editingRule?.let { rule ->
        RuleEditDialog(
            initialText = rule.text,
            initialKind = rule.kind,
            onDismiss = { editingRule = null },
            onConfirm = { text, kind ->
                viewModel.updateRule(rule.id, text, kind)
                editingRule = null
            },
        )
    }

    // ─── تأكيد حذف الكارت ───
    pendingCardDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { pendingCardDelete = null },
            title = { Text("حذف الكارت") },
            text = {
                Text("تمسح الكارت ${card.name.ifBlank { "بدون اسم" }}؟")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCard(card.id)
                    pendingCardDelete = null
                }) { Text("امسح") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCardDelete = null }) { Text("لأ") }
            },
        )
    }

    // ─── تأكيد حذف القاعدة ───
    pendingRuleDelete?.let { pair ->
        AlertDialog(
            onDismissRequest = { pendingRuleDelete = null },
            title = { Text("حذف القاعدة") },
            text = { Text("تمسح الرسالة دي؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteRule(pair.first)
                    pendingRuleDelete = null
                }) { Text("امسح") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRuleDelete = null }) { Text("لأ") }
            },
        )
    }
}


// ─── كارت بيانات البنك: الاسم والأيقونة والحسابات (نظير BankInfoCardUi) ───

/** إجراء تأكيد داخل كارت بيانات البنك (نظير BankInfoCardParts.confirm). */
private data class BankTileConfirm(
    val title: String,
    val message: String,
    val ok: String,
    val onOk: () -> Unit,
)

/** حفظ صورة PNG في filesDir وإرجاع مسارها المطلق (نظير CropSaver.save mode=1). */
private fun savePngFile(context: android.content.Context, bitmap: Bitmap, name: String): String {
    val safe = if (name.endsWith(".png")) name else "$name.png"
    val out = File(context.filesDir, safe)
    FileOutputStream(out).use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    return out.absolutePath
}

@Composable
private fun BankTileCard(
    tile: BankTileInfo,
    pageKey: String,
    fixedBank: Boolean,
    onSave: (String, List<BankTileAccount>, List<String>) -> Unit,
    onSetIcon: (String) -> Unit,
    onClearIcon: () -> Unit,
    onReset: () -> Unit,
    onClearData: () -> Unit,
    onPurge: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val central = pageKey == "central"

    var editing by remember(tile.id) { mutableStateOf(false) }
    var nameDraft by remember(tile.id, tile.name) { mutableStateOf(tile.name) }
    var accountsDraft by remember(tile.id, tile.accounts) { mutableStateOf(tile.accounts) }
    var confirm by remember { mutableStateOf<BankTileConfirm?>(null) }
    var photoIndex by remember { mutableStateOf<Int?>(null) }
    var pendingIcon by remember { mutableStateOf<Bitmap?>(null) }

    // اختيار صورة أيقونة البنك ثم قصّها دائرة (نظير CropStudioActivity mode=1)
    val iconLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { CardImageStore.decodeUri(context, uri) }
                if (bmp != null) pendingIcon = bmp
            }
        }
    }

    fun startEditing() {
        nameDraft = tile.name
        accountsDraft = if (tile.accounts.isEmpty()) listOf(BankTileAccount()) else tile.accounts
        editing = true
    }

    fun finishEditing() {
        val oldNos = tile.accounts.map { it.accountNo.trim() }.filter { it.isNotBlank() }
        val newNos = accountsDraft.map { it.accountNo.trim() }.filter { it.isNotBlank() }.toSet()
        val gone = oldNos.filter { it !in newNos }.distinct()
        val doSave = {
            onSave(nameDraft.trim(), accountsDraft, gone)
            editing = false
        }
        if (gone.isEmpty()) {
            doSave()
        } else {
            confirm = BankTileConfirm(
                title = "تغيير رقم الحساب",
                message = "الأرقام دي هتتمسح بحساباتها: ${gone.joinToString("، ")}" +
                    "\nمتأكد من التغيير؟",
                ok = "تغيير",
                onOk = doSave,
            )
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BankTileIcon(iconPath = tile.iconPath, pageKey = pageKey)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "بيانات البنك",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!editing) {
                        Text(
                            tile.name.ifBlank { "—" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            if (editing) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("اسم البنك") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = {
                            iconLauncher.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                    ) { Text("تغيير أيقونة البنك") }
                    if (tile.iconPath.isNotBlank()) {
                        TextButton(onClick = {
                            confirm = BankTileConfirm(
                                title = "مسح الأيقونة",
                                message = "مسح صورة الأيقونة والرجوع للافتراضية؟",
                                ok = "مسح",
                                onOk = { onClearIcon() },
                            )
                        }) { Text("مسح الأيقونة") }
                    }
                }
            }
            if (accountsDraft.isNotEmpty() || editing) {
                Text(
                    if (editing) "الحسابات (${accountsDraft.size})"
                    else "الحسابات (${tile.accounts.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (editing) {
                for ((index, acc) in accountsDraft.withIndex()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = acc.accountNo,
                            onValueChange = { raw ->
                                val clean = raw.filter { it in '0'..'9' }
                                accountsDraft = accountsDraft.toMutableList().also {
                                    it[index] = it[index].copy(accountNo = clean)
                                }
                            },
                            label = { Text("رقم الحساب") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { photoIndex = index }) {
                            Text(if (acc.imagePath.isBlank()) "صورة" else "تغيير الصورة")
                        }
                        IconButton(onClick = {
                            accountsDraft = accountsDraft.filterIndexed { i, _ -> i != index }
                        }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "حذف هذا الحساب",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                if (!central) {
                    TextButton(
                        onClick = {
                            accountsDraft = accountsDraft + BankTileAccount()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("حساب جديد")
                    }
                }
            } else if (tile.accounts.isEmpty()) {
                Text(
                    "لا توجد حسابات مسجلة — اضغط تعديل لإضافة حساب",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                for (acc in tile.accounts) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            acc.accountNo.ifBlank { "—" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        if (acc.imagePath.isNotBlank()) {
                            CardImage(
                                image = acc.imagePath,
                                contentDescription = "صورة الحساب",
                                modifier = Modifier
                                    .size(40.dp, 24.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                placeholder = "",
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = {
                    if (editing) finishEditing() else startEditing()
                }) {
                    Icon(
                        imageVector = if (editing) Icons.Filled.Check else Icons.Filled.Edit,
                        contentDescription = if (editing) "حفظ بيانات البنك" else "تعديل بيانات البنك",
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (editing) "حفظ" else "تعديل")
                }
                TextButton(onClick = {
                    confirm = BankTileConfirm(
                        title = "عودة للافتراضي",
                        message = "مسح بيانات الكارت والصور والعودة للوضع الافتراضي؟",
                        ok = "عودة",
                        onOk = {
                            editing = false
                            onReset()
                        },
                    )
                }) { Text("العودة للافتراضي") }
            }
            if (fixedBank) {
                OutlinedButton(
                    onClick = {
                        confirm = BankTileConfirm(
                            title = "مسح بيانات البنك",
                            message = "مسح بيانات هذا البنك وصوره؟ (البنك نفسه ثابت)",
                            ok = "مسح",
                            onOk = {
                                editing = false
                                onClearData()
                            },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("مسح بيانات البنك") }
            } else {
                OutlinedButton(
                    onClick = {
                        confirm = BankTileConfirm(
                            title = "حذف البنك",
                            message = "حذف هذا البنك نهائيًا ببلاطته وحساباته وقواعده وعملياته وصوره؟",
                            ok = "حذف",
                            onOk = {
                                editing = false
                                onPurge()
                            },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("حذف البنك نهائيًا") }
            }
        }
    }

    // ─── قص أيقونة البنك دائرة (نظير CropStudioActivity mode=1) ───
    pendingIcon?.let { bmp ->
        CropStudio(
            bitmap = bmp,
            aspect = 1f,
            circleMask = true,
            title = "قص الأيقونة",
            onCancel = { pendingIcon = null },
            onDone = { cropped ->
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        savePngFile(
                            context,
                            cropped,
                            "bankicon_${tile.id}_${System.currentTimeMillis()}"
                        )
                    }
                    pendingIcon = null
                    onSetIcon(saved)
                }
            },
        )
    }

    // ─── صورة الحساب (نظير CropStudioActivity mode=0) ───
    photoIndex?.let { index ->
        val acc = accountsDraft.getOrNull(index)
        if (acc != null) {
            AlertDialog(
                onDismissRequest = { photoIndex = null },
                title = { Text("صورة الحساب") },
                text = {
                    CardPhotoPicker(
                        image = acc.imagePath,
                        fileName = "bankcard_${tile.id}_$index",
                        onImageChanged = { saved ->
                            accountsDraft = accountsDraft.toMutableList().also {
                                if (index in it.indices) it[index] = it[index].copy(imagePath = saved)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    TextButton(onClick = { photoIndex = null }) { Text("تم") }
                },
            )
        }
    }

    confirm?.let { spec ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(spec.title) },
            text = { Text(spec.message) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    spec.onOk()
                }) { Text(spec.ok) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text("إلغاء") }
            },
        )
    }
}

@Composable
private fun BankTileIcon(iconPath: String, pageKey: String) {
    val bmp = remember(iconPath) {
        if (iconPath.isBlank()) null
        else runCatching { BitmapFactory.decodeFile(iconPath)?.asImageBitmap() }.getOrNull()
    }
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = "أيقونة البنك",
            modifier = Modifier.size(40.dp).clip(CircleShape),
        )
    } else {
        Icon(
            painter = painterResource(id = defaultBankIcon(pageKey)),
            contentDescription = "أيقونة البنك",
            modifier = Modifier.size(40.dp),
        )
    }
}

private fun defaultBankIcon(pageKey: String): Int = when (pageKey) {
    "central" -> R.drawable.icon_central_bank
    "ahli", "alahli", "bank_ahli" -> R.drawable.icon_bank_alahli
    else -> R.drawable.ic_new_card
}

// ─── حوار تعديل القاعدة (نص + نوع) ───

@Composable
private fun RuleEditDialog(
    initialText: String,
    initialKind: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }
    var kind by remember {
        mutableStateOf(
            if (initialKind.trim() == "إضافة") "إضافة" else "خصم"
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل قاعدة الرسالة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("نص الرسالة أو القالب (# بين الأجزاء)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.selectable(
                            selected = kind == "خصم",
                            onClick = { kind = "خصم" },
                            role = Role.RadioButton,
                        ),
                    ) {
                        RadioButton(selected = kind == "خصم", onClick = null)
                        Text("خصم")
                    }
                    Spacer(Modifier.width(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.selectable(
                            selected = kind == "إضافة",
                            onClick = { kind = "إضافة" },
                            role = Role.RadioButton,
                        ),
                    ) {
                        RadioButton(selected = kind == "إضافة", onClick = null)
                        Text("إضافة")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (text.isNotBlank()) {
                    onConfirm(text, kind)
                }
            }) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}
