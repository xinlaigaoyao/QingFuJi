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
