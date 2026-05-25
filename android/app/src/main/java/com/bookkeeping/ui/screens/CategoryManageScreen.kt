package com.bookkeeping.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.CategoryEntity
import com.bookkeeping.data.repository.CategoryRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManageScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val catRepo = remember { CategoryRepository(db) }
    var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var editCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editIcon by remember { mutableStateOf("") }
    var editKeywords by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { cats = catRepo.getAll() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("分类管理") },
                actions = {
                    TextButton(onClick = {
                        editCat = null; editName = ""; editIcon = "\uD83D\uDCE6"; editKeywords = ""
                        showDialog = true
                    }) { Text("+ 新增") }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).padding(16.dp)) {
            items(cats) { cat ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("${cat.icon} ${cat.name}", fontWeight = FontWeight.Medium)
                            Text("关键词: ${cat.keywords}", fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row {
                            TextButton(onClick = {
                                editCat = cat; editName = cat.name; editIcon = cat.icon
                                editKeywords = cat.keywords; showDialog = true
                            }) { Text("编辑") }
                            if (!cat.isSystem) {
                                TextButton(onClick = {
                                    scope.launch { catRepo.delete(cat); cats = catRepo.getAll() }
                                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editCat != null) "编辑分类" else "新增分类") },
            text = {
                Column {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("名称") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = editIcon, onValueChange = { editIcon = it }, label = { Text("图标 (emoji)") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = editKeywords, onValueChange = { editKeywords = it }, label = { Text("关键词 (JSON数组)") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        if (editCat != null) {
                            catRepo.update(editCat!!.copy(name = editName, icon = editIcon, keywords = editKeywords))
                        } else {
                            val maxId = catRepo.getMaxId() ?: 100
                            catRepo.insert(CategoryEntity(
                                id = maxId + 1, name = editName, icon = editIcon,
                                keywords = editKeywords, isSystem = false, sortOrder = 99,
                            ))
                        }
                        cats = catRepo.getAll(); showDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("取消") } },
        )
    }
}
