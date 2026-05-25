package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.BookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY sort_order")
    fun getAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE is_default = 1 LIMIT 1")
    suspend fun getDefault(): BookEntity?

    @Insert
    suspend fun insert(book: BookEntity): Long

    @Update
    suspend fun update(book: BookEntity)

    @Delete
    suspend fun delete(book: BookEntity)

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getById(id: Long): BookEntity?
}
