package com.amr.floosy.presentation.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amr.floosy.presentation.theme.PageColors
import com.amr.floosy.presentation.theme.rememberStoredDarkTheme
import com.amr.floosy.presentation.viewmodel.PageColorViewModel

/** لون الصفحة المخصص (PageColors) — يُستخدم في هيدر الشاشة. */
@Composable
fun rememberPageColor(pageKey: String): Color {
    val vm: PageColorViewModel = hiltViewModel()
    val json by vm.pageColors.collectAsStateWithLifecycle()
    return PageColors.colorOf(json, pageKey)
}

/** خلفية الصفحة المشتقة من لونها (مزج 60% مع الأساس حسب الوضع). */
@Composable
fun rememberPageBackground(pageKey: String): Color {
    val vm: PageColorViewModel = hiltViewModel()
    val json by vm.pageColors.collectAsStateWithLifecycle()
    return PageColors.pageBackground(json, pageKey, rememberStoredDarkTheme())
}

/** لون نص مقروء فوق لون الصفحة. */
@Composable
fun pageOnColor(bg: Color): Color = PageColors.onColor(bg)

/**
 * اسم هيدر بصفحتين مع تصغير تلقائي حسب الطول (نظير HeaderNameFit القديم).
 */
@Composable
fun HeaderName(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    val size = when {
        text.length > 22 -> 14.sp
        text.length > 14 -> 16.sp
        else -> 20.sp
    }
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
