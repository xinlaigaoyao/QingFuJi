package com.bookkeeping.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.CategoryEntity
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.repository.CategoryRepository
import com.bookkeeping.data.repository.TransactionRepository
import com.bookkeeping.ui.components.TransactionItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val txnRepo = remember { TransactionRepository(db) }
    val catRepo = remember { CategoryRepository(db) }

    var keyword by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var minAmount by remember { mutableStateOf("") }
    var maxAmount by remember { mutableStateOf("") }
    var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var results by remember { mutableStateOf<List<TransactionEntity>>(emptyList()) }
    var catExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { cats = catRepo.getAll() }

    fun doSearch() {
        scope.launch {
            results = txnRepo.search(
                selectedCat?.id, keyword.ifBlank { null },
                minAmount.toDoubleOrNull(), maxAmount.toDoubleOrNull(),
            )
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("搜索筛选") }) }) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = keyword, onValueChange = { keyword = it; doSearch() },
                label = { Text("搜索商户/备注...") }, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))

            Box {
                OutlinedTextField(
                    value = selectedCat?.let { "${it.icon} ${it.name}" } ?: "全部",
                    onValueChange = {}, readOnly = true, label = { Text("分类") },
                    modifier = Modifier.fillMaxWidth().clickable { catExpanded = true },
                )
                DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("全部") },
                        onClick = { selectedCat = null; catExpanded = false; doSearch() },
                    )
                    cats.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text("${cat.icon} ${cat.name}") },
                            onClick = { selectedCat = cat; catExpanded = false; doSearch() },
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minAmount, onValueChange = { minAmount = it; doSearch() },
                    label = { Text("最低") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = maxAmount, onValueChange = { maxAmount = it; doSearch() },
                    label = { Text("最高") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))
            Text("${results.size} 条结果")
            Spacer(Modifier.height(4.dp))
            LazyColumn { items(results, key = { it.id }) { txn -> TransactionItem(txn) } }
        }
    }
}
