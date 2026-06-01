package com.bookkeeping.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.backup.BackupManager
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.remind.RecurringItem
import com.bookkeeping.remind.RecurringManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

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
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var remindEnabled by remember { mutableStateOf(prefs.getBoolean("remind", true)) }
    var budgetAlertEnabled by remember { mutableStateOf(prefs.getBoolean("budget_alert", true)) }
    var transactionCount by remember { mutableStateOf(0) }
    var recurringItems by remember { mutableStateOf(RecurringManager.getAll(context)) }
    var showRecurDialog by remember { mutableStateOf(false) }
    var editRecur by remember { mutableStateOf<RecurringItem?>(null) }

    LaunchedEffect(Unit) {
        try {
            val all = db.transactionDao().search(null, null, null, null)
            transactionCount = all.size
        } catch (_: Exception) {}
    }

    // Permission check — re-evaluates each recomposition (no remember)
    val hasNotifyPerm = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?.contains(context.packageName) == true
    val hasOverlayPerm = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
        android.provider.Settings.canDrawOverlays(context)
    } else true
    val hasAccessibility = run {
        try {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_accessibility_services")
            enabled?.contains("com.bookkeeping/.service.FloatingBallService") == true
        } catch (_: Exception) { false }
    }
    val hasPostNotifyPerm = if (android.os.Build.VERSION.SDK_INT >= 33) {
        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    } else true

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

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = BackupManager.exportToCsv(context, uri)
                Toast.makeText(context, if (ok) "CSV导出成功" else "导出失败", Toast.LENGTH_SHORT).show()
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

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val count = BackupManager.importFromCsv(context, uri)
                when {
                    count > 0 -> Toast.makeText(context, "CSV导入成功，$count 条数据", Toast.LENGTH_SHORT).show()
                    count == 0 -> Toast.makeText(context, "未识别到交易数据，检查文件格式", Toast.LENGTH_SHORT).show()
                    else -> Toast.makeText(context, "导入失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val count = BackupManager.importFromXlsx(context, uri)
                when {
                    count > 0 -> Toast.makeText(context, "微信账单导入成功，$count 条数据", Toast.LENGTH_SHORT).show()
                    count == 0 -> Toast.makeText(context, "未识别到交易数据，确认是微信账单文件", Toast.LENGTH_SHORT).show()
                    else -> Toast.makeText(context, "导入失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("我的") }) }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Data management
            Text("数据管理", fontSize = 12.sp, fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp))
            Surface(shape = RoundedCornerShape(8.dp)) {
                Column {
                    TextButton(
                        onClick = { exportLauncher.launch("bookkeeping_backup.json") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("📤  导出备份 (JSON)", modifier = Modifier.fillMaxWidth(), fontSize = 14.sp) }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = { exportCsvLauncher.launch("bookkeeping_transactions.csv") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("📊  导出明细 (CSV)", modifier = Modifier.fillMaxWidth(), fontSize = 14.sp) }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = { importXlsxLauncher.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("📋  导入微信账单 (XLSX)", modifier = Modifier.fillMaxWidth(), fontSize = 14.sp) }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("📋  导入账单 (CSV)", modifier = Modifier.fillMaxWidth(), fontSize = 14.sp) }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("📥  导入恢复 (JSON)", modifier = Modifier.fillMaxWidth(), fontSize = 14.sp) }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Tools
            Text("工具", fontSize = 12.sp, fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp, top = 8.dp))
            Surface(shape = RoundedCornerShape(8.dp)) {
                Column {
                    TextButton(onClick = onNavigateToAccounts, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("💳  账户管理", fontSize = 14.sp)
                            Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(onClick = onNavigateToBooks, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("📒  账本管理", fontSize = 14.sp)
                            Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(onClick = onNavigateToTemplates, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("📋  快捷模板管理", fontSize = 14.sp)
                            Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(onClick = onNavigateToCategories, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("📦  分类管理", fontSize = 14.sp)
                            Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(onClick = onNavigateToSearch, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("🔍  搜索筛选", fontSize = 14.sp)
                            Text(">", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Recurring
            Text("周期记账", fontSize = 12.sp, fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp, top = 8.dp))
            Surface(shape = RoundedCornerShape(8.dp)) {
                Column {
                    if (recurringItems.isEmpty()) {
                        Text("暂无周期记账，点击下方添加", fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp))
                    } else {
                        recurringItems.forEachIndexed { idx, item ->
                            if (idx > 0) Divider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.icon} ${item.label}", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        "¥${String.format("%.0f", item.amount)} · ${item.merchant} · ${when (item.intervalDays) {
                                            1 -> "每天"; 7 -> "每周"; 30 -> "每月"; 365 -> "每年"
                                            else -> "每${item.intervalDays}天"
                                        }}",
                                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = {
                                    editRecur = item; showRecurDialog = true
                                }) { Text("编辑", fontSize = 13.sp) }
                                TextButton(onClick = {
                                    val newList = recurringItems.toMutableList().apply { removeAt(idx) }
                                    RecurringManager.saveAll(context, newList)
                                    recurringItems = newList
                                }) { Text("删除", fontSize = 13.sp, color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(onClick = {
                        editRecur = null; showRecurDialog = true
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("+  新增周期记账", fontSize = 14.sp)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Reminders
            Text("提醒", fontSize = 12.sp, fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp, top = 8.dp))
            Surface(shape = RoundedCornerShape(8.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("每晚 9:00 记账提醒", modifier = Modifier.weight(1f), fontSize = 14.sp)
                        Switch(checked = remindEnabled, onCheckedChange = { remindEnabled = it; prefs.edit().putBoolean("remind", it).apply() })
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("预算超支告警", modifier = Modifier.weight(1f), fontSize = 14.sp)
                        Switch(checked = budgetAlertEnabled, onCheckedChange = { budgetAlertEnabled = it; prefs.edit().putBoolean("budget_alert", it).apply() })
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Permission guide
            Text("权限引导", fontSize = 12.sp, fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp, top = 8.dp))
            Surface(shape = RoundedCornerShape(8.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (hasNotifyPerm) "✅ 通知使用权已开启" else "⚠️ 通知使用权未开启",
                                fontSize = 14.sp,
                            )
                            Text("自动识别微信/支付宝支付通知并记账",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }) { Text(if (hasNotifyPerm) "去管理" else "去开启") }
                    }
                    if (!hasPostNotifyPerm) {
                        Divider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("⚠️ 通知权限未开启", fontSize = 14.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            }) { Text("去开启") }
                        }
                    }
                    if (!hasOverlayPerm) {
                        Divider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("⚠️ 悬浮窗权限未开启", fontSize = 14.sp)
                                Text("支付通知直接弹出记账窗口（核心功能）",
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                                    data = android.net.Uri.parse("package:${context.packageName}")
                                })
                            }) { Text("去开启") }
                        }
                    }
                    // Accessibility
                    if (!hasAccessibility) {
                        Divider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("⚠️ 无障碍服务未开启", fontSize = 14.sp)
                                Text("读取支付页面内容精准识别金额商户",
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }) { Text("去开启") }
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                        Text("下拉通知栏 → 编辑 → 添加「记账」瓷贴，以后下拉就能记", fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Widget guide
            Text("桌面小组件", fontSize = 12.sp, fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp, top = 8.dp))
            Surface(shape = RoundedCornerShape(8.dp)) {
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

    // Recurring item dialog
    if (showRecurDialog) {
        var rLabel by remember { mutableStateOf(editRecur?.label ?: "") }
        var rIcon by remember { mutableStateOf(editRecur?.icon ?: "📌") }
        var rAmount by remember { mutableStateOf(editRecur?.amount?.toString() ?: "") }
        var rMerchant by remember { mutableStateOf(editRecur?.merchant ?: "") }
        var rInterval by remember { mutableStateOf((editRecur?.intervalDays ?: 30).toString()) }
        var rExpense by remember { mutableStateOf(editRecur?.isExpense ?: true) }
        AlertDialog(
            onDismissRequest = { showRecurDialog = false },
            title = { Text(if (editRecur != null) "编辑周期记账" else "新增周期记账") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(rLabel, { rLabel = it }, label = { Text("名称") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(rIcon, { rIcon = it }, label = { Text("图标") }, modifier = Modifier.width(80.dp), singleLine = true)
                        OutlinedTextField(rAmount, { rAmount = it }, label = { Text("金额") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(rMerchant, { rMerchant = it }, label = { Text("商户") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = rExpense, onClick = { rExpense = true }, label = { Text("支出") })
                        FilterChip(selected = !rExpense, onClick = { rExpense = false }, label = { Text("收入") })
                    }
                    OutlinedTextField(rInterval, { rInterval = it }, label = { Text("间隔(天) 1=每天 7=每周 30=每月") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = rAmount.toDoubleOrNull() ?: return@TextButton
                    val intv = rInterval.toIntOrNull() ?: return@TextButton
                    if (intv < 1) return@TextButton
                    val item = RecurringItem(
                        label = rLabel.ifBlank { "周期记账" }, icon = rIcon.ifBlank { "📌" },
                        amount = amt, merchant = rMerchant.ifBlank { "周期记账" },
                        intervalDays = intv, isExpense = rExpense,
                    )
                    val newList = recurringItems.toMutableList()
                    val idx = if (editRecur != null) recurringItems.indexOf(editRecur).takeIf { it >= 0 } else -1
                    if (idx != null && idx >= 0) newList[idx] = item else newList.add(item)
                    RecurringManager.saveAll(context, newList)
                    recurringItems = newList
                    showRecurDialog = false
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showRecurDialog = false }) { Text("取消") } },
        )
    }

}
