package com.bookkeeping.data.local.entity

import androidx.room.*

@Entity(tableName = "quick_templates")
data class QuickTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val icon: String = "\uD83D\uDCE6",
    val amount: Double,
    val merchant: String = "",
    @ColumnInfo(name = "category_id") val categoryId: Long? = null,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
)
