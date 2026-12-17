package com.amr.floosy.presentation.screens.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amr.floosy.R
import kotlinx.coroutines.delay

/**
 * شاشة البداية — نسخة Kotlin من SplashActivity.java.
 * صورة ملء الشاشة splash_full مع سطر التوقيع والإصدار في الأسفل
 * (رقم الإصدار يُقرأ من نسخة الحزمة ديناميكياً)، ثم onFinished بعد 1500ms.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager
                .getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: ""
    }
    LaunchedEffect(Unit) {
        delay(1500L)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F2A3A)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_full),
            contentDescription = "فلوسي فين!",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // التوقيع + الإصدار بنفس لون ومقاس تخطيط activity_splash القديم.
        Row(
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "AmrAdel@2026",
                color = Color(0xFFA9BECD),
                fontSize = 12.sp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "V$versionName",
                color = Color(0xFFA9BECD),
                fontSize = 12.sp,
            )
        }
    }
}
