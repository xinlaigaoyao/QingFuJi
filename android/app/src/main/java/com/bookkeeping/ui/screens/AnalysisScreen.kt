package com.bookkeeping.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.model.CategoryExpense
import com.bookkeeping.data.model.DailyExpense
import com.bookkeeping.data.repository.TransactionRepository
import com.bookkeeping.ui.components.CalendarHeatmap
import com.bookkeeping.ui.components.ChartColors
import com.bookkeeping.ui.components.DonutChart
import com.bookkeeping.ui.components.TransactionItem
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val txnRepo = remember { TransactionRepository(db) }

    val sdf = remember { SimpleDateFormat("yyyy-MM", Locale.getDefault()) }
    var currentMonth by remember { mutableStateOf(sdf.format(Date())) }
    var categoryExpenses by remember { mutableStateOf<List<CategoryExpense>>(emptyList()) }
    var dailyExpenses by remember { mutableStateOf<List<DailyExpense>>(emptyList()) }
    var monthlyExpense by remember { mutableStateOf(0.0) }
    var prevMonthExpense by remember { mutableStateOf(0.0) }
    var showDayDialog by remember { mutableStateOf<String?>(null) }
    var dayTransactions by remember { mutableStateOf<List<TransactionEntity>>(emptyList()) }

    fun loadData(month: String) {
        scope.launch {
            categoryExpenses = txnRepo.getCategoryExpenses(month)
            dailyExpenses = txnRepo.getDailyExpenses(month)
            monthlyExpense = txnRepo.getMonthlyExpense(month)

            val cal = Calendar.getInstance()
            cal.time = sdf.parse(month)!!
            cal.add(Calendar.MONTH, -1)
            val prevMonth = sdf.format(cal.time)
            prevMonthExpense = txnRepo.getMonthlyExpense(prevMonth)
        }
    }

    LaunchedEffect(currentMonth) { loadData(currentMonth) }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        val cal = Calendar.getInstance()
                        cal.time = sdf.parse(currentMonth)!!
                        cal.add(Calendar.MONTH, -1)
                        currentMonth = sdf.format(cal.time)
                    }) { Text("<") }
                    Text(currentMonth, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        val cal = Calendar.getInstance()
                        cal.time = sdf.parse(currentMonth)!!
                        cal.add(Calendar.MONTH, 1)
                        currentMonth = sdf.format(cal.time)
                    }) { Text(">") }
                }
            })
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Donut chart + category list
            item {
                Card {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("分类占比", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DonutChart(data = categoryExpenses, size = 150f)
                            Column(modifier = Modifier.padding(start = 12.dp)) {
                                categoryExpenses.take(6).forEachIndexed { i, cat ->
                                    Row(
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(8.dp),
                                            shape = CircleShape,
                                            color = ChartColors[i % ChartColors.size],
                                        ) {}
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "${cat.icon ?: ""} ${cat.name ?: "未分类"} ¥${String.format("%.0f", cat.total)}",
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Month-over-month
            item {
                Card {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("月度对比", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        val prevMonthStr = run {
                            val cal = Calendar.getInstance()
                            cal.time = sdf.parse(currentMonth)!!
                            cal.add(Calendar.MONTH, -1)
                            sdf.format(cal.time)
                        }
                        val diff = monthlyExpense - prevMonthExpense
                        val pctChange = if (prevMonthExpense > 0) (diff / prevMonthExpense * 100) else 0.0

                        Text("$prevMonthStr  ¥${String.format("%.2f", prevMonthExpense)}", fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("$currentMonth  ¥${String.format("%.2f", monthlyExpense)}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (diff >= 0) "↑ +¥${String.format("%.2f", diff)} (${String.format("%.0f", pctChange)}%)"
                            else "↓ -¥${String.format("%.2f", -diff)} (${String.format("%.0f", -pctChange)}%)",
                            fontSize = 12.sp,
                            color = if (diff > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }

            // Calendar heatmap
            item {
                Card {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("账单日历", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        CalendarHeatmap(
                            month = currentMonth,
                            dailyExpenses = dailyExpenses,
                            onDayClick = { day ->
                                scope.launch {
                                    dayTransactions = txnRepo.search(null, null, null, null)
                                        .filter {
                                            val d = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                                                .format(Date(it.transactionTime))
                                            d == day
                                        }
                                    showDayDialog = day
                                }
                            },
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    // Day detail dialog
    if (showDayDialog != null) {
        AlertDialog(
            onDismissRequest = { showDayDialog = null },
            title = { Text(showDayDialog!!) },
            text = {
                if (dayTransactions.isEmpty()) Text("暂无交易")
                else Column { dayTransactions.forEach { txn -> TransactionItem(txn) } }
            },
            confirmButton = { TextButton(onClick = { showDayDialog = null }) { Text("关闭") } },
        )
    }
}
