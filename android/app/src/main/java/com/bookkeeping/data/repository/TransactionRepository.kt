package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.CategoryEntity
import com.bookkeeping.data.local.entity.TransactionEntity
import com.bookkeeping.data.model.CategoryExpense
import com.bookkeeping.data.model.DailyExpense
import com.bookkeeping.service.NotificationHelper
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*

class TransactionRepository(private val db: AppDatabase) {
    val allTransactions: Flow<List<TransactionEntity>> = db.transactionDao().getAll()

    suspend fun insert(
        amount: Double, merchant: String, accountType: String = "wechat",
        type: String = "expense", categoryId: Long? = null, note: String = "",
        accountId: Long? = null, bookId: Long? = null,
    ): Long {
        val finalCatId = categoryId ?: autoClassify(merchant)
        val txn = TransactionEntity(
            amount = amount, merchant = merchant, accountType = accountType,
            type = type, categoryId = finalCatId,
            transactionTime = System.currentTimeMillis(), note = note,
            accountId = accountId, bookId = bookId,
        )
        val id = db.transactionDao().insert(txn)
        checkBudgets(amount, finalCatId)
        return id
    }

    suspend fun update(txn: TransactionEntity) = db.transactionDao().update(txn)
    suspend fun delete(txn: TransactionEntity) = db.transactionDao().delete(txn)
    suspend fun insertRaw(txn: TransactionEntity) = db.transactionDao().insert(txn)
    suspend fun getById(id: Long) = db.transactionDao().getById(id)

    suspend fun getMonthlyExpense(month: String) = db.transactionDao().getMonthlyExpense(month)
    suspend fun getMonthlyExpenseByBook(bookId: Long, month: String) = db.transactionDao().getMonthlyExpenseByBook(bookId, month)
    suspend fun getMonthlyIncome(month: String) = db.transactionDao().getMonthlyIncome(month)
    suspend fun getCategoryExpenses(month: String) = db.transactionDao().getCategoryExpenses(month)
    suspend fun getCategoryIncomes(month: String) = db.transactionDao().getCategoryIncomes(month)
    suspend fun getDailyExpenses(month: String) = db.transactionDao().getDailyExpenses(month)
    suspend fun hasTodayRecord() = db.transactionDao().hasTodayRecord()
    suspend fun search(catId: Long?, kw: String?, min: Double?, max: Double?) =
        db.transactionDao().search(catId, kw, min, max)
    suspend fun getByMonth(month: String) = db.transactionDao().getByMonth(month)
    fun getByBook(bookId: Long): Flow<List<TransactionEntity>> = db.transactionDao().getByBook(bookId)

    suspend fun getAccountBalance(accId: Long): Double {
        val income = db.transactionDao().getAccountIncome(accId)
        val expense = db.transactionDao().getAccountExpense(accId)
        val acc = db.accountDao().getById(accId)
        return (acc?.balance ?: 0.0) + income - expense
    }

    suspend fun getWeeklyExpenses(start: String, end: String) = db.transactionDao().getWeeklyExpenses(start, end)
    suspend fun getYearlyExpense(year: String) = db.transactionDao().getYearlyExpense(year)
    suspend fun getMerchantStats(catId: Long) = db.transactionDao().getMerchantStats(catId)
    suspend fun getTopMerchants() = db.transactionDao().getTopMerchants()

    suspend fun getAssetTrend(months: Int = 6): List<Pair<String, Double>> {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val cal = Calendar.getInstance()
        // Sum initial account balances
        var base = 0.0
        val accounts = db.accountDao().getAll().first()
        for (acc in accounts) { base += acc.balance }
        val result = mutableListOf<Pair<String, Double>>()
        for (i in months - 1 downTo 0) {
            cal.time = Date()
            cal.add(Calendar.MONTH, -i)
            val month = sdf.format(cal.time)
            val income = db.transactionDao().getMonthlyIncome(month)
            val expense = db.transactionDao().getMonthlyExpense(month)
            base += income - expense
            result.add(Pair(month, base))
        }
        return result
    }

    suspend fun reclassify(txnId: Long, newCatId: Long) {
        val txn = db.transactionDao().getById(txnId) ?: return
        db.transactionDao().update(txn.copy(categoryId = newCatId))
        val cat = db.categoryDao().getById(newCatId) ?: return
        val keywords: MutableList<String> = try {
            Gson().fromJson(cat.keywords, Array<String>::class.java).toMutableList()
        } catch (_: Exception) { mutableListOf() }
        if (txn.merchant.isNotBlank() && txn.merchant !in keywords) {
            keywords.add(txn.merchant)
            db.categoryDao().update(cat.copy(keywords = Gson().toJson(keywords)))
        }
    }

    private suspend fun autoClassify(merchant: String): Long? {
        if (merchant.isBlank()) return null
        val cats = db.categoryDao().getAll()
        var bestMatch: CategoryEntity? = null
        var bestLen = 0
        for (cat in cats) {
            val keywords: List<String> = try {
                Gson().fromJson(cat.keywords, Array<String>::class.java).toList()
            } catch (_: Exception) { emptyList() }
            for (kw in keywords) {
                if (kw.isNotBlank() && merchant.contains(kw) && kw.length > bestLen) {
                    bestMatch = cat; bestLen = kw.length
                }
            }
        }
        return bestMatch?.id
    }

    private suspend fun checkBudgets(amount: Double, catId: Long?) {
        val month = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        val totalBudget = db.budgetDao().getMonthlyBudget(month)
        if (totalBudget != null) {
            val spent = db.transactionDao().getMonthlyExpense(month)
            if (spent / totalBudget.amount >= 0.9) {
                NotificationHelper.sendBudgetAlert(db, "月总预算", totalBudget.amount, spent)
            }
        }
        if (catId != null) {
            val catBudget = db.budgetDao().getCategoryBudget(month, catId)
            if (catBudget != null) {
                val catExpenses = db.transactionDao().getCategoryExpenses(month)
                val catSpent = catExpenses.find { it.id == catId }?.total ?: 0.0
                if (catSpent / catBudget.amount >= 0.9) {
                    val catName = db.categoryDao().getById(catId)?.name ?: "分类"
                    NotificationHelper.sendBudgetAlert(db, catName, catBudget.amount, catSpent)
                }
            }
        }
    }
}
