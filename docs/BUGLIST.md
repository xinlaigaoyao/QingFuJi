# 已知问题 & 待修复

## 已修复清单 (2026-05-28)

| # | 问题 | 修复 |
|---|------|------|
| 1 | 首页下拉交互异常 | `enabled=false` + clickable 覆盖层 |
| 2 | 预算弹窗下拉不展开 | RadioButton 直列 + verticalScroll |
| 3 | 交易无法编辑/删除 | 点击编辑弹窗 + 左滑删除 |
| 4 | 桌面小组件不工作 | MainActivity handleIntent + widget label |
| 5 | ExpenseWidget runBlocking ANR | CoroutineScope(IO) 异步 |
| 6 | fallbackToDestructiveMigration | 加迁移注释 + 备份引导 |
| 7 | !! 强解包 NPE ×3 | 安全调用 + safeParse |
| 8 | 通知监听绕过 Repository | 改用 txnRepo.insert |
| 9 | 提醒设置不持久化 | SharedPreferences 读写 |
| 10 | 分析页周数据不同步 | 周计算改用今天而非当月1号 |
| 11 | 撤回后交易时间丢失 | insertRaw 保留原始时间戳 |
| 12 | CSV 逗号破坏数据 | 双引号包裹标准 CSV |
| 13 | 商户输入无补全 | SuggestionChip 内联建议 |
| 14 | 预算只能看当月 | 月份 < > 切换导航 |
| 15 | 分类预算每月重设 | 一键复制上月预算 |

## 待办

| 优先级 | 任务 | 说明 |
|--------|------|------|
| P1 | 快捷记账端到端测试 | 瓷贴/语音/通知监听真机验证 |
| P2 | FloatingBallService | 悬浮球核心逻辑实现 |
| P3 | 资产趋势图 | 折线图展示总资产历史变化 |
| P3 | 周期交易 | 工资/房租等定期自动记账 |
| P3 | 快速数字键盘 | 打开即九宫格，替代系统键盘 |
| P3 | 账单导入 | 支付宝/微信 CSV 批量导入 |
