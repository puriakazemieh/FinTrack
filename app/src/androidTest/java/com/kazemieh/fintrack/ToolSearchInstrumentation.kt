package com.kazemieh.fintrack

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import java.io.File

/** Exercise Persian search on an opted-in, provisioned test emulator. */
class ToolSearchInstrumentation : Instrumentation() {
    private var allowed = false
    private lateinit var activity: Activity

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        allowed = arguments?.getString("snapshotOwned") == "true" && arguments.getString("language") == "fa"
        start()
    }

    private fun find(node: AccessibilityNodeInfo?, matches: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (node == null) return null
        if (matches(node)) return node
        for (i in 0 until node.childCount) find(node.getChild(i), matches)?.let { return it }
        return null
    }

    private fun awaitNode(description: String, matches: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo {
        val deadline = SystemClock.elapsedRealtime() + 18000
        do {
            if (Build.VERSION.SDK_INT >= 33) uiAutomation.clearCache()
            val root = uiAutomation.rootInActiveWindow
            if (root?.packageName == targetContext.packageName) find(root, matches)?.let { return it }
            SystemClock.sleep(200)
        } while (SystemClock.elapsedRealtime() < deadline)
        error("Missing $description")
    }

    private fun tap(label: String) {
        var node = awaitNode(label) { !it.isEditable && (it.text?.toString() == label || it.contentDescription?.toString() == label) }
        while (!node.isClickable) node = checkNotNull(node.parent) { "No action for $label" }
        val bounds = android.graphics.Rect()
        node.getBoundsInScreen(bounds)
        val now = SystemClock.uptimeMillis()
        for (action in listOf(android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_UP)) {
            val event = android.view.MotionEvent.obtain(
                now, SystemClock.uptimeMillis(), action, bounds.exactCenterX(), bounds.exactCenterY(), 0
            )
            event.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
            sendPointerSync(event)
            event.recycle()
        }
        SystemClock.sleep(950)
    }

    private fun search(query: String) {
        awaitNode("search field") { it.isEditable }.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        SystemClock.sleep(500)
        val field = awaitNode("focused search") { it.isFocused && it.isEditable }
        field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, query)
        })
        awaitNode("query $query") { it.isEditable && it.text?.toString() == query }
        runOnMainSync {
            val keyboard = activity.getSystemService(android.view.inputmethod.InputMethodManager::class.java)
            keyboard.hideSoftInputFromWindow(activity.window.decorView.windowToken, 0)
        }
        SystemClock.sleep(600)
    }

    override fun onStart() {
        val result = runCatching {
            check(allowed && Build.HARDWARE in setOf("ranchu", "goldfish"))
            activity = startActivitySync(Intent(targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            tap("ابزارها")
            for ((query, label) in listOf("لیست خرید" to "لیست خرید", "هدف" to "هدف‌ها", "چک" to "چک‌ها")) {
                search(query)
                tap(label)
                check(uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK))
                awaitNode("returned to search") { it.isEditable && it.text?.toString() == query }
            }
            search("ارز")
            tap("نرخ ارز")
            awaitNode("currency page") { it.text?.toString() == "نرخ ارز، طلا و رمزارز" }
            check(uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK))
            for (label in listOf("مبدل ارز", "نرخ ارز", "جستجوهای اخیر")) {
                awaitNode(label) { it.text?.toString() == label }
            }
            check(find(uiAutomation.rootInActiveWindow) { it.text?.toString() == "پرکاربردها" } == null)
            SystemClock.sleep(600)
            val image = checkNotNull(uiAutomation.takeScreenshot())
            File(targetContext.cacheDir, "tool-search.png").outputStream().use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            image.recycle()
            tap("پاک کردن همه")
            if (Build.VERSION.SDK_INT >= 33) uiAutomation.clearCache()
            awaitNode("search results") { it.text?.toString() == "مبدل ارز" }
            check(find(uiAutomation.rootInActiveWindow) { it.text?.toString() == "جستجوهای اخیر" } == null)
        }
        finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED, Bundle().apply {
            putInt("tests", 1)
            putInt("failures", if (result.isSuccess) 0 else 1)
            result.exceptionOrNull()?.let { putString("failure_details", it.stackTraceToString()) }
        })
    }
}
