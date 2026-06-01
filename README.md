# 智能记账 App

## 部署

1. 克隆项目到服务器
2. 配置环境变量（可选 DeepSeek API Key 启用 AI 分类）
3. `docker compose up -d`
4. 访问 `http://your-server-ip` 进入 Web 面板

## 配置项

| 变量 | 默认值 | 说明 |
|------|--------|------|
| TOKEN | changeme | 认证 Token |
| DEEPSEEK_API_KEY | (空) | DeepSeek API Key，不配则仅用规则分类 |
| PORT | 80 | Web 服务端口 |

## Android 使用

1. 用 Android Studio 打开 `android/` 目录
2. Build & 安装到手机
3. 进入设置 → 输入服务器地址和 Token
4. 开启通知使用权（系统设置 → 通知使用权 → 开启「记账」）
5. 之后每次支付通知弹出后会自动提醒记录
