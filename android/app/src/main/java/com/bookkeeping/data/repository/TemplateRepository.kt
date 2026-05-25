package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.QuickTemplateEntity
import kotlinx.coroutines.flow.Flow

class TemplateRepository(private val db: AppDatabase) {
    fun getAll(): Flow<List<QuickTemplateEntity>> = db.templateDao().getAll()
    suspend fun insert(t: QuickTemplateEntity) = db.templateDao().insert(t)
    suspend fun update(t: QuickTemplateEntity) = db.templateDao().update(t)
    suspend fun delete(t: QuickTemplateEntity) = db.templateDao().delete(t)
}
