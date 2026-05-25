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
        if any(c.id == cat_id for c in categories):
            return cat_id
    except Exception:
        pass

    return None
