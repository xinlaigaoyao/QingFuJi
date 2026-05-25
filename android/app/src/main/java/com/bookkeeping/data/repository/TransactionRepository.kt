package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val db: AppDatabase) {
    val allTransactions: Flow<List<TransactionEntity>> = db.transactionDao().getAll()

    suspend fun insert(
        amount: Double, merchant: String, accountType: String = "wechat",
        type: String = "expense", categoryId: Long? = null, note: String = "",
    ): Long {
        val txn = TransactionEntity(
            amount = amount, merchant = merchant, accountType = accountType,
            type = type, categoryId = categoryId,
            transactionTime = System.currentTimeMillis(), note = note,
        )
        return db.transactionDao().insert(txn)
    }

    suspend fun update(txn: TransactionEntity) = db.transactionDao().update(txn)
    suspend fun delete(txn: TransactionEntity) = db.transactionDao().delete(txn)
}
