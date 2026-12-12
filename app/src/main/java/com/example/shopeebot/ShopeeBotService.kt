package com.example.shopeebot

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ShopeeBotService : AccessibilityService() {

    companion object {
        var isBotActive = false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isBotActive || event == null) return

        val rootNode = rootInActiveWindow ?: return

        if (findAndClickByText(rootNode, "Beli Sekarang") ||
            findAndClickByText(rootNode, "Beli dengan Voucher")) {
            return
        }

        if (findAndClickByText(rootNode, "Checkout")) {
            return
        }

        if (findAndClickByText(rootNode, "Buat Pesanan")) {
            isBotActive = false
            return
        }
    }

    private fun findAndClickByText(rootNode: AccessibilityNodeInfo, targetText: String): Boolean {
        val nodes = rootNode.findAccessibilityNodeInfosByText(targetText)
        for (node in nodes) {
            if (node.text?.toString().equals(targetText, ignoreCase = true)) {
                var clickableNode: AccessibilityNodeInfo? = node
                while (clickableNode != null && !clickableNode.isClickable) {
                    clickableNode = clickableNode.parent
                }
                if (clickableNode != null && clickableNode.isClickable) {
                    clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    return true
                }
            }
        }
        return false
    }

    override fun onInterrupt() {
        isBotActive = false
    }
}
