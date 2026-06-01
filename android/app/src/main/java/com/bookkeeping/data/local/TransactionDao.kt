package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.model.CategoryExpense
import com.bookkeeping.data.model.MerchantStat
import com.bookkeeping.data.model.DailyExpense
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY transaction_time DESC")
    fun getAll(): Flow<List<TransactionEntity>>

    @Insert
    suspend fun insert(txn: TransactionEntity): Long

    @Update
    suspend fun update(txn: TransactionEntity)

    @Delete
    suspend fun delete(txn: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type='expense' AND strftime('%Y-%m', transaction_time/1000, 'unixepoch') = :month")
    suspend fun getMonthlyExpense(month: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type='income' AND strftime('%Y-%m', transaction_time/1000, 'unixepoch') = :month")
    suspend fun getMonthlyIncome(month: String): Double

    @Query("SELECT c.id, c.name, c.icon, COALESCE(SUM(t.amount), 0) as total FROM transactions t LEFT JOIN categories c ON t.category_id = c.id WHERE t.type='expense' AND strftime('%Y-%m', t.transaction_time/1000, 'unixepoch') = :month GROUP BY t.category_id ORDER BY total DESC")
    suspend fun getCategoryExpenses(month: String): List<CategoryExpense>

    @Query("SELECT c.id, c.name, c.icon, COALESCE(SUM(t.amount), 0) as total FROM transactions t LEFT JOIN categories c ON t.category_id = c.id WHERE t.type='income' AND strftime('%Y-%m', t.transaction_time/1000, 'unixepoch') = :month GROUP BY t.category_id ORDER BY total DESC")
    suspend fun getCategoryIncomes(month: String): List<CategoryExpense>

    @Query("SELECT date(transaction_time/1000, 'unixepoch') as day, COALESCE(SUM(amount), 0) as total FROM transactions WHERE type='expense' AND strftime('%Y-%m', transaction_time/1000, 'unixepoch') = :month GROUP BY day ORDER BY day")
    suspend fun getDailyExpenses(month: String): List<DailyExpense>

    @Query("SELECT COUNT(*) FROM transactions WHERE date(transaction_time/1000, 'unixepoch') = date('now')")
    suspend fun hasTodayRecord(): Boolean

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type='expense' AND date(transaction_time/1000, 'unixepoch') = date('now')")
    suspend fun getTodayExpense(): Double

    @Query("SELECT * FROM transactions WHERE (:categoryId IS NULL OR category_id = :categoryId) AND (:keyword IS NULL OR merchant LIKE '%' || :keyword || '%' OR note LIKE '%' || :keyword || '%') AND (:minAmount IS NULL OR amount >= :minAmount) AND (:maxAmount IS NULL OR amount <= :maxAmount) ORDER BY transaction_time DESC")
    suspend fun search(categoryId: Long?, keyword: String?, minAmount: Double?, maxAmount: Double?): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE strftime('%Y-%m', transaction_time/1000, 'unixepoch') = :month ORDER BY transaction_time DESC")
    suspend fun getByMonth(month: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE book_id = :bookId ORDER BY transaction_time DESC")
    fun getByBook(bookId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE account_id = :accId AND type = 'expense'")
    suspend fun getAccountExpense(accId: Long): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE account_id = :accId AND type = 'income'")
    suspend fun getAccountIncome(accId: Long): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type='expense' AND strftime('%Y', transaction_time/1000, 'unixepoch') = :year")
    suspend fun getYearlyExpense(year: String): Double

    @Query("SELECT merchant, AVG(amount) as avgAmount, COUNT(*) as cnt FROM transactions WHERE type='expense' AND category_id = :catId GROUP BY merchant ORDER BY avgAmount DESC")
    suspend fun getMerchantStats(catId: Long): List<MerchantStat>

    @Query("SELECT date(transaction_time/1000, 'unixepoch') as day, COALESCE(SUM(amount), 0) as total FROM transactions WHERE type='expense' AND date(transaction_time/1000, 'unixepoch') BETWEEN :start AND :end GROUP BY day ORDER BY day")
    suspend fun getWeeklyExpenses(start: String, end: String): List<DailyExpense>

    @Query("SELECT * FROM transactions WHERE book_id = :bookId AND strftime('%Y-%m', transaction_time/1000, 'unixepoch') = :month ORDER BY transaction_time DESC")
    suspend fun getByBookAndMonth(bookId: Long, month: String): List<TransactionEntity>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type='expense' AND book_id = :bookId AND strftime('%Y-%m', transaction_time/1000, 'unixepoch') = :month")
    suspend fun getMonthlyExpenseByBook(bookId: Long, month: String): Double

    @Query("SELECT merchant FROM transactions WHERE merchant != '' GROUP BY merchant ORDER BY COUNT(*) DESC LIMIT 20")
    suspend fun getTopMerchants(): List<String>
}
