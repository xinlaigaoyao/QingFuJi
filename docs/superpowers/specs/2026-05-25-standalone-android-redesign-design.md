# 单机版 Android 重构设计

> **Status:** Approved | **Date:** 2026-05-25 | **Scope:** 将 Android 端从服务端依赖改造为纯单机记账 + 本地统计分析

## 目标

去掉服务器依赖，保留通知监听自动记账，新增本地统计分析（环形图、分类排行、月度对比、账单日历）、预算管理（月总预算 + 分类预算 + 超支告警）、快捷模板、搜索筛选、备份恢复、记账提醒、桌面小组件。

## 架构概览

单 Activity + Compose 导航，Room 本地数据库，Canvas 自绘图表。

```
底部导航 (4 tab):
  首页   — 统计卡片 + 快捷模板 + 快速记账 + 最近交易
  分析   — 环形图 + 分类排行 + 月度对比 + 账单日历
  预算   — 月总预算 + 分类预算进度条 + 超支告警
  我的   — 备份恢复 + 模板管理 + 分类管理 + 搜索 + 提醒开关
```

## 数据层改动

### 删除
- `data/remote/` — ApiClient, ApiService, 全部 DTOs（不再需要网络层）
- `sync/SyncWorker.kt` — 不再需要同步
- `data/local/SyncQueueDao.kt`, `data/local/entity/SyncQueueEntity.kt`
- AppDatabase 中移除 SyncQueueEntity 和 SyncQueueDao
- TransactionEntity 移除 `synced` 字段
- App.kt 中移除 SyncWorker.schedule() 调用

### 新增表

**BudgetEntity** — 预算表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long (PK, auto) | |
| categoryId | Long? | null=月总预算 |
| amount | Double | 预算金额 |
| period | String | "monthly" |
| month | String | "2025-05" |

**QuickTemplateEntity** — 快捷模板
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long (PK, auto) | |
| label | String | 按钮文字，如"食堂" |
| icon | String | emoji，如"🍚" |
| amount | Double | 预设金额 |
| merchant | String | 预设商户 |
| categoryId | Long? | 预设分类 |
| sortOrder | Int | 排序 |

### 新增 DAO 查询（TransactionDao）

```kotlin
// 月度汇总
@Query("SELECT SUM(amount) FROM transactions WHERE type='expense' AND strftime('%Y-%m', transaction_time/1000, 'unixepoch') = :month")
suspend fun getMonthlyExpense(month: String): Double?

// 分类支出汇总
@Query("SELECT c.id, c.name, c.icon, SUM(t.amount) as total FROM transactions t LEFT JOIN categories c ON t.category_id = c.id WHERE t.type='expense' AND strftime('%Y-%m', t.transaction_time/1000, 'unixepoch') = :month GROUP BY t.category_id ORDER BY total DESC")
suspend fun getCategoryExpenses(month: String): List<CategoryExpense>

// 每日支出
@Query("SELECT date(transaction_time/1000, 'unixepoch') as day, SUM(amount) as total FROM transactions WHERE type='expense' AND strftime('%Y-%m', transaction_time/1000, 'unixepoch') = :month GROUP BY day")
suspend fun getDailyExpenses(month: String): List<DailyExpense>

// 是否有今天记录
@Query("SELECT COUNT(*) FROM transactions WHERE date(transaction_time/1000, 'unixepoch') = date('now')")
suspend fun hasTodayRecord(): Boolean

// 搜索筛选
@Query("SELECT * FROM transactions WHERE (:categoryId IS NULL OR category_id=:categoryId) AND (:keyword IS NULL OR merchant LIKE '%'||:keyword||'%' OR note LIKE '%'||:keyword||'%') AND (:minAmount IS NULL OR amount>=:minAmount) AND (:maxAmount IS NULL OR amount<=:maxAmount) ORDER BY transaction_time DESC")
fun search(categoryId: Long?, keyword: String?, minAmount: Double?, maxAmount: Double?): Flow<List<TransactionEntity>>
```

### 新增 DAO — BudgetDao, TemplateDao

## 页面设计

### 首页 (HomeScreen)
- 顶部统计卡片：本月支出总额 + 本月日均。RecyclerView horizontal 滑动？不，直接用 Row + Card
- 快捷模板：LazyRow 横向滑动，每个模板一个 Chip/Card，点击即记账
- 快速记账区：金额(TextField + KeyboardType.Number)、商户(文本)、分类(DropdownMenu 自动匹配，可手动改)
- 最近交易：LazyColumn 前5条，底部"更多"跳分析页

### 分析页 (AnalysisScreen)
- 月份切换：左右箭头切换月份，标题显示"2025年5月"
- 环形图：Compose Canvas 自绘 DonutChart，每个分类一个弧段（弧度=金额占比×2π），分类颜色用预定义 12 色调色板循环。中心文字显示总额
- 分类排行：环形图旁边列表，icon + 名称 + 金额 + 百分比，降序
- 月度对比：当前月 vs 上月，两个横条 + 涨跌百分比
- 账单日历：当月 Grid (7列)，每天金额用 Circle 热力图（浅→深表示金额高低），点击某天弹出当天明细

### 预算页 (BudgetScreen)
- 月总预算：Card 内一条 LinearProgressIndicator，已用/预算，百分比，剩余金额
- 分类预算列表：每个分类一个 Card，进度条 + 超支红色警告，支持添加/编辑/删除
- 超支告警：记账后在 Repository 中检查，超 90% 发"即将用完"，超 100% 发"已超支"
- 建议文案：超支分类下方显示"建议调高预算至 ¥xxx"（按实际支出上浮10%）

### 我的 (ProfileScreen)
- 备份恢复：导出 JSON 到 Downloads，导入从文件选择器选 JSON，合并到数据库
- 模板管理：增删改排序快捷模板
- 分类管理：列表 + 编辑关键词（用于自动匹配），支持新增自定义分类
- 搜索筛选：关键词 + 分类下拉 + 金额范围 + 日期范围，结果实时刷新
- 提醒开关：每晚9点检查是否记账，没记推送提醒
- 小组件使用说明

## 自动分类逻辑

1. 记账时，用商户名 + 备注拼接文本
2. 遍历所有 CategoryEntity，检查 keywords 字段（JSON 数组）
3. 如果商户名包含关键词 → 自动匹配该分类
4. 多个匹配 → 选最长的关键词（更精准）
5. 无匹配 → 分类为空，用户手动选
6. 用户手动改分类后 → 把商户名追加到该分类的 keywords（让下次自动匹配）

## 备份/恢复格式

```json
{
  "version": 1,
  "exported_at": "2025-05-25T10:00:00",
  "transactions": [...],
  "categories": [...],
  "budgets": [...],
  "templates": [...]
}
```

导入时按 id 去重合并，不覆盖已有数据。

## 桌面小组件

AppWidgetProvider + RemoteViews，提供两种样式（都实现）：
- 2×1 小组件：今日支出 + 本月支出数字
- 1×1 小组件：快捷记账按钮（打开 MainActivity 直接聚焦记账输入）

## 通知渠道

| 渠道 | 用途 | 触发条件 |
|------|------|----------|
| payment_confirm | 支付确认 | 通知监听抓到支付 |
| budget_alert | 预算告警 | 超90%或100% |
| daily_remind | 记账提醒 | 每晚9点，当天无记录 |

## 技术约束

- 不引入第三方图表库，Canvas 自绘
- 保持现有 Room 结构，增量改 DAO
- 删除 build.gradle.kts 中 Retrofit、OkHttp 依赖
- 分类颜色：预定义 12 色调色板，循环使用

## 不做的事

- 不设账号密码（单机无需登录）
- 不做多设备同步
- 不做云备份（本地 JSON 导出即可）
- 不做外币/多币种
