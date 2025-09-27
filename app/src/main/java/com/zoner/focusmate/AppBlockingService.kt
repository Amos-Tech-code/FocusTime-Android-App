package com.zoner.focusmate

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.zoner.focusmate.ui.home.AppBlocker

class AppBlockingService : AccessibilityService() {

    companion object {
        private const val TAG = "AppBlockingService"
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event?.let {
            Log.d(TAG, "AccessibilityEvent: ${event.eventType} - Package: ${event.packageName}")

            when (event.eventType) {
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                    event.packageName?.let { packageName ->
                        val packageNameStr = packageName.toString()
                        Log.d(TAG, "Window changed: $packageNameStr")
                        Log.d(TAG, "Opened app: $packageNameStr")

                        if (AppBlocker.isAppBlocked(packageNameStr)) {
                            Log.d(TAG, "Blocking app: $packageNameStr")

                            // Go back to home screen
                            performGlobalAction(GLOBAL_ACTION_HOME)

                            // Show a toast message (optional)
                            showBlockedAppMessage(packageNameStr)
                        }
                    }
                }

                AccessibilityEvent.TYPE_VIEW_CLICKED,
                AccessibilityEvent.TYPE_VIEW_FOCUSED -> {
                    // Additional event types for better detection
                    event.packageName?.let { packageName ->
                        val packageNameStr = packageName.toString()
                        if (AppBlocker.isAppBlocked(packageNameStr)) {
                            Log.d(TAG, "Blocking app from view event: $packageNameStr")
                            performGlobalAction(GLOBAL_ACTION_HOME)
                        }
                    }
                }
            }
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "Service interrupted")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "Accessibility service connected")

        // Configure the accessibility service with broader permissions
        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                    AccessibilityEvent.TYPE_VIEW_CLICKED or
                    AccessibilityEvent.TYPE_VIEW_FOCUSED

            feedbackType = AccessibilityServiceInfo.FEEDBACK_ALL_MASK
            flags = AccessibilityServiceInfo.DEFAULT or
                    AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or
                    AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS

            notificationTimeout = 100
            packageNames = null // Your app package
        }

        this.serviceInfo = info
        AppBlocker.isEnabled.value = true
        Log.d(TAG, "Service configured and enabled")
    }

    override fun onDestroy() {
        super.onDestroy()
        AppBlocker.isEnabled.value = false
        Log.d(TAG, "Service destroyed")
    }

    private fun showBlockedAppMessage(packageName: String) {
        // This will show a toast when an app is blocked
        // Note: Toast needs to run on UI thread
        // For now, we'll just log it
        Log.d(TAG, "App blocked: $packageName")
    }
}