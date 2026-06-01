# AAA记账 — UX 体验改进计划

## 背景

代码审查 + UX 审查已完成。5 个严重代码问题已修复。此计划聚焦用户体验改进。

## 优先级的判断标准

- **P0** — 零成本极高感知，改完立刻感觉 App "好用了一个档次"
- **P1** — 明显改善日常使用体验，但需要一定工作量
- **P2** — 锦上添花，不影响核心流程

---

## Phase 1: 三个最小改动（P0，预计 1 小时）

### 1.1 金额输入自动聚焦 + 数字键盘

**现状**: 打开首页 → 需要手动点"金额"输入框 → 弹出系统键盘 → 数字区域占屏幕一半

**目标**: 打开首页 → 金额输入框自动获得焦点 → 键盘立即弹出 → 直接输入

**实现**:
- 给金额 `OutlinedTextField` 加 `FocusRequester`
- `LaunchedEffect(Unit)` 中调 `focusRequester.requestFocus()`
- `keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)` 已有，无需改

**文件**: `HomeScreen.kt`

---

### 1.2 记一笔成功后 SnackBar 撤回

**现状**: 点错快捷模板或手滑输入错误金额 → 需要找到那条记录 → 点击 → 弹窗 → 删除 → 重新记

**目标**: 记一笔成功 → 底部出现 SnackBar "已记录 ¥X - 商户名 [撤回]" → 点撤回自动删除

**实现**:
- 用 `SnackbarHostState` + `LaunchedEffect` 
- 新增 `lastInsertedId` 状态
- SnackBar action 调 `txnRepo.delete(lastRecord)`

**文件**: `HomeScreen.kt`

---

### 1.3 设置页状态持久化

**现状**: 提醒开关、生活费额度、发薪日等设置存为 `remember` 临时变量，重启 App 全部恢复默认

**目标**: 重启 App 后设置保持

**需持久化项**:
| 设置 | 当前存储 | 改后存储 |
|------|---------|---------|
| 每晚提醒开关 | `remember` | SharedPreferences |
| 预算超支提醒开关 | `remember` | SharedPreferences |
| 生活费金额 | SharedPreferences ✅ | 已有，加设置入口 |
| 发薪日 | SharedPreferences ✅ | 已有，加设置入口 |

**实现**:
- `ProfileScreen` 中增加"发薪日"和"生活费金额"设置入口
- 提醒开关改用 SharedPreferences 读写

**文件**: `ProfileScreen.kt`

---

## Phase 2: 核心体验提升（P1）

### 2.1 商户自动补全

**现状**: 每次都要完整输入商户名，"麦当劳"打了三次

**目标**: `OutlinedTextField` 输入前 1-2 个字后弹出历史商户建议列表

**实现**:
- DAO 新增 `getDistinctMerchants()` 查询
- 商户输入框改为 `ExposedDropdownMenuBox` 带过滤的下拉建议

**文件**: `TransactionDao.kt`, `HomeScreen.kt`

---

### 2.2 滑动删除/编辑交易

**现状**: 编辑/删除要点击 → 弹窗 → 操作，多步

**目标**: 交易列表项支持 `SwipeToDismiss`，左滑删除，长按编辑

**实现**:
- 使用 `SwipeToDismissBox` (Material3)
- 左滑显示红色删除背景
- 保留点击弹出编辑弹窗

**文件**: `HomeScreen.kt`, `TransactionItem.kt`

---

### 2.3 预算月份选择器

**现状**: BudgetScreen 固定显示当月，不能看历史/规划未来

**目标**: 顶部加月份左右箭头切换（类似 AnalysisScreen 的 `< 2026-05 >`）

**实现**:
- 参考 AnalysisScreen 的月份切换逻辑
- `currentMonth` 改为 mutable state

**文件**: `BudgetScreen.kt`

---

### 2.4 资产趋势图

**现状**: AnalysisScreen 只有周/月/年支出分析，没有资产变化

**目标**: 年 Tab 下增加"净资产趋势"折线图（12 个月的总资产变化）

**实现**:
- `AccountRepository` 新增 `getMonthlyBalances(year)` 方法
- 复用 `BarChart` 或新增 `LineChart` 组件

**文件**: `AnalysisScreen.kt`, `AccountRepository.kt`

---

### 2.5 CSV 导出

**现状**: 只能导出 JSON（对普通用户无意义）

**目标**: 增加 CSV 导出选项

**实现**:
- `BackupManager` 新增 `exportToCsv()` 方法
- ProfileScreen 导出按钮改为选择 JSON/CSV

**文件**: `BackupManager.kt`, `ProfileScreen.kt`

---

## Phase 3: 锦上添花（P2）

### 3.1 周期交易

新增交易类型：日/周/月/年重复交易。WorkManager 定时自动插入。

### 3.2 快速数字键盘

自定义九宫格数字键盘替代系统键盘，类似计算器面板。

### 3.3 退款/纠错

交易标记为退款，自动生成冲抵记录，并关联原交易。

### 3.4 生物识别锁

启动时 FaceID/指纹验证。

### 3.5 账单导入

支付宝/微信导出的 CSV 账单解析和批量导入。

### 3.6 图片附件

拍照记录小票。

---

## 实施建议

| 阶段 | 内容 | 预计工作量 | 用户感知 |
|------|------|-----------|---------|
| Phase 1 | 自动聚焦 + 撤回 + 设置持久化 | 1 小时 | ⭐⭐⭐⭐⭐ |
| Phase 2 | 商户补全 + 滑动删除 + 预算切换 + 趋势图 + CSV | 3-4 小时 | ⭐⭐⭐⭐ |
| Phase 3 | 周期交易 + 九宫格键盘 + 其余 | 5-8 小时 | ⭐⭐⭐ |

**推荐策略**: 先做完 Phase 1 的三个改动，安装到手机感受一下差异，再决定 Phase 2 的优先级和范围。
