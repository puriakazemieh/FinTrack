package com.kazemieh.fintrack

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.io.File

/** Persian FTDesign fixture, 390 × 844 dp, default tool order. Persistence scenarios require a disposable fixture. */
class RecordDetailsInstrumentation : Instrumentation() {
    private var allowed = false
    private var section = ""
    private var passed = 0
    private var stage = ""
    private val more = "اطلاعات بیشتر"

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        allowed = arguments?.getString("snapshotOwned") == "true" && arguments.getString("language") == "fa"
        section = arguments?.getString("section").orEmpty()
        if (section == "persist" || section == "fixture") allowed = allowed && arguments?.getString("disposableFixture") == "true"
        start()
    }

    private fun nodes(): List<AccessibilityNodeInfo> {
        if (Build.VERSION.SDK_INT >= 33) uiAutomation.clearCache()
        val root = uiAutomation.rootInActiveWindow ?: return emptyList()
        if (root.packageName != targetContext.packageName) return emptyList()
        val result = mutableListOf<AccessibilityNodeInfo>()
        fun walk(node: AccessibilityNodeInfo) {
            if (node.isVisibleToUser) result.add(node)
            for (i in 0 until node.childCount) node.getChild(i)?.let { walk(it) }
        }
        walk(root)
        return result
    }

    private fun AccessibilityNodeInfo.matches(label: String) =
        text?.toString() == label || contentDescription?.toString() == label

    private fun await(label: String, predicate: (AccessibilityNodeInfo) -> Boolean = { it.matches(label) }): AccessibilityNodeInfo {
        repeat(24) {
            nodes().firstOrNull(predicate)?.let { return it }
            SystemClock.sleep(250)
        }
        error("$stage missing $label")
    }

    private fun tapAt(x: Float, y: Float) {
        val start = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            sendPointerSync(event)
            event.recycle()
        }
        SystemClock.sleep(700)
    }

    private fun tap(label: String) {
        var node = await(label) { it.matches(label) && !it.isEditable }
        while (!node.isClickable) node = checkNotNull(node.parent) { "Missing action for $label" }
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        tapAt(bounds.exactCenterX(), bounds.exactCenterY())
    }

    private fun scroll() {
        check(await("scrollable list") { it.isScrollable }.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))
        SystemClock.sleep(750)
    }

    private fun back() {
        check(uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK))
        SystemClock.sleep(650)
    }

    private fun capture(key: String) {
        val image = checkNotNull(uiAutomation.takeScreenshot())
        try {
            check(image.width == 780 && image.height == 1688)
            File(targetContext.cacheDir, "details-$key.png").outputStream().use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            image.recycle()
        }
    }

    private fun AccessibilityNodeInfo.hasValue(value: String): Boolean {
        val normalized = text?.toString()?.map { it.digitToIntOrNull()?.digitToChar() ?: it }?.joinToString("")
        return isEditable && normalized == value
    }

    private fun enter(label: String, value: String) {
        // Compose can expose a row label separately from its editable child.
        val row = Rect()
        await(label).getBoundsInScreen(row)
        val field = await("editable $label") { node ->
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            node.isEditable && (node.matches(label) || bounds.top <= row.centerY() && bounds.bottom >= row.centerY())
        }
        check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
        }))
        await("typed value") { it.hasValue(value) }
    }

    private fun open(key: String, x: Float, y: Float) {
        stage = key
        tapAt(x, y)
        tapAt(390f, 1550f)
        SystemClock.sleep(400)
        capture(key)
    }

    private fun verify(key: String, extra: String, draft: String? = null) {
        if (nodes().none { it.matches(more) }) scroll()
        await(more)
        check(nodes().none { it.matches(extra) }) { "$key exposed $extra" }
        tap(more)
        await(extra)
        if (draft != null) enter(extra, draft)
        capture("$key-open")
        tap(more)
        check(nodes().none { it.matches(extra) }) { "$key failed to collapse" }
        if (draft != null) {
            tap(more)
            await("retained $extra") { it.hasValue(draft) }
            tap(more)
        }
        passed++
    }

    private fun close() {
        back()
        back()
        await("ابزارها")
    }

    override fun onStart() {
        val result = runCatching {
            check(allowed && Build.HARDWARE in setOf("ranchu", "goldfish"))
            startActivitySync(Intent(targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            if (section !in setOf("transaction", "notifications")) {
                tap("ابزارها")
                capture("tools")
            }
            when (section) {
                "notifications" -> {
                    stage = "046"
                    tap("تنظیمات")
                    repeat(5) {
                        if (nodes().none { it.matches("تنظیمات اعلان") }) scroll()
                    }
                    tap("تنظیمات اعلان")
                    await("یادآوری‌های مالی")
                    if (nodes().any { it.matches("لغو") }) {
                        capture("046-rationale")
                        tap("لغو")
                    }
                    await("صفحه قفل")
                    capture(stage)
                    tap("تنظیمات بیشتر")
                    await("ساعات سکوت")
                    capture("046-more")
                    tap("تنظیمات بیشتر")
                    tap("ذخیره تنظیمات")
                    await("تنظیمات")
                    passed++
                }
                "copy" -> {
                    stage = "100"
                    tapAt(390f, 775f)
                    tap("کپی از ماه‌های قبل")
                    await("کپی ۳ بودجه")
                    capture(stage)
                    tap("اجاره / وام")
                    await("کپی ۲ بودجه")
                    back()
                    await("کپی از ماه‌های قبل")
                    passed++
                }
                "recurring" -> {
                    stage = "101"
                    tapAt(620f, 974f)
                    tap("اجاره خانه")
                    tap("افزودن به تراکنش‌ها")
                    await("تأیید و ثبت")
                    capture(stage)
                    back()
                    await("افزودن به تراکنش‌ها")
                    passed++
                }
                "schedule" -> {
                    stage = "039"
                    scroll()
                    tap("اقساط")
                    tap("جدول")
                    await("پرداخت قسط بعدی")
                    capture(stage)
                    tap("پرداخت قسط بعدی")
                    await("ثبت پرداخت")
                    capture("039-review")
                    back()
                    await("پرداخت قسط بعدی")
                    back()
                    await("وام مسکن")
                    passed++
                }
                "status" -> {
                    stage = "078"
                    scroll()
                    tap("چک‌ها")
                    tap("تغییر وضعیت")
                    tap("وصول‌شده")
                    tap("ثبت به عنوان تراکنش")
                    capture(stage)
                    back()
                    await("تغییر وضعیت")
                    passed++
                }
                "lists" -> {
                    stage = "023"
                    tapAt(620f, 974f)
                    await("هزینه ثابت جدید")
                    capture(stage)
                    tap("ثبت‌شده")
                    check(nodes().none { it.matches("اجاره خانه") })
                    tap("ماه بعد")
                    tap("این ماه")
                    await("اجاره خانه")
                    passed++
                    back()

                    stage = "033"
                    tapAt(390f, 974f)
                    await("شیر")
                    capture(stage)
                    tap("مانده")
                    await("شیر")
                    tap("خریداری‌شده")
                    check(nodes().none { it.matches("شیر") })
                    tap("همه")
                    await("شیر")
                    tap("مرتب‌سازی خریدها")
                    tap("اولویت")
                    passed++
                    back()
                    scroll()

                    stage = "017"
                    tap("اقساط")
                    await("وام جدید")
                    capture(stage)
                    tap("نمایش قراردادها و سررسیدها")
                    tap("قراردادها")
                    await("وام مسکن")
                    passed++
                    back()

                    stage = "019"
                    tap("بدهی و طلب")
                    await("ثبت بدهی")
                    capture(stage)
                    tap("طلب‌ها")
                    await("مجموع مطالبات • تومان")
                    tap("همه")
                    await("تسویه آزمایشی") { it.text?.toString()?.contains("تسویه آزمایشی") == true }
                    passed++
                    back()

                    stage = "021"
                    tap("چک‌ها")
                    await("پرداختی")
                    capture(stage)
                    tap("دریافتی")
                    tap("وصول‌شده")
                    tap("وضعیت چک")
                    await("ابطال شده")
                    passed++
                }
                "collections" -> {
                    stage = "035"
                    tapAt(150f, 974f)
                    await("یادداشت قفل‌شده")
                    check(nodes().none { it.matches("PRIVATE_NOTE") || it.matches("PRIVATE_TEXT") })
                    capture(stage)
                    tap("مرتب‌سازی یادداشت‌ها")
                    tap("عنوان")
                    await("یادداشت قفل‌شده")
                    passed++
                    back()
                    stage = "013"
                    scroll()
                    tap("دارایی‌ها")
                    await("طلای ۱۸ عیار")
                    capture(stage)
                    tap("ارز")
                    check(nodes().none { it.matches("طلای ۱۸ عیار") })
                    tap("طلا")
                    await("طلای ۱۸ عیار")
                    tap("ترکیب دارایی‌ها")
                    await("profit") { it.text?.toString()?.startsWith("سود / زیان") == true }
                    tap("ترکیب دارایی‌ها")
                    tap("همه")
                    passed++
                    stage = "087"
                    tap("طلای ۱۸ عیار")
                    tap("مشاهده تاریخچه")
                    await("ویرایش دارایی")
                    capture(stage)
                    tap("نمودار سود و زیان طلای ۱۸ عیار")
                    await("سود / زیان بر اساس قیمت خرید")
                    capture("087-chart")
                    passed++
                }
                "converter", "favorite" -> {
                    stage = "058"
                    scroll()
                    tap("مبدل ارز")
                    await("جابه‌جایی ارزها")
                    tap("جابه‌جایی ارزها")
                    if (section == "converter") {
                        await("افزودن به منتخب‌ها")
                        val field = await("amount") { it.isEditable }
                        check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "۲۵۰")
                        }))
                        SystemClock.sleep(400)
                        tap("جابه‌جایی ارزها")
                        await("حذف از منتخب‌ها")
                        capture(stage)
                        tap("جابه‌جایی ارزها")
                        tap("افزودن به منتخب‌ها")
                        await("حذف از منتخب‌ها")
                    } else {
                        tap("حذف از منتخب‌ها")
                        await("افزودن به منتخب‌ها")
                    }
                    passed++
                }
                "fixture" -> {
                    // Category 6 has child QAchild. Asset 1 has the note QAoriginal.
                    stage = "children"
                    tapAt(390f, 555f)
                    tapAt(540f, 651f)
                    tap("ویرایش")
                    tap("زیردسته‌ها")
                    await("QAchild")
                    capture("children")
                    tap("زیردسته‌ها")
                    check(nodes().none { it.matches("QAchild") })
                    passed++
                    back()
                    close()

                    stage = "asset-edit"
                    scroll()
                    tap("دارایی‌ها")
                    tap("طلای ۱۸ عیار")
                    tap("ویرایش دارایی")
                    tap(more)
                    await("existing description") { it.hasValue("QAoriginal") }
                    enter("توضیحات", "QAedited")
                    capture(stage)
                    tap(more)
                    tap("ذخیره")
                    await("دارایی جدید")
                    passed++
                }
                "edit", "persist" -> {
                    for ((key, x, row) in listOf(Triple("065", 630f, 894f), Triple("066", 390f, 651f), Triple("068", 145f, 536f))) {
                        stage = key
                        tapAt(x, 555f)
                        tapAt(540f, row)
                        tap("ویرایش")
                        if (key == "066") await("زیردسته‌ها")
                        if (key == "068") await("آیکن")
                        if (section == "persist") {
                            tap(more)
                            enter("توضیحات", "qa$key")
                            tap(more)
                            tap("ذخیره تغییرات")
                            await("ویرایش")
                            check(nodes().none { it.matches("ذخیره تغییرات") })
                            passed++
                        } else {
                            capture(key)
                            verify(key, "توضیحات", "test456")
                            back()
                        }
                        close()
                    }
                }
                "transaction" -> {
                    stage = "003"
                    tap("افزودن تراکنش")
                    await("تمام")
                    for (digit in listOf("۴", "۸", "۰", "۰۰۰")) tap(digit)
                    capture(stage)
                    tap("تمام")
                    tap("جزئیات و پیوست‌ها")
                    await("یادداشت")
                    await("گالری")
                    capture("003-open")
                    tap("جزئیات و پیوست‌ها")
                    check(nodes().none { it.matches("گالری") })
                    passed++
                }
                "asset" -> {
                    stage = "014"
                    scroll()
                    tap("دارایی‌ها")
                    tapAt(390f, 1550f)
                    await("ثبت به عنوان تراکنش")
                    capture(stage)
                    tap("معامله")
                    tap("فروش")
                    await("فروش")
                    tap("معامله")
                    tap("خرید")
                    verify(stage, "توضیحات", "asset42")
                    tap("ثبت به عنوان تراکنش")
                    verify("014-linked", "افراد مرتبط")
                }
                "invalid" -> {
                    stage = "invalid"
                    scroll()
                    tap("اقساط")
                    tapAt(390f, 1550f)
                    enter("تعداد کل اقساط", "2")
                    tap(more)
                    enter("اقساط پرداخت شده", "3")
                    tap(more)
                    await("تعداد اقساط پرداخت‌شده باید بین صفر و تعداد کل اقساط باشد.")
                    tap("ذخیره")
                    await("اقساط پرداخت شده")
                    capture("018-invalid")
                    passed++
                }
                "records" -> {
                    for ((key, x) in listOf("source" to 630f, "category" to 390f, "tag" to 145f)) {
                        open(key, x, 555f)
                        if (key == "tag") {
                            tap("رنگ")
                            tap("رنگ")
                            tap("آیکن")
                            tap("آیکن")
                        }
                        if (key == "category") {
                            tap("نوع")
                            tap("درآمد")
                            await("درآمد")
                        }
                        verify(key, "توضیحات", "qa123")
                        close()
                    }
                }
                "forms" -> {
                    open("024", 620f, 974f)
                    verify("024", "تاریخ پایان")
                    close()
                    open("037", 390f, 775f)
                    verify("037", "افراد مرتبط")
                    close()
                    open("038", 155f, 765f)
                    verify("038", "شروع")
                    close()
                    open("034", 390f, 975f)
                    verify("034", "یادداشت")
                }
                "loans" -> {
                    scroll()
                    stage = "018"
                    tap("اقساط")
                    tapAt(390f, 1550f)
                    capture(stage)
                    verify(stage, "اقساط پرداخت شده", "3")
                    tap("ذخیره")
                    await("لطفاً تمام فیلدها را پر کنید.")
                    close()
                    stage = "020"
                    tap("بدهی و طلب")
                    tapAt(390f, 1550f)
                    capture(stage)
                    verify(stage, "برچسب‌ها")
                    tap("یادآور")
                    val clock = Regex("[۰-۹0-9]{1,2}:[۰-۹0-9]{2}")
                    val time = await("reminder time") { it.text?.toString()?.matches(clock) == true }.text.toString()
                    tap("تاریخ سررسید")
                    tap("تایید")
                    await(time)
                    capture("020-time")
                    close()
                    stage = "022"
                    tap("چک‌ها")
                    tapAt(390f, 1550f)
                    capture(stage)
                    verify(stage, "برچسب‌ها")
                }
                else -> error("Unknown test section")
            }
        }
        if (allowed && result.isFailure && stage.isNotEmpty()) runCatching { capture("failure-$section") }
        finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED, Bundle().apply {
            putInt("tests", passed + if (result.isSuccess) 0 else 1)
            putInt("failures", if (result.isSuccess) 0 else 1)
            result.exceptionOrNull()?.let { putString("failure_details", it.stackTraceToString()) }
        })
    }
}
