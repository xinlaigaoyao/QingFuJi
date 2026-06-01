package com.bookkeeping.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.CategoryEntity
import com.bookkeeping.data.local.entity.QuickTemplateEntity
import com.bookkeeping.data.repository.CategoryRepository
import com.bookkeeping.data.repository.TemplateRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateManageScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val tplRepo = remember { TemplateRepository(db) }
    val catRepo = remember { CategoryRepository(db) }
    val templates by tplRepo.getAll().collectAsState(initial = emptyList())
    var cats by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var showDialog by remember { mutableStateOf(false) }
    var editTpl by remember { mutableStateOf<QuickTemplateEntity?>(null) }
    var editLabel by remember { mutableStateOf("") }
    var editIcon by remember { mutableStateOf("") }
    var editAmount by remember { mutableStateOf("") }
    var editMerchant by remember { mutableStateOf("") }
    var editCatId by remember { mutableStateOf<Long?>(null) }
    var catExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { cats = catRepo.getAll() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("快捷模板") },
                actions = {
                    TextButton(onClick = {
                        editTpl = null; editLabel = ""; editIcon = "\uD83D\uDCE6"
                        editAmount = ""; editMerchant = ""; editCatId = null; showDialog = true
                    }) { Text("+ 新增") }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).padding(16.dp)) {
            items(templates, key = { it.id }) { tpl ->
                val cat = cats.find { it.id == tpl.categoryId }
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("${tpl.icon} ${tpl.label}", fontWeight = FontWeight.Medium)
                            Text(
                                "¥${tpl.amount} - ${tpl.merchant}  |  ${cat?.name ?: "无分类"}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row {
                            TextButton(onClick = {
                                editTpl = tpl; editLabel = tpl.label; editIcon = tpl.icon
                                editAmount = tpl.amount.toString(); editMerchant = tpl.merchant
                                editCatId = tpl.categoryId; showDialog = true
                            }) { Text("编辑") }
                            TextButton(onClick = {
                                scope.launch { tplRepo.delete(tpl) }
                            }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editTpl != null) "编辑模板" else "新增模板") },
            text = {
                Column {
                    OutlinedTextField(value = editLabel, onValueChange = { editLabel = it }, label = { Text("标签") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = editIcon, onValueChange = { editIcon = it }, label = { Text("图标 (emoji)") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editAmount, onValueChange = { editAmount = it },
                        label = { Text("金额") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = editMerchant, onValueChange = { editMerchant = it }, label = { Text("商户") })
                    Spacer(Modifier.height(8.dp))
                    val selectedCat = cats.find { it.id == editCatId }
                    Box {
                        OutlinedTextField(
                            value = selectedCat?.let { "${it.icon} ${it.name}" } ?: "无",
                            onValueChange = {}, readOnly = true, label = { Text("分类") },
                            modifier = Modifier.fillMaxWidth().clickable { catExpanded = true },
                        )
                        DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("无") },
                                onClick = { editCatId = null; catExpanded = false },
                            )
                            cats.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text("${cat.icon} ${cat.name}") },
                                    onClick = { editCatId = cat.id; catExpanded = false },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = editAmount.toDoubleOrNull() ?: return@TextButton
                    scope.launch {
                        if (editTpl != null) {
                            tplRepo.update(editTpl!!.copy(
                                label = editLabel, icon = editIcon, amount = amt,
                                merchant = editMerchant, categoryId = editCatId,
                            ))
                        } else {
                            val maxOrder = templates.maxOfOrNull { it.sortOrder } ?: 0
                            tplRepo.insert(QuickTemplateEntity(
                                label = editLabel, icon = editIcon, amount = amt,
                                merchant = editMerchant, categoryId = editCatId,
                                sortOrder = maxOrder + 1,
                            ))
                        }
                        showDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("取消") } },
        )
    }
}
