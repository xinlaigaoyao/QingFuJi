package com.bookkeeping.data.local

import androidx.room.*
import com.bookkeeping.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sort_order")
    fun getAll(): Flow<List<AccountEntity>>

    @Insert
    suspend fun insert(acc: AccountEntity): Long

    @Update
    suspend fun update(acc: AccountEntity)

    @Delete
    suspend fun delete(acc: AccountEntity)

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Long): AccountEntity?
}
