# 智能记账 App 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建自用智能记账系统 —— Android 端监听支付通知 + FastAPI 后端 + Vue 3 Web 分析面板。

**Architecture:** FastAPI 后端提供 REST API，SQLite 存储。Vue 3 SPA 通过 Axios 调用 API。Android 端通过 NotificationListenerService 监听支付通知，Room 本地缓存，WorkManager 定时同步到后端。

**Tech Stack:** Python 3.11+ / FastAPI / SQLAlchemy / SQLite / Pydantic v2 / Vue 3 / Vite / Pinia / ECharts / Axios / Kotlin / Jetpack Compose / Room / Retrofit / WorkManager

---

## 文件结构

```
backend/
  requirements.txt
  Dockerfile
  app/
    __init__.py
    main.py              # FastAPI 入口, CORS, 挂载路由
    config.py            # 配置：TOKEN, DB_PATH, DEEPSEEK_API_KEY
    database.py          # SQLAlchemy engine + session
    models.py            # ORM 模型: Transaction, Category, Budget
    schemas.py           # Pydantic 请求/响应模型
    auth.py              # Bearer Token 依赖注入
    seed.py              # 系统内置分类种子数据
    routers/
      __init__.py
      transactions.py    # POST/GET/PUT/DELETE /api/transactions
      categories.py      # GET/POST/PUT/DELETE /api/categories
      budgets.py         # POST/GET /api/budgets
      analysis.py        # GET /api/analysis/*
    services/
      __init__.py
      classifier.py      # 关键词匹配 + 历史记忆 + LLM 兜底

web/
  package.json
  vite.config.ts
  tsconfig.json
  Dockerfile
  nginx.conf
  index.html
  src/
    main.ts
    App.vue
    style.css
    router/
      index.ts
    stores/
      auth.ts            # token + login state
    api/
      client.ts          # Axios 实例 + 拦截器
      transactions.ts
      categories.ts
      budgets.ts
      analysis.ts
    views/
      Login.vue
      Dashboard.vue
      Transactions.vue
      Analysis.vue
      Budget.vue
      Categories.vue
    components/
      AppLayout.vue
      AmountCard.vue
      PieChart.vue
      LineChart.vue
      TransactionForm.vue
      CategoryForm.vue
      BudgetForm.vue

android/
  build.gradle.kts       # root
  settings.gradle.kts
  gradle.properties
  app/
    build.gradle.kts
    src/main/
      AndroidManifest.xml
      java/com/bookkeeping/
        App.kt
        MainActivity.kt
        data/
          local/
            AppDatabase.kt
            TransactionDao.kt
            CategoryDao.kt
            SyncQueueDao.kt
            entity/
              TransactionEntity.kt
              CategoryEntity.kt
              SyncQueueEntity.kt
          remote/
            ApiService.kt
            ApiClient.kt
            dto/
              TransactionRequest.kt
              TransactionResponse.kt
              CategoryResponse.kt
              BudgetRequest.kt
              AnalysisResponse.kt
          repository/
            TransactionRepository.kt
            CategoryRepository.kt
        service/
          NotificationListener.kt
          NotificationParser.kt
        sync/
          SyncWorker.kt
        ui/
          theme/
            Theme.kt
          screens/
            HomeScreen.kt
            SettingsScreen.kt
          components/
            TransactionItem.kt
            ConfirmDialog.kt

docker-compose.yml
```

---

## Phase 1: FastAPI 后端

### Task 1: 项目骨架 + 配置 + 数据库

**Files:**
- Create: `backend/requirements.txt`
- Create: `backend/app/__init__.py`
- Create: `backend/app/config.py`
- Create: `backend/app/database.py`
- Create: `backend/app/main.py`

- [ ] **Step 1: 创建 requirements.txt**

```txt
fastapi==0.115.6
uvicorn==0.34.0
sqlalchemy==2.0.36
pydantic==2.10.3
pydantic-settings==2.7.0
python-jose[cryptography]==3.3.0
httpx==0.28.1
```

> 验证: `python -c "import fastapi; print(fastapi.__version__)"`

- [ ] **Step 2: 创建 `backend/app/__init__.py`** — 空文件

- [ ] **Step 3: 创建 `backend/app/config.py`**

```python
from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    token: str = "changeme"
    db_path: str = "data/bookkeeping.db"
    deepseek_api_key: str = ""
    deepseek_base_url: str = "https://api.deepseek.com"

    model_config = {"env_file": ".env", "env_file_encoding": "utf-8"}


settings = Settings()
```

- [ ] **Step 4: 创建 `backend/app/database.py`**

```python
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker, declarative_base

from app.config import settings

engine = create_engine(
    f"sqlite:///{settings.db_path}",
    connect_args={"check_same_thread": False},
)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)
Base = declarative_base()


def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
```

- [ ] **Step 5: 创建 `backend/app/main.py`**

```python
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.database import engine, Base
@asynccontextmanager
async def lifespan(app: FastAPI):
    import os
    os.makedirs("data", exist_ok=True)
    Base.metadata.create_all(bind=engine)
    from app.seed import seed_categories
    seed_categories()
    yield


app = FastAPI(title="Bookkeeping API", lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 路由在各 Task 中逐步注册


@app.get("/api/health")
def health():
    return {"status": "ok"}
```

- [ ] **Step 6: 验证启动**

Run: `cd backend && uvicorn app.main:app --reload`

Expected: `Uvicorn running on http://127.0.0.1:8000`

访问 `http://127.0.0.1:8000/api/health` → `{"status": "ok"}`

- [ ] **Step 7: Commit**

```bash
git add backend/
git commit -m "feat: FastAPI project scaffold with config, database, and health check"
```

---

### Task 2: 数据模型 + Pydantic Schemas

**Files:**
- Create: `backend/app/models.py`
- Create: `backend/app/schemas.py`

- [ ] **Step 1: 创建 ORM 模型 `backend/app/models.py`**

```python
from datetime import datetime

from sqlalchemy import Column, Integer, Float, String, DateTime, Boolean, ForeignKey, Text
from sqlalchemy.orm import relationship

from app.database import Base


class Category(Base):
    __tablename__ = "categories"

    id = Column(Integer, primary_key=True, autoincrement=True)
    name = Column(String(50), nullable=False)
    icon = Column(String(10), default="📦")
    parent_id = Column(Integer, ForeignKey("categories.id"), nullable=True)
    keywords = Column(Text, default="[]")  # JSON array string
    is_system = Column(Boolean, default=False)
    sort_order = Column(Integer, default=0)

    children = relationship("Category", backref="parent", remote_side=[id])


class Transaction(Base):
    __tablename__ = "transactions"

    id = Column(Integer, primary_key=True, autoincrement=True)
    amount = Column(Float, nullable=False)
    merchant = Column(String(200), default="")
    category_id = Column(Integer, ForeignKey("categories.id"), nullable=True)
    account_type = Column(String(20), default="wechat")
    type = Column(String(10), default="expense")
    transaction_time = Column(DateTime, nullable=False)
    note = Column(String(500), default="")
    created_at = Column(DateTime, default=datetime.utcnow)


class Budget(Base):
    __tablename__ = "budgets"

    id = Column(Integer, primary_key=True, autoincrement=True)
    category_id = Column(Integer, ForeignKey("categories.id"), nullable=True)
    amount = Column(Float, nullable=False)
    period = Column(String(10), default="monthly")
    month = Column(String(7), nullable=False)  # YYYY-MM
```

- [ ] **Step 2: 创建 Pydantic schemas `backend/app/schemas.py`**

```python
from datetime import datetime
from pydantic import BaseModel, Field


# ── Category ──
class CategoryBase(BaseModel):
    name: str
    icon: str = "📦"
    parent_id: int | None = None
    keywords: str = "[]"
    sort_order: int = 0

class CategoryCreate(CategoryBase):
    pass

class CategoryUpdate(BaseModel):
    name: str | None = None
    icon: str | None = None
    parent_id: int | None = None
    keywords: str | None = None
    sort_order: int | None = None

class CategoryResponse(CategoryBase):
    id: int
    is_system: bool
    model_config = {"from_attributes": True}


# ── Transaction ──
class TransactionCreate(BaseModel):
    amount: float
    merchant: str = ""
    category_id: int | None = None
    account_type: str = "wechat"
    type: str = "expense"
    transaction_time: datetime
    note: str = ""

class TransactionUpdate(BaseModel):
    amount: float | None = None
    merchant: str | None = None
    category_id: int | None = None
    account_type: str | None = None
    type: str | None = None
    transaction_time: datetime | None = None
    note: str | None = None

class TransactionResponse(BaseModel):
    id: int
    amount: float
    merchant: str
    category_id: int | None
    account_type: str
    type: str
    transaction_time: datetime
    note: str
    created_at: datetime
    category_name: str | None = None
    model_config = {"from_attributes": True}


# ── Budget ──
class BudgetCreate(BaseModel):
    category_id: int | None = None
    amount: float
    period: str = "monthly"
    month: str

class BudgetResponse(BaseModel):
    id: int
    category_id: int | None
    amount: float
    period: str
    month: str
    spent: float = 0
    category_name: str | None = None
    model_config = {"from_attributes": True}


# ── Analysis ──
class SummaryResponse(BaseModel):
    total_expense: float
    total_income: float
    transaction_count: int

class CategoryBreakdown(BaseModel):
    category_id: int
    category_name: str
    amount: float
    percentage: float

class TrendDataPoint(BaseModel):
    month: str
    expense: float
    income: float

class BudgetStatus(BaseModel):
    budget_id: int
    category_name: str
    budget_amount: float
    spent: float
    remaining: float
    percentage: float
```

- [ ] **Step 3: 测试模型创建**

Run: `cd backend && python -c "from app.database import engine, Base; import os; os.makedirs('data', exist_ok=True); Base.metadata.create_all(bind=engine); print('Tables created')"`

Expected: `Tables created`

- [ ] **Step 4: Commit**

```bash
git add backend/app/models.py backend/app/schemas.py
git commit -m "feat: ORM models and Pydantic schemas"
```

---

### Task 3: Auth 中间件 + 种子数据

**Files:**
- Create: `backend/app/auth.py`
- Create: `backend/app/seed.py`

- [ ] **Step 1: 创建 `backend/app/auth.py`**

```python
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials

from app.config import settings

security = HTTPBearer()


def verify_token(credentials: HTTPAuthorizationCredentials = Depends(security)) -> str:
    if credentials.credentials != settings.token:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid token",
        )
    return credentials.credentials
```

- [ ] **Step 2: 创建 `backend/app/seed.py`**

```python
from app.database import SessionLocal
from app.models import Category

SYSTEM_CATEGORIES = [
    ("🍜", "餐饮", '["餐厅","外卖","美团","饿了么","小吃","奶茶","肯德基","麦当劳","星巴克","饭店","火锅","烧烤","面馆","饺子","早点","快餐","盒马"]'),
    ("🚗", "交通", '["滴滴","地铁","公交","加油","高速","停车","打车","出租车","T3","曹操","花小猪","共享单车","哈啰","12306","火车票","机票","航班"]'),
    ("🛒", "购物", '["淘宝","京东","拼多多","超市","便利店","沃尔玛","山姆","Costco","7-11","罗森","永辉","大润发","百货","日用品"]'),
    ("🏠", "住房", '["房租","物业","水电","燃气","暖气","维修","装修","房产"]'),
    ("🎮", "娱乐", '["电影","游戏","KTV","旅游","景点","门票","酒店","携程","去哪儿","迪士尼","环球","网吧","Switch","PlayStation","Steam","剧本杀","密室"]'),
    ("📱", "通讯", '["话费","流量","宽带","中国移动","中国联通","中国电信"]'),
    ("🏥", "医疗", '["医院","药房","诊所","体检","挂号","医保","牙科","眼科","中药","西药"]'),
    ("📚", "教育", '["书店","课程","培训","考试","学费","书本","文具","得到","知乎","知识付费"]'),
    ("👔", "服饰", '["衣服","鞋子","包包","优衣库","ZARA","H&M","Nike","Adidas","李宁","安踏"]'),
    ("📦", "其他", "[]"),
]


def seed_categories():
    db = SessionLocal()
    try:
        if db.query(Category).count() > 0:
            return
        for i, (icon, name, keywords) in enumerate(SYSTEM_CATEGORIES):
            db.add(Category(
                name=name,
                icon=icon,
                keywords=keywords,
                is_system=True,
                sort_order=i,
            ))
        db.commit()
    finally:
        db.close()
```

- [ ] **Step 3: 验证种子数据**

Run: `cd backend && uvicorn app.main:app` 启动后

```bash
curl -H "Authorization: Bearer changeme" http://localhost:8000/api/categories
```

Expected: 返回 10 个系统分类

- [ ] **Step 4: Commit**

```bash
git add backend/app/auth.py backend/app/seed.py backend/app/main.py
git commit -m "feat: token auth middleware and system category seeding"
```

---

### Task 4: Categories 路由

**Files:**
- Create: `backend/app/routers/__init__.py`
- Create: `backend/app/routers/categories.py`
- Modify: `backend/app/main.py`

- [ ] **Step 1: 创建 `backend/app/routers/__init__.py`** — 空文件

- [ ] **Step 2: 创建 `backend/app/routers/categories.py`**

```python
from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session

from app.auth import verify_token
from app.database import get_db
from app.models import Category
from app.schemas import CategoryCreate, CategoryUpdate, CategoryResponse

router = APIRouter(dependencies=[Depends(verify_token)])


@router.get("/categories", response_model=list[CategoryResponse])
def list_categories(db: Session = Depends(get_db)):
    return db.query(Category).order_by(Category.sort_order).all()


@router.post("/categories", response_model=CategoryResponse, status_code=201)
def create_category(body: CategoryCreate, db: Session = Depends(get_db)):
    cat = Category(**body.model_dump(), is_system=False)
    db.add(cat)
    db.commit()
    db.refresh(cat)
    return cat


@router.put("/categories/{cat_id}", response_model=CategoryResponse)
def update_category(cat_id: int, body: CategoryUpdate, db: Session = Depends(get_db)):
    cat = db.query(Category).filter(Category.id == cat_id).first()
    if not cat:
        raise HTTPException(404, "Category not found")
    for k, v in body.model_dump(exclude_unset=True).items():
        setattr(cat, k, v)
    db.commit()
    db.refresh(cat)
    return cat


@router.delete("/categories/{cat_id}", status_code=204)
def delete_category(cat_id: int, db: Session = Depends(get_db)):
    cat = db.query(Category).filter(Category.id == cat_id).first()
    if not cat:
        raise HTTPException(404, "Category not found")
    if cat.is_system:
        raise HTTPException(400, "Cannot delete system category")
    db.delete(cat)
    db.commit()
```

- [ ] **Step 3: 注册路由到 main.py**

在 `backend/app/main.py` 中添加 import 和注册:

```python
# 在文件顶部添加
from app.routers import categories

# 在 health endpoint 之前添加
app.include_router(categories.router, prefix="/api", tags=["categories"])
```

- [ ] **Step 4: 验证端点**

```bash
curl -H "Authorization: Bearer changeme" -X POST http://localhost:8000/api/categories \
  -H "Content-Type: application/json" \
  -d '{"name":"宠物","icon":"🐱","keywords":"[\"猫粮\",\"狗粮\",\"宠物医院\"]"}'
```

Expected: 返回创建的分类 JSON

- [ ] **Step 5: Commit**

```bash
git add backend/app/routers/
git commit -m "feat: categories CRUD routes"
```

---

### Task 5: Transactions 路由

**Files:**
- Create: `backend/app/routers/transactions.py`

- [ ] **Step 1: 创建 `backend/app/routers/transactions.py`**

```python
from datetime import datetime

from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy.orm import Session

from app.auth import verify_token
from app.database import get_db
from app.models import Transaction, Category
from app.schemas import TransactionCreate, TransactionUpdate, TransactionResponse
router = APIRouter(dependencies=[Depends(verify_token)])


@router.post("/transactions", response_model=TransactionResponse, status_code=201)
def create_transaction(body: TransactionCreate, db: Session = Depends(get_db)):
    data = body.model_dump()
    cat_id = data.get("category_id")

    if cat_id is None and body.merchant and body.type == "expense":
        try:
            from app.services.classifier import classify_transaction
            cat_id = classify_transaction(db, body.merchant, body.amount)
        except ImportError:
            pass

    data["category_id"] = cat_id

    txn = Transaction(**data)
    db.add(txn)
    db.commit()
    db.refresh(txn)
    return _enrich(txn, db)


@router.get("/transactions", response_model=dict)
def list_transactions(
    page: int = Query(1, ge=1),
    size: int = Query(20, ge=1, le=100),
    month: str | None = None,
    category_id: int | None = None,
    db: Session = Depends(get_db),
):
    q = db.query(Transaction)
    if month:
        q = q.filter(Transaction.transaction_time.like(f"{month}%"))
    if category_id:
        q = q.filter(Transaction.category_id == category_id)

    total = q.count()
    items = (
        q.order_by(Transaction.transaction_time.desc())
        .offset((page - 1) * size)
        .limit(size)
        .all()
    )
    return {
        "items": [_enrich(t, db) for t in items],
        "total": total,
        "page": page,
        "size": size,
    }


@router.put("/transactions/{txn_id}", response_model=TransactionResponse)
def update_transaction(txn_id: int, body: TransactionUpdate, db: Session = Depends(get_db)):
    txn = db.query(Transaction).filter(Transaction.id == txn_id).first()
    if not txn:
        raise HTTPException(404, "Transaction not found")

    old_category_id = txn.category_id
    for k, v in body.model_dump(exclude_unset=True).items():
        setattr(txn, k, v)

    # 用户手动改了分类 → 更新规则表
    if body.category_id and body.category_id != old_category_id and txn.merchant:
        try:
            from app.services.classifier import update_merchant_rule
            update_merchant_rule(db, txn.merchant, body.category_id)
        except ImportError:
            pass

    db.commit()
    db.refresh(txn)
    return _enrich(txn, db)


@router.delete("/transactions/{txn_id}", status_code=204)
def delete_transaction(txn_id: int, db: Session = Depends(get_db)):
    txn = db.query(Transaction).filter(Transaction.id == txn_id).first()
    if not txn:
        raise HTTPException(404, "Transaction not found")
    db.delete(txn)
    db.commit()


def _enrich(txn: Transaction, db: Session) -> TransactionResponse:
    """将 ORM 对象转为带分类名的响应"""
    cat_name = None
    if txn.category_id:
        cat = db.query(Category).filter(Category.id == txn.category_id).first()
        if cat:
            cat_name = cat.name
    return TransactionResponse(
        id=txn.id,
        amount=txn.amount,
        merchant=txn.merchant,
        category_id=txn.category_id,
        account_type=txn.account_type,
        type=txn.type,
        transaction_time=txn.transaction_time,
        note=txn.note,
        created_at=txn.created_at,
        category_name=cat_name,
    )
```

- [ ] **Step 2: 注册路由到 main.py**

在 `backend/app/main.py` 中添加:

```python
from app.routers import transactions
app.include_router(transactions.router, prefix="/api", tags=["transactions"])
```

- [ ] **Step 3: 验证端点**

```bash
# 创建交易（不带分类，应自动分类）
curl -H "Authorization: Bearer changeme" -X POST http://localhost:8000/api/transactions \
  -H "Content-Type: application/json" \
  -d '{"amount":35.5,"merchant":"美团外卖","account_type":"wechat","transaction_time":"2026-05-21T12:30:00"}'

# 列表
curl -H "Authorization: Bearer changeme" "http://localhost:8000/api/transactions?page=1&month=2026-05"
```

Expected: 创建成功，返回带 category_name 的响应（若分类器已实现则会自动归类）

- [ ] **Step 4: Commit**

```bash
git add backend/app/routers/transactions.py backend/app/main.py
git commit -m "feat: transactions CRUD with auto-classification"
```

---

### Task 6: Budgets 路由

**Files:**
- Create: `backend/app/routers/budgets.py`

- [ ] **Step 1: 创建 `backend/app/routers/budgets.py`**

```python
from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session
from sqlalchemy import func

from app.auth import verify_token
from app.database import get_db
from app.models import Budget, Transaction, Category
from app.schemas import BudgetCreate, BudgetResponse

router = APIRouter(dependencies=[Depends(verify_token)])


@router.post("/budgets", response_model=BudgetResponse, status_code=201)
def create_budget(body: BudgetCreate, db: Session = Depends(get_db)):
    existing = (
        db.query(Budget)
        .filter(Budget.category_id == body.category_id, Budget.month == body.month)
        .first()
    )
    if existing:
        existing.amount = body.amount
        db.commit()
        db.refresh(existing)
        return _enrich_budget(existing, db)

    b = Budget(**body.model_dump())
    db.add(b)
    db.commit()
    db.refresh(b)
    return _enrich_budget(b, db)


@router.get("/budgets", response_model=list[BudgetResponse])
def list_budgets(month: str = Query(...), db: Session = Depends(get_db)):
    budgets = db.query(Budget).filter(Budget.month == month).all()
    return [_enrich_budget(b, db) for b in budgets]


def _enrich_budget(b: Budget, db: Session) -> BudgetResponse:
    cat_name = "总预算"
    if b.category_id:
        cat = db.query(Category).filter(Category.id == b.category_id).first()
        cat_name = cat.name if cat else "未知"

    month_start = b.month + "-01"
    q = db.query(func.coalesce(func.sum(Transaction.amount), 0)).filter(
        Transaction.type == "expense",
        Transaction.transaction_time >= month_start,
        Transaction.transaction_time < b.month + "-32",
    )
    if b.category_id:
        q = q.filter(Transaction.category_id == b.category_id)

    spent = q.scalar()

    return BudgetResponse(
        id=b.id,
        category_id=b.category_id,
        amount=b.amount,
        period=b.period,
        month=b.month,
        spent=spent,
        category_name=cat_name,
    )
```

- [ ] **Step 2: 注册路由到 main.py**

在 `backend/app/main.py` 中添加:

```python
from app.routers import budgets
app.include_router(budgets.router, prefix="/api", tags=["budgets"])
```

- [ ] **Step 3: 验证端点**

```bash
curl -H "Authorization: Bearer changeme" -X POST http://localhost:8000/api/budgets \
  -H "Content-Type: application/json" \
  -d '{"amount":3000,"period":"monthly","month":"2026-05"}'
curl -H "Authorization: Bearer changeme" "http://localhost:8000/api/budgets?month=2026-05"
```

Expected: 返回预算列表

- [ ] **Step 4: Commit**

```bash
git add backend/app/routers/budgets.py backend/app/main.py
git commit -m "feat: budgets create and list with spent calculation"
```

---

### Task 7: Analysis 路由

**Files:**
- Create: `backend/app/routers/analysis.py`

- [ ] **Step 1: 创建 `backend/app/routers/analysis.py`**

```python
from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session
from sqlalchemy import func

from app.auth import verify_token
from app.database import get_db
from app.models import Transaction, Category, Budget
from app.schemas import SummaryResponse, CategoryBreakdown, TrendDataPoint, BudgetStatus

router = APIRouter(dependencies=[Depends(verify_token)])


@router.get("/analysis/summary", response_model=SummaryResponse)
def summary(month: str = Query(...), db: Session = Depends(get_db)):
    exp = (
        db.query(func.coalesce(func.sum(Transaction.amount), 0))
        .filter(Transaction.type == "expense", Transaction.transaction_time.like(f"{month}%"))
        .scalar()
    )
    inc = (
        db.query(func.coalesce(func.sum(Transaction.amount), 0))
        .filter(Transaction.type == "income", Transaction.transaction_time.like(f"{month}%"))
        .scalar()
    )
    cnt = (
        db.query(func.count(Transaction.id))
        .filter(Transaction.transaction_time.like(f"{month}%"))
        .scalar()
    )
    return SummaryResponse(total_expense=exp, total_income=inc, transaction_count=cnt)


@router.get("/analysis/category", response_model=list[CategoryBreakdown])
def category_breakdown(month: str = Query(...), db: Session = Depends(get_db)):
    rows = (
        db.query(
            Transaction.category_id,
            func.sum(Transaction.amount).label("total"),
        )
        .filter(Transaction.type == "expense", Transaction.transaction_time.like(f"{month}%"))
        .group_by(Transaction.category_id)
        .all()
    )
    total = sum(r.total for r in rows) or 1
    result = []
    for r in rows:
        cat = db.query(Category).filter(Category.id == r.category_id).first()
        result.append(CategoryBreakdown(
            category_id=r.category_id or 0,
            category_name=cat.name if cat else "未分类",
            amount=r.total,
            percentage=round(r.total / total * 100, 1),
        ))
    result.sort(key=lambda x: x.amount, reverse=True)
    return result


@router.get("/analysis/trend", response_model=list[TrendDataPoint])
def trend(months: int = Query(6, ge=1, le=24), db: Session = Depends(get_db)):
    result = []
    for i in range(months - 1, -1, -1):
        m = _month_offset(i)
        exp = (
            db.query(func.coalesce(func.sum(Transaction.amount), 0))
            .filter(Transaction.type == "expense", Transaction.transaction_time.like(f"{m}%"))
            .scalar()
        )
        inc = (
            db.query(func.coalesce(func.sum(Transaction.amount), 0))
            .filter(Transaction.type == "income", Transaction.transaction_time.like(f"{m}%"))
            .scalar()
        )
        result.append(TrendDataPoint(month=m, expense=exp, income=inc))
    return result


@router.get("/analysis/budget-status", response_model=list[BudgetStatus])
def budget_status(month: str = Query(...), db: Session = Depends(get_db)):
    budgets = db.query(Budget).filter(Budget.month == month).all()
    result = []
    for b in budgets:
        q = db.query(func.coalesce(func.sum(Transaction.amount), 0)).filter(
            Transaction.type == "expense",
            Transaction.transaction_time.like(f"{month}%"),
        )
        if b.category_id:
            q = q.filter(Transaction.category_id == b.category_id)
        spent = q.scalar()

        cat_name = "总预算"
        if b.category_id:
            cat = db.query(Category).filter(Category.id == b.category_id).first()
            cat_name = cat.name if cat else "未知"

        result.append(BudgetStatus(
            budget_id=b.id,
            category_name=cat_name,
            budget_amount=b.amount,
            spent=spent,
            remaining=b.amount - spent,
            percentage=round(spent / b.amount * 100, 1) if b.amount else 0,
        ))
    return result


def _month_offset(offset: int) -> str:
    from datetime import datetime, timedelta
    d = datetime.now().replace(day=1) - timedelta(days=offset * 31)
    return d.strftime("%Y-%m")
```

- [ ] **Step 2: 注册路由到 main.py**

在 `backend/app/main.py` 中添加:

```python
from app.routers import analysis
app.include_router(analysis.router, prefix="/api", tags=["analysis"])
```

- [ ] **Step 3: 验证**

```bash
curl -H "Authorization: Bearer changeme" "http://localhost:8000/api/analysis/summary?month=2026-05"
curl -H "Authorization: Bearer changeme" "http://localhost:8000/api/analysis/category?month=2026-05"
curl -H "Authorization: Bearer changeme" "http://localhost:8000/api/analysis/trend?months=6"
```

Expected: 返回空数据或已有数据

- [ ] **Step 4: Commit**

```bash
git add backend/app/routers/analysis.py backend/app/main.py
git commit -m "feat: analysis routes — summary, category breakdown, trend, budget status"
```

---

### Task 8: AI 分类器

**Files:**
- Create: `backend/app/services/__init__.py`
- Create: `backend/app/services/classifier.py`

- [ ] **Step 1: 创建 `backend/app/services/__init__.py`** — 空文件

- [ ] **Step 2: 创建 `backend/app/services/classifier.py`**

```python
import json
import httpx
from sqlalchemy.orm import Session

from app.models import Category, Transaction
from app.config import settings


def classify_transaction(db: Session, merchant: str, amount: float) -> int | None:
    """返回 category_id 或 None"""

    # 优先级 1: 关键词匹配
    categories = db.query(Category).all()
    for cat in categories:
        keywords = _parse_keywords(cat.keywords)
        for kw in keywords:
            if kw and kw in merchant:
                return cat.id

    # 优先级 2: 历史记忆
    prev = (
        db.query(Transaction)
        .filter(Transaction.merchant == merchant, Transaction.category_id.isnot(None))
        .order_by(Transaction.created_at.desc())
        .first()
    )
    if prev:
        return prev.category_id

    # 优先级 3: LLM 兜底
    if settings.deepseek_api_key:
        return _llm_classify(merchant, categories)

    return None


def update_merchant_rule(db: Session, merchant: str, category_id: int):
    """用户手动改分类 → 把商户关键词加入对应分类"""
    cat = db.query(Category).filter(Category.id == category_id).first()
    if not cat:
        return
    keywords = _parse_keywords(cat.keywords)
    if merchant not in keywords:
        keywords.append(merchant)
        cat.keywords = json.dumps(keywords, ensure_ascii=False)
        db.commit()


def _parse_keywords(raw: str) -> list[str]:
    try:
        return json.loads(raw)
    except (json.JSONDecodeError, TypeError):
        return []


def _llm_classify(merchant: str, categories: list[Category]) -> int | None:
    cat_list = "\n".join(
        f"- {c.id}: {c.name} ({', '.join(_parse_keywords(c.keywords)[:5])})"
        for c in categories
    )
    prompt = (
        f"你是一个记账分类助手。请根据商户名称判断支出类别。\n\n"
        f"可用类别：\n{cat_list}\n\n"
        f"商户名：{merchant}\n"
        f"请只回复类别ID数字，不要回复其他内容。"
    )

    try:
        resp = httpx.post(
            f"{settings.deepseek_base_url}/v1/chat/completions",
            headers={"Authorization": f"Bearer {settings.deepseek_api_key}"},
            json={
                "model": "deepseek-chat",
                "messages": [{"role": "user", "content": prompt}],
                "max_tokens": 5,
                "temperature": 0,
            },
            timeout=10,
        )
        data = resp.json()
        content = data["choices"][0]["message"]["content"].strip()
        cat_id = int(content)
        # 验证 ID 有效
        if any(c.id == cat_id for c in categories):
            return cat_id
    except Exception:
        pass

    return None
```

- [ ] **Step 3: 单元测试**

Run: `cd backend && python -c "from app.services.classifier import classify_transaction; print('import OK')"`

- [ ] **Step 4: Commit**

```bash
git add backend/app/services/
git commit -m "feat: AI classifier — keyword match + history + LLM fallback"
```

---

### Task 9: Backend Dockerfile + docker-compose

**Files:**
- Create: `backend/Dockerfile`
- Create: `docker-compose.yml`
- Create: `.env.example`

- [ ] **Step 1: 创建 `backend/Dockerfile`**

```dockerfile
FROM python:3.12-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

RUN mkdir -p /app/data
VOLUME ["/app/data"]

EXPOSE 8000

CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
```

- [ ] **Step 2: 创建 `.env.example`**

```env
TOKEN=your-random-token-here
DB_PATH=data/bookkeeping.db
DEEPSEEK_API_KEY=sk-your-key-here
```

- [ ] **Step 3: 创建 `docker-compose.yml`**

```yaml
version: "3.8"

services:
  backend:
    build: ./backend
    ports:
      - "8000:8000"
    volumes:
      - ./data:/app/data
    environment:
      - TOKEN=my-secret-token-2026
      - DEEPSEEK_API_KEY=${DEEPSEEK_API_KEY:-}
    restart: unless-stopped

  web:
    build: ./web
    ports:
      - "80:80"
    depends_on:
      - backend
    restart: unless-stopped
```

- [ ] **Step 4: 验证构建**

```bash
cd backend && docker build -t bookkeeping-backend .
```

Expected: 镜像构建成功

- [ ] **Step 5: Commit**

```bash
git add backend/Dockerfile docker-compose.yml .env.example
git commit -m "feat: backend Dockerfile and docker-compose setup"
```

---

## Phase 2: Vue 3 Web 前端

### Task 10: Vite 项目骨架 + 路由 + 布局

**Files:**
- Create: `web/package.json`, `web/vite.config.ts`, `web/tsconfig.json`, `web/index.html`
- Create: `web/src/main.ts`, `web/src/App.vue`, `web/src/style.css`
- Create: `web/src/router/index.ts`
- Create: `web/src/components/AppLayout.vue`

- [ ] **Step 1: 初始化 Vue 3 项目**

```bash
cd web
```

在 `web/package.json` 中填入：

```json
{
  "name": "bookkeeping-web",
  "private": true,
  "version": "1.0.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vue-tsc && vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "axios": "^1.7.9",
    "echarts": "^5.5.1",
    "pinia": "^2.3.0",
    "vue": "^3.5.13",
    "vue-router": "^4.5.0"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.2.1",
    "typescript": "~5.6.3",
    "vite": "^6.0.5",
    "vue-tsc": "^2.2.0"
  }
}
```

Run: `npm install`

- [ ] **Step 2: 创建 `web/vite.config.ts`**

```typescript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8000',
    },
  },
})
```

- [ ] **Step 3: 创建 `web/tsconfig.json`**

```json
{
  "compilerOptions": {
    "target": "ES2020",
    "module": "ESNext",
    "moduleResolution": "bundler",
    "strict": true,
    "jsx": "preserve",
    "resolveJsonModule": true,
    "isolatedModules": true,
    "esModuleInterop": true,
    "lib": ["ES2020", "DOM", "DOM.Iterable"],
    "skipLibCheck": true,
    "noEmit": true,
    "paths": { "@/*": ["./src/*"] }
  },
  "include": ["src/**/*.ts", "src/**/*.vue"]
}
```

- [ ] **Step 4: 创建 `web/index.html`**

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>记账分析</title>
</head>
<body>
  <div id="app"></div>
  <script type="module" src="/src/main.ts"></script>
</body>
</html>
```

- [ ] **Step 5: 创建 `web/src/main.ts`**

```typescript
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import './style.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')
```

- [ ] **Step 6: 创建 `web/src/App.vue`**

```vue
<template>
  <router-view />
</template>
```

- [ ] **Step 7: 创建 `web/src/style.css`**

```css
* { margin: 0; padding: 0; box-sizing: border-box; }
body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: #f5f6fa; color: #2d3436; }
```

- [ ] **Step 8: 创建 `web/src/router/index.ts`**

```typescript
import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/Login.vue'),
    },
    {
      path: '/',
      component: () => import('@/components/AppLayout.vue'),
      children: [
        { path: '', name: 'Dashboard', component: () => import('@/views/Dashboard.vue') },
        { path: 'transactions', name: 'Transactions', component: () => import('@/views/Transactions.vue') },
        { path: 'analysis', name: 'Analysis', component: () => import('@/views/Analysis.vue') },
        { path: 'budget', name: 'Budget', component: () => import('@/views/Budget.vue') },
        { path: 'categories', name: 'Categories', component: () => import('@/views/Categories.vue') },
      ],
    },
  ],
})

export default router
```

- [ ] **Step 9: 创建 `web/src/components/AppLayout.vue`**

```vue
<template>
  <div class="layout">
    <aside class="sidebar">
      <h2 class="logo">💰 记账</h2>
      <nav>
        <router-link to="/">📊 仪表盘</router-link>
        <router-link to="/transactions">📋 交易记录</router-link>
        <router-link to="/analysis">📈 趋势分析</router-link>
        <router-link to="/budget">🎯 预算管理</router-link>
        <router-link to="/categories">🏷️ 分类管理</router-link>
      </nav>
    </aside>
    <main class="content">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.layout { display: flex; min-height: 100vh; }
.sidebar {
  width: 220px; background: #2d3436; color: #fff; padding: 24px 0;
  display: flex; flex-direction: column;
}
.logo { padding: 0 20px 24px; font-size: 20px; }
nav a {
  display: block; padding: 12px 20px; color: #b2bec3; text-decoration: none;
  font-size: 15px; transition: 0.2s;
}
nav a:hover, nav a.router-link-active { color: #fff; background: rgba(255,255,255,0.1); }
.content { flex: 1; padding: 24px; overflow-y: auto; }
@media (max-width: 768px) {
  .layout { flex-direction: column; }
  .sidebar { width: 100%; flex-direction: row; overflow-x: auto; padding: 12px; }
  .sidebar nav { display: flex; }
  .logo { padding: 0 12px 0 0; font-size: 16px; }
  nav a { padding: 8px 12px; white-space: nowrap; }
}
</style>
```

- [ ] **Step 10: 验证启动**

```bash
cd web && npm run dev
```

Expected: 访问 `http://localhost:5173` 看到空白的仪表盘（布局正常渲染，但仪表盘页面未创建）

- [ ] **Step 11: Commit**

```bash
git add web/
git commit -m "feat: Vue 3 project scaffold with router and layout"
```

---

### Task 11: API Client + Auth Store + Login 页

**Files:**
- Create: `web/src/stores/auth.ts`
- Create: `web/src/api/client.ts`
- Create: `web/src/views/Login.vue`

- [ ] **Step 1: 创建 `web/src/stores/auth.ts`**

```typescript
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')

  const isLoggedIn = computed(() => !!token.value)

  function login(t: string) {
    token.value = t
    localStorage.setItem('token', t)
  }

  function logout() {
    token.value = ''
    localStorage.removeItem('token')
  }

  return { token, isLoggedIn, login, logout }
})
```

- [ ] **Step 2: 创建 `web/src/api/client.ts`**

```typescript
import axios from 'axios'
import { useAuthStore } from '@/stores/auth'

const client = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

client.interceptors.request.use((config) => {
  const auth = useAuthStore()
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`
  }
  return config
})

client.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      useAuthStore().logout()
      window.location.href = '/login'
    }
    return Promise.reject(err)
  },
)

export default client
```

- [ ] **Step 3: 创建 `web/src/views/Login.vue`**

```vue
<template>
  <div class="login-page">
    <form class="login-card" @submit.prevent="doLogin">
      <h1>💰 智能记账</h1>
      <p>输入访问 Token 登录</p>
      <input v-model="inputToken" type="password" placeholder="Token" />
      <button type="submit">登录</button>
      <p v-if="error" class="err">{{ error }}</p>
    </form>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import client from '@/api/client'

const router = useRouter()
const auth = useAuthStore()
const inputToken = ref('')
const error = ref('')

async function doLogin() {
  error.value = ''
  try {
    await client.get('/health', { headers: { Authorization: `Bearer ${inputToken.value}` } })
    auth.login(inputToken.value)
    router.replace('/')
  } catch {
    error.value = 'Token 无效或网络不通'
  }
}
</script>

<style scoped>
.login-page { display: flex; align-items: center; justify-content: center; min-height: 100vh; background: #f5f6fa; }
.login-card { background: #fff; padding: 40px; border-radius: 12px; box-shadow: 0 4px 20px rgba(0,0,0,0.08); width: 360px; text-align: center; }
.login-card h1 { margin-bottom: 8px; }
.login-card p { color: #636e72; font-size: 14px; margin-bottom: 20px; }
input { width: 100%; padding: 12px; border: 1px solid #ddd; border-radius: 8px; font-size: 14px; margin-bottom: 16px; }
button { width: 100%; padding: 12px; background: #0984e3; color: #fff; border: none; border-radius: 8px; font-size: 15px; cursor: pointer; }
button:hover { background: #0770c2; }
.err { color: #d63031; margin-top: 12px; }
</style>
```

- [ ] **Step 4: 更新 `web/src/router/index.ts`** 添加路由守卫

```typescript
import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'Login', component: () => import('@/views/Login.vue') },
    {
      path: '/',
      component: () => import('@/components/AppLayout.vue'),
      children: [
        { path: '', name: 'Dashboard', component: () => import('@/views/Dashboard.vue') },
        { path: 'transactions', name: 'Transactions', component: () => import('@/views/Transactions.vue') },
        { path: 'analysis', name: 'Analysis', component: () => import('@/views/Analysis.vue') },
        { path: 'budget', name: 'Budget', component: () => import('@/views/Budget.vue') },
        { path: 'categories', name: 'Categories', component: () => import('@/views/Categories.vue') },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.name !== 'Login' && !auth.isLoggedIn) return { name: 'Login' }
  if (to.name === 'Login' && auth.isLoggedIn) return { name: 'Dashboard' }
})

export default router
```

- [ ] **Step 5: 验证**

Run: `npm run dev`，访问 `http://localhost:5173`

Expected: 自动跳转到 `/login`，输入 `changeme` 后进入仪表盘（空白页面）

- [ ] **Step 6: Commit**

```bash
git add web/src/stores/ web/src/api/ web/src/views/Login.vue web/src/router/
git commit -m "feat: auth store, API client with token interceptor, login page"
```

---

### Task 12: API 模块 + Dashboard 页面

**Files:**
- Create: `web/src/api/transactions.ts`, `web/src/api/categories.ts`, `web/src/api/budgets.ts`, `web/src/api/analysis.ts`
- Create: `web/src/components/AmountCard.vue`, `web/src/components/PieChart.vue`
- Create: `web/src/views/Dashboard.vue`

- [ ] **Step 1: 创建四个 API 模块**

`web/src/api/transactions.ts`:
```typescript
import client from './client'

export function fetchTransactions(params: Record<string, any>) {
  return client.get('/transactions', { params })
}
export function createTransaction(data: any) {
  return client.post('/transactions', data)
}
export function updateTransaction(id: number, data: any) {
  return client.put(`/transactions/${id}`, data)
}
export function deleteTransaction(id: number) {
  return client.delete(`/transactions/${id}`)
}
```

`web/src/api/categories.ts`:
```typescript
import client from './client'

export function fetchCategories() {
  return client.get('/categories')
}
export function createCategory(data: any) {
  return client.post('/categories', data)
}
export function updateCategory(id: number, data: any) {
  return client.put(`/categories/${id}`, data)
}
export function deleteCategory(id: number) {
  return client.delete(`/categories/${id}`)
}
```

`web/src/api/budgets.ts`:
```typescript
import client from './client'

export function fetchBudgets(month: string) {
  return client.get('/budgets', { params: { month } })
}
export function createBudget(data: any) {
  return client.post('/budgets', data)
}
```

`web/src/api/analysis.ts`:
```typescript
import client from './client'

export function fetchSummary(month: string) {
  return client.get('/analysis/summary', { params: { month } })
}
export function fetchCategoryBreakdown(month: string) {
  return client.get('/analysis/category', { params: { month } })
}
export function fetchTrend(months: number = 6) {
  return client.get('/analysis/trend', { params: { months } })
}
export function fetchBudgetStatus(month: string) {
  return client.get('/analysis/budget-status', { params: { month } })
}
```

- [ ] **Step 2: 创建 `web/src/components/AmountCard.vue`**

```vue
<template>
  <div class="card" :style="{ borderTopColor: color }">
    <div class="label">{{ label }}</div>
    <div class="amount"><span class="symbol">¥</span>{{ formatted }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ label: string; amount: number; color: string }>()

const formatted = computed(() => props.amount.toLocaleString('zh-CN', { minimumFractionDigits: 2 }))
</script>

<style scoped>
.card { background: #fff; border-radius: 12px; padding: 20px 24px; border-top: 4px solid; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.label { font-size: 14px; color: #636e72; margin-bottom: 8px; }
.amount { font-size: 28px; font-weight: 700; }
.symbol { font-size: 18px; margin-right: 2px; }
</style>
```

- [ ] **Step 3: 创建 `web/src/components/PieChart.vue`**

```vue
<template>
  <div ref="chartRef" class="chart"></div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps<{ data: { name: string; value: number }[] }>()
const chartRef = ref<HTMLElement | null>(null)

function render() {
  if (!chartRef.value) return
  const chart = echarts.init(chartRef.value)
  chart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: ¥{c} ({d}%)' },
    series: [{
      type: 'pie', radius: ['45%', '75%'], center: ['50%', '50%'],
      data: props.data,
      label: { formatter: '{b}\n{d}%' },
      emphasis: { itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0,0,0,0.2)' } },
    }],
  })
}

onMounted(render)
watch(() => props.data, render, { deep: true })
</script>

<style scoped>
.chart { width: 100%; height: 350px; }
</style>
```

- [ ] **Step 4: 创建 `web/src/views/Dashboard.vue`**

```vue
<template>
  <div>
    <div class="header">
      <h1>仪表盘</h1>
      <input type="month" v-model="month" @change="load" />
    </div>
    <div class="cards">
      <AmountCard label="本月支出" :amount="summary.total_expense" color="#e17055" />
      <AmountCard label="本月收入" :amount="summary.total_income" color="#00b894" />
      <AmountCard label="交易笔数" :amount="summary.transaction_count" color="#0984e3" />
    </div>
    <div class="grid">
      <div class="panel">
        <h3>分类占比</h3>
        <PieChart v-if="pieData.length" :data="pieData" />
        <p v-else class="empty">暂无数据</p>
      </div>
      <div class="panel">
        <h3>最近交易</h3>
        <table v-if="recent.length">
          <tr v-for="t in recent" :key="t.id">
            <td>{{ t.merchant || '-' }}</td>
            <td :class="{ income: t.type === 'income' }">
              {{ t.type === 'income' ? '+' : '-' }}¥{{ t.amount.toFixed(2) }}
            </td>
            <td class="cat">{{ t.category_name || '未分类' }}</td>
            <td class="time">{{ fmtDate(t.transaction_time) }}</td>
          </tr>
        </table>
        <p v-else class="empty">暂无交易</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { fetchSummary, fetchCategoryBreakdown } from '@/api/analysis'
import { fetchTransactions } from '@/api/transactions'
import AmountCard from '@/components/AmountCard.vue'
import PieChart from '@/components/PieChart.vue'

const now = new Date()
const month = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
const summary = reactive({ total_expense: 0, total_income: 0, transaction_count: 0 })
const pieData = ref<{ name: string; value: number }[]>([])
const recent = ref<any[]>([])

function fmtDate(d: string) {
  if (!d) return ''
  return d.slice(0, 10)
}

async function load() {
  const [s, c, t] = await Promise.all([
    fetchSummary(month.value),
    fetchCategoryBreakdown(month.value),
    fetchTransactions({ page: 1, size: 5, month: month.value }),
  ])
  Object.assign(summary, s.data)
  pieData.value = c.data.map((x: any) => ({ name: x.category_name, value: x.amount }))
  recent.value = t.data.items
}

onMounted(load)
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.header h1 { font-size: 24px; }
.header input { padding: 6px 12px; border: 1px solid #ddd; border-radius: 6px; }
.cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-bottom: 24px; }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; }
.panel { background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.panel h3 { margin-bottom: 16px; font-size: 16px; }
table { width: 100%; border-collapse: collapse; }
td { padding: 8px 4px; border-bottom: 1px solid #f0f0f0; font-size: 14px; }
.income { color: #00b894; font-weight: 600; }
.cat { color: #636e72; }
.time { color: #b2bec3; font-size: 13px; }
.empty { color: #b2bec3; text-align: center; padding: 40px 0; }
@media (max-width: 768px) {
  .cards { grid-template-columns: 1fr; }
  .grid { grid-template-columns: 1fr; }
}
</style>
```

- [ ] **Step 5: 验证**

Run: `npm run dev`，访问仪表盘，选择月份查看数据

- [ ] **Step 6: Commit**

```bash
git add web/src/api/ web/src/components/AmountCard.vue web/src/components/PieChart.vue web/src/views/Dashboard.vue
git commit -m "feat: API modules, amount card, pie chart, and dashboard page"
```

---

### Task 13: Transactions 页面

**Files:**
- Create: `web/src/components/TransactionForm.vue`
- Create: `web/src/views/Transactions.vue`

- [ ] **Step 1: 创建 `web/src/components/TransactionForm.vue`**

```vue
<template>
  <div class="overlay" @click.self="$emit('close')">
    <div class="modal">
      <h3>{{ isEdit ? '编辑交易' : '新增交易' }}</h3>
      <form @submit.prevent="submit">
        <div class="row">
          <label>金额</label>
          <input v-model.number="form.amount" type="number" step="0.01" required />
        </div>
        <div class="row">
          <label>商户</label>
          <input v-model="form.merchant" type="text" />
        </div>
        <div class="row">
          <label>类型</label>
          <select v-model="form.type">
            <option value="expense">支出</option>
            <option value="income">收入</option>
          </select>
        </div>
        <div class="row">
          <label>账户</label>
          <select v-model="form.account_type">
            <option value="wechat">微信</option>
            <option value="alipay">支付宝</option>
            <option value="bank_card">银行卡</option>
            <option value="cash">现金</option>
          </select>
        </div>
        <div class="row">
          <label>分类</label>
          <select v-model="form.category_id">
            <option :value="null">自动</option>
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.icon }} {{ c.name }}</option>
          </select>
        </div>
        <div class="row">
          <label>时间</label>
          <input v-model="form.transaction_time" type="datetime-local" required />
        </div>
        <div class="row">
          <label>备注</label>
          <input v-model="form.note" type="text" />
        </div>
        <div class="actions">
          <button type="button" class="btn-cancel" @click="$emit('close')">取消</button>
          <button type="submit" class="btn-save">{{ isEdit ? '保存' : '创建' }}</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'

const props = defineProps<{
  categories: any[]
  initial?: any
}>()

const emit = defineEmits<{ close: []; save: [data: any] }>()

const isEdit = !!props.initial

const form = reactive({
  amount: props.initial?.amount ?? 0,
  merchant: props.initial?.merchant ?? '',
  type: props.initial?.type ?? 'expense',
  account_type: props.initial?.account_type ?? 'wechat',
  category_id: props.initial?.category_id ?? null,
  transaction_time: props.initial?.transaction_time?.slice(0, 16) ?? new Date().toISOString().slice(0, 16),
  note: props.initial?.note ?? '',
})

function submit() {
  emit('save', { ...form })
}
</script>

<style scoped>
.overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.modal { background: #fff; border-radius: 12px; padding: 24px; width: 420px; max-height: 90vh; overflow-y: auto; }
h3 { margin-bottom: 16px; }
.row { margin-bottom: 12px; }
.row label { display: block; font-size: 13px; color: #636e72; margin-bottom: 4px; }
.row input, .row select { width: 100%; padding: 8px 12px; border: 1px solid #ddd; border-radius: 6px; font-size: 14px; }
.actions { display: flex; gap: 8px; justify-content: flex-end; margin-top: 16px; }
.btn-cancel { padding: 8px 16px; background: #dfe6e9; border: none; border-radius: 6px; cursor: pointer; }
.btn-save { padding: 8px 16px; background: #0984e3; color: #fff; border: none; border-radius: 6px; cursor: pointer; }
</style>
```

- [ ] **Step 2: 创建 `web/src/views/Transactions.vue`**

```vue
<template>
  <div>
    <div class="header">
      <h1>交易记录</h1>
      <button class="btn-add" @click="openForm()">+ 新增</button>
    </div>
    <div class="filters">
      <input type="month" v-model="month" @change="load" />
      <select v-model="catFilter" @change="load">
        <option value="">全部分类</option>
        <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
      </select>
      <input v-model="searchText" placeholder="搜索商户..." @input="onSearch" />
    </div>
    <table>
      <thead>
        <tr>
          <th>时间</th><th>商户</th><th>金额</th><th>分类</th><th>账户</th><th>备注</th><th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="t in items" :key="t.id">
          <td>{{ fmtDate(t.transaction_time) }}</td>
          <td>{{ t.merchant || '-' }}</td>
          <td :class="{ income: t.type === 'income' }">
            {{ t.type === 'income' ? '+' : '-' }}¥{{ t.amount.toFixed(2) }}
          </td>
          <td>{{ t.category_name || '未分类' }}</td>
          <td>{{ acctLabel(t.account_type) }}</td>
          <td>{{ t.note }}</td>
          <td class="ops">
            <button @click="openForm(t)">✏️</button>
            <button @click="doDelete(t.id)">🗑️</button>
          </td>
        </tr>
      </tbody>
    </table>
    <div class="pager">
      <button :disabled="page <= 1" @click="page--; load()">上一页</button>
      <span>第 {{ page }} 页 / 共 {{ totalPages }} 页</span>
      <button :disabled="page >= totalPages" @click="page++; load()">下一页</button>
    </div>
    <TransactionForm v-if="showForm" :categories="categories" :initial="editItem" @close="showForm = false" @save="doSave" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fetchTransactions, createTransaction, updateTransaction, deleteTransaction } from '@/api/transactions'
import { fetchCategories } from '@/api/categories'
import TransactionForm from '@/components/TransactionForm.vue'

const now = new Date()
const month = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
const catFilter = ref('')
const searchText = ref('')
const items = ref<any[]>([])
const categories = ref<any[]>([])
const page = ref(1)
const total = ref(0)
const totalPages = ref(1)
const showForm = ref(false)
const editItem = ref<any>(null)
let searchTimer: ReturnType<typeof setTimeout> | null = null

const acctLabels: Record<string, string> = { wechat: '微信', alipay: '支付宝', bank_card: '银行卡', cash: '现金' }

function acctLabel(k: string) { return acctLabels[k] || k }

function fmtDate(d: string) {
  if (!d) return ''
  return d.slice(0, 10)
}

async function load() {
  const params: any = { page: page.value, size: 20, month: month.value }
  if (catFilter.value) params.category_id = catFilter.value
  const res = await fetchTransactions(params)
  items.value = res.data.items
  total.value = res.data.total
  totalPages.value = Math.ceil(total.value / 20) || 1
}

function onSearch() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(load, 300)
}

function openForm(item?: any) {
  editItem.value = item || null
  showForm.value = true
}

async function doSave(data: any) {
  if (editItem.value) {
    await updateTransaction(editItem.value.id, data)
  } else {
    await createTransaction(data)
  }
  showForm.value = false
  load()
}

async function doDelete(id: number) {
  if (!confirm('确认删除？')) return
  await deleteTransaction(id)
  load()
}

onMounted(async () => {
  const res = await fetchCategories()
  categories.value = res.data
  load()
})
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.btn-add { padding: 8px 20px; background: #0984e3; color: #fff; border: none; border-radius: 8px; cursor: pointer; font-size: 14px; }
.filters { display: flex; gap: 8px; margin-bottom: 16px; }
.filters input, .filters select { padding: 6px 12px; border: 1px solid #ddd; border-radius: 6px; font-size: 14px; }
table { width: 100%; background: #fff; border-radius: 12px; overflow: hidden; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
th, td { padding: 10px 12px; text-align: left; border-bottom: 1px solid #f0f0f0; font-size: 14px; }
th { background: #f8f9fa; font-weight: 600; }
.income { color: #00b894; font-weight: 600; }
.ops button { background: none; border: none; cursor: pointer; }
.pager { display: flex; align-items: center; justify-content: center; gap: 16px; margin-top: 16px; }
.pager button { padding: 6px 16px; border: 1px solid #ddd; border-radius: 6px; background: #fff; cursor: pointer; }
.pager button:disabled { opacity: 0.4; cursor: default; }
@media (max-width: 768px) {
  table { font-size: 12px; }
  th, td { padding: 6px 4px; }
  .filters { flex-direction: column; }
}
</style>
```

- [ ] **Step 3: 验证**

Run: `npm run dev`，访问 `/transactions`，测试增删改查

- [ ] **Step 4: Commit**

```bash
git add web/src/components/TransactionForm.vue web/src/views/Transactions.vue
git commit -m "feat: transactions page with create, edit, delete, filter, pagination"
```

---

### Task 14: Analysis 页面

**Files:**
- Create: `web/src/components/LineChart.vue`
- Create: `web/src/views/Analysis.vue`

- [ ] **Step 1: 创建 `web/src/components/LineChart.vue`**

```vue
<template>
  <div ref="chartRef" class="chart"></div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps<{
  months: string[]
  expense: number[]
  income: number[]
}>()
const chartRef = ref<HTMLElement | null>(null)

function render() {
  if (!chartRef.value) return
  const chart = echarts.init(chartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['支出', '收入'] },
    xAxis: { type: 'category', data: props.months },
    yAxis: { type: 'value' },
    series: [
      { name: '支出', type: 'line', data: props.expense, smooth: true, lineStyle: { color: '#e17055' }, itemStyle: { color: '#e17055' } },
      { name: '收入', type: 'line', data: props.income, smooth: true, lineStyle: { color: '#00b894' }, itemStyle: { color: '#00b894' } },
    ],
  })
}

onMounted(render)
watch(() => [props.months, props.expense, props.income], render, { deep: true })
</script>

<style scoped>
.chart { width: 100%; height: 350px; }
</style>
```

- [ ] **Step 2: 创建 `web/src/views/Analysis.vue`**

```vue
<template>
  <div>
    <h1 class="title">趋势分析</h1>
    <div class="panel">
      <h3>近 {{ months }} 个月收支趋势</h3>
      <LineChart v-if="trendData.months.length" :months="trendData.months" :expense="trendData.expense" :income="trendData.income" />
      <p v-else class="empty">暂无数据</p>
    </div>
    <div class="panel" style="margin-top: 24px;">
      <h3>{{ month }} 分类支出对比</h3>
      <input type="month" v-model="month" @change="loadCat" style="margin-bottom: 12px; padding: 6px 12px; border: 1px solid #ddd; border-radius: 6px;" />
      <table v-if="catData.length">
        <thead><tr><th>分类</th><th>金额</th><th>占比</th><th></th></tr></thead>
        <tbody>
          <tr v-for="c in catData" :key="c.category_id">
            <td>{{ c.category_name }}</td>
            <td>¥{{ c.amount.toFixed(2) }}</td>
            <td>{{ c.percentage }}%</td>
            <td><div class="bar" :style="{ width: c.percentage + '%' }"></div></td>
          </tr>
        </tbody>
      </table>
      <p v-else class="empty">暂无数据</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { fetchTrend, fetchCategoryBreakdown } from '@/api/analysis'
import LineChart from '@/components/LineChart.vue'

const now = new Date()
const month = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
const months = ref(6)
const trendData = reactive({ months: [] as string[], expense: [] as number[], income: [] as number[] })
const catData = ref<any[]>([])

async function loadTrend() {
  const res = await fetchTrend(months.value)
  trendData.months = res.data.map((x: any) => x.month)
  trendData.expense = res.data.map((x: any) => x.expense)
  trendData.income = res.data.map((x: any) => x.income)
}

async function loadCat() {
  const res = await fetchCategoryBreakdown(month.value)
  catData.value = res.data
}

onMounted(() => { loadTrend(); loadCat() })
</script>

<style scoped>
.title { margin-bottom: 24px; }
.panel { background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
table { width: 100%; border-collapse: collapse; margin-top: 12px; }
th, td { padding: 8px 12px; text-align: left; border-bottom: 1px solid #f0f0f0; font-size: 14px; }
th { background: #f8f9fa; }
.bar { height: 8px; background: #0984e3; border-radius: 4px; min-width: 2px; }
.empty { color: #b2bec3; text-align: center; padding: 40px 0; }
</style>
```

- [ ] **Step 3: Commit**

```bash
git add web/src/components/LineChart.vue web/src/views/Analysis.vue
git commit -m "feat: analysis page with trend line chart and category breakdown"
```

---

### Task 15: Budget 页面

**Files:**
- Create: `web/src/components/BudgetForm.vue`
- Create: `web/src/views/Budget.vue`

- [ ] **Step 1: 创建 `web/src/components/BudgetForm.vue`**

```vue
<template>
  <div class="overlay" @click.self="$emit('close')">
    <div class="modal">
      <h3>设置预算</h3>
      <form @submit.prevent="submit">
        <div class="row">
          <label>月份</label>
          <input v-model="form.month" type="month" required />
        </div>
        <div class="row">
          <label>分类</label>
          <select v-model="form.category_id">
            <option :value="null">总预算</option>
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
          </select>
        </div>
        <div class="row">
          <label>预算金额</label>
          <input v-model.number="form.amount" type="number" step="0.01" required />
        </div>
        <div class="actions">
          <button type="button" class="btn-cancel" @click="$emit('close')">取消</button>
          <button type="submit" class="btn-save">保存</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'

const props = defineProps<{ categories: any[] }>()
const emit = defineEmits<{ close: []; save: [data: any] }>()

const now = new Date()
const form = reactive({
  month: `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`,
  category_id: null as number | null,
  amount: 0,
})

function submit() {
  emit('save', { ...form })
}
</script>

<style scoped>
.overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.modal { background: #fff; border-radius: 12px; padding: 24px; width: 380px; }
h3 { margin-bottom: 16px; }
.row { margin-bottom: 12px; }
.row label { display: block; font-size: 13px; color: #636e72; margin-bottom: 4px; }
.row input, .row select { width: 100%; padding: 8px 12px; border: 1px solid #ddd; border-radius: 6px; font-size: 14px; }
.actions { display: flex; gap: 8px; justify-content: flex-end; margin-top: 16px; }
.btn-cancel { padding: 8px 16px; background: #dfe6e9; border: none; border-radius: 6px; cursor: pointer; }
.btn-save { padding: 8px 16px; background: #0984e3; color: #fff; border: none; border-radius: 6px; cursor: pointer; }
</style>
```

- [ ] **Step 2: 创建 `web/src/views/Budget.vue`**

```vue
<template>
  <div>
    <div class="header">
      <h1>预算管理</h1>
      <button class="btn-add" @click="showForm = true">+ 新增预算</button>
    </div>
    <input type="month" v-model="month" @change="load" style="margin-bottom: 16px; padding: 6px 12px; border: 1px solid #ddd; border-radius: 6px;" />
    <div class="cards">
      <div v-for="b in budgets" :key="b.id" class="budget-card" :class="{ over: b.remaining < 0 }">
        <div class="name">{{ b.category_name }}</div>
        <div class="progress-bar">
          <div class="progress-fill" :style="{ width: Math.min(b.percentage, 100) + '%', background: b.percentage > 100 ? '#d63031' : b.percentage > 80 ? '#fdcb6e' : '#00b894' }"></div>
        </div>
        <div class="nums">
          <span>已花 ¥{{ b.spent.toFixed(2) }}</span>
          <span>预算 ¥{{ b.budget_amount.toFixed(2) }}</span>
        </div>
        <div class="remaining" :class="{ danger: b.remaining < 0 }">
          {{ b.remaining >= 0 ? '剩余 ¥' + b.remaining.toFixed(2) : '超支 ¥' + Math.abs(b.remaining).toFixed(2) }}
        </div>
      </div>
    </div>
    <p v-if="!budgets.length" class="empty">暂无预算，点击上方按钮创建</p>

    <BudgetForm v-if="showForm" :categories="categories" @close="showForm = false" @save="doSave" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fetchBudgets, createBudget } from '@/api/budgets'
import { fetchCategories } from '@/api/categories'
import BudgetForm from '@/components/BudgetForm.vue'

const now = new Date()
const month = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
const budgets = ref<any[]>([])
const categories = ref<any[]>([])
const showForm = ref(false)

async function load() {
  const [b, c] = await Promise.all([
    fetchBudgets(month.value),
    fetchCategories(),
  ])
  budgets.value = b.data
  categories.value = c.data
}

async function doSave(data: any) {
  await createBudget(data)
  showForm.value = false
  load()
}

onMounted(load)
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.btn-add { padding: 8px 20px; background: #0984e3; color: #fff; border: none; border-radius: 8px; cursor: pointer; }
.cards { display: grid; gap: 16px; }
.budget-card { background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.budget-card.over { border: 2px solid #d63031; }
.name { font-weight: 600; margin-bottom: 12px; }
.progress-bar { height: 10px; background: #f0f0f0; border-radius: 5px; overflow: hidden; margin-bottom: 8px; }
.progress-fill { height: 100%; border-radius: 5px; transition: width 0.3s; }
.nums { display: flex; justify-content: space-between; font-size: 13px; color: #636e72; margin-bottom: 4px; }
.remaining { font-size: 15px; font-weight: 600; color: #00b894; }
.remaining.danger { color: #d63031; }
.empty { color: #b2bec3; text-align: center; padding: 40px 0; }
</style>
```

- [ ] **Step 3: Commit**

```bash
git add web/src/components/BudgetForm.vue web/src/views/Budget.vue
git commit -m "feat: budget management page with progress bars and overspend alerts"
```

---

### Task 16: Categories 页面

**Files:**
- Create: `web/src/components/CategoryForm.vue`
- Create: `web/src/views/Categories.vue`

- [ ] **Step 1: 创建 `web/src/components/CategoryForm.vue`**

```vue
<template>
  <div class="overlay" @click.self="$emit('close')">
    <div class="modal">
      <h3>{{ isEdit ? '编辑分类' : '新增分类' }}</h3>
      <form @submit.prevent="submit">
        <div class="row">
          <label>图标</label>
          <input v-model="form.icon" placeholder="📦" maxlength="4" />
        </div>
        <div class="row">
          <label>名称</label>
          <input v-model="form.name" required />
        </div>
        <div class="row">
          <label>关键词 (JSON数组)</label>
          <input v-model="form.keywords" placeholder='["外卖","餐厅","小吃"]' />
        </div>
        <div class="actions">
          <button type="button" class="btn-cancel" @click="$emit('close')">取消</button>
          <button type="submit" class="btn-save">{{ isEdit ? '保存' : '创建' }}</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'

const props = defineProps<{ initial?: any }>()
const emit = defineEmits<{ close: []; save: [data: any] }>()

const isEdit = !!props.initial

const form = reactive({
  icon: props.initial?.icon ?? '📦',
  name: props.initial?.name ?? '',
  keywords: props.initial?.keywords ?? '[]',
  sort_order: props.initial?.sort_order ?? 0,
})

function submit() {
  emit('save', { ...form })
}
</script>

<style scoped>
.overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.modal { background: #fff; border-radius: 12px; padding: 24px; width: 400px; }
h3 { margin-bottom: 16px; }
.row { margin-bottom: 12px; }
.row label { display: block; font-size: 13px; color: #636e72; margin-bottom: 4px; }
.row input { width: 100%; padding: 8px 12px; border: 1px solid #ddd; border-radius: 6px; font-size: 14px; }
.actions { display: flex; gap: 8px; justify-content: flex-end; margin-top: 16px; }
.btn-cancel { padding: 8px 16px; background: #dfe6e9; border: none; border-radius: 6px; cursor: pointer; }
.btn-save { padding: 8px 16px; background: #0984e3; color: #fff; border: none; border-radius: 6px; cursor: pointer; }
</style>
```

- [ ] **Step 2: 创建 `web/src/views/Categories.vue`**

```vue
<template>
  <div>
    <div class="header">
      <h1>分类管理</h1>
      <button class="btn-add" @click="openForm()">+ 新增</button>
    </div>
    <div class="grid">
      <div v-for="c in categories" :key="c.id" class="cat-card">
        <span class="icon">{{ c.icon }}</span>
        <div class="info">
          <strong>{{ c.name }}</strong>
          <small v-if="c.is_system" class="sys">系统</small>
          <div class="kw">{{ parsedKeywords(c.keywords).join(', ') || '无关键词' }}</div>
        </div>
        <div class="ops">
          <button @click="openForm(c)">✏️</button>
          <button v-if="!c.is_system" @click="doDelete(c.id)">🗑️</button>
        </div>
      </div>
    </div>
    <CategoryForm v-if="showForm" :initial="editItem" @close="showForm = false" @save="doSave" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fetchCategories, createCategory, updateCategory, deleteCategory } from '@/api/categories'
import CategoryForm from '@/components/CategoryForm.vue'

const categories = ref<any[]>([])
const showForm = ref(false)
const editItem = ref<any>(null)

function parsedKeywords(kw: string) {
  try { return JSON.parse(kw) } catch { return [] }
}

async function load() {
  const res = await fetchCategories()
  categories.value = res.data
}

function openForm(item?: any) {
  editItem.value = item || null
  showForm.value = true
}

async function doSave(data: any) {
  if (editItem.value) {
    await updateCategory(editItem.value.id, data)
  } else {
    await createCategory(data)
  }
  showForm.value = false
  load()
}

async function doDelete(id: number) {
  if (!confirm('确认删除？')) return
  await deleteCategory(id)
  load()
}

onMounted(load)
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.btn-add { padding: 8px 20px; background: #0984e3; color: #fff; border: none; border-radius: 8px; cursor: pointer; }
.grid { display: grid; gap: 12px; }
.cat-card { background: #fff; border-radius: 12px; padding: 16px; display: flex; align-items: center; gap: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.icon { font-size: 28px; }
.info { flex: 1; }
.info strong { font-size: 15px; }
.sys { color: #0984e3; font-size: 11px; margin-left: 6px; }
.kw { font-size: 12px; color: #b2bec3; margin-top: 4px; }
.ops button { background: none; border: none; cursor: pointer; font-size: 16px; }
</style>
```

- [ ] **Step 3: Commit**

```bash
git add web/src/components/CategoryForm.vue web/src/views/Categories.vue
git commit -m "feat: categories management page with create, edit, delete"
```

---

### Task 17: Web Dockerfile + Nginx 配置

**Files:**
- Create: `web/Dockerfile`
- Create: `web/nginx.conf`

- [ ] **Step 1: 创建 `web/nginx.conf`**

```nginx
server {
    listen 80;
    server_name localhost;

    root /usr/share/nginx/html;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://backend:8000;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

- [ ] **Step 2: 创建 `web/Dockerfile`**

```dockerfile
FROM node:20-alpine AS build

WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

- [ ] **Step 3: 验证构建**

```bash
cd web && docker build -t bookkeeping-web .
```

- [ ] **Step 4: Commit**

```bash
git add web/Dockerfile web/nginx.conf
git commit -m "feat: web Dockerfile with nginx reverse proxy"
```

---

## Phase 3: Android 原生

### Task 18: Android 项目骨架 + Room 数据库

**Files:**
- Create: `android/build.gradle.kts`, `android/settings.gradle.kts`, `android/gradle.properties`
- Create: `android/app/build.gradle.kts`
- Create: `android/app/src/main/AndroidManifest.xml`
- Create: Room entities + DAOs + Database

- [ ] **Step 1: 创建 Gradle 配置文件**

`android/build.gradle.kts`:
```kotlin
plugins {
    id("com.android.application") version "8.2.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.22" apply false
    id("com.google.devtools.ksp") version "1.9.22-1.0.17" apply false
}
```

`android/settings.gradle.kts`:
```kotlin
pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "Bookkeeping"
include(":app")
```

`android/gradle.properties`:
```properties
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

`android/app/build.gradle.kts`:
```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.bookkeeping"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.bookkeeping"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.8" }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.01.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Gson
    implementation("com.google.code.gson:gson:2.10.1")
}
```

- [ ] **Step 2: 创建 AndroidManifest.xml**

`android/app/src/main/AndroidManifest.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

    <application
        android:name=".App"
        android:allowBackup="true"
        android:label="记账"
        android:supportsRtl="true"
        android:theme="@style/Theme.Material3.Light.NoActionBar">

        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <service
            android:name=".service.NotificationListener"
            android:exported="true"
            android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE">
            <intent-filter>
                <action android:name="android.service.notification.NotificationListenerService" />
            </intent-filter>
        </service>
    </application>
</manifest>
```

- [ ] **Step 3: 创建 Room Entities**

`android/app/src/main/java/com/bookkeeping/data/local/entity/TransactionEntity.kt`:
```kotlin
package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val merchant: String = "",
    @ColumnInfo(name = "category_id") val categoryId: Long? = null,
    @ColumnInfo(name = "account_type") val accountType: String = "wechat",
    val type: String = "expense",
    @ColumnInfo(name = "transaction_time") val transactionTime: Long,  // epoch millis
    val note: String = "",
    val synced: Boolean = false,
)
```

`android/app/src/main/java/com/bookkeeping/data/local/entity/CategoryEntity.kt`:
```kotlin
package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val icon: String = "📦",
    val keywords: String = "[]",
    @ColumnInfo(name = "is_system") val isSystem: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)
```

`android/app/src/main/java/com/bookkeeping/data/local/entity/SyncQueueEntity.kt`:
```kotlin
package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "transaction_id") val transactionId: Long,
    @ColumnInfo(name = "retry_count") val retryCount: Int = 0,
)
```

- [ ] **Step 4: 创建 DAOs**

`android/app/src/main/java/com/bookkeeping/data/local/TransactionDao.kt`:
```kotlin
package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY transaction_time DESC")
    fun getAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE synced = 0")
    suspend fun getUnsynced(): List<TransactionEntity>

    @Insert
    suspend fun insert(txn: TransactionEntity): Long

    @Update
    suspend fun update(txn: TransactionEntity)

    @Query("UPDATE transactions SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)

    @Delete
    suspend fun delete(txn: TransactionEntity)
}
```

`android/app/src/main/java/com/bookkeeping/data/local/CategoryDao.kt`:
```kotlin
package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.CategoryEntity

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sort_order")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?
}
```

`android/app/src/main/java/com/bookkeeping/data/local/SyncQueueDao.kt`:
```kotlin
package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.SyncQueueEntity

@Dao
interface SyncQueueDao {
    @Insert
    suspend fun enqueue(item: SyncQueueEntity)

    @Query("SELECT * FROM sync_queue")
    suspend fun getAll(): List<SyncQueueEntity>

    @Delete
    suspend fun dequeue(item: SyncQueueEntity)
}
```

- [ ] **Step 5: 创建 AppDatabase**

`android/app/src/main/java/com/bookkeeping/data/local/AppDatabase.kt`:
```kotlin
package com.bookkeeping.data.local

import android.content.Context
import androidx.room.*
import com.bookkeeping.data.local.entity.*

@Database(
    entities = [TransactionEntity::class, CategoryEntity::class, SyncQueueEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context, AppDatabase::class.java, "bookkeeping.db").build().also { INSTANCE = it }
            }
        }
    }
}
```

- [ ] **Step 6: Commit**

```bash
git add android/
git commit -m "feat: Android project scaffold with Room database, entities, and DAOs"
```

---

### Task 19: Retrofit API Client + DTOs

**Files:**
- Create: `android/app/src/main/java/com/bookkeeping/data/remote/dto/*.kt`
- Create: `android/app/src/main/java/com/bookkeeping/data/remote/ApiService.kt`
- Create: `android/app/src/main/java/com/bookkeeping/data/remote/ApiClient.kt`

- [ ] **Step 1: 创建 DTOs**

`android/app/src/main/java/com/bookkeeping/data/remote/dto/TransactionRequest.kt`:
```kotlin
package com.bookkeeping.data.remote.dto

data class TransactionRequest(
    val amount: Double,
    val merchant: String = "",
    val category_id: Long? = null,
    val account_type: String = "wechat",
    val type: String = "expense",
    val transaction_time: String,  // ISO 8601
    val note: String = "",
)
```

`android/app/src/main/java/com/bookkeeping/data/remote/dto/TransactionResponse.kt`:
```kotlin
package com.bookkeeping.data.remote.dto

data class TransactionResponse(
    val id: Long,
    val amount: Double,
    val merchant: String,
    val category_id: Long?,
    val account_type: String,
    val type: String,
    val transaction_time: String,
    val note: String,
    val category_name: String?,
)

data class TransactionListResponse(
    val items: List<TransactionResponse>,
    val total: Int,
    val page: Int,
    val size: Int,
)
```

`android/app/src/main/java/com/bookkeeping/data/remote/dto/CategoryResponse.kt`:
```kotlin
package com.bookkeeping.data.remote.dto

data class CategoryResponse(
    val id: Long,
    val name: String,
    val icon: String,
    val keywords: String,
    val is_system: Boolean,
    val sort_order: Int,
)
```

`android/app/src/main/java/com/bookkeeping/data/remote/dto/BudgetRequest.kt`:
```kotlin
package com.bookkeeping.data.remote.dto

data class BudgetRequest(
    val category_id: Long? = null,
    val amount: Double,
    val period: String = "monthly",
    val month: String,
)
```

`android/app/src/main/java/com/bookkeeping/data/remote/dto/AnalysisResponse.kt`:
```kotlin
package com.bookkeeping.data.remote.dto

data class SummaryResponse(
    val total_expense: Double,
    val total_income: Double,
    val transaction_count: Int,
)
```

- [ ] **Step 2: 创建 `ApiService.kt`**

```kotlin
package com.bookkeeping.data.remote

import com.bookkeeping.data.remote.dto.*
import retrofit2.http.*

interface ApiService {
    @POST("transactions")
    suspend fun createTransaction(@Body body: TransactionRequest): TransactionResponse

    @GET("transactions")
    suspend fun getTransactions(
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 20,
    ): TransactionListResponse

    @GET("categories")
    suspend fun getCategories(): List<CategoryResponse>

    @POST("budgets")
    suspend fun createBudget(@Body body: BudgetRequest)

    @GET("analysis/summary")
    suspend fun getSummary(@Query("month") month: String): SummaryResponse
}
```

- [ ] **Step 3: 创建 `ApiClient.kt`**

```kotlin
package com.bookkeeping.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    private var token: String = ""
    private var baseUrl: String = "http://10.0.2.2:8000/api/"

    fun configure(url: String, t: String) {
        baseUrl = url
        token = t
    }

    val service: ApiService by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer $token")
                    .build()
                chain.proceed(req)
            }
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
            .build()

        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
```

- [ ] **Step 4: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/data/remote/
git commit -m "feat: Retrofit API client with DTOs and auth interceptor"
```

---

### Task 20: NotificationListenerService + 解析器

**Files:**
- Create: `android/app/src/main/java/com/bookkeeping/service/NotificationParser.kt`
- Create: `android/app/src/main/java/com/bookkeeping/service/NotificationListener.kt`

- [ ] **Step 1: 创建 `NotificationParser.kt`**

```kotlin
package com.bookkeeping.service

import android.util.Patterns

data class ParsedPayment(
    val amount: Double?,
    val merchant: String?,
)

object NotificationParser {
    // 白名单包名
    val whitelist = setOf(
        "com.tencent.mm",       // 微信
        "com.eg.android.AlipayGphone",  // 支付宝
        "com.android.mms",      // 短信（银行通知）
    )

    private val patterns = listOf(
        // 微信支付
        Regex("""支付\s*[¥￥]?\s*(\d+\.?\d*)\s*元?"""),
        Regex("""消费\s*[¥￥]?\s*(\d+\.?\d*)\s*元?"""),
        // 支付宝
        Regex("""成功支付\s*[¥￥]?\s*(\d+\.?\d*)"""),
        Regex("""付款\s*[¥￥]?\s*(\d+\.?\d*)"""),
        // 银行短信
        Regex("""支出[¥￥]?(\d+\.?\d*)"""),
        Regex("""扣款[¥￥]?(\d+\.?\d*)"""),
    )

    private val merchantPatterns = listOf(
        Regex("""收款方[:：]?\s*(.{2,30}?)(?:[，,。.！!]|$)"""),
        Regex("""商户[:：]?\s*(.{2,30}?)(?:[，,。.！!]|$)"""),
        Regex("""(?:在|向)\s*(.{2,30}?)\s*(?:消费|支付|付款)"""),
    )

    fun parse(title: String, text: String): ParsedPayment {
        val combined = "$title $text"
        var amount: Double? = null
        var merchant: String? = null

        for (p in patterns) {
            val m = p.find(combined)
            if (m != null) {
                amount = m.groupValues[1].toDoubleOrNull()
                break
            }
        }

        for (p in merchantPatterns) {
            val m = p.find(combined)
            if (m != null) {
                merchant = m.groupValues[1].trim()
                break
            }
        }

        return ParsedPayment(amount, merchant)
    }
}
```

- [ ] **Step 2: 创建 `NotificationListener.kt`**

```kotlin
package com.bookkeeping.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.bookkeeping.MainActivity
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.SyncQueueEntity
import com.bookkeeping.data.local.entity.TransactionEntity
import kotlinx.coroutines.*

class NotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var db: AppDatabase

    companion object {
        const val CHANNEL_ID = "payment_confirm"
        const val CONFIRM_REQUEST_CODE = 1001
        const val IGNORE_REQUEST_CODE = 1002
    }

    override fun onCreate() {
        super.onCreate()
        db = AppDatabase.getInstance(this)
        createNotificationChannel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg !in NotificationParser.whitelist) return

        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getString(Notification.EXTRA_TEXT) ?: ""

        val parsed = NotificationParser.parse(title, text)
        if (parsed.amount == null) return

        scope.launch {
            val txn = TransactionEntity(
                amount = parsed.amount,
                merchant = parsed.merchant ?: "",
                transactionTime = System.currentTimeMillis(),
            )
            val localId = db.transactionDao().insert(txn)
            db.syncQueueDao().enqueue(SyncQueueEntity(transactionId = localId))

            showConfirmNotification(localId, parsed.amount, parsed.merchant ?: "未知商户")
        }
    }

    private fun showConfirmNotification(id: Long, amount: Double, merchant: String) {
        val confirmIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("confirm_id", id)
        }
        val confirmPi = PendingIntent.getActivity(
            this, id.toInt(), confirmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("记账提醒")
            .setContentText("¥$amount - $merchant")
            .addAction(android.R.drawable.ic_input_add, "记录", confirmPi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(id.toInt(), notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "支付确认", NotificationManager.IMPORTANCE_HIGH
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {}

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/service/
git commit -m "feat: notification listener service with payment parsing"
```

---

### Task 21: SyncWorker + Repository

**Files:**
- Create: `android/app/src/main/java/com/bookkeeping/data/repository/TransactionRepository.kt`
- Create: `android/app/src/main/java/com/bookkeeping/data/repository/CategoryRepository.kt`
- Create: `android/app/src/main/java/com/bookkeeping/sync/SyncWorker.kt`

- [ ] **Step 1: 创建 `TransactionRepository.kt`**

```kotlin
package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.local.entity.SyncQueueEntity
import com.bookkeeping.data.remote.ApiClient
import com.bookkeeping.data.remote.dto.TransactionRequest
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

class TransactionRepository(private val db: AppDatabase) {
    private val api get() = ApiClient.service

    val allTransactions: Flow<List<TransactionEntity>> = db.transactionDao().getAll()

    suspend fun insert(amount: Double, merchant: String, accountType: String = "wechat"): Long {
        val txn = TransactionEntity(
            amount = amount,
            merchant = merchant,
            accountType = accountType,
            transactionTime = System.currentTimeMillis(),
        )
        val id = db.transactionDao().insert(txn)
        db.syncQueueDao().enqueue(SyncQueueEntity(transactionId = id))
        return id
    }

    suspend fun syncAll() {
        val queue = db.syncQueueDao().getAll()
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())

        for (item in queue) {
            try {
                val txn = db.transactionDao().getUnsynced().find { it.id == item.transactionId } ?: continue
                val req = TransactionRequest(
                    amount = txn.amount,
                    merchant = txn.merchant,
                    account_type = txn.accountType,
                    type = txn.type,
                    transaction_time = sdf.format(Date(txn.transactionTime)),
                    note = txn.note,
                )
                api.createTransaction(req)
                db.transactionDao().markSynced(txn.id)
                db.syncQueueDao().dequeue(item)
            } catch (e: Exception) {
                // 指数退避：retryCount > 3 放弃
                if (item.retryCount > 3) {
                    db.syncQueueDao().dequeue(item)
                }
            }
        }
    }

    suspend fun fetchCategories() {
        val cats = api.getCategories()
        db.categoryDao().insertAll(cats.map {
            com.bookkeeping.data.local.entity.CategoryEntity(
                id = it.id, name = it.name, icon = it.icon,
                keywords = it.keywords, isSystem = it.is_system, sortOrder = it.sort_order,
            )
        })
    }
}
```

- [ ] **Step 2: 创建 `CategoryRepository.kt`**

```kotlin
package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.CategoryEntity

class CategoryRepository(private val db: AppDatabase) {
    suspend fun getAll(): List<CategoryEntity> = db.categoryDao().getAll()

    suspend fun getById(id: Long): CategoryEntity? = db.categoryDao().getById(id)
}
```

- [ ] **Step 3: 创建 `SyncWorker.kt`**

```kotlin
package com.bookkeeping.sync

import android.content.Context
import androidx.work.*
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.repository.TransactionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(applicationContext)
        val repo = TransactionRepository(db)
        try {
            repo.syncAll()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        fun schedule(ctx: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<SyncWorker>(5, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork("sync", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
```

- [ ] **Step 4: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/data/repository/ android/app/src/main/java/com/bookkeeping/sync/
git commit -m "feat: repository layer and periodic sync worker"
```

---

### Task 22: Main UI (Jetpack Compose)

**Files:**
- Create: `android/app/src/main/java/com/bookkeeping/App.kt`
- Create: `android/app/src/main/java/com/bookkeeping/MainActivity.kt`
- Create: `android/app/src/main/java/com/bookkeeping/ui/theme/Theme.kt`
- Create: `android/app/src/main/java/com/bookkeeping/ui/screens/HomeScreen.kt`
- Create: `android/app/src/main/java/com/bookkeeping/ui/screens/SettingsScreen.kt`

- [ ] **Step 1: 创建 `App.kt`**

```kotlin
package com.bookkeeping

import android.app.Application
import com.bookkeeping.sync.SyncWorker

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        SyncWorker.schedule(this)
    }
}
```

- [ ] **Step 2: 创建 `ui/theme/Theme.kt`**

```kotlin
package com.bookkeeping.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0984E3),
    secondary = Color(0xFF00B894),
    background = Color(0xFFF5F6FA),
    surface = Color.White,
    error = Color(0xFFD63031),
)

@Composable
fun BookkeepingTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
```

- [ ] **Step 3: 创建 `MainActivity.kt`**

```kotlin
package com.bookkeeping

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.repository.TransactionRepository
import com.bookkeeping.ui.screens.HomeScreen
import com.bookkeeping.ui.theme.BookkeepingTheme
import kotlinx.coroutines.*

class MainActivity : ComponentActivity() {
    private val db by lazy { AppDatabase.getInstance(this) }
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val confirmId = intent.getLongExtra("confirm_id", -1L)

        setContent {
            BookkeepingTheme {
                HomeScreen(db = db)
            }
        }

        // 处理通知确认
        if (confirmId >= 0) {
            scope.launch {
                // 用户点击了"记录"通知按钮，说明这笔交易有效
                val txn = db.transactionDao().getUnsynced()
                    .find { it.id == confirmId }
                if (txn != null) {
                    // 标记为已确认，同步会触发
                }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
```

- [ ] **Step 4: 创建 `ui/screens/HomeScreen.kt`**

```kotlin
package com.bookkeeping.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.repository.TransactionRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(db: AppDatabase) {
    val scope = rememberCoroutineScope()
    val repo = remember { TransactionRepository(db) }
    val transactions by repo.allTransactions.collectAsState(initial = emptyList())
    var serverUrl by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("💰 智能记账") },
                actions = {
                    TextButton(onClick = { showSettings = true }) {
                        Text("设置")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            // 手动记账输入
            var amount by remember { mutableStateOf("") }
            var merchant by remember { mutableStateOf("") }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("金额") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = { Text("商户") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt != null) {
                        scope.launch {
                            repo.insert(amt, merchant.ifBlank { "手动记账" })
                            amount = ""
                            merchant = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("记账") }

            Spacer(Modifier.height(16.dp))

            // 交易列表
            Text("最近交易", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(transactions.take(50)) { txn ->
                    TransactionItem(txn)
                }
            }
        }
    }

    if (showSettings) {
        SettingsScreen(
            serverUrl = serverUrl,
            token = token,
            onSave = { url, tok ->
                serverUrl = url
                token = tok
                com.bookkeeping.data.remote.ApiClient.configure(url, tok)
                showSettings = false
                scope.launch {
                    try { repo.fetchCategories() } catch (_: Exception) {}
                }
            },
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun TransactionItem(txn: TransactionEntity) {
    val sdf = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(txn.merchant.ifBlank { "未知商户" }, fontWeight = FontWeight.Medium)
                Text(sdf.format(Date(txn.transactionTime)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${if (txn.type == "income") "+" else "-"}¥${String.format("%.2f", txn.amount)}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (txn.type == "income") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
            )
        }
    }
}
```

- [ ] **Step 5: 创建 `ui/screens/SettingsScreen.kt`**

```kotlin
package com.bookkeeping.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    serverUrl: String,
    token: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by remember { mutableStateOf(serverUrl) }
    var tok by remember { mutableStateOf(token) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("服务器设置") },
        text = {
            Column {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("服务器地址") },
                    placeholder = { Text("http://your-server:8000/api/") },
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tok,
                    onValueChange = { tok = it },
                    label = { Text("Token") },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(url, tok) }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
```

- [ ] **Step 6: Commit**

```bash
git add android/app/src/main/java/com/bookkeeping/App.kt android/app/src/main/java/com/bookkeeping/MainActivity.kt android/app/src/main/java/com/bookkeeping/ui/
git commit -m "feat: main UI with manual entry, transaction list, and settings dialog"
```

---

## Phase 4: 集成与部署

### Task 23: 完善 docker-compose 并验证

**Files:**
- Modify: `docker-compose.yml` (若需要调整)

- [ ] **Step 1: 最终 docker-compose.yml 确认**

```yaml
version: "3.8"

services:
  backend:
    build: ./backend
    ports:
      - "8000:8000"
    volumes:
      - ./data:/app/data
    environment:
      - TOKEN=${TOKEN:-changeme}
      - DEEPSEEK_API_KEY=${DEEPSEEK_API_KEY:-}
    restart: unless-stopped

  web:
    build: ./web
    ports:
      - "${PORT:-80}:80"
    depends_on:
      - backend
    restart: unless-stopped
```

- [ ] **Step 2: 全栈编译验证**

```bash
docker compose build
```

Expected: 两个镜像均构建成功

- [ ] **Step 3: 启动验证**

```bash
docker compose up -d
curl http://localhost/api/health
```

Expected: `{"status": "ok"}`

- [ ] **Step 4: Commit**

```bash
git add docker-compose.yml
git commit -m "chore: finalize docker-compose for full-stack deployment"
```

---

### Task 24: 安装说明

**Files:**
- Create: `README.md`

- [ ] **Step 1: 创建 `README.md`**

```markdown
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
```

- [ ] **Step 2: Commit**

```bash
git add README.md
git commit -m "docs: deployment and usage instructions"
```

---

## 任务依赖顺序

```
Phase 1: 后端 (串行)
Task 1 → Task 2 → Task 3 → Task 4 → Task 5 → Task 6 → Task 7 → Task 8 → Task 9

Phase 2: Web 前端 (Task 10 先，11-16 可并行，17 最后)
Task 10 → Task 11 → Tasks 12/13/14/15/16 (并行) → Task 17

Phase 3: Android (Task 18 先，19/20/21 可并行，22 最后)
Task 18 → Tasks 19/20/21 (并行) → Task 22

Phase 4: 集成
Task 23 → Task 24
```
