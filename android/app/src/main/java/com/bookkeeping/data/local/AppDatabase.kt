package com.bookkeeping.data.local

import android.content.Context
import androidx.room.*
import com.bookkeeping.data.local.entity.*

@Database(
    entities = [TransactionEntity::class, CategoryEntity::class, BudgetEntity::class,
                QuickTemplateEntity::class, AccountEntity::class, BookEntity::class],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun templateDao(): TemplateDao
    abstract fun accountDao(): AccountDao
    abstract fun bookDao(): BookDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                // NOTE: fallbackToDestructiveMigration clears ALL data on version bump.
                // Before incrementing version, ensure user exports backup via ProfileScreen.
                // Or write a proper Migration object for the schema change.
                Room.databaseBuilder(context, AppDatabase::class.java, "bookkeeping.db")
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
        }
    }
}
