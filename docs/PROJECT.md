# AAA记账 — 项目全景

## 定位

自用智能记账系统，三端覆盖：**Python 后端 + Vue Web 面板 + Android 原生 App**。核心理念：尽量自动化记账，通过通知监听、语音输入、快捷瓷贴、智能分类降低手动录入摩擦。

## 三阶段

| Phase | 内容 | 状态 | 说明 |
|-------|------|------|------|
| V1 | FastAPI 后端 + SQLite | ✅ 完成 | REST API, Bearer Token, 智能分类器 |
| V2 | Vue 3 Web 管理面板 | ✅ 完成 | ECharts 图表, docker-compose 一键部署 |
| V3 | Android 原生 Kotlin | 🔧 80% | 54 个 Kotlin 文件, 纯离线 Room 数据库, Build 通过 |

V1+V2 是服务端方案，`docker-compose up` 即可运行。V3 是**独立 Android App**，不依赖后端，本地 SQLite 存储，手机端主力使用。

---

## V3 Android App 架构

### 技术栈

| 层 | 技术 |
|---|------|
| UI | Jetpack Compose + Material 3 |
| 数据库 | Room (SQLite), fallbackToDestructiveMigration |
| 导航 | Navigation Compose, BottomNavBar 四 Tab |
| 图表 | Canvas 手绘 (零第三方图表库) |
| 后台 | WorkManager (每日提醒) |
| 序列化 | Gson (备份/恢复) |

### 数据模型 (6 张表)

```
accounts ──┐                    books ──┐
           │                            │
           ├── transactions ────────────┤
           │       │                    │
           │       ├── categoryId ──────┤
           │       │                    │
categories ────────┘              budgets (关联 bookId + categoryId)
           
quick_templates (独立, 首页一键记账)
```

- **AccountEntity** — 账户: id, name, icon(emoji), type(wechat/alipay/bank/cash), balance, sortOrder
- **BookEntity** — 账本: id, name, icon(emoji), isDefault, budget(月预算), sortOrder
- **CategoryEntity** — 分类: id(手动管理), name, icon(emoji), keywords(JSON数组), isSystem
- **TransactionEntity** — 交易: id, amount, merchant, categoryId, accountId, bookId, type(expense/income), transactionTime, note
- **BudgetEntity** — 预算: id, categoryId(null=总预算), amount, period, month, bookId
- **QuickTemplateEntity** — 快捷模板: id, label, icon, amount, merchant, categoryId, sortOrder

### 架构模式

**无 ViewModel**：所有屏幕直接使用 `remember { Repository(db) }` + `LaunchedEffect` 加载数据。当前规模足够，不引入额外抽象层。

### 路由表

```
Scaffold + BottomNavBar
├── Tab1: home      → HomeScreen        记账主屏
├── Tab2: analysis  → AnalysisScreen    周/月/年分析
├── Tab3: budget    → BudgetScreen      预算管理
└── Tab4: profile   → ProfileScreen     设置 & 管理入口
                         ├── search      → SearchScreen
                         ├── categories → CategoryManageScreen
                         ├── templates  → TemplateManageScreen
                         ├── accounts   → AccountManageScreen
                         └── books      → BookManageScreen
```

### 四大 Tab 功能

**HomeScreen** — 核心记账入口：
- 账本选择器 + 总资产卡片 + 生活费倒计时(日均可用额度)
- 快捷模板横排(点击即记) + 手动录入(金额/商户/账户/分类)
- 自动分类：最长关键词匹商户名，越用越准
- 预算告警：插入后检查，≥90% 发通知
- 日期分组交易列表

**AnalysisScreen** — 三 Tab 切换：
- 周：7 日柱状图
- 月：分类圆环图 + 环比变化 + 日历热力图(点击查看当日明细) + 智能洞察
- 年：12 月柱状图 + 月均线
- 智能洞察：异常增长检测(环比>30%)、高消费商户预警(笔均>同类2倍)
- 分类排行榜

**BudgetScreen**：
- 按账本过滤 + 月总预算编辑 + 分类预算 CRUD + 进度条 + 超支建议

**ProfileScreen**：
- JSON 备份/恢复(含账户账本) + 各管理页入口
- 提醒开关(每晚9点、超支告警) + 桌面小组件指引

### 图表组件 (Canvas 手绘)

| 组件 | 功能 |
|------|------|
| BarChart | 柱状图，支持高亮 |
| DonutChart | 环形占比图 |
| CalendarHeatmap | 日历热力图，按支出强度着色 |
| InsightCard | 智能洞察卡片 |
| BudgetProgressBar | 预算进度条(绿→黄→红) |
| TransactionItem | 交易列表项 |

### 快捷记账体系

| 入口 | 实现 | 状态 |
|------|------|------|
| 快捷瓷贴 | QuickAddTileService (下拉通知栏) | ✅ |
| 语音输入 | VoiceInputHelper (瓷贴内语音) | ✅ |
| 通知监听 | NotificationListener → 解析 → 自动记账 | ✅ |
| 桌面小组件 | 2x1 支出显示 + 1x1 快速添加 | ✅ |
| 悬浮球 | FloatingBallService (AccessibilityService) | ⚠️ 骨架 |

### 自动记账管线

```
微信/支付宝/短信通知
  → NotificationListener 拦截
  → NotificationParser 正则提取金额+商户
  → 自动创建 Transaction (自动分类)
  → 推送确认通知(带"记录"按钮)
```

### 种子数据

- **4 账户**: 微信💬, 支付宝🔵, 银行卡🏦, 现金💵
- **1 账本**: 日常📒 (默认)
- **12 分类**: 餐饮🍔 交通🚇 购物🛒 娱乐🎮 居住🏠 医疗💊 教育📚 服装👗 日用🧴 通讯📱 转账💸 其他📦
- 每个分类含关键词 JSON 数组(如餐饮: 饭/面/粉/火锅/烧烤/奶茶/外卖...)，用于自动分类

---

## V1+V2 服务端

### 后端 API (FastAPI, port 8000)

```
/api/health                        GET  健康检查(无需认证)
/api/categories                    GET/POST  分类列表/新增
/api/categories/{id}               PUT/DELETE  编辑/删除
/api/transactions                  GET/POST  交易列表(分页+筛选)/新增
/api/transactions/{id}             PUT/DELETE  编辑/删除
/api/budgets                       GET/POST  预算列表/upsert
/api/analysis/summary              GET  月度汇总
/api/analysis/category             GET  分类占比
/api/analysis/trend                GET  趋势(近N月)
/api/analysis/budget-status        GET  预算执行状态
```

### 智能分类器 (三层策略)

1. **关键词匹配** — 商户名包含分类关键词
2. **历史记忆** — 同商户上次分类
3. **LLM 兜底** — DeepSeek API (可选, 配了 KEY 才启用)

用户手动改分类时，商户名追加到该分类关键词，越用越准。

### Web 面板 (Vue 3 + ECharts, port 80)

Nginx 静态文件 + 反向代理 /api → backend:8000。
6 个页面：登录 / 仪表盘 / 交易列表 / 趋势分析 / 预算管理 / 分类管理。

### 部署

```bash
TOKEN=your-token DEEPSEEK_API_KEY=sk-xxx docker compose up -d
# Web 面板: http://server-ip
# 后端 API: http://server-ip:8000/api/health
```

---

## 网络配置 (国内 Build)

- Gradle wrapper: 腾讯镜像 `mirrors.cloud.tencent.com/gradle/gradle-8.13-bin.zip`
- Maven: 阿里云 `maven.aliyun.com` (google/central/public)
- `gradle.properties`: `android.overridePathCheck=true`
- Java 17 + Kotlin 1.9.22 + Compose BOM 2024.01

---

## 编译 & 安装

```bash
cd android && ./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

**当前 BUILD SUCCESSFUL** (38 tasks, 0 errors, 1 warning)。

---

## 已知问题

| 优先级 | 问题 | 状态 |
|--------|------|------|
| P1 | 快捷记账(瓷贴/语音/通知)未端到端测试 | 待测试 |
| P2 | FloatingBallService 仅骨架 | 待实现 |

### 已修复 (2026-05-28, 15 项)

| 类别 | 问题 | 修复方式 |
|------|------|---------|
| 交互 | 首页下拉不可靠 | `enabled=false` + clickable 覆盖层 |
| 交互 | 预算弹窗下拉不展开 | RadioButton 直列 + verticalScroll |
| 交互 | 交易无法编辑/删除 | 点击编辑弹窗 + 左滑锁定删除 |
| 交互 | 商户无补全 | SuggestionChip 内联建议 |
| 交互 | 预算只能看当月 | 月份 < > 切换 + 复制上月预算 |
| 稳定性 | ExpenseWidget ANR | CoroutineScope(IO) 异步 |
| 稳定性 | parse()!! NPE ×8 | safeParse + 兜底 Date() |
| 稳定性 | !! 强解包 ×3 | 安全调用 ?.let |
| 稳定性 | 通知绕过 Repository | 改用 txnRepo.insert |
| 数据 | fallbackToDestructiveMigration | 迁移注释 + 备份引导 |
| 数据 | 设置不持久化 | SharedPreferences 读写 |
| 数据 | 撤回后时间丢失 | insertRaw 保留原始时间戳 |
| 数据 | CSV 逗号破坏 | 双引号包裹 |
| 功能 | 小组件不生效 | handleIntent + widget label |
| 功能 | 分析页周数据不同步 | 周计算改为基于今天 |
