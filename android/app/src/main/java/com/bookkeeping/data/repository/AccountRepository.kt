package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

class AccountRepository(private val db: AppDatabase) {
    fun getAll(): Flow<List<AccountEntity>> = db.accountDao().getAll()
    suspend fun insert(acc: AccountEntity) = db.accountDao().insert(acc)
    suspend fun update(acc: AccountEntity) = db.accountDao().update(acc)
    suspend fun delete(acc: AccountEntity) = db.accountDao().delete(acc)
    suspend fun getById(id: Long) = db.accountDao().getById(id)

    suspend fun getBalance(accId: Long): Double {
        val acc = db.accountDao().getById(accId) ?: return 0.0
        val income = db.transactionDao().getAccountIncome(accId)
        val expense = db.transactionDao().getAccountExpense(accId)
        return acc.balance + income - expense
    }

    suspend fun calibrate(accId: Long, realBalance: Double) {
        val acc = db.accountDao().getById(accId) ?: return
        val currentCalc = getBalance(accId)
        val adjustment = realBalance - currentCalc
        db.accountDao().update(acc.copy(balance = acc.balance + adjustment))
    }
}
