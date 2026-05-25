package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.QuickTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TemplateDao {
    @Query("SELECT * FROM quick_templates ORDER BY sort_order")
    fun getAll(): Flow<List<QuickTemplateEntity>>

    @Insert
    suspend fun insert(template: QuickTemplateEntity): Long

    @Update
    suspend fun update(template: QuickTemplateEntity)

    @Delete
    suspend fun delete(template: QuickTemplateEntity)
}
