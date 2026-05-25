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
