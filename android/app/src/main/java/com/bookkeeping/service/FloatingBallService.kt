package com.bookkeeping.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class FloatingBallService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // TODO: 后续实现 — 截屏 + OCR + 自动记账
    }

    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        // TODO: 添加悬浮球 WindowManager View
    }
}
