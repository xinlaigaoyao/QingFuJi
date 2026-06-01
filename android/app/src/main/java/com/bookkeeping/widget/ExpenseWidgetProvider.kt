package com.bookkeeping.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.bookkeeping.MainActivity
import com.bookkeeping.R
import com.bookkeeping.data.local.AppDatabase
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

class ExpenseWidgetProvider : AppWidgetProvider() {
    private var updateJob: Job? = null

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateJob?.cancel()
        updateJob = CoroutineScope(Dispatchers.IO).launch {
            for (id in appWidgetIds) {
                val rv = RemoteViews(context.packageName, R.layout.widget_expense_layout)
                val intent = Intent(context, MainActivity::class.java)
                val pi = PendingIntent.getActivity(context, 1001, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                rv.setOnClickPendingIntent(R.id.widget_root, pi)
                appWidgetManager.updateAppWidget(id, rv)

                try {
                    val db = AppDatabase.getInstance(context.applicationContext)
                    val month = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
                    val monthlyExpense = db.transactionDao().getMonthlyExpense(month)
                    val todayExpense = db.transactionDao().getTodayExpense()
                    withContext(Dispatchers.Main) {
                        rv.setTextViewText(R.id.tv_today, "今日 ¥${String.format("%.2f", todayExpense)}")
                        rv.setTextViewText(R.id.tv_month, "本月 ¥${String.format("%.2f", monthlyExpense)}")
                        appWidgetManager.updateAppWidget(id, rv)
                    }
                } catch (e: Exception) {
                    Log.e("ExpenseWidget", "Failed to update widget", e)
                }
            }
        }
    }
}
