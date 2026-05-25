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
