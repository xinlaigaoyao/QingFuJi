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
