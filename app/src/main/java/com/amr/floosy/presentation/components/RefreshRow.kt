package com.amr.floosy.presentation.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * صف التحديث الموحد (نظير RefreshRowUi القديم):
 * آخر تحديث + زر تحديث — الوقت يُحفظ في SharedPreferences("floosy_ui") بمفتاح "upd_<key>".
 */
@Composable
fun RefreshRow(
    key: String,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    middle: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    var lastUpdated by remember(key) { mutableStateOf(legacyStamp(context, key)) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (middle != null) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) { middle() }
        } else {
            Row(modifier = Modifier.weight(1f)) { }
        }
        Column(
            modifier = Modifier
                .clickable {
                    val now = SimpleDateFormat("HH:mm", Locale.US).format(Date())
                    saveLegacyStamp(context, key, now)
                    lastUpdated = now
                    onRefresh()
                    Toast.makeText(context, "اتحدث ✅", Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "آخر تحديث",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    lastUpdated,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "تحديث",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
    }
}

private fun legacyStamp(context: Context, key: String): String =
    context.getSharedPreferences("floosy_ui", Context.MODE_PRIVATE)
        .getString("upd_$key", "—") ?: "—"

private fun saveLegacyStamp(context: Context, key: String, value: String) {
    runCatching {
        context.getSharedPreferences("floosy_ui", Context.MODE_PRIVATE)
            .edit().putString("upd_$key", value).apply()
    }
}
