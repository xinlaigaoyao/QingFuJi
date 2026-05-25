# Android V3 — 多账户 + 多账本 + 智能分析 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 V2 单机版基础上新增多账户管理、多账本系统、周/月/年分析、智能洞察、快捷记账（磁贴+语音）、生活费倒计时、悬浮球骨架。

**Architecture:** 单 Activity + Compose Navigation（4 tab），Room v5，Compose Canvas 自绘 BarChart/DonutChart/CalendarHeatmap，TileService 通知栏磁贴，SpeechRecognizer 语音，AccessibilityService 骨架预留。

**Tech Stack:** Kotlin / Jetpack Compose / Material3 / Room / Coroutines / Gson / WorkManager / SpeechRecognizer / TileService

---

### Task 1: 数据层 — 新建实体和 DAO

**Files:** Create 5, Modify 4

- [ ] **Step 1: 创建目录**

```bash
mkdir -p android/app/src/main/java/com/bookkeeping/data/model
```

- [ ] **Step 2: 创建 AccountEntity.kt**

```kotlin
package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "💬",
    val type: String,  // wechat / alipay / bank / cash
    val balance: Double = 0.0,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)
```

- [ ] **Step 3: 创建 BookEntity.kt**

```kotlin
package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "📒",
    @ColumnInfo(name = "is_default") val isDefault: Boolean = false,
    val budget: Double = 0.0,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)
```

- [ ] **Step 4: 修改 TransactionEntity.kt — 加 accountId + bookId**

```kotlin
package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val merchant: String = "",
    @ColumnInfo(name = "category_id") val categoryId: Long? = null,
    @ColumnInfo(name = "account_type") val accountType: String = "wechat",
    @ColumnInfo(name = "account_id") val accountId: Long? = null,
    @ColumnInfo(name = "book_id") val bookId: Long? = null,
    val type: String = "expense",
    @ColumnInfo(name = "transaction_time") val transactionTime: Long,
    val note: String = "",
)
```

- [ ] **Step 5: 修改 BudgetEntity.kt — 加 bookId**

```kotlin
package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "category_id") val categoryId: Long? = null,
    val amount: Double,
    val period: String = "monthly",
    val month: String,
    @ColumnInfo(name = "book_id") val bookId: Long? = null,
)
```

- [ ] **Step 6: 创建 AccountDao.kt**

```kotlin
package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sort_order")
    fun getAll(): Flow<List<AccountEntity>>

    @Insert
    suspend fun insert(acc: AccountEntity): Long

    @Update
    suspend fun update(acc: AccountEntity)

    @Delete
    suspend fun delete(acc: AccountEntity)

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Long): AccountEntity?
}
```

- [ ] **Step 7: 创建 BookDao.kt**

```kotlin
package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.BookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY sort_order")
    fun getAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE is_default = 1 LIMIT 1")
    suspend fun getDefault(): BookEntity?

    @Insert
    suspend fun insert(book: BookEntity): Long

    @Update
    suspend fun update(book: BookEntity)

    @Delete
    suspend fun delete(book: BookEntity)

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getById(id: Long): BookEntity?
}
```

- [ ] **Step 8: 修改 TransactionDao.kt — 加新查询**

在现有 DAO 中追加以下方法：

```kotlin
@Query("SELECT * FROM transactions WHERE book_id = :bookId ORDER BY transaction_time DESC")
fun getByBook(bookId: Long): Flow<List<TransactionEntity>>

@Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE account_id = :accId AND type = 'expense'")
suspend fun getAccountExpense(accId: Long): Double

@Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE account_id = :accId AND type = 'income'")
suspend fun getAccountIncome(accId: Long): Double

@Query("SELECT date(transaction_time/1000, 'unixepoch') as day, COALESCE(SUM(amount), 0) as total FROM transactions WHERE type='expense' AND date(transaction_time/1000, 'unixepoch') BETWEEN :start AND :end GROUP BY day ORDER BY day")
suspend fun getWeeklyExpenses(start: String, end: String): List<DailyExpense>

// Yearly: reuse getMonthlyExpense but caller loops; or add:
@Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type='expense' AND strftime('%Y', transaction_time/1000, 'unixepoch') = :year")
suspend fun getYearlyExpense(year: String): Double

// Merchant stats for insights
@Query("SELECT merchant, AVG(amount) as avgAmount, COUNT(*) as cnt FROM transactions WHERE type='expense' AND category_id = :catId GROUP BY merchant ORDER BY avgAmount DESC")
suspend fun getMerchantStats(catId: Long): List<MerchantStat>

// Get by book + month
@Query("SELECT * FROM transactions WHERE book_id = :bookId AND strftime('%Y-%m', transaction_time/1000, 'unixepoch') = :month ORDER BY transaction_time DESC")
suspend fun getByBookAndMonth(bookId: Long, month: String): List<TransactionEntity>
```

同时导入新类型：
```kotlin
import com.bookkeeping.data.model.MerchantStat
```

- [ ] **Step 9: 创建 MerchantStat.kt**

```kotlin
package com.bookkeeping.data.model

data class MerchantStat(
    val merchant: String,
    val avgAmount: Double,
    val cnt: Int,
)
```

- [ ] **Step 10: 修改 BudgetDao.kt — 加 getByBook 和 getByBookAndCategory**

追加：
```kotlin
@Query("SELECT * FROM budgets WHERE book_id = :bookId AND month = :month")
fun getByBook(bookId: Long, month: String): Flow<List<BudgetEntity>>

@Query("SELECT * FROM budgets WHERE book_id = :bookId AND month = :month AND category_id IS NULL LIMIT 1")
suspend fun getMonthlyBudgetByBook(bookId: Long, month: String): BudgetEntity?
```

- [ ] **Step 11: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/data/
git commit -m "feat: add Account/Book entities, DAOs, and new TransactionDao queries"
```

---

### Task 2: Repository 层

**Files:** Create 2, Modify 3

- [ ] **Step 1: 创建 AccountRepository.kt**

```kotlin
package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

class AccountRepository(private val db: AppDatabase) {
    fun getAll(): Flow<List<AccountEntity>> = db.accountDao().getAll()
    suspend fun insert(acc: AccountEntity) = db.accountDao().insert(acc)
    suspend fun update(acc: AccountEntity) = db.accountDao().update(acc)
    suspend fun delete(acc: AccountEntity) = db.accountDao().delete(acc)
    suspend fun getById(id: Long) = db.accountDao().getById(id)

    suspend fun getBalance(accId: Long): Double {
        val acc = db.accountDao().getById(accId) ?: return 0.0
        val income = db.transactionDao().getAccountIncome(accId)
        val expense = db.transactionDao().getAccountExpense(accId)
        return acc.balance + income - expense
    }

    suspend fun calibrate(accId: Long, realBalance: Double) {
        val acc = db.accountDao().getById(accId) ?: return
        db.accountDao().update(acc.copy(balance = realBalance))
    }
}
```

- [ ] **Step 2: 创建 BookRepository.kt**

```kotlin
package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.BookEntity
import kotlinx.coroutines.flow.Flow

class BookRepository(private val db: AppDatabase) {
    fun getAll(): Flow<List<BookEntity>> = db.bookDao().getAll()
    suspend fun getDefault() = db.bookDao().getDefault()
    suspend fun insert(book: BookEntity) = db.bookDao().insert(book)
    suspend fun update(book: BookEntity) = db.bookDao().update(book)
    suspend fun delete(book: BookEntity) = db.bookDao().delete(book)
    suspend fun getById(id: Long) = db.bookDao().getById(id)

    suspend fun getDefaultBookId(): Long {
        return getDefault()?.id ?: 0L
    }
}
```

- [ ] **Step 3: 修改 TransactionRepository.kt — 加 book/account 参数和相关方法**

在 insert() 方法签名加入 accountId 和 bookId 参数：

```kotlin
suspend fun insert(
    amount: Double, merchant: String, accountType: String = "wechat",
    type: String = "expense", categoryId: Long? = null, note: String = "",
    accountId: Long? = null, bookId: Long? = null,
): Long {
    // ... same as before, but pass accountId and bookId to TransactionEntity
}
```

和原旧 `insert()` 完全一致，只多传 accountId/bookId。保留所有已有方法，追加：

```kotlin
fun getByBook(bookId: Long): Flow<List<TransactionEntity>> = db.transactionDao().getByBook(bookId)

suspend fun getAccountBalance(accId: Long): Double {
    val income = db.transactionDao().getAccountIncome(accId)
    val expense = db.transactionDao().getAccountExpense(accId)
    val acc = db.accountDao().getById(accId)
    return (acc?.balance ?: 0.0) + income - expense
}

suspend fun getWeeklyExpenses(start: String, end: String) = db.transactionDao().getWeeklyExpenses(start, end)
suspend fun getYearlyExpense(year: String) = db.transactionDao().getYearlyExpense(year)
suspend fun getMerchantStats(catId: Long) = db.transactionDao().getMerchantStats(catId)
```

- [ ] **Step 4: 修改 BudgetRepository.kt**

追加：
```kotlin
fun getByBook(bookId: Long, month: String): Flow<List<BudgetEntity>> = db.budgetDao().getByBook(bookId, month)

suspend fun getMonthlyBudgetByBook(bookId: Long, month: String) = db.budgetDao().getMonthlyBudgetByBook(bookId, month)
```

- [ ] **Step 5: 修改 TransactionRepository.checkBudgets() — 传入 bookId**

将 `checkBudgets()` 内部查询 monthlyBudget 改为按 bookId 过滤。

- [ ] **Step 6: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/data/repository/
git commit -m "feat: Account/Book repositories, update TransactionRepo for multi-book"
```

---

### Task 3: AppDatabase v5 + Backup 更新

**Files:** Modify 2

- [ ] **Step 1: 修改 AppDatabase.kt — version 5**

```kotlin
@Database(
    entities = [TransactionEntity::class, CategoryEntity::class, BudgetEntity::class,
                QuickTemplateEntity::class, AccountEntity::class, BookEntity::class],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun templateDao(): TemplateDao
    abstract fun accountDao(): AccountDao
    abstract fun bookDao(): BookDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context, AppDatabase::class.java, "bookkeeping.db")
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
        }
    }
}
```

- [ ] **Step 2: 修改 BackupManager.kt — 导出 Account/Book**

在 `exportToJson` 的 `BackupData(...)` 构造中加 accounts 和 books 字段读取。
在 `BackupData.kt` 中加 `val accounts: List<AccountEntity> = emptyList(), val books: List<BookEntity> = emptyList(),`。
导入时处理 accounts 和 books 的合并。

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/data/local/AppDatabase.kt android/app/src/main/java/com/bookkeeping/backup/ android/app/src/main/java/com/bookkeeping/data/model/BackupData.kt
git commit -m "feat: AppDatabase v5 with Account/Book, update backup"
```

---

### Task 4: UI 组件 — BarChart + InsightCard

**Files:** Create 2

- [ ] **Step 1: 创建 BarChart.kt**

```kotlin
package com.bookkeeping.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BarChart(
    data: List<Pair<String, Double>>,  // label -> value
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    height: Float = 120f,
) {
    val maxVal = data.maxOfOrNull { it.second } ?: 1.0
    if (maxVal == 0.0) return

    Column(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height.dp)) {
            val barCount = data.size
            val totalWidth = size.width
            val barWidth = (totalWidth / barCount) * 0.6f
            val gap = (totalWidth / barCount) * 0.4f

            data.forEachIndexed { i, (_, value) ->
                val barHeight = (value / maxVal * (size.height - 20f)).toFloat()
                val x = i * (barWidth + gap) + gap / 2
                val y = size.height - barHeight - 16f
                drawRect(barColor, Offset(x, y), Size(barWidth, barHeight))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            data.forEach { (label, _) ->
                Text(label, fontSize = 10.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f))
            }
        }
    }
}
```

- [ ] **Step 2: 创建 SpendingInsight data class + InsightCard composable**

在 `data/model/` 新建 `SpendingInsight.kt`:
```kotlin
package com.bookkeeping.data.model

data class SpendingInsight(
    val type: String,   // "anomaly" / "merchant" / "trend"
    val title: String,
    val body: String,
)
```

在 `ui/components/` 新建 `InsightCard.kt`:
```kotlin
package com.bookkeeping.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.model.SpendingInsight

@Composable
fun InsightCard(insight: SpendingInsight) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("💡 ${insight.title}", fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(insight.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/ui/components/BarChart.kt android/app/src/main/java/com/bookkeeping/ui/components/InsightCard.kt android/app/src/main/java/com/bookkeeping/data/model/SpendingInsight.kt
git commit -m "feat: BarChart component, InsightCard, SpendingInsight model"
```

---

### Task 5: 首页重写 — 账本切换 + 收支切换 + 账户选择 + 日期分组

**Files:** Modify 1 (HomeScreen.kt)

核心改动：
1. TopAppBar 加账本下拉（DropdownMenu，列出所有 BookEntity）
2. 统计卡片：左"总资产"（各账户余额之和），右"生活费倒计时"
3. 收支切换：`Row` + 两个 `FilterChip`（支出/收入）
4. 记账区加账户下拉（读取 AccountEntity 列表）
5. 交易列表改为按日期分组：`transactions.groupBy { toDate(it.transactionTime) }`

（代码约 250 行，写入时提供完整 HomeScreen）

- [ ] **Step 1: 重写 HomeScreen.kt**

在现有结构基础上改动（不从头写，改关键 section）：
- 删掉旧的 stats cards Row
- 新的 stats Row: 总资产 Card（sum of all account real-time balances）+ 生活费倒计时 Card
- 在金额+商户+分类上方加 `isExpense` toggle FilterChip
- 在分类上方加账户下拉
- 交易列表部分替换为 `groupBy` 日期 → 每天一个分组 header + 日合计

- [ ] **Step 2: 生活费倒计时逻辑**

```kotlin
// 在 HomeScreen 中用 remember + LaunchedEffect 加载
// SharedPreferences 存: allowance_amount, allowance_day (1-28)
// 计算: daysToNext, spentThisCycle, dailyAvailable
// 显示在 Card 中
var allowanceAmount by remember { mutableStateOf(3000.0) }
var allowanceDay by remember { mutableStateOf(1) }
var showAllowanceDialog by remember { mutableStateOf(false) }
```

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/ui/screens/HomeScreen.kt
git commit -m "feat: HomeScreen with book selector, income toggle, account picker, date-grouped list"
```

---

### Task 6: 分析页重写 — 周/月/年 Tab + 智能洞察

**Files:** Modify 1 (AnalysisScreen.kt)

- [ ] **Step 1: 增加 TabRow（周/月/年）**

```kotlin
var selectedTab by remember { mutableStateOf(0) }
TabRow(selectedTabIndex = selectedTab) {
    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("周") })
    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("月") })
    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("年") })
}
```

- [ ] **Step 2: 周视图 — BarChart + 7天数据**

使用 `getWeeklyExpenses(周一日期, 周日日期)` 获取数据，BarChart 绘制。

- [ ] **Step 3: 月视图 — 保持现有环形图+热力图不变**

- [ ] **Step 4: 年视图 — BarChart + 12月数据**

循环调用 `getMonthlyExpense("$year-01".."$year-12")` 聚合为 `List<Pair<String,Double>>`→ BarChart。

- [ ] **Step 5: 智能洞察区域**

在分析页底部加 `LazyColumn item`，计算 3 类洞察：

```kotlin
// 1. 环比异常: 本周 vs 上周某分类
// 2. 地点溢价: getMerchantStats 找笔均 > 同类平均值×2
// 3. 趋势: 过去3周同一分类连续增长 → 生成 SpendingInsight
val insights = remember(categoryExpenses) { computeInsights(...) }
insights.forEach { InsightCard(it) }
```

- [ ] **Step 6: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/ui/screens/AnalysisScreen.kt
git commit -m "feat: Analysis with week/month/year tabs, BarChart, smart insights"
```

---

### Task 7: 预算页重构 — 挂账本

**Files:** Modify 1 (BudgetScreen.kt)

- [ ] **Step 1: 加账本选择 + 用 getByBook 替代 getByMonth**

```kotlin
// 从 BookRepository.getDefault() 获取默认账本
// 账本切换 TopAppBar 同首页
// 用 budgetRepo.getByBook(bookId, month) 替换 budgetRepo.getByMonth(month)
// upsert 时传 bookId
```

- [ ] **Step 2: 预算检查改为按 bookId**

`TransactionRepository.checkBudgets()` 已在上一步改好，确认一致。

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/ui/screens/BudgetScreen.kt
git commit -m "feat: BudgetScreen per-book, use BookEntity.budget for total"
```

---

### Task 8: 账户管理 + 账本管理页面

**Files:** Create 2

- [ ] **Step 1: 创建 AccountManageScreen.kt**

```
列表: LazyColumn, 每项 Card
  icon + name + realtimeBalance + 本月收入/支出
  [校准] → AlertDialog 输入真实余额
FAB: + 新增账户 → AlertDialog (名称 + 类型spinner + icon)
底部: 总资产汇总
```

- [ ] **Step 2: 创建 BookManageScreen.kt**

```
列表: LazyColumn, 每项 Card
  icon + name + budget + "默认" chip
  [编辑] → AlertDialog (名称 + icon + budget)
  [删除] (非默认账本)
FAB: + 新增账本
顶部: 总览汇总 (各账本总和)
```

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/ui/screens/AccountManageScreen.kt android/app/src/main/java/com/bookkeeping/ui/screens/BookManageScreen.kt
git commit -m "feat: AccountManage and BookManage screens"
```

---

### Task 9: ProfileScreen 更新 + 种子数据

**Files:** Modify 1

- [ ] **Step 1: 在"我的"页加账户管理 + 账本管理入口**

替换原有的分类管理入口部分：
```kotlin
// 工具 section 改:
TextButton(onClick = onNavigateToAccounts) { "账户管理 >" }
TextButton(onClick = onNavigateToBooks) { "账本管理 >" }
TextButton(onClick = onNavigateToTemplates) { "快捷模板管理 >" }
TextButton(onClick = onNavigateToCategories) { "分类管理 >" }
TextButton(onClick = onNavigateToSearch) { "搜索筛选 >" }
```

加 `onNavigateToAccounts` 和 `onNavigateToBooks` 回调参数。

- [ ] **Step 2: App.kt 中种子数据**

```kotlin
override fun onCreate() {
    super.onCreate()
    NotificationHelper.init(this)
    DailyRemindWorker.schedule(this)
    seedDefaultData()
}

private fun seedDefaultData() {
    val db = AppDatabase.getInstance(this)
    runBlocking {
        // 创建默认账户（如不存在）
        if (db.accountDao().getAll().isEmpty()) {
            db.accountDao().insert(AccountEntity(name="微信", icon="💬", type="wechat", sortOrder=0))
            db.accountDao().insert(AccountEntity(name="支付宝", icon="🔵", type="alipay", sortOrder=1))
            db.accountDao().insert(AccountEntity(name="银行卡", icon="🏦", type="bank", sortOrder=2))
            db.accountDao().insert(AccountEntity(name="现金", icon="💵", type="cash", sortOrder=3))
        }
        // 创建默认账本
        if (db.bookDao().getDefault() == null) {
            db.bookDao().insert(BookEntity(name="日常", icon="📒", isDefault=true, sortOrder=0))
        }
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/ui/screens/ProfileScreen.kt android/app/src/main/java/com/bookkeeping/App.kt
git commit -m "feat: ProfileScreen with account/book entries, default seed data"
```

---

### Task 10: 快捷记账 — TileService + QuickAddActivity + VoiceInput

**Files:** Create 4

- [ ] **Step 1: 创建 QuickAddActivity.kt（透明浮动窗）**

```kotlin
package com.bookkeeping.ui.quick

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.repository.TransactionRepository
import kotlinx.coroutines.launch

class QuickAddActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 透明背景 + 居中
        window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        window.setBackgroundDrawableResource(android.R.color.transparent)

        val db = AppDatabase.getInstance(this)
        val txnRepo = TransactionRepository(db)

        setContentView(ComposeView(this).apply {
            setContent {
                QuickAddDialog(
                    txnRepo = txnRepo,
                    onDone = { finish() },
                )
            }
        })
    }
}

@Composable
private fun QuickAddDialog(txnRepo: TransactionRepository, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 8.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("快速记账", fontSize = 18.sp)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(amount, { amount = it }, label = { Text("金额") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(merchant, { merchant = it }, label = { Text("商户") })
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt != null) {
                        scope.launch {
                            txnRepo.insert(amt, merchant.ifBlank { "快速记账" })
                        }
                        onDone()
                    }
                }, modifier = Modifier.weight(1f)) { Text("记一笔") }
                OutlinedButton(onClick = onDone) { Text("取消") }
            }
        }
    }
}
```

- [ ] **Step 2: 创建 VoiceInputHelper.kt**

```kotlin
package com.bookkeeping.ui.quick

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.*

object VoiceInputHelper {
    fun parse(text: String): Pair<Double?, String?> {
        var amount: Double? = null
        var merchant: String? = null
        val amountRegex = Regex("""(\d+\.?\d*)\s*[块元]?""")
        val m = amountRegex.find(text)
        if (m != null) {
            amount = m.groupValues[1].toDoubleOrNull()
            merchant = text.replace(m.value, "").trim().ifBlank { null }
        } else {
            merchant = text
        }
        return Pair(amount, merchant)
    }
}
```

- [ ] **Step 3: 创建 QuickAddTileService.kt**

```kotlin
package com.bookkeeping.ui.quick

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.N)
class QuickAddTileService : TileService() {
    override fun onClick() {
        super.onClick()
        startActivityAndCollapse(Intent(this, QuickAddActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
```

- [ ] **Step 4: 修改 AndroidManifest.xml — 注册 TileService + QuickAddActivity**

在 `<application>` 内添加：
```xml
<activity android:name=".ui.quick.QuickAddActivity"
    android:theme="@style/Theme.Material3.Light.NoActionBar"
    android:excludeFromRecents="true" />

<service android:name=".ui.quick.QuickAddTileService"
    android:icon="@android:drawable/ic_input_add"
    android:label="记账"
    android:permission="android.permission.BIND_QUICK_SETTINGS_TILE"
    android:exported="true">
    <intent-filter>
        <action android:name="android.service.quicksettings.action.QS_TILE" />
    </intent-filter>
</service>
```

- [ ] **Step 5: Commit**

```bash
mkdir -p android/app/src/main/java/com/bookkeeping/ui/quick
git add android/app/src/main/java/com/bookkeeping/ui/quick/ android/app/src/main/AndroidManifest.xml
git commit -m "feat: QuickAdd tile, floating window, voice input helper"
```

---

### Task 11: 悬浮球骨架 + 生活费配置

**Files:** Create 1, Modify 1

- [ ] **Step 1: 创建 FloatingBallService.kt（骨架，暂不注册）**

```kotlin
package com.bookkeeping.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class FloatingBallService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // TODO: 后续实现 — 截屏 + OCR + 自动记账
    }

    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        // TODO: 添加悬浮球 WindowManager View
    }
}
```

文件存在但不注册到 Manifest，不会生效。后续启用步骤：
1. AndroidManifest 注册 service + `BIND_ACCESSIBILITY_SERVICE` 权限
2. 实现浮窗添加 + OCR 逻辑

- [ ] **Step 2: 生活费设置 UI（在 HomeScreen 或 ProfileScreen 中）**

提供一个 AlertDialog：设置每月生活费金额 + 到账日（1-28 号），存 SharedPreferences。

```kotlin
// 在 ProfileScreen 的提醒 section 下加:
TextButton(onClick = { showAllowanceDialog = true }) {
    Text("生活费周期设置")
}
// AlertDialog:
//   OutlinedTextField(allowanceAmount, keyboard=Number)
//   Slider(1..28, allowanceDay)
//   保存到 prefs
```

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/service/FloatingBallService.kt android/app/src/main/java/com/bookkeeping/ui/screens/ProfileScreen.kt
git commit -m "feat: FloatingBallService skeleton, allowance settings in Profile"
```

---

### Task 12: 导航整合 + 最终验证

**Files:** Modify 2

- [ ] **Step 1: 修改 AppNavigation.kt**

加新路由：
```kotlin
composable("accounts") { AccountManageScreen(db = db) }
composable("books") { BookManageScreen(db = db) }
```

更新 ProfileScreen 调用：
```kotlin
ProfileScreen(
    db = db,
    onNavigateToTemplates = { navController.navigate("templates") },
    onNavigateToCategories = { navController.navigate("categories") },
    onNavigateToSearch = { navController.navigate("search") },
    onNavigateToAccounts = { navController.navigate("accounts") },
    onNavigateToBooks = { navController.navigate("books") },
)
```

- [ ] **Step 2: 验证 import 一致性**

```bash
grep -rn "import" android/app/src/main/java/ --include="*.kt" | grep -v "package" | sort | uniq -d
# 检查是否有无引用的 import 或错误的路径
```

- [ ] **Step 3: 验证新增的依赖（navigation-compose 已在 Task 1 加入）**

确认 build.gradle.kts 无缺失依赖。

- [ ] **Step 4: 最终文件列表验证**

```bash
find android/app/src/main/java -name "*.kt" | sort | wc -l
# 预期: 37 + 新建 - 删除 ≈ 48 files
```

- [ ] **Step 5: Commit**

```bash
git add -A android/
git commit -m "chore: wire up navigation, verify imports, final cleanup"
```

---

## 新增文件清单（+12 个 Kotlin 文件）

```
data/local/entity/AccountEntity.kt
data/local/entity/BookEntity.kt
data/local/AccountDao.kt
data/local/BookDao.kt
data/model/MerchantStat.kt
data/model/SpendingInsight.kt
data/repository/AccountRepository.kt
data/repository/BookRepository.kt
ui/components/BarChart.kt
ui/components/InsightCard.kt
ui/screens/AccountManageScreen.kt
ui/screens/BookManageScreen.kt
ui/quick/QuickAddActivity.kt
ui/quick/QuickAddTileService.kt
ui/quick/VoiceInputHelper.kt
service/FloatingBallService.kt
```

## 修改文件清单（~15 个）

```
TransactionEntity, BudgetEntity, AppDatabase, TransactionDao, BudgetDao,
TransactionRepository, BudgetRepository, BackupManager, BackupData,
HomeScreen, AnalysisScreen, BudgetScreen, ProfileScreen,
AppNavigation, App, AndroidManifest
```

## 任务依赖

```
Task 1 (数据层) → Task 2 (Repository) → Task 3 (DB v5)
    ↓
Task 4 (UI组件)
    ↓
Task 5+6+7+8+9 (页面, 可并行)
    ↓
Task 10 (快捷记账) → Task 11 (悬浮球+配置)
    ↓
Task 12 (导航整合)
```
