package com.bookkeeping.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.CategoryEntity
import com.bookkeeping.data.repository.CategoryRepository
import com.bookkeeping.data.repository.TemplateRepository
import com.bookkeeping.data.repository.TransactionRepository
import com.bookkeeping.ui.components.TransactionItem
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val txnRepo = remember { TransactionRepository(db) }
    val catRepo = remember { CategoryRepository(db) }
    val tplRepo = remember { TemplateRepository(db) }
    val transactions by txnRepo.allTransactions.collectAsState(initial = emptyList())
    val templates by tplRepo.getAll().collectAsState(initial = emptyList())

    var amount by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var catDropdownExpanded by remember { mutableStateOf(false) }
    var monthlyExpense by remember { mutableStateOf(0.0) }

    val currentMonth = remember { SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date()) }

    LaunchedEffect(Unit) {
        cats = catRepo.getAll()
        monthlyExpense = txnRepo.getMonthlyExpense(currentMonth)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("\uD83D\uDCB0 智能记账") }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Stats cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Card(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("本月支出", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("¥${String.format("%.2f", monthlyExpense)}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Card(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                            val avg = if (day > 0) monthlyExpense / day else 0.0
                            Text("本月日均", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("¥${String.format("%.0f", avg)}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Quick templates
            item {
                Text("快捷模板", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(templates) { tpl ->
                        AssistChip(
                            onClick = {
                                scope.launch {
                                    txnRepo.insert(
                                        amount = tpl.amount, merchant = tpl.merchant,
                                        categoryId = tpl.categoryId,
                                    )
                                    monthlyExpense = txnRepo.getMonthlyExpense(currentMonth)
                                }
                            },
                            label = { Text("${tpl.icon} ${tpl.label}") },
                        )
                    }
                }
            }

            // Manual entry
            item {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("金额") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = merchant, onValueChange = { merchant = it },
                    label = { Text("商户") }, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))

                // Category dropdown
                Box {
                    OutlinedTextField(
                        value = selectedCat?.let { "${it.icon} ${it.name}" } ?: "自动分类",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("分类") },
                        modifier = Modifier.fillMaxWidth().clickable { catDropdownExpanded = true },
                        trailingIcon = { Text("▼") },
                    )
                    DropdownMenu(expanded = catDropdownExpanded, onDismissRequest = { catDropdownExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("自动分类") },
                            onClick = { selectedCat = null; catDropdownExpanded = false },
                        )
                        cats.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text("${cat.icon} ${cat.name}") },
                                onClick = { selectedCat = cat; catDropdownExpanded = false },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull()
                        if (amt != null) {
                            scope.launch {
                                txnRepo.insert(
                                    amount = amt,
                                    merchant = merchant.ifBlank { "手动记账" },
                                    categoryId = selectedCat?.id,
                                )
                                amount = ""
                                merchant = ""
                                selectedCat = null
                                monthlyExpense = txnRepo.getMonthlyExpense(currentMonth)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("记一笔") }
            }

            // Recent transactions
            item {
                Spacer(Modifier.height(8.dp))
                Text("最近交易", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            items(transactions.take(5)) { txn ->
                TransactionItem(txn)
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}
