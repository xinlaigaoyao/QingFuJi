package com.bookkeeping.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.bookkeeping.data.repository.BookRepository
import com.bookkeeping.data.repository.TransactionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookManageScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val repo = remember { BookRepository(db) }
    val txnRepo = remember { TransactionRepository(db) }
    var books by remember { mutableStateOf<List<BookEntity>>(emptyList()) }
    var bookExpenses by remember { mutableStateOf<Map<Long, Double>>(emptyMap()) }
    var showDialog by remember { mutableStateOf(false) }
    var editBook by remember { mutableStateOf<BookEntity?>(null) }
    var editName by remember { mutableStateOf("") }
    var editIcon by remember { mutableStateOf("") }
    var editBudget by remember { mutableStateOf("") }

    val currentMonth = remember { SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date()) }

    suspend fun reload() {
        books = repo.getAll().first()
        val map = mutableMapOf<Long, Double>()
        for (book in books) { map[book.id] = txnRepo.getMonthlyExpenseByBook(book.id, currentMonth) }
        bookExpenses = map
    }

    LaunchedEffect(Unit) { reload() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("账本管理") },
                actions = {
                    TextButton(onClick = {
                        editBook = null; editName = ""; editIcon = "📒"; editBudget = ""; showDialog = true
                    }) { Text("+ 新增") }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).padding(16.dp)) {
            items(books, key = { it.id }) { book ->
                val expense = bookExpenses[book.id] ?: 0.0
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${book.icon} ${book.name}", fontWeight = FontWeight.Medium, fontSize = 16.sp)
                                if (book.isDefault) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "默认",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text("预算: ¥${String.format("%.0f", book.budget)}/月", fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("本月支出: ¥${String.format("%.2f", expense)}", fontSize = 13.sp)
                        }
                        Column {
                            TextButton(onClick = {
                                editBook = book; editName = book.name; editIcon = book.icon
                                editBudget = book.budget.toString(); showDialog = true
                            }) { Text("编辑") }
                            if (!book.isDefault) {
                                TextButton(onClick = {
                                    scope.launch { repo.delete(book); reload() }
                                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
            item {
                val totalExpense = bookExpenses.values.sum()
                val totalBudget = books.sumOf { it.budget }
                Text("总览: 总支出 ¥${String.format("%.2f", totalExpense)} / 总预算 ¥${String.format("%.0f", totalBudget)}",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp))
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editBook != null) "编辑账本" else "新增账本") },
            text = {
                Column {
                    OutlinedTextField(editName, { editName = it }, label = { Text("名称") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(editIcon, { editIcon = it }, label = { Text("图标") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(editBudget, { editBudget = it }, label = { Text("月预算 (0=无预算)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        if (editBook != null) {
                            repo.update(editBook!!.copy(name = editName, icon = editIcon,
                                budget = editBudget.toDoubleOrNull() ?: 0.0))
                        } else {
                            repo.insert(BookEntity(name = editName, icon = editIcon, isDefault = false,
                                budget = editBudget.toDoubleOrNull() ?: 0.0, sortOrder = books.size))
                        }
                        reload(); showDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("取消") } },
        )
    }
}
