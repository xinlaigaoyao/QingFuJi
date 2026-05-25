package com.bookkeeping.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.model.CategoryExpense

val ChartColors = listOf(
    Color(0xFF0984E3), Color(0xFF00B894), Color(0xFFFDCB6E), Color(0xFFE17055),
    Color(0xFF6C5CE7), Color(0xFFA29BFE), Color(0xFFFD79A8), Color(0xFF636E72),
    Color(0xFF74B9FF), Color(0xFF55EFC4), Color(0xFFFF7675), Color(0xFF81ECEC),
)

@Composable
fun DonutChart(data: List<CategoryExpense>, modifier: Modifier = Modifier, size: Float = 180f) {
    val total = data.sumOf { it.total }
    if (total == 0.0) {
        Box(modifier = modifier.size(size.dp), contentAlignment = Alignment.Center) {
            Text("暂无数据", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    Box(modifier = modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 24f
            val radius = (size / 2f * 0.8f).dp.toPx()
            var startAngle = -90f
            for ((i, item) in data.withIndex()) {
                val sweep = (item.total / total * 360).toFloat()
                drawArc(
                    color = ChartColors[i % ChartColors.size],
                    startAngle = startAngle, sweepAngle = sweep, useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
                startAngle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("¥${String.format("%.0f", total)}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("本月支出", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
