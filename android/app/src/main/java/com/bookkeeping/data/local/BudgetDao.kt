package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.BudgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE month = :month")
    fun getByMonth(month: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE month = :month AND category_id IS NULL LIMIT 1")
    suspend fun getMonthlyBudget(month: String): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE month = :month AND category_id = :catId LIMIT 1")
    suspend fun getCategoryBudget(month: String, catId: Long): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity): Long

    @Delete
    suspend fun delete(budget: BudgetEntity)

    @Query("SELECT * FROM budgets")
    suspend fun getAll(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE book_id = :bookId AND month = :month")
    fun getByBook(bookId: Long, month: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE book_id = :bookId AND month = :month AND category_id IS NULL LIMIT 1")
    suspend fun getMonthlyBudgetByBook(bookId: Long, month: String): BudgetEntity?
}
