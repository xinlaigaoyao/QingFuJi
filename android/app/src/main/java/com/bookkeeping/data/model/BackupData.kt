package com.bookkeeping.data.model

import com.bookkeeping.data.local.entity.*

data class BackupData(
    val version: Int = 1,
    val exported_at: String = "",
    val transactions: List<TransactionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val templates: List<QuickTemplateEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val books: List<BookEntity> = emptyList(),
)
