package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "💬",
    val type: String,
    val balance: Double = 0.0,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)
