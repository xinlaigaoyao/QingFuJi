from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.database import engine, Base
import app.models  # ensure all models are registered on Base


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

from app.routers import categories, transactions, budgets, analysis

app.include_router(categories.router, prefix="/api", tags=["categories"])
app.include_router(transactions.router, prefix="/api", tags=["transactions"])
app.include_router(budgets.router, prefix="/api", tags=["budgets"])
app.include_router(analysis.router, prefix="/api", tags=["analysis"])


@app.get("/api/health")
def health():
    return {"status": "ok"}
