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
