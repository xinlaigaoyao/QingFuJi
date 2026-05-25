package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.CategoryEntity

class CategoryRepository(private val db: AppDatabase) {
    suspend fun getAll() = db.categoryDao().getAll()
    suspend fun getById(id: Long) = db.categoryDao().getById(id)
    suspend fun insert(cat: CategoryEntity) = db.categoryDao().insert(cat)
    suspend fun update(cat: CategoryEntity) = db.categoryDao().update(cat)
    suspend fun delete(cat: CategoryEntity) = db.categoryDao().delete(cat)
    suspend fun getMaxId() = db.categoryDao().getMaxId()
}
