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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BarChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    height: Float = 120f,
) {
    val maxVal = data.maxOfOrNull { it.second } ?: 1.0
    if (maxVal == 0.0) return

    Column(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height.dp)) {
            val barCount = data.size
            val totalWidth = size.width
            val barWidth = (totalWidth / barCount) * 0.6f
            val gap = (totalWidth / barCount) * 0.4f

            data.forEachIndexed { i, (_, value) ->
                val barHeight = (value / maxVal * (size.height - 20f)).toFloat()
                val x = i * (barWidth + gap) + gap / 2
                val y = size.height - barHeight - 16f
                drawRect(barColor, Offset(x, y), Size(barWidth, barHeight))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            data.forEach { (label, _) ->
                Text(label, fontSize = 10.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f))
            }
        }
    }
}
