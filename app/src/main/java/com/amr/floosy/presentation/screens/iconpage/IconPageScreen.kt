package com.amr.floosy.presentation.screens.iconpage

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.amr.floosy.R

/**
 * صفحة أيقونة واحدة بهيدر وكارت موحّدين — نسخة Compose من IconPageActivity.
 * تعرض الأيقونة في المنتصف مع عنوانها وزر رجوع.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPageScreen(
    title: String,
    iconRes: Int,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (iconRes != 0) {
                        Image(
                            painter = painterResource(id = iconRes),
                            contentDescription = title,
                            modifier = Modifier.size(140.dp),
                            contentScale = ContentScale.Fit,
                            // أيقونات ic_new_* البيضاء تُلوَّن؛ الشعارات القديمة تفضل بألوانها.
                            colorFilter = if (isNewIcon(iconRes)) {
                                ColorFilter.tint(MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            }
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(24.dp)
            ) {
                Text("رجوع")
            }
        }
    }
}

private fun isNewIcon(res: Int): Boolean = res == R.drawable.ic_new_card ||
    res == R.drawable.ic_new_alahli || res == R.drawable.ic_new_central ||
    res == R.drawable.ic_new_we || res == R.drawable.ic_new_etisalat ||
    res == R.drawable.ic_new_vodafone || res == R.drawable.ic_new_request ||
    res == R.drawable.ic_new_bell || res == R.drawable.ic_new_grid ||
    res == R.drawable.ic_new_dots || res == R.drawable.ic_new_add ||
    res == R.drawable.ic_new_edit || res == R.drawable.ic_new_delete ||
    res == R.drawable.ic_new_save || res == R.drawable.ic_new_settings
