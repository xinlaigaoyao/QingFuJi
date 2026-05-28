package com.bookkeeping.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.bookkeeping.data.local.entity.BookEntity
import com.bookkeeping.data.local.entity.BudgetEntity
import com.bookkeeping.data.local.entity.CategoryEntity
import com.bookkeeping.data.repository.BookRepository
import com.bookkeeping.data.repository.BudgetRepository
import com.bookkeeping.data.repository.CategoryRepository
import com.bookkeeping.data.repository.TransactionRepository
import com.bookkeeping.ui.components.BudgetProgressBar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val budgetRepo = remember { BudgetRepository(db) }
    val txnRepo = remember { TransactionRepository(db) }
    val catRepo = remember { CategoryRepository(db) }
    val bookRepo = remember { BookRepository(db) }

    val currentMonth = remember { SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date()) }

    // Book state
    var books by remember { mutableStateOf<List<BookEntity>>(emptyList()) }
    var selectedBook by remember { mutableStateOf<BookEntity?>(null) }
    var bookExpanded by remember { mutableStateOf(false) }

    // Budgets per selected book
    val budgets by remember(selectedBook) {
        if (selectedBook != null) budgetRepo.getByBook(selectedBook!!.id, currentMonth)
        else budgetRepo.getByMonth(currentMonth)
    }.collectAsState(initial = emptyList())

    var monthlyExpense by remember { mutableStateOf(0.0) }
    var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var categoryExpenses by remember { mutableStateOf<Map<Long, Double>>(emptyMap()) }

    var showTotalDialog by remember { mutableStateOf(false) }
    var showCatDialog by remember { mutableStateOf(false) }
    var editCatId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        cats = catRepo.getAll()
        books = bookRepo.getAll().first()
        selectedBook = bookRepo.getDefault() ?: books.firstOrNull()
    }

    // Reload expenses when book or month changes
    LaunchedEffect(selectedBook, currentMonth) {
        monthlyExpense = txnRepo.getMonthlyExpense(currentMonth)
        val catExp = txnRepo.getCategoryExpenses(currentMonth)
        categoryExpenses = catExp.filter { it.id != null }.associate { it.id!! to it.total }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Box {
                    Row(
                        modifier = Modifier.clickable { bookExpanded = true },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${selectedBook?.icon ?: "\uD83D\uDCD2"} ${selectedBook?.name ?: "预算管理"}")
                        Text(" ▼", fontSize = 12.sp)
                    }
                    DropdownMenu(expanded = bookExpanded, onDismissRequest = { bookExpanded = false }) {
                        books.forEach { book ->
                            DropdownMenuItem(
                                text = { Text("${book.icon} ${book.name}") },
                                onClick = { selectedBook = book; bookExpanded = false },
                            )
                        }
                    }
                }
            })
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Monthly total budget
            item {
                val bookBudget = if (selectedBook != null && selectedBook!!.budget > 0) selectedBook!!.budget else null
                val totalBudget = bookBudget ?: budgets.find { it.categoryId == null }?.amount
                Card {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("月总预算", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { showTotalDialog = true }) { Text("编辑") }
                        }
                        if (totalBudget != null) {
                            BudgetProgressBar("月总支出", monthlyExpense, totalBudget)
                            val remaining = totalBudget - monthlyExpense
                            Text(
                                if (remaining > 0) "剩余 ¥${String.format("%.0f", remaining)}"
                                else "已超支 ¥${String.format("%.0f", -remaining)}",
                                fontSize = 13.sp,
                                color = if (remaining > 0) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.error,
                            )
                        } else {
                            Text("未设置预算", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Category budgets
            item {
                Text("分类预算", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            items(budgets.filter { it.categoryId != null }) { budget ->
                val cat = cats.find { it.id == budget.categoryId }
                val catSpent = categoryExpenses[budget.categoryId] ?: 0.0
                Card {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${cat?.icon ?: ""} ${cat?.name ?: "分类"}",
                                fontWeight = FontWeight.Medium
                            )
                            Row {
                                TextButton(onClick = {
                                    editCatId = budget.categoryId; showCatDialog = true
                                }) { Text("编辑") }
                                TextButton(onClick = {
                                    scope.launch { budgetRepo.delete(budget) }
                                }) {
                                    Text("删除", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        BudgetProgressBar("", catSpent, budget.amount)
                        if (catSpent > budget.amount) {
                            val suggested = String.format("%.0f", catSpent * 1.1)
                            Text(
                                "建议调高预算至 ¥$suggested",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Add category budget button
            item {
                OutlinedButton(
                    onClick = { editCatId = null; showCatDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("+ 添加分类预算") }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    // Total budget dialog
    if (showTotalDialog) {
        var amount by remember {
            mutableStateOf(
                budgets.find { it.categoryId == null }?.amount?.toString() ?: ""
            )
        }
        AlertDialog(
            onDismissRequest = { showTotalDialog = false },
            title = { Text("设置月总预算") },
            text = {
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("预算金额") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt != null) {
                        scope.launch {
                            budgetRepo.upsert(
                                BudgetEntity(
                                    categoryId = null, amount = amt,
                                    period = "monthly", month = currentMonth,
                                    bookId = selectedBook?.id,
                                )
                            )
                        }
                        showTotalDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showTotalDialog = false }) { Text("取消") } },
        )
    }

    // Category budget dialog
    if (showCatDialog) {
        var amount by remember {
            mutableStateOf(
                if (editCatId != null) budgets.find { it.categoryId == editCatId }?.amount?.toString() ?: ""
                else ""
            )
        }
        var selectedCat by remember {
            mutableStateOf<CategoryEntity?>(cats.find { it.id == editCatId })
        }
        var catExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCatDialog = false },
            title = { Text(if (editCatId != null) "编辑分类预算" else "添加分类预算") },
            text = {
                Column {
                    if (editCatId == null) {
                        Box {
                            OutlinedTextField(
                                value = selectedCat?.let { "${it.icon} ${it.name}" } ?: "选择分类",
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.fillMaxWidth().clickable { catExpanded = true },
                            )
                            DropdownMenu(
                                expanded = catExpanded,
                                onDismissRequest = { catExpanded = false }
                            ) {
                                cats.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text("${cat.icon} ${cat.name}") },
                                        onClick = { selectedCat = cat; catExpanded = false },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = amount, onValueChange = { amount = it },
                        label = { Text("预算金额") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amount.toDoubleOrNull()
                    val catId = editCatId ?: selectedCat?.id
                    if (amt != null && catId != null) {
                        scope.launch {
                            budgetRepo.upsert(
                                BudgetEntity(
                                    categoryId = catId, amount = amt,
                                    period = "monthly", month = currentMonth,
                                    bookId = selectedBook?.id,
                                )
                            )
                        }
                        showCatDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showCatDialog = false }) { Text("取消") } },
        )
    }
}
