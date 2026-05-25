package com.bookkeeping

import android.app.Application
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.AccountEntity
import com.bookkeeping.data.local.entity.BookEntity
import com.bookkeeping.remind.DailyRemindWorker
import com.bookkeeping.service.NotificationHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.init(this)
        DailyRemindWorker.schedule(this)
        seedDefaultData()
    }

    private fun seedDefaultData() {
        val db = AppDatabase.getInstance(this)
        runBlocking {
            try {
                val existingAccounts = db.accountDao().getAll().first()
                if (existingAccounts.isEmpty()) {
                    db.accountDao().insert(AccountEntity(name = "微信", icon = "💬", type = "wechat", sortOrder = 0))
                    db.accountDao().insert(AccountEntity(name = "支付宝", icon = "🔵", type = "alipay", sortOrder = 1))
                    db.accountDao().insert(AccountEntity(name = "银行卡", icon = "🏦", type = "bank", sortOrder = 2))
                    db.accountDao().insert(AccountEntity(name = "现金", icon = "💵", type = "cash", sortOrder = 3))
                }
            } catch (_: Exception) {}
            try {
                val defaultBook = db.bookDao().getDefault()
                if (defaultBook == null) {
                    db.bookDao().insert(BookEntity(name = "日常", icon = "📒", isDefault = true, sortOrder = 0))
                }
            } catch (_: Exception) {}
        }
    }
}
