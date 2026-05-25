package com.bookkeeping

import android.app.Application
import com.bookkeeping.remind.DailyRemindWorker
import com.bookkeeping.service.NotificationHelper

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.init(this)
        DailyRemindWorker.schedule(this)
    }
}
