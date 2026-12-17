package com.amr.floosy.presentation.screens.visacards

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.amr.floosy.domain.model.VisaCard
import com.amr.floosy.presentation.viewmodel.VisaCardViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisaCardEditorScreen(
    cardId: String?,
    onBack: () -> Unit,
) {
    val vm: VisaCardViewModel = hiltViewModel()
    val selected by vm.selectedCard.collectAsStateWithLifecycle()
    val selectedImage by vm.selectedImage.collectAsStateWithLifecycle()

    LaunchedEffect(cardId) {
        if (cardId != null) vm.selectCard(cardId)
    }

    LaunchedEffect(selected) {
        selected?.let { vm.selectImage(it.image) }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { vm.selectImage(it.toString()) }
    }

    var name by remember { mutableStateOf("") }
    var accountNo by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf("Visa") }
    var message by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("0") }

    LaunchedEffect(selected) {
        selected?.let { c ->
            name = c.name
            accountNo = c.accountNo
            accountType = c.accountType
            message = c.message
            balance = c.balance.toString()
        }
    }

    val nameError = name.isBlank()
    val balanceValue = balance.toDoubleOrNull()
    val balanceError = balanceValue == null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (cardId == null) "إضافة كارت فيزا" else "تعديل كارت فيزا", fontWeight = FontWeight.Bold) },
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
            if (selectedImage.isNotBlank()) {
                AsyncImage(
                    model = selectedImage,
                    contentDescription = "صورة",
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    contentScale = ContentScale.Crop,
                )
            }
            OutlinedButton(onClick = { launcher.launch("image/*") }) {
                Text("اختيار صورة")
            }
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
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        val card = VisaCard(
                            id = cardId ?: UUID.randomUUID().toString(),
                            name = name,
                            accountNo = accountNo,
                            accountType = accountType,
                            message = message,
                            balance = balanceValue ?: 0.0,
                            image = selectedImage,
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
