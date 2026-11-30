package com.example.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.model.ScreenNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User-authorized AccessibilityService for YESMIN AI phone control.
 * Strictly skips password/OTP/banking fields and only executes actions explicitly triggered by the user.
 */
class YesminAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
        Log.d(TAG, "YesminAccessibilityService connected.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Lightweight passive tracking only when needed; never log sensitive content.
    }

    override fun onInterrupt() {
        Log.w(TAG, "YesminAccessibilityService interrupted.")
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
    }

    fun readVisibleScreenNodes(): List<ScreenNodeInfo> {
        val root = rootInActiveWindow ?: return emptyList()
        val pkg = root.packageName?.toString().orEmpty().lowercase()
        if (isSensitiveSecurityApp(pkg)) {
            return listOf(
                ScreenNodeInfo(
                    text = "[Security Shield Active: Sensitive banking/auth screen protected]",
                    contentDescription = "",
                    className = pkg,
                    isClickable = false,
                    isEditable = false,
                    boundsCenterX = 0,
                    boundsCenterY = 0
                )
            )
        }

        val collected = mutableListOf<ScreenNodeInfo>()
        collectSafeNodes(root, collected, depth = 0)
        _lastReadNodes.value = collected
        return collected
    }

    private fun collectSafeNodes(
        node: AccessibilityNodeInfo?,
        out: MutableList<ScreenNodeInfo>,
        depth: Int
    ) {
        if (node == null || depth > 22 || out.size >= 45) return
        // Safety: strictly skip password fields or OTP-like masked nodes
        if (node.isPassword) return

        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        val combined = "$text $desc".lowercase()
        if (combined.contains("otp") || combined.contains("pin") || combined.contains("cvv")) {
            return
        }

        if (text.isNotEmpty() || desc.isNotEmpty() || node.isClickable || node.isEditable) {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            if (text.isNotEmpty() || desc.isNotEmpty()) {
                out.add(
                    ScreenNodeInfo(
                        text = text,
                        contentDescription = desc,
                        className = node.className?.toString()?.substringAfterLast('.') ?: "View",
                        isClickable = node.isClickable,
                        isEditable = node.isEditable,
                        boundsCenterX = rect.centerX(),
                        boundsCenterY = rect.centerY()
                    )
                )
            }
        }

        for (i in 0 until node.childCount) {
            collectSafeNodes(node.getChild(i), out, depth + 1)
        }
    }

    fun tapByText(query: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val pkg = root.packageName?.toString().orEmpty().lowercase()
        if (isSensitiveSecurityApp(pkg)) return false

        val cleanQuery = query.trim().lowercase()
        if (cleanQuery.isEmpty()) return false

        val target = findMatchingNode(root, cleanQuery, 0) ?: return false
        if (target.isPassword) return false

        var clickable: AccessibilityNodeInfo? = target
        while (clickable != null && !clickable.isClickable) {
            clickable = clickable.parent
        }
        if (clickable != null && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true
        }
        val rect = Rect()
        target.getBoundsInScreen(rect)
        return if (!rect.isEmpty) {
            tapAt(rect.centerX().toFloat(), rect.centerY().toFloat())
        } else false
    }

    private fun findMatchingNode(
        node: AccessibilityNodeInfo?,
        query: String,
        depth: Int
    ): AccessibilityNodeInfo? {
        if (node == null || depth > 22) return null
        if (node.isPassword) return null

        val text = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        if (text.contains(query) || desc.contains(query)) {
            return node
        }
        for (i in 0 until node.childCount) {
            val found = findMatchingNode(node.getChild(i), query, depth + 1)
            if (found != null) return found
        }
        return null
    }

    fun typeTextIntoFocused(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val pkg = root.packageName?.toString().orEmpty().lowercase()
        if (isSensitiveSecurityApp(pkg)) return false

        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstEditableNode(root, 0)
            ?: return false

        if (focused.isPassword) return false

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun findFirstEditableNode(node: AccessibilityNodeInfo?, depth: Int): AccessibilityNodeInfo? {
        if (node == null || depth > 20) return null
        if (node.isEditable && !node.isPassword) return node
        for (i in 0 until node.childCount) {
            val found = findFirstEditableNode(node.getChild(i), depth + 1)
            if (found != null) return found
        }
        return null
    }

    fun tapAt(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    fun scrollDown(): Boolean {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.5f
        val startY = metrics.heightPixels * 0.72f
        val endY = metrics.heightPixels * 0.28f
        return swipe(x, startY, x, endY)
    }

    fun scrollUp(): Boolean {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.5f
        val startY = metrics.heightPixels * 0.30f
        val endY = metrics.heightPixels * 0.75f
        return swipe(x, startY, x, endY)
    }

    fun swipe(startX: Float, startY: Float, endX: Float, endY: Float, durationMs: Long = 320L): Boolean {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    fun goBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun goHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
    fun openRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    private fun isSensitiveSecurityApp(pkg: String): Boolean {
        val blockedKeywords = listOf("bank", "upi", "paytm", "phonepe", "gpay", "paisa", "biometric", "keyguard", "credential")
        return blockedKeywords.any { pkg.contains(it) }
    }

    companion object {
        private const val TAG = "YesminAccessibility"

        @Volatile
        var instance: YesminAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _lastReadNodes = MutableStateFlow<List<ScreenNodeInfo>>(emptyList())
        val lastReadNodes: StateFlow<List<ScreenNodeInfo>> = _lastReadNodes.asStateFlow()

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
