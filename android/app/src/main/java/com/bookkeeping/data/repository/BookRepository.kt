package com.bookkeeping.data.repository

import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.BookEntity
import kotlinx.coroutines.flow.Flow

class BookRepository(private val db: AppDatabase) {
    fun getAll(): Flow<List<BookEntity>> = db.bookDao().getAll()
    suspend fun getDefault() = db.bookDao().getDefault()
    suspend fun insert(book: BookEntity) = db.bookDao().insert(book)
    suspend fun update(book: BookEntity) = db.bookDao().update(book)
    suspend fun delete(book: BookEntity) = db.bookDao().delete(book)
    suspend fun getById(id: Long) = db.bookDao().getById(id)

    suspend fun getDefaultBookId(): Long {
        return getDefault()?.id ?: 0L
    }
}
