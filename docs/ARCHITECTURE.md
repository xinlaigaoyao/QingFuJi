# AAA记账 — 技术架构

## 系统拓扑

```
                    ┌─────────────────────┐
                    │   Android App (V3)   │
                    │   纯离线 Room SQLite  │
                    │   54 个 Kotlin 文件   │
                    └─────────────────────┘
                      ↑ 独立运行, 不依赖后端

┌──────────────────────────────────────────────┐
│              docker-compose                   │
│  ┌──────────────┐    ┌────────────────────┐  │
│  │  backend:8000 │    │    web:80          │  │
│  │  FastAPI      │←───│  Nginx → Vue 3 SPA │  │
│  │  SQLite       │    │  /api/* → backend  │  │
│  └──────────────┘    └────────────────────┘  │
└──────────────────────────────────────────────┘
```

Android App 和服务端是两个独立系统，不互通。手机端是主力使用场景。

---

## V3 Android 数据模型 ER

```
BookEntity (账本)                 AccountEntity (账户)
  id: Long                          id: Long
  name: String                      name: String
  icon: String                      icon: String
  isDefault: Boolean                type: String (wechat/alipay/bank/cash)
  budget: Double                    balance: Double
  sortOrder: Int                    sortOrder: Int
    │                                 │
    ├── bookId ───────────────────────┤
    │                                 ├── accountId
    ▼                                 ▼
TransactionEntity ─────────────── CategoryEntity
  id: Long                          id: Long (手动管理)
  amount: Double                     name: String
  merchant: String                   icon: String
  type: String (expense/income)      keywords: String (JSON数组)
  transactionTime: Long              isSystem: Boolean
  note: String                       sortOrder: Int
  │                                   │
  ├── categoryId ─────────────────────┤
  │                                   │
  ▼                                   ▼
BudgetEntity                      QuickTemplateEntity
  id: Long                          id: Long
  categoryId: Long? (null=总预算)    label: String
  amount: Double                     icon: String
  period: String (monthly)           amount: Double
  month: String (yyyy-MM)            merchant: String
  bookId: Long                       categoryId: Long
                                     sortOrder: Int
```

### 关键关系

- **Transaction → Book**: 多对一，每个交易属于一个账本
- **Transaction → Account**: 多对一，每个交易关联一个支付账户
- **Transaction → Category**: 多对一，每个交易一个分类
- **Budget → Book**: 多对一，预算按账本隔离
- **Budget → Category**: 多对一，分类预算；categoryId=null 为月总预算
- **QuickTemplate**: 独立实体，预设记账模板

---

## 包结构与模块职责

```
com.bookkeeping/
├── App.kt                          Application, 种子数据, 通知初始化
├── MainActivity.kt                 Compose 入口, 持有 AppDatabase
│
├── data/local/                     Room 持久层
│   ├── entity/                     6 个 @Entity
│   ├── AppDatabase.kt              v5, 6 entities, destructive migration
│   ├── AccountDao.kt               CRUD + Flow
│   ├── BookDao.kt                  CRUD + Flow + getDefault
│   ├── BudgetDao.kt                upsert + 按账本/月份查询
│   ├── CategoryDao.kt              CRUD + getMaxId
│   ├── TemplateDao.kt              CRUD + Flow
│   └── TransactionDao.kt           最丰富: 汇总/分组/搜索/周/月/年
│
├── data/model/                     非 Room 数据类
│   ├── CategoryExpense.kt          分类支出汇总
│   ├── DailyExpense.kt             日支出汇总
│   ├── MerchantStat.kt             商户统计(笔均/次数)
│   ├── SpendingInsight.kt          智能洞察
│   └── BackupData.kt               JSON 备份容器
│
├── data/repository/                业务逻辑层
│   ├── TransactionRepository.kt    insert + autoClassify + 预算告警
│   ├── CategoryRepository.kt
│   ├── BudgetRepository.kt
│   ├── AccountRepository.kt        CRUD + getBalance(支出-收入)
│   ├── BookRepository.kt
│   └── TemplateRepository.kt
│
├── ui/navigation/
│   └── AppNavigation.kt           Scaffold + BottomNavBar + 路由表
│
├── ui/screens/                     9 个页面
│   ├── HomeScreen.kt               记一笔主屏
│   ├── AnalysisScreen.kt           分析报表(周/月/年)
│   ├── BudgetScreen.kt             预算管理
│   ├── ProfileScreen.kt            设置 & 管理入口
│   ├── SearchScreen.kt             多条件搜索
│   ├── CategoryManageScreen.kt     分类 CRUD
│   ├── TemplateManageScreen.kt     快捷模板 CRUD
│   ├── AccountManageScreen.kt      账户 CRUD
│   └── BookManageScreen.kt         账本 CRUD
│
├── ui/components/                  6 个 Canvas 图表组件
│   ├── BarChart.kt
│   ├── DonutChart.kt
│   ├── CalendarHeatmap.kt
│   ├── InsightCard.kt
│   ├── BudgetProgressBar.kt
│   └── TransactionItem.kt
│
├── ui/quick/                       快捷记账
│   ├── QuickAddActivity.kt         快速记账弹窗
│   ├── QuickAddTileService.kt      通知栏瓷贴
│   └── VoiceInputHelper.kt         语音识别解析
│
├── service/                        后台服务
│   ├── NotificationListener.kt     通知监听 → 自动记账
│   ├── NotificationParser.kt       正则提取金额+商户
│   ├── NotificationHelper.kt       通知渠道 & 推送
│   └── FloatingBallService.kt      悬浮球骨架
│
├── remind/
│   └── DailyRemindWorker.kt        WorkManager 每晚9点提醒
│
├── widget/                         桌面小组件
│   ├── ExpenseWidgetProvider.kt     2x1 今日/本月支出
│   └── QuickAddWidgetProvider.kt    1x1 快速添加
│
├── backup/
│   └── BackupManager.kt            导出/导入 JSON
│
└── ui/theme/
    └── Theme.kt                     Material 3 主题
```

---

## 数据流

### 记账流程

```
用户输入(金额/商户/账户/分类) → HomeScreen
  → TransactionRepository.insert()
    → autoClassify(merchant)        ← 最长关键词匹配, 找不到返回 null
    → TransactionDao.insert(entity)
    → checkBudgetAlert(month)       ← 检查是否 ≥90% 预算, 发通知
    → Flow emit 刷新列表
```

### 自动分类算法

```kotlin
// TransactionRepository.autoClassify()
fun autoClassify(merchant: String): Long? {
    // 1. 遍历所有分类的 keywords JSON 数组
    // 2. 对每个关键词, 检查 merchant 是否包含它
    // 3. 选择匹配到的最长关键词的分类 ID
    // 4. 无匹配返回 null (不分类)
}
```

### 通知自动记账管线

```
系统通知栏
  → NotificationListener.onNotificationPosted()
    → 过滤白名单包名(微信/支付宝/短信)
    → NotificationParser.parse(title + text)
      → 正则匹配金额: 支付 ¥X / 消费 ¥X / 付款 ¥X ...
      → 正则匹配商户: 收款方: X / 商户: X / 向 X 消费 ...
    → 创建 TransactionEntity (amount, merchant, time)
    → TransactionDao.insert()
    → showConfirmNotification()  ← 带"记录"按钮的通知
```

### 预算告警

```
TransactionRepository.insert() 后
  → getMonthlyExpense(month)
  → getMonthlyBudget(month)
  → if spent >= budget * 0.9 && spent < budget:
      NotificationHelper.showBudgetWarning(90%)
  → if spent >= budget:
      NotificationHelper.showBudgetWarning(超过100%)
```

---

## AndroidManifest 权限 & 注册

| 组件 | 类型 | 说明 |
|------|------|------|
| `.MainActivity` | Activity | LAUNCHER |
| `.ui.quick.QuickAddActivity` | Activity | excludeFromRecents |
| `.ui.quick.QuickAddTileService` | Service | BIND_QUICK_SETTINGS_TILE |
| `.service.NotificationListener` | Service | BIND_NOTIFICATION_LISTENER_SERVICE |
| `.widget.ExpenseWidgetProvider` | Receiver | APPWIDGET_UPDATE |
| `.widget.QuickAddWidgetProvider` | Receiver | APPWIDGET_UPDATE |
| `FloatingBallService` | Service | 已注释, 待启用 (BIND_ACCESSIBILITY_SERVICE) |

权限: `INTERNET`, `POST_NOTIFICATIONS`

---

## 构建配置

```
AGP 8.13.0
Kotlin 1.9.22
KSP 1.9.22-1.0.17
Compose BOM 2024.01.00
compileSdk 34, targetSdk 34, minSdk 26
Java/Kotlin JVM target: 17

依赖:
  Room 2.6.1 (runtime + ktx + compiler)
  Navigation Compose 2.7.6
  Activity Compose 1.8.2
  Lifecycle ViewModel Compose 2.7.0
  WorkManager 2.9.0
  Gson 2.10.1
```
