package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.CategoryEntity

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sort_order")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(cat: CategoryEntity): Long

    @Update
    suspend fun update(cat: CategoryEntity)

    @Delete
    suspend fun delete(cat: CategoryEntity)

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT MAX(id) FROM categories")
    suspend fun getMaxId(): Long?
}
