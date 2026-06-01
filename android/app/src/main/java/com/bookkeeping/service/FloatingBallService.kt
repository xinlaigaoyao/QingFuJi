package com.bookkeeping.service

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.platform.ComposeView
import kotlinx.coroutines.*

class FloatingBallService : AccessibilityService() {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var overlayView: android.view.View? = null
    private var lastTime = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg !in setOf("com.tencent.mm", "com.eg.android.AlipayGphone")) return

        val now = System.currentTimeMillis()
        if (now - lastTime < 2000) return

        val root = rootInActiveWindow ?: return
        val hasPayment = root.findAccessibilityNodeInfosByText("支付成功").isNotEmpty()
                || root.findAccessibilityNodeInfosByText("付款成功").isNotEmpty()
                || root.findAccessibilityNodeInfosByText("交易成功").isNotEmpty()
                || root.findAccessibilityNodeInfosByText("支付结果").isNotEmpty()
        if (!hasPayment) { root.recycle(); return }

        val allText = collectText(root)
        root.recycle()

        val amount = extractAmount(allText) ?: return
        val merchant = extractMerchant(allText)
        val isIncome = allText.contains("收款") || allText.contains("到账") || allText.contains("入账")

        lastTime = now
        android.util.Log.d("AccessSvc", "OK: ¥$amount mch=$merchant")
        scope.launch(Dispatchers.Main) {
            showOverlay(String.format("%.2f", amount), merchant ?: "", isIncome)
        }
    }

    private fun collectText(node: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        if (node.text != null) sb.appendLine(node.text)
        if (node.contentDescription != null) sb.appendLine(node.contentDescription)
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { sb.append(collectText(it)); it.recycle() }
        }
        return sb.toString()
    }

    private fun extractAmount(text: String): Double? {
        val patterns = listOf(
            Regex("""[¥￥]\s*(\d+\.?\d{0,2})"""),
            Regex("""(\d+\.\d{2})\s*元"""),
        )
        for (p in patterns) {
            val m = p.find(text)
            if (m != null) return m.groupValues[1].toDoubleOrNull()
        }
        return null
    }

    private fun extractMerchant(text: String): String? {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        for (i in lines.indices) {
            val line = lines[i]
            if (line.contains("收款方") || line.contains("商户") || line.contains("商品说明")) {
                val v = line.substringAfter(":").substringAfter("：").trim()
                if (v.length in 2..25) return v
                if (i + 1 < lines.size && lines[i + 1].length in 2..25) return lines[i + 1]
            }
        }
        return null
    }

    private fun showOverlay(amountStr: String, merchant: String, isIncome: Boolean) {
        dismissOverlay()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        )
        params.gravity = Gravity.CENTER
        val view = ComposeView(this).apply {
            setContent {
                com.bookkeeping.service.PaymentOverlay(
                    preAmount = amountStr, preMerchant = merchant,
                    isIncome = isIncome, paymentMethod = "",
                    onDone = { dismissOverlay() }, onDismiss = { dismissOverlay() },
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

    override fun onInterrupt() {}
    override fun onDestroy() {
        dismissOverlay()
        scope.cancel()
        super.onDestroy()
    }
}
