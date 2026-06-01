package com.bookkeeping.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.model.*
import com.bookkeeping.data.repository.TransactionRepository
import com.bookkeeping.ui.components.*
import com.bookkeeping.ui.theme.Income
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private fun SimpleDateFormat.safeParse(text: String): Date =
    try { parse(text) ?: Date() } catch (_: Exception) { Date() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val txnRepo = remember { TransactionRepository(db) }

    val sdf = remember { SimpleDateFormat("yyyy-MM", Locale.getDefault()) }
    val daySdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    var currentMonth by remember { mutableStateOf(sdf.format(Date())) }
    var selectedTab by remember { mutableStateOf(1) } // 0=Week, 1=Month, 2=Year

    // Month data
    var categoryExpenses by remember { mutableStateOf<List<CategoryExpense>>(emptyList()) }
    var dailyExpenses by remember { mutableStateOf<List<DailyExpense>>(emptyList()) }
    var monthlyExpense by remember { mutableStateOf(0.0) }
    var prevMonthExpense by remember { mutableStateOf(0.0) }

    // Week data
    var weekData by remember { mutableStateOf<List<Pair<String, Double>>>(emptyList()) }
    var weekAvg by remember { mutableStateOf(0.0) }

    // Year data
    val currentYear = remember { SimpleDateFormat("yyyy", Locale.getDefault()).format(Date()) }
    var yearData by remember { mutableStateOf<List<Pair<String, Double>>>(emptyList()) }
    var yearAvg by remember { mutableStateOf(0.0) }
    // Insights
    var insights by remember { mutableStateOf<List<SpendingInsight>>(emptyList()) }

    // Day detail dialog
    var showDayDialog by remember { mutableStateOf<String?>(null) }
    var dayTransactions by remember { mutableStateOf<List<TransactionEntity>>(emptyList()) }

    // Category drill-down
    var drillCat by remember { mutableStateOf<CategoryExpense?>(null) }
    var drillTxns by remember { mutableStateOf<List<TransactionEntity>>(emptyList()) }

    fun computeInsights(month: String) {
        scope.launch {
            val items = mutableListOf<SpendingInsight>()
            val catExp = txnRepo.getCategoryExpenses(month)
            // Find category with significant growth vs previous month
            val cal = Calendar.getInstance()
            cal.time = sdf.safeParse(month)
            cal.add(Calendar.MONTH, -1)
            val prevMonth = sdf.format(cal.time)
            val prevCatExp = txnRepo.getCategoryExpenses(prevMonth).associateBy { it.id }

            for (cat in catExp) {
                val prev = prevCatExp[cat.id]?.total ?: 0.0
                if (prev > 0 && cat.total > prev * 1.3 && cat.total - prev > 50) {
                    val name = cat.name ?: "未分类"
                    val diff = cat.total - prev
                    items.add(SpendingInsight(
                        type = "anomaly",
                        title = "$name 支出增长",
                        body = "比上月多花了 ¥${String.format("%.0f", diff)}，增长 ${String.format("%.0f", (cat.total/prev - 1) * 100)}%"
                    ))
                }
                // Merchant premium check
                if (cat.id != null) {
                    val stats = txnRepo.getMerchantStats(cat.id!!)
                    if (stats.size >= 2) {
                        val avgAll = stats.sumOf { it.avgAmount * it.cnt } / maxOf(stats.sumOf { it.cnt }, 1)
                        for (s in stats) {
                            if (s.avgAmount > avgAll * 2 && s.cnt >= 2) {
                                items.add(SpendingInsight(
                                    type = "merchant",
                                    title = "${s.merchant} 消费偏高",
                                    body = "笔均 ¥${String.format("%.0f", s.avgAmount)}，是同类平均的 ${String.format("%.1f", s.avgAmount / avgAll)} 倍"
                                ))
                            }
                        }
                    }
                }
            }
            // Take top 3 insights
            insights = items.take(3)
        }
    }

    fun loadMonthData(month: String) {
        scope.launch {
            categoryExpenses = txnRepo.getCategoryExpenses(month)
            dailyExpenses = txnRepo.getDailyExpenses(month)
            monthlyExpense = txnRepo.getMonthlyExpense(month)

            val cal = Calendar.getInstance()
            cal.time = sdf.safeParse(month)
            cal.add(Calendar.MONTH, -1)
            prevMonthExpense = txnRepo.getMonthlyExpense(sdf.format(cal.time))

            computeInsights(month)
        }
    }

    fun loadWeekData() {
        scope.launch {
            val cal = Calendar.getInstance()  // today
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            val start = daySdf.format(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, 6)
            val end = daySdf.format(cal.time)
            val expenses = txnRepo.getWeeklyExpenses(start, end)
            val days = listOf("一","二","三","四","五","六","日")
            val map = expenses.associateBy { it.day }
            val baseCal = Calendar.getInstance().apply { time = daySdf.safeParse(start) }
            weekData = days.mapIndexed { i, label ->
                val cal = baseCal.clone() as Calendar
                cal.add(Calendar.DAY_OF_MONTH, i)
                val d = daySdf.format(cal.time)
                val v = map[d]?.total ?: 0.0
                Pair(label, v)
            }
            weekAvg = weekData.sumOf { it.second } / maxOf(weekData.size, 1)
        }
    }

    fun loadYearData() {
        scope.launch {
            val expenses = mutableListOf<Pair<String, Double>>()
            for (m in 1..12) {
                val month = String.format("%s-%02d", currentYear, m)
                expenses.add(Pair("${m}月", txnRepo.getMonthlyExpense(month)))
            }
            yearData = expenses
            yearAvg = expenses.sumOf { it.second } / 12.0
        }
    }

    LaunchedEffect(currentMonth) {
        loadMonthData(currentMonth)
        loadWeekData()
        loadYearData()
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        val cal = Calendar.getInstance()
                        cal.time = sdf.safeParse(currentMonth)
                        cal.add(Calendar.MONTH, -1)
                        currentMonth = sdf.format(cal.time)
                    }) { Text("<") }
                    Text(currentMonth, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        val cal = Calendar.getInstance()
                        cal.time = sdf.safeParse(currentMonth)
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
            // Tab row
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = Color(0xFF1A1A1A),
                    divider = {},
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                "周",
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == 0) Color(0xFF1A1A1A) else Color(0xFFAAAAAA),
                            )
                        },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                "月",
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == 1) Color(0xFF1A1A1A) else Color(0xFFAAAAAA),
                            )
                        },
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Text(
                                "年",
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == 2) Color(0xFF1A1A1A) else Color(0xFFAAAAAA),
                            )
                        },
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Card {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("本周支出", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                BarChart(data = weekData, height = 140f)
                                Spacer(Modifier.height(4.dp))
                                Text("日均 ¥${String.format("%.0f", weekAvg)}", fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Card {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("分类占比", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                                    DonutChart(data = categoryExpenses, size = 150f)
                                    Column(modifier = Modifier.padding(start = 12.dp)) {
                                        categoryExpenses.take(6).forEachIndexed { i, cat ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(modifier = Modifier.size(8.dp), shape = CircleShape,
                                                    color = ChartColors[i % ChartColors.size]) {}
                                                Spacer(Modifier.width(6.dp))
                                                Text("${cat.icon ?: ""} ${cat.name ?: "未分类"} ¥${String.format("%.0f", cat.total)}", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("月度对比", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                val prevMonthStr = run {
                                    val cal = Calendar.getInstance()
                                    cal.time = sdf.safeParse(currentMonth)
                                    cal.add(Calendar.MONTH, -1)
                                    sdf.format(cal.time)
                                }
                                val diff = monthlyExpense - prevMonthExpense
                                val pctChange = if (prevMonthExpense > 0) (diff / prevMonthExpense * 100) else 0.0
                                Text("$prevMonthStr  ¥${String.format("%.2f", prevMonthExpense)}", fontSize = 13.sp)
                                Text("$currentMonth  ¥${String.format("%.2f", monthlyExpense)}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (diff >= 0) "↑ +¥${String.format("%.2f", diff)} (${String.format("%.0f", pctChange)}%)"
                                    else "↓ -¥${String.format("%.2f", -diff)} (${String.format("%.0f", -pctChange)}%)",
                                    fontSize = 12.sp,
                                    color = if (diff > 0) Color(0xFF1A1A1A) else Income,
                                )
                            }
                        }
                    }
                    item {
                        Card {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("账单日历", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                CalendarHeatmap(month = currentMonth, dailyExpenses = dailyExpenses,
                                    onDayClick = { day ->
                                        scope.launch {
                                            dayTransactions = txnRepo.search(null, null, null, null)
                                                .filter { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it.transactionTime)) == day }
                                            showDayDialog = day
                                        }
                                    })
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Card {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("${currentYear}年支出", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                BarChart(data = yearData, height = 140f)
                                Spacer(Modifier.height(4.dp))
                                Text("月均 ¥${String.format("%.0f", yearAvg)}", fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Insights
            if (insights.isNotEmpty()) {
                item {
                    Text("智能洞察", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                items(insights, key = { it.hashCode() }) { insight -> InsightCard(insight) }
            }

            // Category ranking (shared across all tabs)
            if (categoryExpenses.isNotEmpty()) {
                item { Text("分类排行", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                items(categoryExpenses, key = { it.id ?: 0L }) { cat ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        onClick = {
                            scope.launch {
                                val monthTxns = txnRepo.getByMonth(currentMonth)
                                drillTxns = monthTxns.filter { it.categoryId == cat.id && it.type == "expense" }
                                drillCat = cat
                            }
                        },
                    ) {
                        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${cat.icon ?: ""} ${cat.name ?: "未分类"}")
                            Text("¥${String.format("%.0f", cat.total)}", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showDayDialog != null) {
        AlertDialog(
            onDismissRequest = { showDayDialog = null },
            title = { Text(showDayDialog ?: "") },
            text = {
                if (dayTransactions.isEmpty()) Text("暂无交易")
                else Column { dayTransactions.forEach { txn -> TransactionItem(txn) } }
            },
            confirmButton = { TextButton(onClick = { showDayDialog = null }) { Text("关闭") } },
        )
    }

    // Category drill-down dialog
    drillCat?.let { cat ->
        AlertDialog(
            onDismissRequest = { drillCat = null },
            title = { Text("${cat.icon ?: ""} ${cat.name ?: ""} ¥${String.format("%.0f", cat.total)}") },
            text = {
                if (drillTxns.isEmpty()) Text("暂无记录")
                else Column(
                    modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                ) {
                    drillTxns.sortedByDescending { it.transactionTime }.forEach { txn ->
                        TransactionItem(txn)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { drillCat = null }) { Text("关闭") } },
        )
    }
}
