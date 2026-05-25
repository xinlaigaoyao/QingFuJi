package com.bookkeeping.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.bookkeeping.MainActivity

object NotificationHelper {
    const val CHANNEL_PAYMENT = "payment_confirm"
    const val CHANNEL_BUDGET = "budget_alert"
    const val CHANNEL_REMIND = "daily_remind"

    lateinit var appContext: Context

    fun init(ctx: Context) {
        appContext = ctx.applicationContext
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(
                CHANNEL_PAYMENT, "支付确认", NotificationManager.IMPORTANCE_HIGH
            ))
            nm.createNotificationChannel(NotificationChannel(
                CHANNEL_BUDGET, "预算告警", NotificationManager.IMPORTANCE_DEFAULT
            ))
            nm.createNotificationChannel(NotificationChannel(
                CHANNEL_REMIND, "记账提醒", NotificationManager.IMPORTANCE_DEFAULT
            ))
        }
    }

    fun sendBudgetAlert(db: Any, budgetName: String, budget: Double, spent: Double) {
        val pct = (spent / budget * 100).toInt()
        val title = if (pct >= 100) "$budgetName 已超支" else "$budgetName 即将用完"
        val body = "已用 ¥${String.format("%.2f", spent)} / ¥${String.format("%.2f", budget)} ($pct%)"

        val intent = Intent(appContext, MainActivity::class.java)
        val pi = PendingIntent.getActivity(appContext, budgetName.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_BUDGET)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title).setContentText(body)
            .setContentIntent(pi).setAutoCancel(true).build()

        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify("budget_$budgetName".hashCode(), notification)
    }

    fun sendDailyRemind() {
        val intent = Intent(appContext, MainActivity::class.java)
        val pi = PendingIntent.getActivity(appContext, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_REMIND)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("记账提醒")
            .setContentText("今天还没有记账哦，记得记录今天的支出~")
            .setContentIntent(pi).setAutoCancel(true).build()

        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(3000, notification)
    }
}
