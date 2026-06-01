package com.bookkeeping.remind

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

class RecurringWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        return try {
            RecurringManager.processDue(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        fun schedule(ctx: Context) {
            val request = PeriodicWorkRequestBuilder<RecurringWorker>(24, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork("recurring_check", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
