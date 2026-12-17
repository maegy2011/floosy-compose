package com.amr.floosy.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.amr.floosy.domain.engine.OpLineEngine

/**
 * قائمة وضع سطر العملية: زر ثلاث نقاط يفتح 3 أوضاع
 * (عرض واحتساب / عرض بدون احتساب / إخفاء) مع علامة صح على الوضع الحالي.
 */
@Composable
fun OpLineMenu(
    currentMode: Int,
    onSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "خيارات العملية",
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            for ((mode, label) in OpLineEngine.MODE_OPTIONS) {
                DropdownMenuItem(
                    text = { Text(label) },
                    leadingIcon = {
                        if (mode == currentMode) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "الوضع الحالي",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelected(mode)
                    },
                )
            }
        }
    }
}
