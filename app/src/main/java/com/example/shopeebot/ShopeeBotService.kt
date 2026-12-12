package com.example.shopeebot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ShopeeBotService : AccessibilityService() {

    companion object {
        @Volatile
        var isBotActive = false

        @Volatile
        var isScheduleArmed = false

        @Volatile
        var targetTimeMillis = 0L

        const val preStartLeadMs = 200L
        const val refreshWindowStartMs = 3000L
        const val refreshWindowStopBeforeTargetMs = 450L
        const val refreshIntervalMs = 1100L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lastActionTime = 0L
    private var lastRefreshTime = 0L
    private val minActionIntervalMs = 120L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val now = System.currentTimeMillis()

        if (isScheduleArmed && targetTimeMillis > 0L) {
            val timeUntilTarget = targetTimeMillis - now

            if (timeUntilTarget in refreshWindowStopBeforeTargetMs..refreshWindowStartMs) {
                if (now - lastRefreshTime >= refreshIntervalMs) {
                    lastRefreshTime = now
                    performPullToRefreshSwipe()
                }
            }

            if (now >= targetTimeMillis - preStartLeadMs) {
                isScheduleArmed = false
                isBotActive = true
            }
        }

        if (!isBotActive) return
        if (now - lastActionTime < minActionIntervalMs) return

        val rootNode = rootInActiveWindow ?: return

        if (triggerButtonAction(rootNode, "Beli Sekarang") ||
            triggerButtonAction(rootNode, "Beli dengan Voucher")) {
            lastActionTime = now
            return
        }

        if (triggerButtonAction(rootNode, "Checkout")) {
            lastActionTime = now
            return
        }

        if (triggerButtonAction(rootNode, "Buat Pesanan")) {
            lastActionTime = now
            handler.postDelayed({
                isBotActive = false
            }, 600L)
            return
        }
    }

    private fun performPullToRefreshSwipe() {
        val displayMetrics = resources.displayMetrics
        val width = displayMetrics.widthPixels.toFloat()
        val height = displayMetrics.heightPixels.toFloat()

        if (width <= 0f || height <= 0f) return

        val startX = width * 0.5f
        val startY = height * 0.28f
        val endY = height * 0.72f

        val swipePath = Path().apply {
            moveTo(startX, startY)
            lineTo(startX, endY)
        }

        val stroke = GestureDescription.StrokeDescription(swipePath, 0L, 220L)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        dispatchGesture(gesture, null, null)
    }

    private fun triggerButtonAction(rootNode: AccessibilityNodeInfo, targetText: String): Boolean {
        val nodes = rootNode.findAccessibilityNodeInfosByText(targetText)
        for (node in nodes) {
            val label = node.text?.toString() ?: node.contentDescription?.toString()
            if (label.equals(targetText, ignoreCase = true)) {
                val clickableNode = findClickableAncestor(node) ?: node
                val rect = Rect()
                clickableNode.getBoundsInScreen(rect)

                if (rect.isEmpty) continue

                if (clickableNode.isClickable && clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }

                val centerX = rect.exactCenterX()
                val centerY = rect.exactCenterY()
                if (centerX > 0f && centerY > 0f) {
                    tapAtCoordinates(centerX, centerY)
                    return true
                }
            }
        }
        return false
    }

    private fun findClickableAncestor(startNode: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = startNode
        while (current != null) {
            if (current.isClickable) return current
            current = current.parent
        }
        return null
    }

    private fun tapAtCoordinates(x: Float, y: Float) {
        val path = Path().apply {
            moveTo(x, y)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 45L)
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        dispatchGesture(gesture, null, null)
    }

    override fun onInterrupt() {
        isBotActive = false
        isScheduleArmed = false
    }
}
