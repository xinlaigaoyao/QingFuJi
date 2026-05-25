package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.BudgetEntity
import kotlinx.coroutines.flow.Flow

class BudgetRepository(private val db: AppDatabase) {
    fun getByMonth(month: String): Flow<List<BudgetEntity>> = db.budgetDao().getByMonth(month)
    suspend fun getMonthlyBudget(month: String) = db.budgetDao().getMonthlyBudget(month)
    suspend fun getCategoryBudget(month: String, catId: Long) = db.budgetDao().getCategoryBudget(month, catId)
    suspend fun upsert(budget: BudgetEntity) = db.budgetDao().upsert(budget)
    suspend fun delete(budget: BudgetEntity) = db.budgetDao().delete(budget)
    suspend fun getAll() = db.budgetDao().getAll()
    fun getByBook(bookId: Long, month: String): Flow<List<BudgetEntity>> = db.budgetDao().getByBook(bookId, month)

    suspend fun getMonthlyBudgetByBook(bookId: Long, month: String) = db.budgetDao().getMonthlyBudgetByBook(bookId, month)
}
