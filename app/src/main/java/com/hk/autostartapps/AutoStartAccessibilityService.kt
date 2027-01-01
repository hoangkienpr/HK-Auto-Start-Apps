package com.hk.autostartapps

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class AutoStartAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Can be used to detect window changes or ensure service active
    }

    override fun onInterrupt() {
        // Required override
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        // Service connected successfully
    }
}
