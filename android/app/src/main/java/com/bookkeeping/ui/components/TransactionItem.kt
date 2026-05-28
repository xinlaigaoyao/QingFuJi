package com.bookkeeping.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.entity.TransactionEntity
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionItem(txn: TransactionEntity, onClick: (() -> Unit)? = null) {
    val sdf = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        onClick = onClick ?: {},
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(txn.merchant.ifBlank { "未知商户" }, fontWeight = FontWeight.Medium)
                Text(sdf.format(Date(txn.transactionTime)), fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${if (txn.type == "income") "+" else "-"}¥${String.format("%.2f", txn.amount)}",
                fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = if (txn.type == "income") MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.error,
            )
        }
    }
}
