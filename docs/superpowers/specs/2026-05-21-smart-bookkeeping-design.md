# 智能记账 App 设计文档

> 日期：2026-05-21 | 状态：待实现

## 概述

自用智能记账 App。核心功能：监听手机支付通知 → 自动解析交易信息 → AI 分类 → 云同步 → Web 端查看分析。

## 技术选型

| 层 | 选择 | 理由 |
|----|------|------|
| 移动端 | Android 原生 (Kotlin) | 自用，NotificationListenerService 权限原生最稳 |
| 后端 | Python FastAPI + SQLite | 开发快、部署简单、单用户无并发瓶颈 |
| Web 前端 | Vue 3 + Vite + ECharts | 轻量、响应式、图表丰富 |
| AI 分类 | 规则优先 + DeepSeek API 兜底 | 离线可用、越用越准、API 成本极低 |
| 部署 | Docker Compose 单服务器 | 运维简单 |

## 系统架构

```
Android App (Kotlin)          FastAPI Backend           Vue 3 Web
┌──────────────────┐    HTTPS  ┌───────────────┐    ┌──────────────┐
│ Notification     │◄─────────►│ /api/*         │◄──►│ 仪表盘       │
│ ListenerService  │  +Token   │ SQLite         │    │ 交易列表     │
│ Room (本地缓存)   │           │ AI Classifier  │    │ 趋势分析     │
│ WorkManager (同步)│           └───────────────┘    │ 预算管理     │
└──────────────────┘                                │ 分类管理     │
                                                    └──────────────┘
```

## 数据模型

### Transaction（交易记录）
- `id` INTEGER PK
- `amount` REAL 金额
- `merchant` TEXT 商户名
- `category_id` FK → Category
- `account_type` TEXT 账户类型（wechat/alipay/bank_card/cash）
- `type` TEXT 收支类型（expense/income）
- `transaction_time` DATETIME 交易时间
- `note` TEXT 备注
- `created_at` DATETIME

### Category（分类）
- `id` INTEGER PK
- `name` TEXT 分类名
- `icon` TEXT 图标
- `parent_id` FK → Category（支持二级）
- `keywords` TEXT JSON 数组，匹配关键词
- `is_system` BOOL 系统内置不可删
- `sort_order` INTEGER

### Budget（预算）
- `id` INTEGER PK
- `category_id` FK → Category（NULL = 总预算）
- `amount` REAL 预算金额
- `period` TEXT monthly/weekly
- `month` TEXT 预算月份（YYYY-MM）

## API 端点

所有端点需 Header `Authorization: Bearer <token>`

### 交易
- `POST /api/transactions` 创建
- `GET /api/transactions?page&size&month&category` 分页列表
- `PUT /api/transactions/:id` 修改
- `DELETE /api/transactions/:id` 删除

### 分类
- `GET /api/categories` 列表
- `POST /api/categories` 创建自定义分类
- `PUT /api/categories/:id` 编辑
- `DELETE /api/categories/:id` 删除

### 预算
- `POST /api/budgets` 设置
- `GET /api/budgets?month` 查询及进度

### 分析
- `GET /api/analysis/summary?month` 月度收支汇总
- `GET /api/analysis/trend?months` 趋势（折线图数据）
- `GET /api/analysis/category?month` 分类占比（饼图数据）
- `GET /api/analysis/budget-status?month` 预算执行状态

## Android 端设计

### 通知监听
- 使用 `NotificationListenerService`，用户手动授权
- 白名单过滤：微信、支付宝、银行 App 的 packageName
- 正则模板匹配金额和商户（内置常见银行/支付模板，用户可扩展）

### 交互流程
```
通知到达 → 过滤 → 正则提取 → 分类匹配 →
发送高优先级通知(带确认/修改/忽略三个按钮) →
用户点击操作 → 存入 Room → 同步队列
```
> 不申请 SYSTEM_ALERT_WINDOW 权限，改用通知栏内联操作，体验相近且权限更友好。

### 本地存储（Room）
- `transactions` / `categories` / `sync_queue` 三张表
- 同步队列记录待上传的 transaction ID

### 同步
- `WorkManager` PeriodicWork，间隔 5 分钟 + 网络变化触发
- 失败自动重试，指数退避
- 同步完成后清除本地同步队列

## Web 端设计

### 页面

| 路由 | 功能 |
|------|------|
| `/` | 仪表盘：当月收支卡片、分类饼图、最近交易 |
| `/transactions` | 交易列表：分页、筛选、搜索 |
| `/analysis` | 趋势分析：月支出折线图、分类柱状图 |
| `/budget` | 预算管理：设置/查看/超支预警 |
| `/categories` | 分类管理：增删改、关键词、排序 |

### 技术细节
- Vue 3 + Vite + Pinia 状态管理 + Axios
- ECharts 图表渲染
- 登录页：输入 Token 存 localStorage
- 响应式布局，适配 PC 和手机浏览器

## AI 分类策略

### 优先级
1. **关键词匹配**：商户名包含分类关键词 → 直接归类（离线可用）
2. **历史记忆**：同一商户曾被用户手动归类 → 沿用上次分类
3. **LLM 兜底**：以上都不命中 → 调用 DeepSeek API，返回分类 + 置信度

### 自学习
- 用户手动修改分类时，自动将商户关键词写入对应分类的 keywords 列表
- 用户删除某条自动规则时，下次不再匹配

## 安全

- 传输：HTTPS
- 认证：单 Token，服务端配置，手动填入客户端
- 数据：SQLite 文件仅服务端可读，不做额外加密

## 部署

```yaml
# docker-compose.yml
services:
  backend:
    build: ./backend
    ports: ["8000:8000"]
    volumes: ["./data:/app/data"]  # SQLite 数据持久化
    environment:
      - TOKEN=<随机生成>
      - DEEPSEEK_API_KEY=<可选>

  web:
    build: ./web
    ports: ["80:80"]
```

单台轻量云服务器，80 端口对外，反向代理到后端 8000。

## 开发顺序

1. 后端：数据模型 + API + AI 分类
2. Web 前端：页面 + 图表
3. Android：通知监听 + 本地存储 + 同步
4. 联调 + 部署

## 系统内置分类

| 分类 | 关键词示例 |
|------|-----------|
| 餐饮 | 餐厅、外卖、美团、饿了么、小吃、奶茶 |
| 交通 | 滴滴、地铁、公交、加油、高速 |
| 购物 | 淘宝、京东、拼多多、超市、便利店 |
| 住房 | 房租、物业、水电、燃气 |
| 娱乐 | 电影、游戏、KTV、旅游、景点 |
| 通讯 | 话费、流量、宽带 |
| 医疗 | 医院、药房、诊所 |
| 教育 | 书店、课程、培训 |
| 服饰 | 衣服、鞋子、包包 |
| 其他 | 兜底分类 |
