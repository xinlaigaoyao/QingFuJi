package com.bookkeeping.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.ui.theme.Expense
import com.bookkeeping.ui.theme.Income
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionItem(
    txn: TransactionEntity,
    onClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val sdf = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val isOpen = offsetX.value < -100f
    val openTarget = -380f
    val dismissThreshold = -100f

    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        // Delete background — matches card size
        val bgAlpha = (-offsetX.value / openTarget).coerceIn(0.4f, 1f)
        val locked = offsetX.value <= openTarget * 0.8f
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    MaterialTheme.colorScheme.error.copy(alpha = bgAlpha),
                    RoundedCornerShape(12.dp),
                )
                .then(
                    if (locked) Modifier.clickable {
                        scope.launch {
                            offsetX.animateTo(0f, spring())
                            onDelete?.invoke()
                        }
                    } else Modifier
                ),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(
                if (locked) "点击删除" else "← 继续滑动",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 24.dp),
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(onDelete) {
                    if (onDelete == null) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val target = if (offsetX.value < dismissThreshold) openTarget else 0f
                                offsetX.animateTo(target, spring())
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val new = (offsetX.value + dragAmount).coerceIn(openTarget * 1.1f, 0f)
                                offsetX.snapTo(new)
                            }
                        },
                    )
                },
            onClick = {
                if (isOpen) {
                    scope.launch { offsetX.animateTo(0f, spring()) }
                } else {
                    onClick?.invoke()
                }
            },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(txn.merchant.ifBlank { "未知商户" }, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    Text(sdf.format(Date(txn.transactionTime)), fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "${if (txn.type == "income") "+" else "-"}¥${String.format("%.2f", txn.amount)}",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = if (txn.type == "income") Income else Expense,
                )
            }
        }
    }
}
