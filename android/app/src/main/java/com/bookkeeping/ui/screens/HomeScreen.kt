package com.bookkeeping.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.repository.TransactionRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val repo = remember { TransactionRepository(db) }
    val transactions by repo.allTransactions.collectAsState(initial = emptyList())
    var serverUrl by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("\uD83D\uDCB0 智能记账") },
                actions = {
                    TextButton(onClick = { showSettings = true }) {
                        Text("设置")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            var amount by remember { mutableStateOf("") }
            var merchant by remember { mutableStateOf("") }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("金额") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = { Text("商户") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt != null) {
                        scope.launch {
                            repo.insert(amt, merchant.ifBlank { "手动记账" })
                            amount = ""
                            merchant = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("记账") }

            Spacer(Modifier.height(16.dp))

            Text("最近交易", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(transactions.take(50)) { txn ->
                    TransactionItem(txn)
                }
            }
        }
    }

    if (showSettings) {
        SettingsScreen(
            serverUrl = serverUrl,
            token = token,
            onSave = { url, tok ->
                serverUrl = url
                token = tok
                com.bookkeeping.data.remote.ApiClient.configure(url, tok)
                showSettings = false
                scope.launch {
                    try { repo.fetchCategories() } catch (_: Exception) {}
                }
            },
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun TransactionItem(txn: TransactionEntity) {
    val sdf = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(txn.merchant.ifBlank { "未知商户" }, fontWeight = FontWeight.Medium)
                Text(sdf.format(Date(txn.transactionTime)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${if (txn.type == "income") "+" else "-"}¥${String.format("%.2f", txn.amount)}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (txn.type == "income") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
            )
        }
    }
}
