package com.bookkeeping.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.ui.theme.BudgetDanger
import com.bookkeeping.ui.theme.BudgetSafe
import com.bookkeeping.ui.theme.BudgetWarn

@Composable
fun BudgetProgressBar(label: String, spent: Double, budget: Double, modifier: Modifier = Modifier) {
    val pct = if (budget > 0) spent / budget else 0.0
    val isOver = pct >= 1.0
    val color = when {
        pct >= 0.9 -> BudgetDanger
        pct >= 0.7 -> BudgetWarn
        else -> BudgetSafe
    }

    Column(modifier = modifier.padding(vertical = 4.dp)) {
        if (label.isNotBlank()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(
                    "¥${String.format("%.0f", spent)}/¥${String.format("%.0f", budget)} (${(pct * 100).toInt()}%)",
                    fontSize = 12.sp,
                    color = if (isOver) BudgetDanger
                            else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
        }
        LinearProgressIndicator(
            progress = pct.coerceAtMost(1.0).toFloat(),
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        if (isOver) {
            Text("超支", color = BudgetDanger, fontSize = 12.sp)
        }
    }
}
