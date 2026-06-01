package com.bookkeeping.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.model.DailyExpense
import java.time.YearMonth

@Composable
fun CalendarHeatmap(
    month: String,
    dailyExpenses: List<DailyExpense>,
    onDayClick: (String) -> Unit,
) {
    val ym = YearMonth.parse(month)
    val daysInMonth = ym.lengthOfMonth()
    val firstDow = ym.atDay(1).dayOfWeek.value
    val maxAmount = dailyExpenses.maxOfOrNull { it.total } ?: 1.0
    val dayMap = dailyExpenses.associateBy { it.day }

    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            for (d in listOf("一", "二", "三", "四", "五", "六", "日")) {
                Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(4.dp))
        val totalCells = firstDow - 1 + daysInMonth
        val rows = (totalCells + 6) / 7
        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 1..7) {
                    val day = row * 7 + col - firstDow + 1
                    if (day in 1..daysInMonth) {
                        val dayStr = String.format("%s-%02d", month, day)
                        val expense = dayMap[dayStr]?.total ?: 0.0
                        val intensity = if (maxAmount > 0) (expense / maxAmount).toFloat() else 0f
                        val bg = when {
                            intensity >= 0.75f -> Color(0xFF1A1A1A)
                            intensity >= 0.5f -> Color(0xFF888888)
                            intensity >= 0.25f -> Color(0xFFCCCCCC)
                            intensity > 0f -> Color(0xFFF0F0F0)
                            else -> Color.Transparent
                        }
                        Box(
                            modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp)
                                .clip(RoundedCornerShape(4.dp)).background(bg)
                                .clickable { onDayClick(dayStr) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(day.toString(), fontSize = 10.sp,
                                color = if (intensity >= 0.5f) Color.White else Color.Black)
                        }
                    } else {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}
