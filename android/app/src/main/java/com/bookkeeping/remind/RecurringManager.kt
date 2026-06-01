package com.bookkeeping.remind

import android.content.Context
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.TransactionEntity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.*

data class RecurringItem(
    val label: String,
    val icon: String = "📦",
    val amount: Double,
    val merchant: String,
    val categoryId: Long? = null,
    val intervalDays: Int,  // 1=daily, 7=weekly, 30=monthly
    val isExpense: Boolean = true,
    val lastGenerated: String = "",  // yyyy-MM-dd
)

object RecurringManager {
    private const val PREFS_KEY = "recurring_items"
    private val gson = Gson()
    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun getAll(context: Context): List<RecurringItem> {
        val json = context.getSharedPreferences("recurring", Context.MODE_PRIVATE)
            .getString(PREFS_KEY, "[]") ?: "[]"
        return try {
            gson.fromJson(json, object : TypeToken<List<RecurringItem>>() {}.type)
        } catch (_: Exception) { emptyList() }
    }

    fun saveAll(context: Context, items: List<RecurringItem>) {
        context.getSharedPreferences("recurring", Context.MODE_PRIVATE)
            .edit().putString(PREFS_KEY, gson.toJson(items)).apply()
    }

    fun processDue(context: Context) {
        val items = getAll(context).toMutableList()
        val today = sdf.format(Date())
        val db = AppDatabase.getInstance(context)
        var changed = false

        for (i in items.indices) {
            val item = items[i]
            if (item.lastGenerated == today) continue

            val shouldGenerate = when {
                item.lastGenerated.isEmpty() -> true
                else -> {
                    try {
                        val last = sdf.parse(item.lastGenerated)?.time ?: 0L
                        val elapsed = (System.currentTimeMillis() - last) / 86400000L
                        elapsed >= item.intervalDays
                    } catch (_: Exception) { true }
                }
            }

            if (shouldGenerate) {
                runBlocking {
                    db.transactionDao().insert(TransactionEntity(
                        amount = item.amount,
                        merchant = item.merchant,
                        categoryId = item.categoryId,
                        type = if (item.isExpense) "expense" else "income",
                        transactionTime = System.currentTimeMillis(),
                    ))
                }
                items[i] = item.copy(lastGenerated = today)
                changed = true
            }
        }

        if (changed) saveAll(context, items)
    }
}
