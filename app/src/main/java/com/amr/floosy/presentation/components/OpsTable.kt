package com.amr.floosy.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** صف جدول العمليات الموحد (نظير OpTableUi القديم): 5 أعمدة بأوزان من اليمين. */
data class OpTableRow(
    val sender: String = "",
    val date: String = "",
    val account: String = "",
    val type: String = "",
    val amount: String = "",
    val error: Boolean = false,
)

private val WEIGHTS = floatArrayOf(1.0f, 1.9f, 1.1f, 1.0f, 2.5f)
private val HEADERS = listOf("المرسل", "التاريخ", "الحساب", "النوع", "المبلغ")

@Composable
fun OpsTableHead(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        HEADERS.forEachIndexed { i, h ->
            Text(
                h,
                modifier = Modifier.weight(WEIGHTS[i]).padding(horizontal = 2.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun OpsTableRow(row: OpTableRow, modifier: Modifier = Modifier) {
    val cells = listOf(row.sender, row.date, row.account, row.type, row.amount)
    val cellColor = if (row.error) MaterialTheme.colorScheme.error else Color.Unspecified
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        cells.forEachIndexed { i, value ->
            Text(
                value,
                modifier = Modifier.weight(WEIGHTS[i]).padding(horizontal = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = cellColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
