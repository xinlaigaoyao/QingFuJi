package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "category_id") val categoryId: Long? = null,
    val amount: Double,
    val period: String = "monthly",
    val month: String,
    @ColumnInfo(name = "book_id") val bookId: Long? = null,
)
