# AAA记账 Android UI 设计规范 — 简约专业风格

## 设计方向

**简约专业**：黑白灰主基调，克制冷静。深黑做强调，蓝色仅用于交互点缀。留白充裕、信息层级靠字重和大小区分，不做多余装饰。

---

## 1. 配色系统

### 基础色板

| Token | 色值 | 用途 |
|-------|------|------|
| `primary` | `#1A1A1A` | 主要交互：按钮、选中态、强调文字 |
| `onPrimary` | `#FFFFFF` | 主色上的文字 |
| `primaryContainer` | `#E8E8E8` | 主色浅底：chip 背景、选中背景 |
| `secondary` | `#666666` | 辅助文字、次要图标 |
| `background` | `#FAFBFC` | 页面背景 |
| `surface` | `#FFFFFF` | 卡片/列表项背景 |
| `surfaceVariant` | `#F5F5F5` | 次级表面：分组背景、输入框底色 |
| `error` | `#D63031` | 删除、超支、警告 |
| `outline` | `#E8EAED` | 分割线、边框 |
| `outlineVariant` | `#F0F0F0` | 浅分割线 |

### 语义扩展

| Token | 色值 | 用途 |
|-------|------|------|
| `income` | `#00B894` | 收入金额、正向指标 |
| `expense` | `#1A1A1A` | 支出金额（默认，不用红色） |
| `budgetSafe` | `#00B894` | 预算进度 < 70% |
| `budgetWarn` | `#FDCB6E` | 预算进度 70%-89% |
| `budgetDanger` | `#D63031` | 预算进度 ≥ 90% |

### 使用原则

- **蓝色 `#0984E3` 废弃**，不再作为主色调
- 主界面以黑/白/灰构成，**颜色仅用于状态信号**（绿色收入、红色超支、黄色预警）
- 金额卡片用黑底白字，作为页面视觉锚点

---

## 2. 字体系统

| Token | 大小 | 字重 | 用途 |
|-------|------|------|------|
| `displayLarge` | 36sp | Light(300) | 余额大数字 |
| `headlineMedium` | 22sp | Light(300) | 页面标题 |
| `titleLarge` | 18sp | Regular(400) | 卡片标题 |
| `titleMedium` | 15sp | Medium(500) | 列表项名称 |
| `bodyLarge` | 14sp | Regular(400) | 正文、金额 |
| `bodyMedium` | 13sp | Regular(400) | 次要信息 |
| `labelSmall` | 10sp | Medium(500) | 标签、大写标注 |
| `labelLarge` | 12sp | SemiBold(600) | 按钮文字 |

### 使用原则

- 数字用 Tabular Lining（等宽数字），确保金额对齐
- 标题用 Light 字重制造精致感，正文用 Regular
- 不用斜体、不用大写（英文标签除外）

---

## 3. 形状系统

| Token | 值 | 用途 |
|-------|-----|------|
| `extraSmall` | 4dp | 图标底托、小 chip |
| `small` | 6dp | Tab 指示器、进度条 |
| `medium` | 8dp | 卡片、按钮、输入框 |
| `large` | 12dp | 大卡片（余额卡）、弹窗 |
| `extraLarge` | 16dp | BottomSheet、大面板 |

### 使用原则

- 默认用 `medium` (8dp)，比 Material 3 默认 (12-16dp) 更方正
- FAB 用小圆角 (8dp)，不做圆形
- 不做胶囊形按钮（如旧的快捷模板 chip 是圆形，改为 8dp 圆角矩形）

---

## 4. 间距与布局

| Token | 值 | 用途 |
|-------|-----|------|
| 屏幕水平边距 | 16dp | 所有内容 |
| 卡片内边距 | 20dp | 余额卡等大卡片 |
| 列表项内边距 | 12dp 垂直, 16dp 水平 | 交易列表 |
| 元素间距 | 8dp | 同组内紧邻元素 |
| 段落间距 | 16dp | 不同内容区之间 |
| 大段落间距 | 24dp | 页面级区域分隔 |

---

## 5. 各页面设计变更

### 5.1 HomeScreen（首页）

**余额卡片**：黑底白字 8dp 圆角矩形，大字 Light 36sp 显示余额，"日均可用" 小字半透明

**快捷模板区**：不再用圆形 chip，改为等宽 8dp 圆角灰色底方块排列，每行 4 个

**交易列表**：去掉左侧彩色图标底托背景色，统一浅灰底（`surfaceVariant`）。日期分隔线改为细线（`outline`）+ 小字大写标注

**FAB**：8dp 圆角，黑底白字 "+"，不再圆形

**账本选择器**：当前账本名作为页面副标题，右侧小箭头

### 5.2 AnalysisScreen（分析页）

**三 Tab（周/月/年）**：小圆角指示器，选中态黑色，非选中灰色

**图表配色**：
- 柱状图：`#1A1A1A` 为主，hover/高亮 `#444444`
- 圆环图：从深到浅的灰度渐变，如 `#1A1A1A → #666666 → #AAAAAA → #DDDDDD`
- 日历热力图：`transparent → #F0F0F0 → #CCCCCC → #888888 → #1A1A1A`

**智能洞察卡片**：左侧细竖线（`#1A1A1A`，2dp 宽）作为视觉标记，白底，8dp 圆角

### 5.3 BudgetScreen（预算页）

**进度条**：`BudgetProgressBar` 改为细线型（高度 4dp），去掉圆角两端，颜色按预算状态变化。超支数字用红色 `#D63031`

**编辑入口**：小号文字按钮，不用卡片包裹

### 5.4 ProfileScreen（设置页）

**列表项**：左侧图标小号灰色 18dp，右箭头，项间用 1dp 细线分隔

**备份按钮**：黑底白字 8dp 圆角，全宽

### 5.5 管理页（Category/Account/Book/Template Manage）

**列表项**：统一风格 —— emoji 图标 + 名称 + 右侧操作（编辑/删除图标按钮）

**空状态**：居中灰色文字提示，不额外加插画

### 5.6 底部导航栏

黑白配色，选中态 `#1A1A1A`，非选中态 `#CCCCCC`。去掉文字下方的圆点指示器，改用文字本身加粗 + 颜色变化

---

## 6. Theme.kt 目标代码

```kotlin
@Composable
fun BookkeepingTheme(content: @Composable () -> Unit) {
    val colorScheme = lightColorScheme(
        primary = Color(0xFF1A1A1A),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE8E8E8),
        secondary = Color(0xFF666666),
        background = Color(0xFFFAFBFC),
        surface = Color.White,
        surfaceVariant = Color(0xFFF5F5F5),
        error = Color(0xFFD63031),
        outline = Color(0xFFE8EAED),
        outlineVariant = Color(0xFFF0F0F0),
    )

    val typography = Typography(
        displayLarge = TextStyle(fontWeight = FontWeight.Light, fontSize = 36.sp),
        headlineMedium = TextStyle(fontWeight = FontWeight.Light, fontSize = 22.sp, letterSpacing = (-0.5).sp),
        titleLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 18.sp),
        titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp),
        bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp),
        bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp),
        labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.sp),
        labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    )

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(16.dp),
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = shapes,
        content = content,
    )
}
```

---

## 7. 不做什么

- 不改任何数据层 / Repository / DAO 代码
- 不改导航结构（路由和 BottomNavBar 四 Tab 不变）
- 不改业务逻辑（记账、自动分类、预算告警）
- 不添加动画（保持静态，不引入动效复杂度）
- 不做深色模式（V1 仅 Light theme）

---

## 8. 改动范围估算

| 文件 | 改动类型 | 说明 |
|------|----------|------|
| `Theme.kt` | 重写 | 新 colorScheme + Typography + Shapes |
| `HomeScreen.kt` | 重构 UI | 卡片、列表、FAB、快捷模板样式 |
| `AnalysisScreen.kt` | 调整 | Tab 样式、图表配色 |
| `BudgetScreen.kt` | 调整 | 进度条样式、编辑入口 |
| `ProfileScreen.kt` | 调整 | 列表项样式、按钮样式 |
| `AppNavigation.kt` | 调整 | BottomNavBar 样式 |
| 4 个管理页 | 调整 | 列表项统一 |
| 6 个组件 | 调整 | 图表和组件配色更新 |

预计约 12-15 个文件需要修改，改动集中在 Compose UI 层。

---

## 9. 实施顺序

1. **Theme.kt** — 设计系统基础，最先改
2. **AppNavigation.kt** — 底部导航栏
3. **HomeScreen.kt** — 最高频页面，验证设计语言
4. **组件层** — 图表配色、进度条、交易项样式
5. **其余页面** — AnalysisScreen → BudgetScreen → ProfileScreen → 管理页

---

## 自审清单

- [x] 无冲突：Material 3 默认 lightColorScheme 与本设计的 tokens 一一对应
- [x] 无遗漏：覆盖了所有页面和组件
- [x] 可实施：改动仅限 Compose UI 层，不涉及数据/导航
- [x] 颜色语义清晰：支出用黑色而非红色，避免"记账=赔钱"的心理暗示
