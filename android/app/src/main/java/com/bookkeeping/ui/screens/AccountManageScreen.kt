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
import com.bookkeeping.data.local.entity.AccountEntity
import com.bookkeeping.data.repository.AccountRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountManageScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val repo = remember { AccountRepository(db) }
    var accounts by remember { mutableStateOf<List<AccountEntity>>(emptyList()) }
    var balances by remember { mutableStateOf<Map<Long, Double>>(emptyMap()) }
    var showDialog by remember { mutableStateOf(false) }
    var editAcc by remember { mutableStateOf<AccountEntity?>(null) }
    var editName by remember { mutableStateOf("") }
    var editIcon by remember { mutableStateOf("") }
    var editType by remember { mutableStateOf("wechat") }
    var editBalance by remember { mutableStateOf("") }
    var typeExpanded by remember { mutableStateOf(false) }

    val types = mapOf("wechat" to "微信", "alipay" to "支付宝", "bank" to "银行卡", "cash" to "现金")

    suspend fun reload() {
        accounts = repo.getAll().first()
        val map = mutableMapOf<Long, Double>()
        for (acc in accounts) { map[acc.id] = repo.getBalance(acc.id) }
        balances = map
    }

    LaunchedEffect(Unit) { reload() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("账户管理") },
                actions = {
                    TextButton(onClick = {
                        editAcc = null; editName = ""; editIcon = "💬"
                        editType = "wechat"; editBalance = ""; showDialog = true
                    }) { Text("+ 新增") }
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).padding(16.dp)) {
            items(accounts, key = { it.id }) { acc ->
                val balance = balances[acc.id] ?: 0.0
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("${acc.icon} ${acc.name}", fontWeight = FontWeight.Medium, fontSize = 16.sp)
                            Text("余额: ¥${String.format("%.2f", balance)}", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                            Text("类型: ${types[acc.type] ?: acc.type}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column {
                            TextButton(onClick = {
                                scope.launch {
                                    repo.calibrate(acc.id, balance)
                                    reload()
                                }
                            }) { Text("校准") }
                            TextButton(onClick = {
                                editAcc = acc; editName = acc.name; editIcon = acc.icon
                                editType = acc.type; editBalance = acc.balance.toString(); showDialog = true
                            }) { Text("编辑") }
                            TextButton(onClick = {
                                scope.launch { repo.delete(acc); reload() }
                            }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            item {
                val total = balances.values.sum()
                Text("总资产: ¥${String.format("%.2f", total)}", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 12.dp))
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editAcc != null) "编辑账户" else "新增账户") },
            text = {
                Column {
                    OutlinedTextField(editName, { editName = it }, label = { Text("名称") })
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(editIcon, { editIcon = it }, label = { Text("图标") })
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { typeExpanded = true }
                    ) {
                        OutlinedTextField(
                            value = types[editType] ?: editType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("类型") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = { Text("▼") },
                        )
                        DropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                            types.forEach { (k, v) ->
                                DropdownMenuItem(text = { Text(v) }, onClick = { editType = k; typeExpanded = false })
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(editBalance, { editBalance = it }, label = { Text("初始余额") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        if (editAcc != null) {
                            repo.update(editAcc!!.copy(name = editName, icon = editIcon, type = editType,
                                balance = editBalance.toDoubleOrNull() ?: 0.0))
                        } else {
                            repo.insert(AccountEntity(name = editName, icon = editIcon, type = editType,
                                balance = editBalance.toDoubleOrNull() ?: 0.0, sortOrder = accounts.size))
                        }
                        reload(); showDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("取消") } },
        )
    }
}
