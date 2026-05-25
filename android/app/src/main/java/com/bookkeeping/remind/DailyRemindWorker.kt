package com.bookkeeping.remind

import android.content.Context
import androidx.work.*
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.service.NotificationHelper
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DailyRemindWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        return try {
            val db = AppDatabase.getInstance(applicationContext)
            val hasRecord = runBlocking { db.transactionDao().hasTodayRecord() }
            if (!hasRecord) NotificationHelper.sendDailyRemind()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        fun schedule(ctx: Context) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 21); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
            }
            if (target.before(now)) target.add(Calendar.DAY_OF_MONTH, 1)
            val delay = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<DailyRemindWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork("daily_remind", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
