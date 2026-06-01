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
    const val CHANNEL_QUICK = "quick_panel"
    private const val NOTIF_QUICK_ID = 9000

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
            nm.createNotificationChannel(NotificationChannel(
                CHANNEL_QUICK, "快捷记账", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "通知栏常驻快捷入口" })
        }
    }

    fun showQuickPanel() {
        val ctx = appContext
        val addIntent = Intent(ctx, com.bookkeeping.ui.quick.QuickAddActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val addPi = PendingIntent.getActivity(ctx, 1001, addIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val openIntent = Intent(ctx, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(ctx, 1002, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val notification = NotificationCompat.Builder(ctx, CHANNEL_QUICK)
            .setSmallIcon(android.R.drawable.ic_input_add)
            .setContentTitle("记账")
            .setContentText("点击记一笔")
            .setContentIntent(openPi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.ic_input_add, "记一笔", addPi)
            .build()

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_QUICK_ID, notification)
    }

    fun hideQuickPanel() {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_QUICK_ID)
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
