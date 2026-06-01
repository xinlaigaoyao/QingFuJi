# AAA记账 — 交手文档

## 快速接手

```
继续 AAA记账 项目。分支 feature/smart-bookkeeping。
BUILD SUCCESSFUL。完整状态见 docs/PROJECT.md。
待办见 docs/BUGLIST.md。
```

## 当前状态

**BUILD SUCCESSFUL** — 54 个 Kotlin 文件，核心功能全部可用。

### 核心功能矩阵

| 模块 | 功能 | 状态 |
|------|------|------|
| 首页 | FAB 记账 + BottomSheet + SnackBar 撤回 | ✅ |
| 首页 | 总资产卡片(可点跳转) + 预算分类日均 | ✅ |
| 首页 | 左滑删除(弹簧动画 + 点击确认) + 点击编辑 | ✅ |
| 首页 | 快捷模板一行点击记账 | ✅ |
| 首页 | 商户自动补全(SuggestionChip) | ✅ |
| 分析 | 周/月/年 Tab + 柱状图/环形图/热力图 | ✅ |
| 分析 | 智能洞察(异常增长/高消费预警) | ✅ |
| 预算 | 账本过滤 + 月份切换 + 总/分类预算 | ✅ |
| 预算 | 一键复制上月分类预算 | ✅ |
| 我的 | JSON/CSV 导出 + JSON 导入 | ✅ |
| 我的 | 账户/账本/分类/模板管理入口 | ✅ |
| 我的 | 提醒开关(持久化) + 小组件引导 | ✅ |
| 快捷 | QuickAddActivity + TileService + VoiceInput | ⚠️ 待测 |
| 后台 | NotificationListener 自动记账 + Repository | ✅ |
| 小组件 | 2x1 支出 + 1x1 快速添加 | ✅ |
| 悬浮球 | FloatingBallService | ⚠️ 骨架 |

## Build & 安装

```bash
cd android
JAVA_HOME="C:\Program Files\Android\Android Studio\jbr" ./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
