package com.bookkeeping.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.AccountEntity
import com.bookkeeping.data.local.entity.BookEntity
import com.bookkeeping.data.local.entity.CategoryEntity
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.repository.*
import com.bookkeeping.service.OcrHelper
import com.bookkeeping.service.OcrResult
import com.bookkeeping.ui.components.TransactionItem
import com.bookkeeping.ui.theme.Expense
import com.bookkeeping.ui.theme.Income
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class BudgetDailyItem(
    val icon: String, val name: String, val daily: Double, val spent: Double, val budget: Double,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(db: AppDatabase, onNavigateToAccounts: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val txnRepo = remember { TransactionRepository(db) }
    val catRepo = remember { CategoryRepository(db) }
    val tplRepo = remember { TemplateRepository(db) }
    val bookRepo = remember { BookRepository(db) }
    val accountRepo = remember { AccountRepository(db) }
    val budgetRepo = remember { BudgetRepository(db) }

    val transactions by txnRepo.allTransactions.collectAsState(initial = emptyList())
    val templates by tplRepo.getAll().collectAsState(initial = emptyList())

    var amount by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var catDropdownExpanded by remember { mutableStateOf(false) }

    // Edit transaction state
    var editingTxn by remember { mutableStateOf<TransactionEntity?>(null) }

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
    var monthlyExpense by remember { mutableStateOf(0.0) }
    var monthlyIncome by remember { mutableStateOf(0.0) }
    var accountCount by remember { mutableStateOf(0) }
    // Budget daily items: icon, name, daily, spent, budget
    var budgetDailyItems by remember { mutableStateOf<List<BudgetDailyItem>>(emptyList()) }

    // Bottom sheet for quick add
    var showAddSheet by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(Date()) }
    val snackbarHostState = remember { SnackbarHostState() }

    fun refreshStats() {
        scope.launch {
            val month = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
            monthlyExpense = txnRepo.getMonthlyExpense(month)
            monthlyIncome = txnRepo.getMonthlyIncome(month)
            var sum = 0.0
            for (acc in accounts) { sum += accountRepo.getBalance(acc.id) }
            totalAssets = sum
            accountCount = accounts.size

            // Budget daily calculation
            val cal = Calendar.getInstance()
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val today = cal.get(Calendar.DAY_OF_MONTH)
            val remainingDays = maxOf(daysInMonth - today + 1, 1)
            val allBudgets = selectedBook?.id?.let { budgetRepo.getByBook(it, month) }
                ?: budgetRepo.getByMonth(month)
            val budgets = allBudgets.first()
            val catExpenses = txnRepo.getCategoryExpenses(month).associateBy { it.id }
            val items = mutableListOf<BudgetDailyItem>()
            for (b in budgets) {
                if (b.categoryId == null) continue
                val spent = catExpenses[b.categoryId]?.total ?: 0.0
                val remaining = b.amount - spent
                val daily = if (remaining > 0) remaining / remainingDays else 0.0
                if (daily > 0) {
                    val cat = cats.find { it.id == b.categoryId }
                    items.add(BudgetDailyItem(
                        icon = cat?.icon ?: "📦", name = cat?.name ?: "分类",
                        daily = daily, spent = spent, budget = b.amount,
                    ))
                }
            }
            budgetDailyItems = items.sortedByDescending { it.daily }
        }
    }

    fun insertAndRefresh(
        amt: Double, mch: String, catId: Long?, type: String,
        accId: Long?, bookId: Long?, timeMs: Long = System.currentTimeMillis(),
    ) {
        scope.launch {
            val txn = TransactionEntity(
                amount = amt, merchant = mch, categoryId = catId,
                type = type, accountId = accId, bookId = bookId,
                transactionTime = timeMs,
            )
            val id = txnRepo.insertRaw(txn)
            amount = ""; merchant = ""; selectedCat = null
            refreshStats()
            showAddSheet = false
            val result = snackbarHostState.showSnackbar(
                message = "已记录 ¥${String.format("%.0f", amt)} - ${mch.ifBlank { "手动记账" }}",
                actionLabel = "撤回",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                txnRepo.getById(id)?.let { txnRepo.delete(it) }
                refreshStats()
            }
        }
    }

    fun deleteAndUndo(txn: TransactionEntity) {
        scope.launch {
            val snapshot = txn.copy()  // preserve original time
            txnRepo.delete(txn)
            refreshStats()
            val result = snackbarHostState.showSnackbar(
                message = "已删除 ¥${String.format("%.0f", snapshot.amount)} - ${snapshot.merchant}",
                actionLabel = "撤回",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                txnRepo.insertRaw(snapshot)
                refreshStats()
            }
        }
    }

    val dateSdf = remember { SimpleDateFormat("MM/dd EEE", Locale.getDefault()) }
    val dateGroupSdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    var topMerchants by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        cats = catRepo.getAll()
        accounts = accountRepo.getAll().first()
        books = bookRepo.getAll().first()
        val defaultBook = bookRepo.getDefault()
        selectedBook = defaultBook ?: books.firstOrNull()
        selectedAccount = accounts.firstOrNull()
        topMerchants = txnRepo.getTopMerchants()
        refreshStats()
    }

    // Filter transactions by selected book
    val filteredTxns = remember(transactions, selectedBook) {
        val bookId = selectedBook?.id
        if (bookId != null) transactions.filter { it.bookId == null || it.bookId == bookId }
        else transactions
    }

    // Group by date
    val groupedTxns = remember(filteredTxns) {
        filteredTxns.groupBy { dateGroupSdf.format(Date(it.transactionTime)) }
            .toSortedMap(reverseOrder())
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                shape = RoundedCornerShape(8.dp),
                containerColor = Color(0xFF1A1A1A),
                contentColor = Color.White,
            ) {
                Text("+", fontSize = 24.sp)
            }
        },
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
                // Balance card — black bg, white text, 8dp rounded
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                    onClick = onNavigateToAccounts,
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "总资产",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.6f),
                            )
                            Text(
                                "${accountCount}个账户 >",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.5f),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "¥${String.format("%.0f", totalAssets)}",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Light,
                            color = Color.White,
                        )
                    }
                }

                // Monthly summary row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "本月支出",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "¥${String.format("%.0f", monthlyExpense)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Expense,
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "本月收入",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "¥${String.format("%.0f", monthlyIncome)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Income,
                            )
                        }
                    }
                }

                // Budget daily section
                if (budgetDailyItems.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "日均可用",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    budgetDailyItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(8.dp),
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${item.icon} ${item.name}", fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(
                                "¥${String.format("%.0f", item.daily)}/天",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "  已用¥${String.format("%.0f", item.spent)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1A1A1A),
                            selectedLabelColor = Color.White,
                        ),
                    )
                    FilterChip(
                        selected = !isExpense,
                        onClick = { isExpense = false },
                        label = { Text("收入") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF00B894),
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }

            // Quick templates — 4-column grid
            if (templates.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "快捷模板",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    val gridRows = templates.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        gridRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                row.forEach { tpl ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable {
                                                insertAndRefresh(
                                                    tpl.amount, tpl.merchant, tpl.categoryId,
                                                    if (isExpense) "expense" else "income",
                                                    selectedAccount?.id, selectedBook?.id,
                                                )
                                            }
                                            .padding(vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(tpl.icon, fontSize = 20.sp)
                                        Text(
                                            tpl.label,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                // Fill remaining slots with empty spacers
                                repeat(4 - row.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Recent transactions
            item {
                Spacer(Modifier.height(8.dp))
                Text("最近交易", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            if (groupedTxns.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("📝", fontSize = 32.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("还没有交易记录", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("点击右下角 + 开始记账", fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            groupedTxns.forEach { (date, txns) ->
                val daySum = txns.filter { it.type == "expense" }.sumOf { it.amount }
                val dayIncome = txns.filter { it.type == "income" }.sumOf { it.amount }
                item {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Divider(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.outline,
                        )
                        Text(
                            "  ${dateSdf.format(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(date) ?: Date())}  ",
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Divider(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
                items(txns.take(10), key = { it.id }) { txn ->
                    TransactionItem(txn, onClick = { editingTxn = txn }, onDelete = { deleteAndUndo(txn) })
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    // Edit transaction dialog
    editingTxn?.let { txn ->
        var editAmount by remember { mutableStateOf(txn.amount.toString()) }
        var editMerchant by remember { mutableStateOf(txn.merchant) }
        var editCat by remember { mutableStateOf<CategoryEntity?>(cats.find { it.id == txn.categoryId }) }
        var editIsExpense by remember { mutableStateOf(txn.type == "expense") }
        var editCatExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editingTxn = null },
            title = { Text("编辑交易") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                ) {
                    OutlinedTextField(
                        value = editAmount, onValueChange = { editAmount = it },
                        label = { Text("金额") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editMerchant, onValueChange = { editMerchant = it },
                        label = { Text("商户") }, modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = editIsExpense, onClick = { editIsExpense = true }, label = { Text("支出") })
                        FilterChip(selected = !editIsExpense, onClick = { editIsExpense = false }, label = { Text("收入") })
                    }
                    Spacer(Modifier.height(8.dp))
                    // Category picker in dialog
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = editCat?.let { "${it.icon} ${it.name}" } ?: "未分类",
                            onValueChange = {}, enabled = false,
                            label = { Text("分类") },
                            trailingIcon = { Text("▼") },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable { editCatExpanded = !editCatExpanded }
                        )
                        DropdownMenu(expanded = editCatExpanded, onDismissRequest = { editCatExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("未分类") },
                                onClick = { editCat = null; editCatExpanded = false },
                            )
                            cats.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text("${cat.icon} ${cat.name}") },
                                    onClick = { editCat = cat; editCatExpanded = false },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = editAmount.toDoubleOrNull()
                    if (amt != null) {
                        scope.launch {
                            txnRepo.update(
                                txn.copy(
                                    amount = amt,
                                    merchant = editMerchant.ifBlank { "未知商户" },
                                    categoryId = editCat?.id,
                                    type = if (editIsExpense) "expense" else "income",
                                )
                            )
                        }
                        editingTxn = null
                    }
                }) { Text("保存") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        scope.launch {
                            txnRepo.insert(
                                amount = txn.amount,
                                merchant = "[退款]${txn.merchant}",
                                categoryId = txn.categoryId,
                                type = if (txn.type == "expense") "income" else "expense",
                                accountId = txn.accountId,
                                bookId = txn.bookId,
                            )
                        }
                        editingTxn = null
                    }) {
                        Text("退款", color = MaterialTheme.colorScheme.tertiary)
                    }
                    TextButton(onClick = {
                        scope.launch {
                            txnRepo.delete(txn)
                        }
                        editingTxn = null
                    }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { editingTxn = null }) { Text("取消") }
                }
            },
        )
    }

    // Quick add bottom sheet — numeric keypad design
    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Category chips — horizontal scroll
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(cats, key = { it.id }) { cat ->
                        val selected = selectedCat?.id == cat.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { selectedCat = if (selected) null else cat }
                                .padding(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) Color(0xFF1A1A1A)
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        cat.icon ?: "📦",
                                        fontSize = 20.sp,
                                        color = if (selected) Color.White else Color.Unspecified,
                                    )
                                }
                            }
                            Text(cat.name, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Screenshot OCR button
                var ocrResult by remember { mutableStateOf<OcrResult?>(null) }
                val imagePicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            try {
                                val result = OcrHelper.recognize(context, uri)
                                if (result.amount.isNotEmpty() || result.merchant.isNotEmpty()) {
                                    ocrResult = result
                                }
                            } catch (_: Exception) {}
                        }
                    }
                }
                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("📷 截图识别") }

                // OCR result confirmation card
                ocrResult?.let { ocr ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("识别结果", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            if (ocr.amount.isNotEmpty()) {
                                Text("金额: ¥${ocr.amount}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            if (ocr.merchant.isNotEmpty()) {
                                Text("商户: ${ocr.merchant}", fontSize = 14.sp)
                            }
                            if (ocr.paymentMethod.isNotEmpty()) {
                                Text("支付方式: ${ocr.paymentMethod}", fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                if (ocr.isIncome) "类型: 收入" else "类型: 支出",
                                fontSize = 13.sp,
                                color = if (ocr.isIncome) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    if (ocr.amount.isNotEmpty()) amount = ocr.amount
                                    if (ocr.merchant.isNotEmpty()) merchant = ocr.merchant
                                    if (ocr.isIncome) isExpense = false
                                    ocrResult = null
                                }, modifier = Modifier.weight(1f)) { Text("填入表单") }
                                OutlinedButton(onClick = { ocrResult = null }) { Text("×") }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Amount display
                Text(
                    if (amount.isEmpty()) "0" else amount,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                // Date selector
                val dateLabelSdf = remember { SimpleDateFormat("MM月dd日 EEE", Locale.getDefault()) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = {
                        val cal = Calendar.getInstance().apply { time = selectedDate; add(Calendar.DAY_OF_MONTH, -1) }
                        selectedDate = cal.time
                    }) { Text("<") }
                    Text(dateLabelSdf.format(selectedDate), fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp))
                    TextButton(onClick = {
                        val cal = Calendar.getInstance().apply { time = selectedDate; add(Calendar.DAY_OF_MONTH, 1) }
                        if (cal.time <= Date()) selectedDate = cal.time
                    }) { Text(">") }
                }

                // Note + account row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = merchant, onValueChange = { merchant = it },
                        label = { Text("备注(可选)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    // Quick account switcher
                    Box {
                        Text(
                            "${selectedAccount?.icon ?: "💳"}",
                            fontSize = 24.sp,
                            modifier = Modifier.clickable { accountExpanded = true }.padding(4.dp),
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
                }

                Spacer(Modifier.height(4.dp))

                // Expend/Income toggle + merchant autocomplete
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val merchantSuggestions = remember(merchant, topMerchants) {
                        if (merchant.length >= 1) topMerchants.filter { it.contains(merchant, ignoreCase = true) }.take(3)
                        else emptyList()
                    }
                    FilterChip(selected = isExpense, onClick = { isExpense = true }, label = { Text("支出") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(selected = !isExpense, onClick = { isExpense = false }, label = { Text("收入") })
                    merchantSuggestions.forEach { s ->
                        Spacer(Modifier.width(4.dp))
                        SuggestionChip(onClick = { merchant = s }, label = { Text(s, fontSize = 12.sp) })
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Numeric keypad
                val keyRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf(".", "0", "⌫"),
                )
                keyRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(4.dp)
                                    .clickable {
                                        when (key) {
                                            "⌫" -> if (amount.isNotEmpty()) amount = amount.dropLast(1)
                                            "." -> if (!amount.contains(".")) amount += "."
                                            else -> amount += key
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    key,
                                    fontSize = if (key == "⌫") 18.sp else 28.sp,
                                    fontWeight = if (key in "0".."9") FontWeight.Medium else FontWeight.Normal,
                                    modifier = Modifier.padding(vertical = 14.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Submit button
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull()
                        if (amt != null && amt > 0) {
                            insertAndRefresh(
                                amt, merchant.ifBlank { "手动记账" }, selectedCat?.id,
                                if (isExpense) "expense" else "income",
                                selectedAccount?.id, selectedBook?.id,
                                timeMs = selectedDate.time,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1A1A)),
                ) {
                    Text("记一笔", fontSize = 18.sp)
                }
            }
        }
    }
}
