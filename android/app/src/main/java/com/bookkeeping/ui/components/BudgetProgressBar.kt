package com.bookkeeping.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BudgetProgressBar(label: String, spent: Double, budget: Double, modifier: Modifier = Modifier) {
    val pct = if (budget > 0) spent / budget else 0.0
    val isOver = pct >= 1.0
    val color = when {
        pct >= 1.0 -> MaterialTheme.colorScheme.error
        pct >= 0.8 -> Color(0xFFFFA726)
        else -> MaterialTheme.colorScheme.primary
    }

    Column(modifier = modifier.padding(vertical = 4.dp)) {
        if (label.isNotBlank()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(
                    "¥${String.format("%.0f", spent)}/¥${String.format("%.0f", budget)} (${(pct * 100).toInt()}%)",
                    fontSize = 12.sp,
                    color = if (isOver) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
        }
        LinearProgressIndicator(
            progress = { pct.coerceAtMost(1.0).toFloat() },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        if (isOver) {
            Text("超支", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
    }
}
