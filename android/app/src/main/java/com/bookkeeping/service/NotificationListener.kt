package com.bookkeeping.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.bookkeeping.MainActivity
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.local.entity.TransactionEntity
import kotlinx.coroutines.*

class NotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var db: AppDatabase

    companion object { const val CHANNEL_ID = "payment_confirm" }

    override fun onCreate() {
        super.onCreate()
        db = AppDatabase.getInstance(this)
        createNotificationChannel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg !in NotificationParser.whitelist) return
        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getString(Notification.EXTRA_TEXT) ?: ""
        val parsed = NotificationParser.parse(title, text)
        if (parsed.amount == null) return

        scope.launch {
            val txn = TransactionEntity(
                amount = parsed.amount, merchant = parsed.merchant ?: "",
                transactionTime = System.currentTimeMillis(),
            )
            val localId = db.transactionDao().insert(txn)
            showConfirmNotification(localId, parsed.amount, parsed.merchant ?: "未知商户")
        }
    }

    private fun showConfirmNotification(id: Long, amount: Double, merchant: String) {
        val confirmIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP; putExtra("confirm_id", id)
        }
        val confirmPi = PendingIntent.getActivity(
            this, id.toInt(), confirmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("记账提醒").setContentText("¥$amount - $merchant")
            .addAction(android.R.drawable.ic_input_add, "记录", confirmPi)
            .setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build()
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(id.toInt(), notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "支付确认", NotificationManager.IMPORTANCE_HIGH
            )
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {}
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
