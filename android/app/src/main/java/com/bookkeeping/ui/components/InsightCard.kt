package com.bookkeeping.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.model.SpendingInsight

@Composable
fun InsightCard(insight: SpendingInsight) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(40.dp)
                .background(Color(0xFF1A1A1A), RoundedCornerShape(1.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            Text(insight.title, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(insight.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
