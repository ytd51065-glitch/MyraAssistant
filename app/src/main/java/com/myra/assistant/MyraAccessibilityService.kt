package com.myra.assistant

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class MyraAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val root = rootInActiveWindow ?: return
        if (root.packageName != "com.google.android.youtube") return
        val byId = root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/skip_ad_button")
        val nodes = byId.ifEmpty {
            root.findAccessibilityNodeInfosByText("Skip").filter {
                val label = (it.text ?: it.contentDescription)?.toString().orEmpty()
                label.equals("Skip", true) || label.startsWith("Skip ad", true)
            }
        }
        var node: AccessibilityNodeInfo? = nodes.firstOrNull()
        while (node != null && !node.isClickable) node = node.parent
        node?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    override fun onInterrupt() {}
}
