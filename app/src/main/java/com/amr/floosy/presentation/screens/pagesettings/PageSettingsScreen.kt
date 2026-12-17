package com.amr.floosy.presentation.screens.pagesettings

import android.graphics.BitmapFactory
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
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
import com.amr.floosy.presentation.screens.bankcards.CardOpeningSection
import com.amr.floosy.presentation.theme.PageColors
import com.amr.floosy.presentation.viewmodel.BankTileInfo
import com.amr.floosy.presentation.viewmodel.PageSettingsViewModel
import com.amr.floosy.presentation.viewmodel.ScreenBackupViewModel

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
                BankTileCard(
                    tile = tile,
                    pageKey = pageKey,
                    onRename = { viewModel.renameBankTile(it) },
                    onAddAccount = { viewModel.addBankTileAccount() },
                    onDeleteAccount = { viewModel.deleteBankTileAccount(it) },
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

@Composable
private fun BankTileCard(
    tile: BankTileInfo,
    pageKey: String,
    onRename: (String) -> Unit = {},
    onAddAccount: () -> Unit = {},
    onDeleteAccount: (Int) -> Unit = {},
) {
    var editing by remember(tile.id) { mutableStateOf(false) }
    var nameDraft by remember(tile.id, tile.name) { mutableStateOf(tile.name) }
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
                IconButton(onClick = {
                    if (editing) {
                        if (nameDraft.isNotBlank()) onRename(nameDraft)
                        editing = false
                    } else {
                        nameDraft = tile.name
                        editing = true
                    }
                }) {
                    Icon(
                        imageVector = if (editing) Icons.Filled.Check else Icons.Filled.Edit,
                        contentDescription = if (editing) "حفظ اسم البنك" else "تعديل بيانات البنك",
                    )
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
            }
            if (tile.accounts.isNotEmpty()) {
                Text(
                    "الحسابات (${tile.accounts.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                for ((index, acc) in tile.accounts.withIndex()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                acc.accountNo.ifBlank { "—" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            if (acc.imagePath.isNotBlank()) {
                                Text(
                                    "صورة محفوظة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (acc.imagePath.isNotBlank()) {
                            val bmp = remember(acc.imagePath) {
                                runCatching {
                                    BitmapFactory.decodeFile(acc.imagePath)?.asImageBitmap()
                                }.getOrNull()
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "صورة الحساب",
                                    modifier = Modifier.size(40.dp, 24.dp),
                                )
                            }
                        }
                        if (editing) {
                            IconButton(onClick = { onDeleteAccount(index) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "حذف هذا الحساب",
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    "لا توجد حسابات مسجلة — اضغط تعديل لإضافة حساب",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (editing) {
                TextButton(
                    onClick = onAddAccount,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("إضافة حساب")
                }
            }
        }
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
