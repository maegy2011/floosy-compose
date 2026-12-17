package com.amr.floosy.presentation.screens.iconpage

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.material3.TopAppBarDefaults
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
import com.amr.floosy.presentation.components.pageOnColor
import com.amr.floosy.presentation.components.rememberPageBackground
import com.amr.floosy.presentation.components.rememberPageColor
import com.amr.floosy.presentation.theme.PageColors

/**
 * صفحة أيقونة واحدة بهيدر وكارت موحّدين — نسخة Compose من IconPageActivity.
 * لون الخلفية والهيدر مشتق من لون صفحة المزوّد (WE / اتصالات / فودافون)،
 * والأيقونة في الكارت بحد أقصى 180dp مع عنوانها وزر رجوع.
 *
 * @param onSettings يُعرض زر الإعدادات (⋮) في الهيدر لو مُرِّر — يفتح صفحة إعدادات
 * الصفحة نفسها كما كان buildHeader(showDots=true) القديم. الـNavigation الحالي
 * لا يمرّره بعد (يحتاج ربطًا بـRoutes.PAGE_SETTINGS).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPageScreen(
    title: String,
    iconRes: Int,
    onBack: () -> Unit,
    onSettings: (() -> Unit)? = null
) {
    val pageKey = pageKeyForTitle(title)
    val pageColor = rememberPageColor(pageKey)
    val pageBg = rememberPageBackground(pageKey)

    Scaffold(
        containerColor = pageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageColor,
                    titleContentColor = pageOnColor(pageColor),
                    navigationIconContentColor = pageOnColor(pageColor),
                    actionIconContentColor = pageOnColor(pageColor)
                ),
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (onSettings != null) {
                        IconButton(onClick = onSettings) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "الإعدادات")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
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
                Text("→ رجوع")
            }
        }
    }
}

/** اسم العنوان → مفتاح لون الصفحة (نظير PageColors.pageForName القديمة). */
private fun pageKeyForTitle(title: String): String = when {
    title.equals("WE", ignoreCase = true) || title.contains("WE") -> PageColors.WE
    title.contains("اتصالات") || title.equals("Etisalat", ignoreCase = true) ->
        PageColors.ETISALAT
    title.contains("فودافون") || title.equals("Vodafone", ignoreCase = true) ->
        PageColors.VODAFONE
    else -> PageColors.WE
}

private fun isNewIcon(res: Int): Boolean = res == R.drawable.ic_new_card ||
    res == R.drawable.ic_new_alahli || res == R.drawable.ic_new_central ||
    res == R.drawable.ic_new_we || res == R.drawable.ic_new_etisalat ||
    res == R.drawable.ic_new_vodafone || res == R.drawable.ic_new_request ||
    res == R.drawable.ic_new_bell || res == R.drawable.ic_new_grid ||
    res == R.drawable.ic_new_dots || res == R.drawable.ic_new_add ||
    res == R.drawable.ic_new_edit || res == R.drawable.ic_new_delete ||
    res == R.drawable.ic_new_save || res == R.drawable.ic_new_settings
