# Android V3 — 多账户 + 多账本 + 智能分析 设计文档

> **Status:** In Review | **Date:** 2026-05-25 | **Scope:** 追平竞品 + 3 项创新

## 目标

在 V2 单机版基础上，新增多账户管理、多账本系统、收支双轨、按日期分组账单、周/月/年分析切换、智能消费洞察、快捷记账入口，预留悬浮球骨架。

## 架构概览

单 Activity + Compose Navigation（4 tab），Room v5，Compose Canvas 自绘图表，WorkManager 定时提醒，`TileService` 通知栏磁贴，`SpeechRecognizer` 语音输入，预留 `AccessibilityService` 悬浮球骨架。

---

## 数据层

### 删除
- `BudgetEntity` — 预算搬到账本级
- `BudgetDao` — 同上
- `BudgetRepository` — 同上

### 新增 Entity

**AccountEntity**
```kotlin
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,           // "微信"
    val icon: String = "💬",
    val type: String,           // wechat / alipay / bank / cash
    val balance: Double = 0.0,  // 手动校准值
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)
```

**BookEntity**
```kotlin
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,           // "日常" / "马代旅行"
    val icon: String = "📒",
    @ColumnInfo(name = "is_default") val isDefault: Boolean = false,
    val budget: Double = 0.0,   // 0 = 无预算
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)
```

### 修改 Entity

**TransactionEntity** — 加 2 字段
```kotlin
+ @ColumnInfo(name = "account_id") val accountId: Long? = null,
+ @ColumnInfo(name = "book_id") val bookId: Long? = null,
```

### 余额计算逻辑

```
实时余额 = AccountEntity.balance(校准值)
         + Σ该账户所有收入
         - Σ该账户所有支出

总资产 = Σ所有账户实时余额
```

校准操作：用户点"校准"→ 输入当前真实余额 → 更新 `AccountEntity.balance`。

### 新增 DAO

**AccountDao** — CRUD + 按 type 查询
**BookDao** — CRUD + getDefault

### 新增 TransactionDao 查询

```kotlin
@Query("SELECT SUM(amount) FROM transactions WHERE account_id=:accId AND type='income'")
suspend fun getAccountIncome(accId: Long): Double

@Query("SELECT SUM(amount) FROM transactions WHERE account_id=:accId AND type='expense'")
suspend fun getAccountExpense(accId: Long): Double

@Query("SELECT * FROM transactions WHERE book_id=:bookId ORDER BY transaction_time DESC")
fun getByBook(bookId: Long): Flow<List<TransactionEntity>>

@Query("SELECT date(...) as day, SUM(amount) as total FROM transactions WHERE type='expense' AND date(...) BETWEEN :start AND :end GROUP BY day")
suspend fun getWeeklyExpenses(start: String, end: String): List<DailyExpense>

@Query("SELECT strftime('%Y-%m', ...) as month, SUM(amount) as total FROM transactions WHERE type='expense' AND strftime('%Y', ...)=:year GROUP BY month")
suspend fun getYearlyExpenses(year: String): List<MonthlyExpense>

// 智能洞察
@Query("SELECT merchant, AVG(amount) as avgAmount, COUNT(*) as count FROM transactions WHERE type='expense' AND category_id=:catId GROUP BY merchant ORDER BY avgAmount DESC")
suspend fun getMerchantStatsByCategory(catId: Long): List<MerchantStat>
```

### 新增数据模型

```kotlin
data class MonthlyExpense(val month: String, val total: Double)
data class MerchantStat(val merchant: String, val avgAmount: Double, val count: Int)
data class SpendingInsight(val type: String, val title: String, val body: String)
```

### AppDatabase → version 5

entities: TransactionEntity, CategoryEntity, AccountEntity, BookEntity, QuickTemplateEntity

---

## 页面设计

### 首页 (HomeScreen)

- **账本切换**: 顶部标题栏，默认"📒 日常"，点击下拉切换（`DropdownMenu`），显示所有账本
- **统计卡片**: Row 两栏
  - 左: 总资产 ¥X,XXX + 本月剩余 ¥XXX + 圆角进度条
  - 右: 生活费倒计时 "12 天后到账" + 日均可用 ¥42 + 状态颜色（绿/黄/红）
- **快捷模板**: LazyRow AssistChip（不变）
- **收支切换**: `FilterChip` 或 `TabRow`，支出 / 收入
- **记账区**: 金额(数字键盘) + 商户 + 账户下拉 + 分类下拉 + "记一笔" Button
- **最近交易**: 按日期分组，每天一个日期标题 + 日合计行 + 每条交易显示账户 tag
- **账本选择器**: 当前选中账本的名称 + 图标显示在 TopAppBar

### 分析页 (AnalysisScreen)

- **三 tab 切换**: `TabRow` — 周 / 月 / 年
- **周视图**: 7 天柱状图（Compose Canvas 自绘）+ 日均 + 环比
- **月视图**: 环形图（不变）+ 日历热力图（不变）
- **年视图**: 12 月柱状图（Compose Canvas）+ 月均
- **分类排行**: 共享组件，跟 tab 联动切换数据源
- **智能洞察**: 底部 Card 列表，每条约 2-3 行
  - 环比异常: "本周外卖比上周多 ¥80，占餐饮增长 70%"
  - 地点溢价: "万达消费笔均 ¥156，高于其他场所 3 倍"
  - 趋势告警: "连续 3 周奶茶支出增长"

洞察规则（全本地计算）:
1. 环比异常: 本周某分类总金额 vs 上周同分类，涨幅 > 30% 触发
2. 地点溢价: 同分类下，某商户笔均 > 同分类其他商户平均笔均 × 2
3. 趋势: 连续 3 个统计周期（周/月/年）某分类环比增长

### 账户管理页

- 从"我的"页进入
- 列表: 每张 Card 显示 icon + 名称 + 实时余额 + 本月收入/支出
- 每张 Card 有"校准"按钮 → AlertDialog 输入真实余额
- 新增: 名称 + 类型(微信/支付宝/银行卡/现金) + 图标
- 底部: 总资产汇总

### 账本管理页

- 从"我的"页进入
- 列表: 每张 Card 显示 icon + 名称 + 预算 + "默认" tag
- 新增/编辑: 名称 + 图标 + 预算金额
- 总览: 合并所有账本的总支出 / 总预算

### 我的 (ProfileScreen)

现有功能 + 新增入口:
- 账户管理
- 账本管理
- （移除旧的预算入口，改为账本内预算）

---

## 快捷记账

### 通知栏磁贴 (TileService)

```
注册 QuickAddTileService extends TileService
点磁贴 → startActivity(Intent.FLAG_ACTIVITY_NEW_TASK) → 透明 Activity 弹浮动窗
浮动窗: 金额 + 商户 + 语音按钮 + 记一笔
记完 → finish()
```

### 桌面小组件长按

1×1 小组件点按 → 打开 MainActivity 聚焦金额输入
长按快捷键 → 直接弹出金额输入小弹窗（需小组件配置改为带 PendingIntent 的弹出框）

### 语音转文字

```kotlin
SpeechRecognizer.createSpeechRecognizer(context)
// 识别结果用正则提取: "食堂十五块" → merchant="食堂", amount=15.0
// "十五" → amount=15.0
// 填到浮动窗对应字段
```

离线可用（Android 内置语音引擎），不需要联网。

---

## 悬浮球骨架（预留）

```kotlin
// 文件: service/FloatingBallService.kt (暂不注册到 Manifest)
class FloatingBallService : AccessibilityService() {
    // TODO: 后续启用时:
    // 1. AndroidManifest 注册 service + 权限
    // 2. 添加悬浮 WindowManager View
    // 3. 点击 → 截屏 + OCR / 手动输入
    // 4. 系统设置 → 辅助功能 → 开启
}
```

文件存在但不在 Manifest 注册，不会生效。以后开启只需两步：注册 Manifest + 实现逻辑。

---

## 生活费倒计时

```kotlin
// 数据: SharedPreferences 存 cycleStart(1号), cycleAmount(3000)
// 计算:
val daysToNext = ((cycleStart + 1 month) - today).days
val spentThisCycle = dao.getExpenseBetween(cycleStart, today)
val remaining = cycleAmount - spentThisCycle
val dailyAvailable = remaining / daysToNext

// 状态:
// dailyAvailable > 50 → 绿
// dailyAvailable in 20..50 → 黄
// dailyAvailable < 20 → 红
// daysToNext <= 3 → 加紧迫标识
```

---

## 通知渠道（新增）

| 渠道 | 用途 |
|------|------|
| allowance_alert | 生活费倒计时告警（3天内+余额紧张） |

---

## 不做的事

- 不做云同步（保持单机）
- 不做登录/注册
- 悬浮球暂时只留骨架不实现完整功能
- 不引入第三方图表库或 OCR SDK
- 不做语音记账的云端识别（只用本地 SpeechRecognizer）

---

## 技术约束

- 不引入第三方图表库
- Compose Canvas 自绘所有图表（柱状图、环形图、热力图）
- 保持现有 4 tab 底部导航结构，账户/账本管理从"我的"二级进入
- 小米等国内 ROM 适配：磁贴功能在 MIUI 上需测试兼容性
