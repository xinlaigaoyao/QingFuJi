package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "📒",
    @ColumnInfo(name = "is_default") val isDefault: Boolean = false,
    val budget: Double = 0.0,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)
