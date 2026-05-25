package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.CategoryEntity

class CategoryRepository(private val db: AppDatabase) {
    suspend fun getAll(): List<CategoryEntity> = db.categoryDao().getAll()

    suspend fun getById(id: Long): CategoryEntity? = db.categoryDao().getById(id)
}
