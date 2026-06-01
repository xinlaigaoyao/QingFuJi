package com.bookkeeping.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import com.bookkeeping.data.local.AppDatabase
import com.bookkeeping.data.repository.TransactionRepository
import kotlinx.coroutines.*

class NotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var db: AppDatabase
    private lateinit var txnRepo: TransactionRepository
    private var overlayView: android.view.View? = null

    companion object { const val CHANNEL_ID = "payment_confirm" }

    override fun onCreate() {
        super.onCreate()
        db = AppDatabase.getInstance(this)
        txnRepo = TransactionRepository(db)
        createNotificationChannel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg !in NotificationParser.whitelist) return
        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getString(Notification.EXTRA_TEXT) ?: ""
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString(" ") ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
        val summary = extras.getString(Notification.EXTRA_SUMMARY_TEXT) ?: ""
        val ticker = sbn.notification.tickerText?.toString() ?: ""

        val allText = listOf(title, text, textLines, bigText, summary, ticker).filter { it.isNotBlank() }.joinToString(" ")
        val parsed = NotificationParser.parse(title, allText, ticker)

        if (parsed.amount == null) return

        val amountStr = String.format("%.2f", parsed.amount)
        val merchant = parsed.merchant ?: ""

        scope.launch(Dispatchers.Main) {
            showOverlay(amountStr, merchant, parsed.isIncome, parsed.paymentMethod)
        }
    }

    private fun showOverlay(amountStr: String, merchant: String, isIncome: Boolean, method: String) {
        dismissOverlay()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        )
        params.gravity = Gravity.CENTER
        val view = ComposeView(this).apply {
            setContent {
                PaymentOverlay(
                    preAmount = amountStr, preMerchant = merchant,
                    isIncome = isIncome, paymentMethod = method,
                    onDone = { dismissOverlay() },
                    onDismiss = { dismissOverlay() },
                )
            }
        }
        wm.addView(view, params)
        overlayView = view
    }

    private fun dismissOverlay() {
        overlayView?.let {
            try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } catch (_: Exception) {}
        }
        overlayView = null
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {}
    override fun onDestroy() {
        dismissOverlay()
        scope.cancel()
        super.onDestroy()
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
}
