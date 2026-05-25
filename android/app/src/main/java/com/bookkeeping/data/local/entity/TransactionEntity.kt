package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val merchant: String = "",
    @ColumnInfo(name = "category_id") val categoryId: Long? = null,
    @ColumnInfo(name = "account_type") val accountType: String = "wechat",
    @ColumnInfo(name = "account_id") val accountId: Long? = null,
    @ColumnInfo(name = "book_id") val bookId: Long? = null,
    val type: String = "expense",
    @ColumnInfo(name = "transaction_time") val transactionTime: Long,
    val note: String = "",
)
