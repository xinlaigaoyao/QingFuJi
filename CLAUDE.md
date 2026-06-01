# AAA记账

自用智能记账 Android App。Jetpack Compose + Material 3 + Room，纯离线，54 个 Kotlin 文件。

## UI 设计任务

做任何 UI/界面/样式相关任务时：
1. 先调用 ui-ux-pro-max skill
2. 再读取设计规范：`docs/superpowers/specs/2026-05-28-android-ui-minimal-pro-design.md`

设计方向：简约专业 — 黑白灰主基调，小圆角(4-8dp)，深黑(#1A1A1A)做强调，蓝色废弃。

## UI 改动约束

- 只改 Compose UI 层（screens / components / theme），不改数据层、Repository、DAO
- 不改导航结构（BottomNavBar 四 Tab 路由不变）
- 不改业务逻辑（记账、自动分类、预算告警）
- 不做深色模式、不做动画

## 构建

```bash
cd android
export JAVA_HOME="C:/Program Files/Android/Android Studio/jbr"
./gradlew assembleDebug
```

安装：`C:/Users/xinlaigaoyao/AppData/Local/Android/Sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk`
