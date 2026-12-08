package com.stillfocus.app

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Detects uninstall and app-info surfaces targeting this app during active strict sessions.
 */
object StrictUninstallGuard {
    private val uninstallSurfacePackages = setOf(
        "com.android.settings",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.vending",
        "com.miui.securitycenter",
        "com.miui.home",
        "com.sec.android.app.launcher",
        "com.google.android.apps.nexuslauncher",
        "com.android.launcher3"
    )

    private val uninstallWords = listOf(
        "uninstall",
        "remove app",
        "app info",
        "delete app",
        "force stop",
        "disable",
        "अनइंस्टॉल",
        "हटाएं",
        "ऐप जानकारी",
        "बलपूर्वक रोकें",
        "अक्षम"
    )

    fun isUninstallOrAppInfoSurfaceForUs(
        event: AccessibilityEvent,
        root: AccessibilityNodeInfo?,
        ownPackageName: String,
        publicAppName: String = "MindWillow"
    ): Boolean {
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg !in uninstallSurfacePackages) return false
        val text = collectVisibleText(root, maxNodes = 160)
        return matchesUninstallSurface(pkg, text, ownPackageName, publicAppName)
    }

    internal fun matchesUninstallSurface(
        eventPkg: String,
        visibleText: String,
        ownPackageName: String,
        publicAppName: String = "MindWillow"
    ): Boolean {
        if (eventPkg !in uninstallSurfacePackages) return false
        val lower = visibleText.lowercase()
        if (lower.isBlank()) return false

        val mentionsUs =
            lower.contains(ownPackageName.lowercase()) ||
                lower.contains(publicAppName.lowercase()) ||
                lower.contains("stillfocus")
        if (!mentionsUs) return false

        return uninstallWords.any { word -> lower.contains(word.lowercase()) }
    }

    private fun collectVisibleText(
        root: AccessibilityNodeInfo?,
        maxNodes: Int
    ): String {
        if (root == null || maxNodes <= 0) return ""

        val out = StringBuilder()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)

        var visited = 0
        while (queue.isNotEmpty() && visited < maxNodes) {
            val node = queue.removeFirst()
            visited++

            node.text?.toString()?.takeIf { it.isNotBlank() }?.let {
                out.append(it).append(' ')
            }
            node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let {
                out.append(it).append(' ')
            }
            node.viewIdResourceName?.takeIf { it.isNotBlank() }?.let {
                out.append(it).append(' ')
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }

        return out.toString()
    }
}
