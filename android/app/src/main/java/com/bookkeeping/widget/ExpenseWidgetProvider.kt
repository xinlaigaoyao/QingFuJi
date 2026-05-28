package com.bookkeeping.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.bookkeeping.MainActivity
import com.bookkeeping.R
import com.bookkeeping.data.local.AppDatabase
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.*

class ExpenseWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            val rv = RemoteViews(context.packageName, R.layout.widget_expense_layout)
            try {
                val db = AppDatabase.getInstance(context)
                val month = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val monthlyExpense = runBlocking { db.transactionDao().getMonthlyExpense(month) }
                val allTxns = runBlocking { db.transactionDao().search(null, null, null, null) }
                val todayExpense = allTxns.filter {
                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it.transactionTime)) == today && it.type == "expense"
                }.sumOf { it.amount }
                rv.setTextViewText(R.id.tv_today, "今日 ¥${String.format("%.2f", todayExpense)}")
                rv.setTextViewText(R.id.tv_month, "本月 ¥${String.format("%.2f", monthlyExpense)}")
            } catch (_: Exception) {}

            val intent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.widget_root, pi)
            appWidgetManager.updateAppWidget(id, rv)
        }
    }
}
