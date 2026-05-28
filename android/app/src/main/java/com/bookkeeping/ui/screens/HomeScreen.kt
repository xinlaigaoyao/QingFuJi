package com.bookkeeping.ui.screens

import android.content.Context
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.AccountEntity
import com.bookkeeping.data.local.entity.BookEntity
import com.bookkeeping.data.local.entity.CategoryEntity
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.repository.*
import com.bookkeeping.ui.components.TransactionItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val txnRepo = remember { TransactionRepository(db) }
    val catRepo = remember { CategoryRepository(db) }
    val tplRepo = remember { TemplateRepository(db) }
    val bookRepo = remember { BookRepository(db) }
    val accountRepo = remember { AccountRepository(db) }

    val transactions by txnRepo.allTransactions.collectAsState(initial = emptyList())
    val templates by tplRepo.getAll().collectAsState(initial = emptyList())

    var amount by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var catDropdownExpanded by remember { mutableStateOf(false) }

    // Book state
    var books by remember { mutableStateOf<List<BookEntity>>(emptyList()) }
    var selectedBook by remember { mutableStateOf<BookEntity?>(null) }
    var bookExpanded by remember { mutableStateOf(false) }

    // Account state
    var accounts by remember { mutableStateOf<List<AccountEntity>>(emptyList()) }
    var selectedAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var accountExpanded by remember { mutableStateOf(false) }

    // Income/Expense toggle
    var isExpense by remember { mutableStateOf(true) }

    // Stats
    var totalAssets by remember { mutableStateOf(0.0) }

    // Allowance
    val prefs = remember { context.getSharedPreferences("allowance", Context.MODE_PRIVATE) }
    var allowanceAmount by remember { mutableStateOf(prefs.getFloat("amount", 3000f).toDouble()) }
    var allowanceDay by remember { mutableStateOf(prefs.getInt("day", 1)) }

    val currentMonth = remember { SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date()) }
    val dateSdf = remember { SimpleDateFormat("MM/dd EEE", Locale.getDefault()) }
    val dateGroupSdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        cats = catRepo.getAll()
        accounts = accountRepo.getAll().first()
        books = bookRepo.getAll().first()
        val defaultBook = bookRepo.getDefault()
        selectedBook = defaultBook ?: books.firstOrNull()
        selectedAccount = accounts.firstOrNull()
        // Calc total assets
        var sum = 0.0
        for (acc in accounts) { sum += accountRepo.getBalance(acc.id) }
        totalAssets = sum
    }

    // Filter transactions by selected book
    val filteredTxns = remember(transactions, selectedBook) {
        if (selectedBook != null) transactions.filter { it.bookId == selectedBook!!.id }
        else transactions
    }

    // Group by date
    val groupedTxns = remember(filteredTxns) {
        filteredTxns.groupBy { dateGroupSdf.format(Date(it.transactionTime)) }
            .toSortedMap(reverseOrder())
    }

    // Allowance calculation
    val today = Calendar.getInstance()
    val allowanceTargetDay = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, allowanceDay)
        if (before(today)) add(Calendar.MONTH, 1)
    }
    val daysToNext = ((allowanceTargetDay.timeInMillis - today.timeInMillis) / 86400000).toInt()
    val cycleStart = allowanceTargetDay.clone() as Calendar
    cycleStart.add(Calendar.MONTH, -1)
    val monthSdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    var spentThisCycle by remember { mutableStateOf(0.0) }
    LaunchedEffect(cycleStart) {
        spentThisCycle = txnRepo.getMonthlyExpense(monthSdf.format(cycleStart.time))
    }
    val dailyAvailable = if (daysToNext > 0) (allowanceAmount - spentThisCycle) / daysToNext else 0.0
    val allowanceColor = when {
        dailyAvailable <= 0 || daysToNext <= 1 -> MaterialTheme.colorScheme.error
        dailyAvailable < 20 -> Color(0xFFFFA726)
        else -> MaterialTheme.colorScheme.secondary
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                // Book selector
                Box {
                    Row(
                        modifier = Modifier.clickable { bookExpanded = true },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${selectedBook?.icon ?: "\uD83D\uDCD2"} ${selectedBook?.name ?: "选择账本"}")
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
                            Text("总资产", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("¥${String.format("%.0f", totalAssets)}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Card(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${daysToNext}天后到账", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("日均 ¥${String.format("%.0f", maxOf(dailyAvailable, 0.0))}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = allowanceColor)
                        }
                    }
                }
            }

            // Income/Expense toggle
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isExpense,
                        onClick = { isExpense = true },
                        label = { Text("支出") },
                    )
                    FilterChip(
                        selected = !isExpense,
                        onClick = { isExpense = false },
                        label = { Text("收入") },
                    )
                }
            }

            // Quick templates
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(templates) { tpl ->
                        AssistChip(
                            onClick = {
                                scope.launch {
                                    txnRepo.insert(
                                        amount = tpl.amount, merchant = tpl.merchant,
                                        categoryId = tpl.categoryId,
                                        type = if (isExpense) "expense" else "income",
                                        accountId = selectedAccount?.id,
                                        bookId = selectedBook?.id,
                                    )
                                    // Refresh assets
                                    var sum = 0.0
                                    for (acc in accounts) { sum += accountRepo.getBalance(acc.id) }
                                    totalAssets = sum
                                }
                            },
                            label = { Text("${tpl.icon} ${tpl.label}") },
                        )
                    }
                }
            }

            // Manual entry
            item {
                Spacer(Modifier.height(4.dp))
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

                // Account picker
                Spacer(Modifier.height(4.dp))
                Box {
                    OutlinedTextField(
                        value = selectedAccount?.let { "${it.icon} ${it.name}" } ?: "选择账户",
                        onValueChange = {}, readOnly = true,
                        label = { Text("账户") },
                        modifier = Modifier.fillMaxWidth().clickable { accountExpanded = true },
                        trailingIcon = { Text("▼") },
                    )
                    DropdownMenu(expanded = accountExpanded, onDismissRequest = { accountExpanded = false }) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text("${acc.icon} ${acc.name}") },
                                onClick = { selectedAccount = acc; accountExpanded = false },
                            )
                        }
                    }
                }

                // Category picker
                Spacer(Modifier.height(4.dp))
                Box {
                    OutlinedTextField(
                        value = selectedCat?.let { "${it.icon} ${it.name}" } ?: "自动分类",
                        onValueChange = {}, readOnly = true,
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
                                    type = if (isExpense) "expense" else "income",
                                    accountId = selectedAccount?.id,
                                    bookId = selectedBook?.id,
                                )
                                amount = ""; merchant = ""; selectedCat = null
                                var sum = 0.0
                                for (acc in accounts) { sum += accountRepo.getBalance(acc.id) }
                                totalAssets = sum
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("记一笔") }
            }

            // Recent transactions grouped by date
            item {
                Spacer(Modifier.height(8.dp))
                Text("最近交易", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            groupedTxns.forEach { (date, txns) ->
                val daySum = txns.filter { it.type == "expense" }.sumOf { it.amount }
                val dayIncome = txns.filter { it.type == "income" }.sumOf { it.amount }
                item {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(dateSdf.format(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(date)!!),
                            fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        if (daySum > 0 || dayIncome > 0) {
                            Text(
                                buildString {
                                    if (daySum > 0) append("支出 ¥${String.format("%.0f", daySum)}")
                                    if (daySum > 0 && dayIncome > 0) append("  ")
                                    if (dayIncome > 0) append("收入 ¥${String.format("%.0f", dayIncome)}")
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(txns.take(10)) { txn ->
                    TransactionItem(txn)
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}
