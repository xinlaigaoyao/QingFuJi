package com.bookkeeping.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.backup.BackupManager
import com.bookkeeping.data.local.AppDatabase
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    db: AppDatabase,
    onNavigateToTemplates: () -> Unit = {},
    onNavigateToCategories: () -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToAccounts: () -> Unit = {},
    onNavigateToBooks: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var remindEnabled by remember { mutableStateOf(true) }
    var budgetAlertEnabled by remember { mutableStateOf(true) }
    var transactionCount by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        try {
            val all = db.transactionDao().search(null, null, null, null)
            transactionCount = all.size
        } catch (_: Exception) {}
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = BackupManager.exportToJson(context, uri)
                Toast.makeText(context, if (ok) "备份成功" else "备份失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val count = BackupManager.importFromJson(context, uri)
                when {
                    count >= 0 -> Toast.makeText(context, "导入成功，$count 条数据", Toast.LENGTH_SHORT).show()
                    else -> Toast.makeText(context, "导入失败，检查文件格式", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("我的") }) }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Data management
            Text("数据管理", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Card {
                Column {
                    TextButton(
                        onClick = { exportLauncher.launch("bookkeeping_backup.json") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("📤 导出备份", modifier = Modifier.fillMaxWidth()) }
                    HorizontalDivider()
                    TextButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("📥 导入恢复", modifier = Modifier.fillMaxWidth()) }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Tools
            Text("工具", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Card {
                Column {
                    TextButton(onClick = onNavigateToAccounts, modifier = Modifier.fillMaxWidth()) {
                        Text("账户管理 >", modifier = Modifier.fillMaxWidth())
                    }
                    HorizontalDivider()
                    TextButton(onClick = onNavigateToBooks, modifier = Modifier.fillMaxWidth()) {
                        Text("账本管理 >", modifier = Modifier.fillMaxWidth())
                    }
                    HorizontalDivider()
                    TextButton(onClick = onNavigateToTemplates, modifier = Modifier.fillMaxWidth()) {
                        Text("快捷模板管理 >", modifier = Modifier.fillMaxWidth())
                    }
                    HorizontalDivider()
                    TextButton(onClick = onNavigateToCategories, modifier = Modifier.fillMaxWidth()) {
                        Text("分类管理 >", modifier = Modifier.fillMaxWidth())
                    }
                    HorizontalDivider()
                    TextButton(onClick = onNavigateToSearch, modifier = Modifier.fillMaxWidth()) {
                        Text("搜索筛选 >", modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Reminders
            Text("提醒", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Card {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Text("每晚 9:00 记账提醒", modifier = Modifier.weight(1f))
                        Switch(checked = remindEnabled, onCheckedChange = { remindEnabled = it })
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Text("预算超支告警", modifier = Modifier.weight(1f))
                        Switch(checked = budgetAlertEnabled, onCheckedChange = { budgetAlertEnabled = it })
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Widget guide
            Text("桌面小组件", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Card {
                Text(
                    "长按桌面空白处 → 添加小组件 → 搜索「记账」→ 选择 2x1 或 1x1 样式",
                    modifier = Modifier.padding(16.dp),
                    fontSize = 13.sp,
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "版本 2.0 | 数据: $transactionCount 条",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
