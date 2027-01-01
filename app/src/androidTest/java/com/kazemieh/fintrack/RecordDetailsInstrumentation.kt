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
import com.kazemieh.common.DateFilterHelper
import com.kazemieh.common.DateFilterType
import com.kazemieh.common.separateWithCommas
import com.kazemieh.common.persiandatetime.extensions.persianMonth
import kotlinx.datetime.TimeZone
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.io.File
import kotlinx.coroutines.flow.first
import com.kazemieh.common.model.Source
import com.kazemieh.common.model.SyncStatus
import com.kazemieh.common.model.TransactionType
import com.kazemieh.common.persiandatetime.extensions.toPersianDateTime
import com.kazemieh.domain.usecase.*
import com.kazemieh.installment.ui.InstallmentIntent
import com.kazemieh.installment.ui.InstallmentViewModel

/** Persian FTDesign fixture, 390 × 844 dp, default tool order. Persistence scenarios require a disposable fixture. */
class RecordDetailsInstrumentation : Instrumentation() {
    private var allowed = false
    private var section = ""
    private var forecastPermissionDenied = false
    private var passed = 0
    private var stage = ""
    private val more = "اطلاعات بیشتر"

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        allowed = arguments?.getString("snapshotOwned") == "true" && arguments.getString("language") == "fa"
        section = arguments?.getString("section").orEmpty()
        forecastPermissionDenied = arguments?.getString("forecastPermissionDenied") == "true"
        if (section.startsWith("settingsReview") || section.startsWith("finance") || section in setOf("expenseReportReference", "firstTransactionReference", "marketRefreshReference", "advisorReference", "converterRecordActions", "goalRecordActions", "toolRecordActions", "assetRecordActions", "noteRecordActions", "commonListOptions", "fixedExpenseFilterIcon", "budgetListOrder", "budgetDetailDelete", "budgetDetailDeleteSeries", "monthlyTransactionGroups", "deleteMovePicker", "deleteMoveCommit", "lockRecovery", "relatedCommitments", "sourceInfoEdits", "relatedTransactionReceipts", "otherTransactionReceipts", "descriptionDirection", "entityDetailActions", "entityReorderMenu", "sourceNumberKinds", "dateTimePickerDesign", "datePickerBounds", "profileDesign", "periodMonthNames", "periodMonthTools", "transactionSelection", "dashboardReference", "frequentLoan", "frequentNote", "frequentBudget", "frequentFilter", "frequentTransaction", "filterAcceptance", "smsAcceptance", "smsDesign", "dashboard", "dashboardIgnored", "portsPhone", "portsForms", "portsNumbers", "converterDesign", "converterRestore", "marketDesign", "assetDesign", "checkDesign", "debtDesign", "loanDesign", "shopDesign", "fixedDesign", "goalDesign", "budgets", "budgetForm", "budgetCopy", "people", "personForm", "tags", "tagForm", "categories", "categoryForm", "sources", "sourceHome", "persist", "fixture", "groupLedger", "split", "splitManual", "forecast")) allowed = allowed && arguments?.getString("disposableFixture") == "true"
        start()
    }

    private data class LedgerSnapshot(val source: Long, val destination: Long, val transactions: Long)

    private fun ledgerSnapshot(): LedgerSnapshot = kotlinx.coroutines.runBlocking {
        val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.TransactionRepository>()
        LedgerSnapshot(checkNotNull(repo.getSourceById(1)).balance,
            checkNotNull(repo.getSourceById(2)).balance, repo.getTransactionCount())
    }

    private fun confirmTwice(label: String) {
        var action = await(label)
        while (!action.isClickable) action = checkNotNull(action.parent) { "No confirmation action for $label" }
        check(action.isEnabled && action.performAction(AccessibilityNodeInfo.ACTION_CLICK))
        action.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun waitForLedger(expected: LedgerSnapshot) {
        repeat(60) {
            if (ledgerSnapshot() == expected) {
                SystemClock.sleep(800)
                check(ledgerSnapshot() == expected) { "Repeated confirmation changed the ledger: ${ledgerSnapshot()}" }
                return
            }
            SystemClock.sleep(150)
        }
        error("$stage expected $expected, got ${ledgerSnapshot()}")
    }

    private fun reportFinancial(frame: String, before: LedgerSnapshot, detail: String = "") {
        sendStatus(0, Bundle().apply { putString("ledger", "$frame $before -> ${ledgerSnapshot()} $detail".trimEnd()) })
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

    private fun documentNode(description: String, matches: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo {
        repeat(40) {
            if (Build.VERSION.SDK_INT >= 33) uiAutomation.clearCache()
            val root = uiAutomation.rootInActiveWindow
            fun find(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
                if (node.isVisibleToUser && matches(node)) return node
                for (index in 0 until node.childCount) node.getChild(index)?.let { find(it)?.let { found -> return found } }
                return null
            }
            if (root?.packageName?.contains("documentsui") == true) find(root)?.let { return it }
            SystemClock.sleep(250)
        }
        error("$stage missing document control $description")
    }

    private fun testSmsAcceptance() {
        stage = section
        val koin = org.koin.java.KoinJavaComponent.getKoin()
        val drafts = koin.get<com.kazemieh.domain.repository.SmsDraftRepository>()
        val transactions = koin.get<com.kazemieh.domain.repository.TransactionRepository>()
        val before = kotlinx.coroutines.runBlocking { transactions.getTransactionCount() }
        tap("۲ پیامک بانکی در انتظار تأیید")
        capture("sms-review")
        fun reveal(label: String) {
            repeat(8) {
                if (nodes().any { it.matches(label) }) return
                scroll()
            }
            await(label)
        }
        reveal("نادیده گرفتن")
        tap("نادیده گرفتن")
        await("نادیده‌گرفته‌شده‌ها (۱)")
        kotlinx.coroutines.runBlocking {
            val ignored = listOfNotNull(drafts.getSmsDraftById(1), drafts.getSmsDraftById(2))
                .single { it.ignoredAt != null }
            check(!ignored.isUsed && transactions.getTransactionCount() == before)
        }
        tap("نادیده‌گرفته‌شده‌ها (۱)")
        await("این پیامک‌ها تا ۳۰ روز پس از نادیده‌گرفتن قابل ثبت‌اند و سپس خودکار پاک می‌شوند.")
        capture("sms-ignored")
        tap("پیامک‌های جدید (۱)")
        val submit = "تأیید و ثبت هزینه"
        await("زمان پیامک")
        await(submit)
        capture("sms-register-action")
        tap(submit)
        reveal("پیامک منتظر ثبت وجود ندارد.")
        kotlinx.coroutines.runBlocking {
            check(transactions.getTransactionCount() == before + 1)
            val posted = listOfNotNull(drafts.getSmsDraftById(1), drafts.getSmsDraftById(2))
                .single { it.isUsed }
            check(posted.ignoredAt == null)
            val transaction = transactions.getAllTransactions().single {
                it.sourceId == posted.sourceId && it.categoryId == posted.categoryId &&
                    it.timeStamp == posted.timeStamp && it.amount == posted.amount / 10
            }
            check(transaction.type == posted.type)
        }
        capture("sms-registered")
        passed++

        tap("نادیده‌گرفته‌شده‌ها (۱)")
        reveal("بازگشت به پیامک‌های جدید")
        capture("sms-return-to-pending")
        tap("بازگشت به پیامک‌های جدید")
        await("پیامک‌های جدید (۱)")
        val restored = kotlinx.coroutines.runBlocking {
            check(transactions.getTransactionCount() == before + 1)
            listOfNotNull(drafts.getSmsDraftById(1), drafts.getSmsDraftById(2))
                .single { !it.isUsed }
                .also { check(it.ignoredAt == null) }
        }
        passed++

        val secondId = kotlinx.coroutines.runBlocking {
            drafts.addSmsDraft(restored.copy(id = 0, timeStamp = restored.timeStamp + 300_000L))
        }
        tap("پیامک‌های جدید (۲)")
        val batch = "ثبت سریع همه (۲ آماده)"
        reveal(batch)
        tap(batch)
        await("پیامک منتظر ثبت وجود ندارد.")
        kotlinx.coroutines.runBlocking {
            check(transactions.getTransactionCount() == before + 3)
            check(drafts.getSmsDraftById(restored.id)?.isUsed == true)
            check(drafts.getSmsDraftById(secondId)?.isUsed == true)
        }
        capture("sms-batch-registered")
        passed++

        val duplicateId = kotlinx.coroutines.runBlocking {
            drafts.addSmsDraft(restored.copy(id = 0))
        }
        await("پیامک‌های جدید (۱)")
        tap(submit)
        await("احتمال ثبت تکراری")
        await("بررسی تراکنش قبلی")
        capture("sms-duplicate")
        tap("نادیده گرفتن پیش‌نویس")
        await("نادیده‌گرفته‌شده‌ها (۱)")
        kotlinx.coroutines.runBlocking {
            val duplicate = checkNotNull(drafts.getSmsDraftById(duplicateId))
            check(duplicate.ignoredAt != null && !duplicate.isUsed)
            check(transactions.getTransactionCount() == before + 3)
        }
        passed++
    }

    private fun testFilterAcceptance() {
        stage = section
        val matching = "خرید سوپرمارکت"
        val otherCategory = "خرج دستهٔ دیگر"
        val otherSource = "خرج منبع دیگر"
        val income = "حقوق آذر"
        val apply = "نمایش تراکنش‌ها"
        fun reveal(label: String) {
            repeat(8) {
                if (nodes().any { it.matches(label) }) return
                scroll()
            }
            await(label)
        }
        tap("تراکنش‌ها")
        tap("فیلتر")
        await(apply)
        capture("filter-initial")
        tap("خرج")
        reveal("ملت")
        tap("ملت")
        reveal("خوراک")
        tap("خوراک")
        capture("filter-combined")
        tap(apply)
        await("خوراک")
        await("خالص")
        await("filtered expenses 640,000") { it.text?.toString()?.replace('٬', ',') == "۶۴۰,۰۰۰" }
        capture("filter-summary")
        reveal(matching)
        reveal("کافه باغ")
        check(nodes().none { it.matches(otherCategory) || it.matches(otherSource) || it.matches(income) })
        capture("filter-results")

        tap("فیلتر")
        await(apply)
        capture("filter-combined-top")
        tap("پاک کردن همه")
        await(apply)
        capture("filter-cleared")
        tap(apply)
        for (description in listOf(income, otherCategory, otherSource)) reveal(description)
        check(nodes().none { it.matches("پاک کردن همه") })
        capture("filter-results-cleared")
        passed++
    }

    private fun testDeleteMoves() {
        val ledger = org.koin.java.KoinJavaComponent.getKoin()
            .get<com.kazemieh.domain.repository.TransactionRepository>()
        val targetPerson = kotlinx.coroutines.runBlocking {
            ledger.addPerson(com.kazemieh.common.model.Person(name = "شخص آزمایشی مقصد"))
        }
        val dbPath = targetContext.getDatabasePath("fintrack.db")
        fun db() = android.database.sqlite.SQLiteDatabase.openDatabase(
            dbPath.absolutePath, null, android.database.sqlite.SQLiteDatabase.OPEN_READWRITE
        )
        fun count(query: String, vararg args: Long): Long =
            db().use { connection ->
                connection.rawQuery(query, args.map(Long::toString).toTypedArray()).use {
                    check(it.moveToFirst())
                    it.getLong(0)
                }
            }

        db().use { connection ->
            connection.execSQL("INSERT OR IGNORE INTO installment_person SELECT id, 1 FROM installment WHERE syncStatus != 2")
            connection.execSQL("INSERT OR IGNORE INTO fixed_expense_person SELECT id, 1 FROM fixed_expense WHERE syncStatus != 2")
            connection.execSQL("INSERT OR IGNORE INTO installment_tag SELECT id, 1 FROM installment WHERE syncStatus != 2")
            connection.execSQL("INSERT OR IGNORE INTO fixed_expense_tag SELECT id, 1 FROM fixed_expense WHERE syncStatus != 2")
            connection.execSQL("INSERT OR IGNORE INTO debt_tag SELECT id, 1 FROM debt WHERE syncStatus != 2")
            connection.execSQL("INSERT OR IGNORE INTO note_tag SELECT id, 1 FROM note_table WHERE syncStatus != 2")
            connection.execSQL("INSERT OR IGNORE INTO shopping_item_tag SELECT id, 1 FROM shopping_item_table WHERE syncStatus != 2")
            connection.execSQL("UPDATE shopping_item_table SET categoryId = 7 WHERE categoryId IS NULL")
        }
        val initial = ledgerSnapshot()
        fun move(tool: String, from: String, to: String, action: String) {
            stage = "$section $tool"
            if (nodes().none { it.matches(tool) }) scroll()
            tap(tool)
            tap(from)
            tap("عملیات $from")
            tap("حذف")
            val option = await(action) { it.text?.toString()?.trim() == action }
            val bounds = Rect().also(option::getBoundsInScreen)
            tapAt(bounds.exactCenterX(), bounds.exactCenterY())
            val field = await("destination field") { node ->
                val text = node.text?.toString().orEmpty()
                text.contains("انتخاب کنید") || text.contains("اضافه کنید") || text == "انتخاب برچسب"
            }
            tap(field.text.toString())
            tap(to)
            capture("delete-move-confirm-${tool.hashCode()}")
            confirmTwice("تایید")
            SystemClock.sleep(400)
            check(nodes().none { it.matches("عملیات $from") })
            back()
            await("ابزارها")
        }

        move("منابع مالی", "سامان", "ملت", "انتقال به یک منبع دیگر")
        check(count("SELECT count(*) FROM transactions WHERE syncStatus != 2 AND (sourceId = 2 OR sourceEndId = 2)") == 0L)
        kotlinx.coroutines.runBlocking {
            check(ledger.getSourceById(1)?.balance == initial.source + initial.destination)
            check(ledger.getDefaultSource()?.id == 1L)
            check(ledger.getTransactionCount() == initial.transactions)
        }
        passed++

        move("دسته‌ها", "حمل‌ونقل", "خوراک", "انتقال به یک دسته‌بندی دیگر")
        check(count("SELECT count(*) FROM shopping_item_table WHERE categoryId = 7 AND syncStatus != 2") == 0L)
        check(count("SELECT count(*) FROM shopping_item_table WHERE categoryId = 6 AND syncStatus != 2") > 0L)
        kotlinx.coroutines.runBlocking { check(ledger.getDefaultCategory(TransactionType.EXPENSE).id == 6L) }
        passed++

        val personTables = listOf("transaction_person", "installment_person", "fixed_expense_person", "debt", "check_table")
        val people = personTables.associateWith { count("SELECT count(*) FROM $it WHERE personId = 1") }
        move("اشخاص", "مریم احمدی", "شخص آزمایشی مقصد", "انتقال به شخص دیگر")
        for ((table, total) in people) {
            check(count("SELECT count(*) FROM $table WHERE personId = ?", targetPerson) == total) { table }
            check(count("SELECT count(*) FROM $table WHERE personId = 1") == 0L) { table }
        }
        passed++

        val tagTables = listOf("transaction_tag", "installment_tag", "fixed_expense_tag", "debt_tag", "note_tag", "shopping_item_tag")
        val tags = tagTables.associateWith { count("SELECT count(*) FROM $it WHERE tagId IN (1, 2)") }
        move("برچسب‌ها", "کار", "تفریح", "انتقال به برچسب دیگر")
        for ((table, total) in tags) {
            check(count("SELECT count(*) FROM $table WHERE tagId = 2") == total) { table }
            check(count("SELECT count(*) FROM $table WHERE tagId = 1") == 0L) { table }
        }
        kotlinx.coroutines.runBlocking {
            check(ledger.getSourceById(1)?.balance == initial.source + initial.destination)
            check(ledger.getTransactionCount() == initial.transactions)
        }
        passed++
    }

    private fun testLockRecovery() {
        stage = section
        await("رمز را وارد کنید")
        tap("رمز را فراموش کردم")
        await("بازیابی رمز عبور")
        await("Test question")
        fun answer(text: String) {
            val field = await("recovery answer") { it.isEditable }
            check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
            }))
            tap("بررسی پاسخ")
        }
        answer("Incorrect synthetic answer")
        await("incorrect answer error") { it.text?.toString()?.contains("اشتباه") == true }
        capture("pin-recovery-wrong")
        answer("Test answer")
        await("خانه")
        val preferences = org.koin.java.KoinJavaComponent.getKoin().get<PreferenceUseCases>()
        check(!preferences.getBooleanPreference(com.kazemieh.preferences.FinTrackPreferences.PREF_LOCK_ENABLED, true))
        check(!preferences.getBooleanPreference(com.kazemieh.preferences.FinTrackPreferences.PREF_BIOMETRIC_ENABLED, true))
        passed++
    }

    private fun runForecastAlertWorker() {
        val workManager = androidx.work.WorkManager.getInstance(targetContext)
        val request = androidx.work.OneTimeWorkRequestBuilder<com.kazemieh.notifications.BalanceAlertWorker>().build()
        workManager.enqueue(request).result.get(10, java.util.concurrent.TimeUnit.SECONDS)
        val deadline = SystemClock.elapsedRealtime() + 15000
        while (SystemClock.elapsedRealtime() < deadline) {
            val state = workManager.getWorkInfoById(request.id).get(5, java.util.concurrent.TimeUnit.SECONDS)?.state
            if (state?.isFinished == true) break
            SystemClock.sleep(150)
        }
        check(workManager.getWorkInfoById(request.id).get(5, java.util.concurrent.TimeUnit.SECONDS)?.state ==
            androidx.work.WorkInfo.State.SUCCEEDED)
    }

    private fun verifyForecastAlertIsNotRepeated(postTime: Long) {
        val notificationManager = targetContext.getSystemService(android.app.NotificationManager::class.java)
        repeat(2) {
            runForecastAlertWorker()
            val alert = notificationManager.activeNotifications.single { it.id == 615008 }
            check(alert.postTime == postTime) { "The balance alert was posted again for the same shortfall" }
        }
    }

    private fun AccessibilityNodeInfo.matches(label: String) =
        text?.toString()?.trimEnd('*', ' ') == label || contentDescription?.toString() == label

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

    private fun enterSheetAmount(field: String, amount: String) {
        val amountNode = await(field) { it.contentDescription?.toString() == field && it.isClickable }
        val bounds = Rect().also(amountNode::getBoundsInScreen)
        tapAt(bounds.exactCenterX(), bounds.exactCenterY())
        await("رقم ۱")
        if (nodes().any { it.isEnabled && it.matches("پاک‌کردن") }) tap("پاک‌کردن")
        for (digit in amount) {
            tap(if (digit == '.') "٫" else "رقم " + "۰۱۲۳۴۵۶۷۸۹"[digit.digitToInt()])
        }
        tap("تمام")
    }

    private fun confirmPickedDate() {
        val label = await("confirm selected date") {
            it.text?.toString()?.startsWith("تایید ") == true && it.isEnabled
        }.text.toString()
        tap(label)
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
            check((image.width == 780 && image.height in setOf(1688, 1920, 1924, 2422)) ||
                (image.width == 640 && image.height == 1500))
            File(targetContext.cacheDir, "details-$key.png").outputStream().use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            image.recycle()
        }
    }

    private fun amountFooterBottom(): Int {
        val footer = Rect()
        var button = await("تمام")
        while (!button.isClickable) button = checkNotNull(button.parent)
        button.getBoundsInScreen(footer)
        val height = checkNotNull(uiAutomation.takeScreenshot()).let { screenshot ->
            screenshot.height.also { screenshot.recycle() }
        }
        check(height - footer.bottom in 0..80) { "Amount action is away from the bottom: $footer of $height" }
        return footer.bottom
    }

    private fun AccessibilityNodeInfo.hasValue(value: String): Boolean {
        val normalized = text?.toString()?.map { it.digitToIntOrNull()?.digitToChar() ?: it }?.joinToString("")
            ?.replace('٫', '.')
        return isEditable && (normalized == value ||
            (value.all(Char::isDigit) && normalized?.replace(",", "")?.replace("٬", "") == value))
    }

    private fun enter(label: String, value: String, displayed: String = value) {
        // Compose can expose a row label separately from its editable child.
        val row = Rect()
        await(label).getBoundsInScreen(row)
        val field = await("editable $label") { node ->
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            node.isEditable && (node.matches(label) || bounds.top <= row.centerY() && bounds.bottom >= row.centerY())
        }
        setField(field, value, displayed)
    }

    private fun setField(field: AccessibilityNodeInfo, value: String, displayed: String = value) {
        check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
        }))
        await("typed value") { it.hasValue(displayed) }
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

    private fun monthName(type: DateFilterType = DateFilterType.THIS_MONTH): String {
        val zone = TimeZone.currentSystemDefault()
        val start = checkNotNull(DateFilterHelper.getRange(type, timeZone = zone)).start
        return DateFilterHelper.persianDateFromMillis(start, zone).persianMonth().displayName
    }

    override fun onStart() {
        val result = runCatching {
            check(allowed && Build.HARDWARE in setOf("ranchu", "goldfish"))
            startActivitySync(Intent(targetContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            if (!section.startsWith("settingsReview") && section !in setOf("lockRecovery", "financeTransfer", "financeDelete", "financeCurrency", "expenseReportReference", "firstTransactionReference", "dateTimePickerDesign", "profileDesign", "periodMonthNames", "transactionSelection", "dashboardReference", "frequentFilter", "frequentTransaction", "filterAcceptance", "smsAcceptance", "smsDesign", "dashboard", "dashboardIgnored", "sourceHome", "transaction", "notifications", "digits", "rial", "server", "export")) {
                tap("ابزارها")
                capture("tools")
            }
            when (section) {
                "digits", "rial", "server", "export" -> {
                    stage = section
                    if (section != "export") {
                        tap("تنظیمات")
                        await("واحد پول")
                    }
                    when (section) {
                        "digits" -> {
                            tap("تنظیمات بیشتر")
                            tap("تنظیمات متن")
                            await("نمایش ارقام فارسی")
                            capture("095")
                            val toggle = await("digit toggle") { it.isCheckable }
                            check(toggle.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                            await("latin digits") { it.text?.toString()?.contains("480") == true }
                            tap("تنظیمات بیشتر")
                            await("فونت برنامه")
                            tap("اعمال")
                            passed++
                        }
                        "export" -> {
                            val koin = org.koin.java.KoinJavaComponent.getKoin()
                            val ledger = koin.get<com.kazemieh.domain.repository.TransactionRepository>()
                            val backup = koin.get<com.kazemieh.backup_export.BackupManager>()
                            val platform = koin.get<com.kazemieh.backup_export.PlatformExporter>()
                            kotlinx.coroutines.runBlocking {
                                val item = ledger.observeTransactions(com.kazemieh.common.model.TransactionFilterParams(),
                                    com.kazemieh.common.model.PageRequest(1, 0)).first().items.single()
                                val sample = listOf(item.copy(persons = listOf(com.kazemieh.common.model.Person(name = "=A1"))))
                                check("=A1" !in backup.exportToCsv(sample, false))
                                val csv = backup.exportToCsv(sample, true)
                                check("'=A1" in csv)
                                val file = java.io.File(checkNotNull(platform.exportToCsv(csv)))
                                try {
                                    check(file.extension == "csv" && file.readText() == csv)
                                } finally {
                                    file.delete()
                                }
                            }
                            passed++
                            tap(if (nodes().any { it.matches("تراکنش‌ها") }) "تراکنش‌ها" else "تراکنش")
                            await("خروجی تراکنش‌ها")
                            capture("002-view")
                            tap("خروجی تراکنش‌ها")
                            await("نمایش نام اشخاص")
                            val range = com.kazemieh.common.DateFilterHelper.getRange(com.kazemieh.common.DateFilterType.THIS_MONTH)!!
                            val end = com.kazemieh.designsystem.formatCalendarDate(range.end, com.kazemieh.designsystem.CalendarSystem.JALALI)
                            await("month end") { it.text?.contains(end) == true }
                            capture("080")
                            val toggle = await("names") { it.isCheckable }
                            val previous = toggle.isChecked
                            check(toggle.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                            await("names changed") { it.isCheckable && it.isChecked != previous }
                            back()
                            passed++
                        }
                        "rial" -> {
                            tap("واحد پول")
                            check(await("search") { it.isEditable }.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "IRR")
                            }))
                            SystemClock.sleep(600)
                            tap("IRR")
                            await("هر تومان")
                            capture("099")
                            back()
                            passed++
                        }
                        else -> {
                            tap("پشتیبان‌گیری و بازیابی")
                            tap("تنظیمات سرور")
                            await("آزمایش اتصال")
                            capture("098")
                            back()
                            passed++
                        }
                    }
                }
                "entityReorderMenu" -> {
                    val lists = listOf(
                        Triple("منابع مالی", "منابع", "سامان"),
                        Triple("دسته‌ها", "دسته‌ها", "خوراک"),
                        Triple("اشخاص", "اشخاص", "مریم احمدی"),
                        Triple("برچسب‌ها", "برچسب‌ها", "کار")
                    )
                    val setDefault = "انتخاب به‌عنوان پیش‌فرض"
                    for ((tool, title, row) in lists) {
                        stage = "$section $title"
                        if (nodes().none { it.matches(tool) }) scroll()
                        tap(tool)
                        await(row)
                        await("پرکاربردها")
                        check(nodes().none { it.matches("تغییر ترتیب") || it.matches("جابه‌جایی") })
                        val actions = "عملیات $title"
                        if (title == "منابع") capture("entity-reorder-list")
                        tap(actions)
                        await("بستن")
                        await("جابه‌جایی")
                        check(nodes().none { it.matches("ویرایش و مرتب‌سازی") })
                        if (title == "منابع") capture("entity-reorder-menu")
                        back()
                        await(row)
                        check(nodes().none { it.matches("جابه‌جایی") })
                        tap(actions)
                        tap("جابه‌جایی")
                        await("تمام")
                        await(row)
                        check(nodes().none { it.matches(actions) })
                        tap("تمام")
                        await(actions)
                        await(row)
                        check(nodes().none { it.matches("تغییر ترتیب") || it.matches("جابه‌جایی") })
                        val actionRow = if (title == "دسته‌ها") "حمل‌ونقل" else row
                        tap("عملیات $actionRow")
                        await("بستن")
                        await("ویرایش")
                        if (title == "منابع" || title == "دسته‌ها") {
                            await(setDefault)
                            if (title == "منابع") capture("source-default-action")
                            tap(setDefault)
                            await("عملیات $actionRow")
                            val repository = org.koin.java.KoinJavaComponent.getKoin()
                                .get<com.kazemieh.domain.repository.TransactionRepository>()
                            kotlinx.coroutines.runBlocking {
                                if (title == "منابع") {
                                    val sources = repository.observeSources().first()
                                    check(sources.single { it.isDefault }.name == actionRow)
                                } else {
                                    check(repository.searchCategories(actionRow).first().single().isDefault)
                                }
                            }
                            tap("عملیات $actionRow")
                            await("ویرایش")
                            check(nodes().none { it.matches(setDefault) })
                        }
                        back()
                        await(row)
                        back()
                        passed++
                    }
                }
                "relatedTransactionReceipts", "otherTransactionReceipts" -> {
                    val purchase = "خرید سوپرمارکت"
                    val receipt = "رسید تراکنش"
                    fun reveal(label: String) {
                        repeat(8) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }
                    fun openReceipt(key: String) {
                        reveal(purchase)
                        tap(purchase)
                        await(receipt)
                        await(purchase)
                        await("ویرایش تراکنش")
                        capture("transaction-receipt-$key")
                        tap("عملیات $receipt")
                        await("حذف تراکنش")
                        if (key == "budget") capture("record-actions-transaction")
                        back()
                        await(receipt)
                    }
                    fun returnToList() {
                        back()
                        await(purchase)
                        check(nodes().none { it.matches(receipt) })
                        passed++
                    }

                    if (section == "relatedTransactionReceipts") {
                        val routes = listOf(
                            Triple("بودجه‌ها", "خوراک", "budget"),
                            Triple("منابع مالی", "ملت", "source"),
                            Triple("اشخاص", "مریم احمدی", "person"),
                            Triple("دسته‌ها", "خوراک", "category"),
                            Triple("برچسب‌ها", "کار", "tag")
                        )
                        for ((tool, row, key) in routes) {
                            stage = "$section $key"
                            reveal(tool)
                            tap(tool)
                            reveal(row)
                            tap(row)
                            if (key == "person") tap("تراکنش‌ها")
                            openReceipt(key)
                            when (key) {
                                "budget" -> {
                                    tap("عملیات $receipt")
                                    tap("حذف تراکنش")
                                    await("حذف این تراکنش؟")
                                    await(purchase)
                                    capture("receipt-deletion-reference")
                                    tap("لغو")
                                    await(receipt)
                                    returnToList()
                                }
                                "source" -> {
                                    tap("ویرایش تراکنش")
                                    await("ذخیره تغییرات")
                                    returnToList()
                                }
                                else -> returnToList()
                            }
                            back()
                            await(row)
                            back()
                            await("ابزارها")
                        }
                    } else {
                        stage = "$section dashboard"
                        tap("خانه")
                        openReceipt("dashboard")
                        returnToList()
                        stage = "$section ledger"
                        val tab = await("transactions tab") { it.matches("تراکنش‌ها") || it.matches("تراکنش") }
                        tap(checkNotNull(tab.text).toString())
                        openReceipt("ledger")
                        returnToList()
                        stage = "$section search"
                        tap("جستجو")
                        setField(await("transaction search") { it.isEditable }, purchase)
                        openReceipt("search")
                        returnToList()
                    }
                }
                "monthlyTransactionGroups" -> {
                    val data = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.data_contract.datasource.TransactionLocalDataSource>()
                    val labels = listOf("خرید آزمایشی اول", "خرید آزمایشی دوم", "خرید آزمایشی سوم")
                    val older = "خرید آزمایشی ماه قبل"
                    val dayMillis = 86_400_000L
                    kotlinx.coroutines.runBlocking {
                        val transactions = data.getAllTransactions()
                        val sample = transactions.first { it.sourceId == 1L && it.categoryId == 6L }
                        val maxId = transactions.maxOf { it.id }
                        val latest = transactions.maxOf { it.timeStamp }
                        for ((index, label) in (labels + older).withIndex()) {
                            val offsetDays = if (label == older) 20 else 60
                            data.insertFullTransaction(sample.copy(
                                id = maxId + index + 1,
                                description = label,
                                timeStamp = latest + offsetDays * dayMillis - index * 1000L
                            ))
                        }
                    }
                    fun rowBounds(label: String): Rect {
                        var node = await(label)
                        while (!node.isClickable) node = checkNotNull(node.parent)
                        return Rect().also(node::getBoundsInScreen)
                    }
                    for ((tool, row, key) in listOf(
                        Triple("منابع مالی", "ملت", "source"),
                        Triple("دسته‌ها", "خوراک", "category")
                    )) {
                        stage = "$section $key"
                        if (nodes().none { it.matches(tool) }) scroll()
                        tap(tool)
                        tap(row)
                        val card = labels.map(::rowBounds)
                        check(card.zipWithNext().all { (above, below) ->
                            above.bottom == below.top && above.left == below.left && above.right == below.right
                        }) { "Transaction rows have inconsistent spacing inside a month: $card" }
                        val olderRow = rowBounds(older)
                        check(olderRow.top > card.last().bottom)
                        capture("monthly-transaction-groups-$key")
                        tap(labels.last())
                        await("ویرایش تراکنش")
                        back()
                        await(labels.last())
                        back()
                        await(row)
                        back()
                        await("ابزارها")
                        passed++
                    }
                }
                "relatedCommitments" -> {
                    val records = listOf(
                        Triple("منابع مالی", "ملت", "source"),
                        Triple("دسته‌ها", "خوراک", "category"),
                        Triple("اشخاص", "مریم احمدی", "person"),
                        Triple("برچسب‌ها", "کار", "tag")
                    )
                    fun selectSection(label: String) {
                        repeat(3) {
                            if (nodes().any { it.matches(label) }) {
                                tap(label)
                                return
                            }
                            val tabs = await("commitment tabs") { node ->
                                val bounds = Rect()
                                node.getBoundsInScreen(bounds)
                                node.isScrollable && bounds.width() > bounds.height()
                            }
                            check(tabs.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))
                            SystemClock.sleep(400)
                        }
                        error("Missing commitment tab $label")
                    }
                    fun reveal(label: String, matches: (AccessibilityNodeInfo) -> Boolean = { it.matches(label) }): AccessibilityNodeInfo {
                        for (direction in listOf(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) {
                            repeat(4) {
                                val visible = nodes()
                                visible.firstOrNull(matches)?.let { return it }
                                val list = visible.lastOrNull { it.isScrollable } ?: return@repeat
                                if (list.performAction(direction)) SystemClock.sleep(450)
                            }
                        }
                        return await(label, matches)
                    }
                    for ((tool, name, key) in records) {
                        stage = "$section $key"
                        if (nodes().none { it.matches(tool) }) scroll()
                        tap(tool)
                        tap(name)
                        if (key == "person") {
                            await("مشاهده همه")
                            capture("commitments-person-preview")
                            tap("مشاهده همه")
                        } else {
                            tap("تعهدات")
                        }
                        reveal("طلب")
                        reveal("بدهی")
                        val debtDescription = reveal("linked debt") {
                            it.text?.startsWith("قرض آزمون") == true
                        }.text.toString()
                        capture("commitments-$key")
                        if (key == "source" || key == "person") {
                            tap(debtDescription)
                            await("ویرایش")
                            await("ذخیره")
                            back()
                            if (key == "source") back()
                            await("تعهدات")
                            reveal("بدهی")
                        }
                        if (key == "source" || key == "category") {
                            selectSection("اقساط")
                            await("وام مسکن")
                            if (key == "source") capture("commitments-installments")
                            selectSection("چک‌ها")
                            await("چک آزمایشی")
                            await("پرداختی")
                            if (key == "source") capture("commitments-checks")
                            selectSection("هزینه‌های ثابت")
                            await("اجاره خانه")
                            if (key == "source") capture("commitments-fixed")
                        }
                        if (key == "category") {
                            selectSection("لیست خرید")
                            await("شیر")
                        }
                        if (key == "source") {
                            selectSection("بودجه‌ها")
                            await("خوراک")
                            capture("commitments-budgets")
                        }
                        if (key == "tag") {
                            selectSection("یادداشت‌ها")
                            await("خرید خانه")
                            await("یادداشت قفل‌شده")
                            check(nodes().none { it.matches("PRIVATE_NOTE") || it.matches("PRIVATE_TEXT") })
                        }
                        back()
                        if (key == "source") {
                            tap("سامان")
                            tap("تعهدات")
                            await("هیچ موردی برای نمایش وجود ندارد")
                            capture("commitments-empty")
                            back()
                        }
                        back()
                        passed++
                    }
                }
                "lockRecovery" -> testLockRecovery()
                "deleteMoveCommit" -> testDeleteMoves()
                "deleteMovePicker" -> {
                    fun tapMove(label: String) {
                        val action = await(label) { it.text?.toString()?.trim() == label }
                        tap(action.text.toString())
                    }
                    stage = "$section source"
                    val sources = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.data_contract.datasource.TransactionLocalDataSource>()
                    val foreignSource = "QA-Foreign"
                    kotlinx.coroutines.runBlocking {
                        sources.addSource(Source(name = foreignSource, iconId = 1, colorId = 1, currencyCode = "USD"))
                    }
                    tap("منابع مالی")
                    tap("سامان")
                    tap("عملیات سامان")
                    tap("حذف")
                    tapMove("انتقال به یک منبع دیگر")
                    await("منبع مالی را انتخاب کنید")
                    val confirmBounds = Rect()
                    await("تایید").getBoundsInScreen(confirmBounds)
                    tapAt(confirmBounds.exactCenterX(), confirmBounds.exactCenterY())
                    await("منبع مالی را انتخاب کنید")
                    capture("delete-move-source-field")
                    tap("منبع مالی را انتخاب کنید")
                    await("انتخاب منبع")
                    await("ملت")
                    check(nodes().none { it.matches("سامان") || it.matches(foreignSource) || it.matches("تأیید انتخاب") })
                    capture("delete-move-source-picker")
                    tap("ملت")
                    await("ملت")
                    await("تایید")
                    check(nodes().none { it.matches("انتخاب منبع") })
                    capture("delete-move-source-selected")
                    tap("لغو")
                    await("عملیات سامان")
                    passed++

                    stage = "$section transaction"
                    tap("ثبت تراکنش")
                    tap("تمام")
                    await("منبع")
                    capture("delete-move-transaction-field")
                    tap("منبع")
                    await("انتخاب منبع")
                    await("ملت")
                    await("سامان")
                    await(foreignSource)
                    capture("delete-move-transaction-picker")
                    tap("ملت")
                    await("ملت")
                    check(nodes().none { it.matches("انتخاب منبع") })
                    back()
                    await("عملیات سامان")
                    passed++

                    stage = "$section category"
                    back()
                    back()
                    if (nodes().none { it.matches("دسته‌ها") }) scroll()
                    tap("دسته‌ها")
                    tap("حمل‌ونقل")
                    tap("عملیات حمل‌ونقل")
                    tap("حذف")
                    tapMove("انتقال به یک دسته‌بندی دیگر")
                    val picker = await("category destination") {
                        it.text?.contains("انتخاب کنید") == true
                    }
                    capture("delete-move-category-field")
                    tap(picker.text.toString())
                    await("خوراک")
                    tap("خوراک")
                    await("خوراک")
                    tap("لغو")
                    await("عملیات حمل‌ونقل")
                    passed++

                    for ((tool, name, moveLabel) in listOf(
                        Triple("اشخاص", "مریم احمدی", "انتقال به شخص دیگر"),
                        Triple("برچسب‌ها", "کار", "انتقال به برچسب دیگر")
                    )) {
                        stage = "$section $tool"
                        back()
                        back()
                        if (nodes().none { it.matches(tool) }) scroll()
                        tap(tool)
                        tap(name)
                        tap("عملیات $name")
                        tap("حذف")
                        tapMove(moveLabel)
                        await(if (tool == "اشخاص") "شخص" else "برچسب")
                        tap("لغو")
                        await("عملیات $name")
                        passed++
                    }
                }
                "entityDetailActions" -> {
                    val lists = listOf(
                        Triple("منابع مالی", "سامان", "ملت"),
                        Triple("دسته‌ها", "حمل‌ونقل", "خوراک"),
                        Triple("اشخاص", "مریم احمدی", null),
                        Triple("برچسب‌ها", "کار", null)
                    )
                    for ((tool, row, protectedRow) in lists) {
                        stage = "$section $tool"
                        if (nodes().none { it.matches(tool) }) scroll()
                        tap(tool)
                        tap(row)
                        await("تعهدات")
                        if (tool != "اشخاص") tap("تعهدات")
                        check(nodes().none { it.matches("ویرایش") || it.matches("حذف") || it.matches("فیلتر") })
                        tap("تراکنش‌ها")
                        await("مشاهده همه")
                        check(nodes().none { it.matches("ویرایش") || it.matches("حذف") || it.matches("فیلتر") })
                        if (tool == "منابع مالی") capture("entity-detail-transactions")
                        val actions = "عملیات $row"
                        tap(actions)
                        await("بستن")
                        await("ویرایش")
                        await("حذف")
                        check(nodes().none { it.matches("فیلتر") || it.matches("نمایش تراکنش‌ها") })
                        if (tool == "منابع مالی") capture("entity-detail-menu")
                        tap("ویرایش")
                        await("ذخیره تغییرات")
                        back()
                        await("تعهدات")
                        tap(actions)
                        tap("حذف")
                        tap("لغو")
                        await("تعهدات")
                        back()
                        if (protectedRow != null) {
                            tap(protectedRow)
                            await("تعهدات")
                            tap("عملیات $protectedRow")
                            await("ویرایش")
                            check(nodes().none { it.matches("حذف") })
                            back()
                            await("تعهدات")
                            back()
                        }
                        await("پرکاربردها")
                        back()
                        passed++
                    }
                }
                "entityPickerMenus" -> {
                    stage = section
                    tap("منابع مالی")
                    tap("ملت")
                    tap("ثبت تراکنش")
                    tap("تمام")
                    for ((field, title) in listOf("منبع" to "انتخاب منبع", "دسته" to "انتخاب دسته")) {
                        stage = "$section $title"
                        tap(field)
                        val actions = "عملیات $title"
                        tap(actions)
                        await("بستن")
                        await("جابه‌جایی")
                        await("ویرایش")
                        back()
                        await(actions)
                        check(nodes().none { it.matches("جابه‌جایی") })
                        back()
                        await(field)
                        passed++
                    }
                }
                "people", "personForm" -> {
                    stage = section
                    if (nodes().none { it.matches("اشخاص") }) scroll()
                    tap("اشخاص")
                    await("علی رضایی")
                    if (section == "people") {
                        capture("029")
                        tap("مریم احمدی")
                        await("تعهدات")
                        capture("030")
                        tap("اطلاعات")
                        await("نام")
                        tap("تعهدات")
                        tap("تسویه بدهی")
                        await("آیا از ثبت تسویه این مورد مطمئن هستید؟")
                        capture("person-settle")
                        tap("لغو")
                        await("تسویه بدهی")
                        passed++
                        tap("مشاهده همه")
                        await("اقساط")
                        capture("030-related")
                        tap("تراکنش‌ها")
                        passed++
                        tap("ثبت تراکنش")
                        tap("تمام")
                        if (nodes().none { it.matches("جزئیات و پیوست‌ها") }) scroll()
                        tap("جزئیات و پیوست‌ها")
                        if (nodes().none { it.matches("افراد مرتبط") }) scroll()
                        tap("افراد مرتبط")
                        await("تأیید انتخاب")
                        await("علی رضایی")
                        capture("083")
                        var row = await("علی رضایی")
                        while (!row.isLongClickable) row = checkNotNull(row.parent)
                        check(row.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK))
                        tap("لغو")
                        await("علی رضایی")
                        tap("علی رضایی")
                        tap("تأیید انتخاب")
                        await("both people") { it.text?.toString()?.let { value ->
                            value.contains("مریم احمدی") && value.contains("علی رضایی")
                        } == true }
                        passed++
                    } else {
                        tap("عملیات مریم احمدی")
                        await("ویرایش")
                        capture("person-manage")
                        tap("ویرایش")
                        await("ذخیره تغییرات")
                        enter("تلفن", "09120000000", "0912•••0000")
                        enter("نسبت", "دوست")
                        enter("یادداشت", "همکار سابق")
                        capture("067")
                        tap("تغییر نماد یا رنگ")
                        uiAutomation.waitForIdle(300, 5000)
                        capture("person-appearance")
                        fun chooseCell(grid: Int) {
                            val grids = nodes().filter { it.isScrollable && it.childCount >= 3 }
                                .filter { node -> (0 until node.childCount).count { node.getChild(it)?.isClickable == true } >= 3 }
                            val cell = checkNotNull(grids[grid].getChild(1))
                            check(cell.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                            uiAutomation.waitForIdle(300, 5000)
                        }
                        chooseCell(0)
                        chooseCell(1)
                        tap("ذخیره تغییرات")
                        await("عملیات مریم احمدی")
                        tap("مریم احمدی")
                        await("تعهدات")
                        tap("اطلاعات")
                        await("همکار سابق")
                        await("دوست")
                        capture("person-info")
                        passed++
                        back()
                        tap("شخص جدید")
                        await("ذخیره شخص")
                        capture("person-add")
                        tap("ذخیره شخص")
                        await("لطفاً نام شخص را وارد کنید")
                        passed++
                        enter("نام", "QA-test")
                        tap("ذخیره شخص")
                        // The add form and the list button have the same title. Wait for the list.
                        await("علی رضایی")
                        await("new tag in list") { it.matches("QA-test") && !it.isEditable }
                        check(await("search") { it.isEditable }.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "QA-test")
                        }))
                        await("tag query") { it.isEditable && it.hasValue("QA-test") }
                        await("filtered list") { it.matches("QA-test") && !it.isEditable && nodes().none { n -> n.matches("علی رضایی") } }
                        uiAutomation.waitForIdle(300, 5000)
                        tap("QA-test")
                        await("تعهدات")
                        capture("person-empty")
                        val ledger = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.TransactionRepository>()
                        kotlinx.coroutines.runBlocking {
                            check(ledger.searchPersons("QA-test").first().single().name == "QA-test")
                            val saved = ledger.searchPersons("09120000000").first().single()
                            check(saved.name == "مریم احمدی" && saved.relationship == "دوست" &&
                                saved.description == "همکار سابق" && saved.phone == "09120000000")
                            check(saved.iconId != null && saved.colorId != null)
                        }
                        passed++
                    }
                }
                "tags", "tagForm" -> {
                    stage = section
                    if (nodes().none { it.matches("برچسب‌ها") }) scroll()
                    tap("برچسب‌ها")
                    await("سفر")
                    if (section == "tags") {
                        capture("031")
                        tap("خانه")
                        await("تعهدات")
                        capture("032")
                        tap("اطلاعات")
                        await("نام")
                        tap("تعهدات")
                        await("یادداشت‌ها")
                        capture("032-related")
                        passed++
                        tap("ثبت تراکنش")
                        tap("تمام")
                        if (nodes().none { it.matches("جزئیات و پیوست‌ها") }) scroll()
                        tap("جزئیات و پیوست‌ها")
                        if (nodes().none { it.matches("برچسب‌ها") }) scroll()
                        tap("برچسب‌ها")
                        await("تأیید انتخاب")
                        await("سفر")
                        capture("084")
                        var row = await("سفر")
                        while (!row.isLongClickable) row = checkNotNull(row.parent)
                        check(row.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK))
                        tap("لغو")
                        await("سفر")
                        tap("سفر")
                        tap("تأیید انتخاب")
                        await("both tags") { it.text?.toString()?.let { value ->
                            value.contains("خانه") && value.contains("سفر")
                        } == true }
                        passed++
                    } else {
                        tap("عملیات خانه")
                        await("ویرایش")
                        capture("tag-manage")
                        tap("ویرایش")
                        await("ذخیره تغییرات")
                        await("سبز")
                        capture("068")
                        tap("رنگ")
                        capture("tag-colors")
                        tap("رنگ")
                        tap("نماد")
                        capture("tag-icons")
                        tap("نماد")
                        if (nodes().none { it.matches(more) }) scroll()
                        tap(more)
                        enter("توضیحات", "QA-tag")
                        tap("ذخیره تغییرات")
                        await("عملیات خانه")
                        tap("خانه")
                        await("تعهدات")
                        tap("اطلاعات")
                        await("QA-tag")
                        passed++
                        back()
                        tap("برچسب جدید")
                        await("ذخیره برچسب")
                        capture("tag-add")
                        tap("ذخیره برچسب")
                        await("لطفاً نام برچسب را وارد کنید")
                        passed++
                        enter("نام", "QA-test")
                        tap("ذخیره برچسب")
                        // The add form and the list button have the same title. Wait for the list.
                        await("سفر")
                        await("new tag in list") { it.matches("QA-test") && !it.isEditable }
                        check(await("search") { it.isEditable }.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "QA-test")
                        }))
                        await("tag query") { it.isEditable && it.hasValue("QA-test") }
                        await("filtered list") { it.matches("QA-test") && !it.isEditable && nodes().none { n -> n.matches("سفر") } }
                        uiAutomation.waitForIdle(300, 5000)
                        tap("QA-test")
                        await("تعهدات")
                        capture("tag-empty")
                        val ledger = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.TransactionRepository>()
                        kotlinx.coroutines.runBlocking {
                            check(ledger.searchTags("QA-test").first().single().name == "QA-test")
                        }
                        passed++
                    }
                }
                "categories", "categoryForm" -> {
                    stage = section
                    tap("دسته‌ها")
                    await("خوراک")
                    if (section == "categories") {
                        capture("027")
                        tap("درآمد")
                        await("حقوق")
                        check(nodes().none { it.matches("خوراک") })
                        capture("027-income")
                        tap("هزینه")
                        await("خوراک")
                        check(nodes().none { it.matches("حقوق") })
                        passed++
                        tap("خوراک")
                        await("تعهدات")
                        capture("028")
                        tap("اطلاعات")
                        await("نام")
                        tap("تعهدات")
                        await("اقساط")
                        capture("028-related")
                        passed++
                        tap("ثبت تراکنش")
                        tap("تمام")
                        await("خوراک")
                        tap("دسته")
                        await("تأیید انتخاب")
                        await("رفت‌وآمد")
                        capture("082")
                        tap("رفت‌وآمد")
                        tap("تأیید انتخاب")
                        await("رفت‌وآمد")
                        passed++
                    } else {
                        tap("عملیات خوراک")
                        await("ویرایش")
                        capture("category-manage")
                        tap("ویرایش")
                        await("ذخیره تغییرات")
                        capture("066")
                        tap(more)
                        enter("توضیحات", "QA-category")
                        tap(more)
                        tap("ذخیره تغییرات")
                        await("عملیات خوراک")
                        tap("خوراک")
                        await("تعهدات")
                        tap("اطلاعات")
                        await("QA-category")
                        passed++
                        back()
                        tap("دسته جدید")
                        await("ذخیره دسته")
                        capture("category-add")
                        tap("ذخیره دسته")
                        await("لطفاً نام دسته‌بندی را وارد کنید")
                        passed++
                        enter("نام", "QA-snack")
                        tap("دسته والد")
                        tap("خوراک")
                        tap("ذخیره دسته")
                        await("دسته جدید")
                        check(await("search") { it.isEditable }.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "QA-snack")
                        }))
                        await("saved child") { it.matches("QA-snack") && !it.isEditable }
                        tap("QA-snack")
                        await("تعهدات")
                        capture("category-empty")
                        val ledger = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.TransactionRepository>()
                        kotlinx.coroutines.runBlocking {
                            val child = ledger.searchCategories("QA-snack").first().single()
                            check(child.type == com.kazemieh.common.model.TransactionType.EXPENSE)
                            check(ledger.getCategoryById(checkNotNull(child.parentId))?.name == "خوراک")
                        }
                        passed++
                    }
                }
                "frequentTransaction" -> {
                    stage = section
                    val cases = org.koin.java.KoinJavaComponent.getKoin().get<TransactionUseCaseGroup>()
                    fun visibleRow(field: String, ranked: List<String>): List<AccessibilityNodeInfo> {
                        check(ranked.size >= 4) { "Fixture needs four choices for $field" }
                        fun bounds(node: AccessibilityNodeInfo) = Rect().also(node::getBoundsInScreen)
                        repeat(8) {
                            val visible = nodes()
                            val fieldNode = visible.firstOrNull { it.matches(field) }
                            val caption = fieldNode?.let { item ->
                                visible.firstOrNull { it.matches("پراستفاده‌ها") && bounds(it).top >= bounds(item).bottom }
                            }
                            if (caption != null) {
                                val center = bounds(caption).centerY()
                                val row = visible.filter { node ->
                                    ranked.any { node.matches(it) } && kotlin.math.abs(bounds(node).centerY() - center) <= 8
                                }
                                if (row.isNotEmpty()) {
                                    check(row.size == 3 && ranked.take(3).all { choice -> row.any { it.matches(choice) } })
                                    return row
                                }
                            }
                            scroll()
                        }
                        error("Missing single-line shortcuts below $field")
                    }
                    val (categories, sources, people, tags) = kotlinx.coroutines.runBlocking {
                        listOf(
                            cases.observeMostUsedCategoriesUseCase(TransactionType.EXPENSE).first().map { it.name },
                            cases.observeMostUsedSourcesUseCase().first().map { it.name },
                            cases.observeMostUsedPersonsUseCase().first().map { it.name },
                            cases.observeMostUsedTagsUseCase().first().map { it.name }
                        )
                    }
                    tap("افزودن تراکنش")
                    await("تمام")
                    capture("quick-transaction-keypad")
                    tap("تمام")
                    await("ذخیره تراکنش")
                    visibleRow("دسته", categories)
                    visibleRow("منبع", sources)
                    capture("quick-transaction-closed")

                    tap("ورود مبلغ")
                    await("تمام")
                    tap("۲")
                    tap("تمام")
                    await("ذخیره تراکنش")
                    visibleRow("دسته", categories)
                    visibleRow("منبع", sources)
                    if (nodes().none { it.matches("جزئیات و پیوست‌ها") }) scroll()
                    tap("جزئیات و پیوست‌ها")
                    fun chooseFromRow(field: String, ranked: List<String>) {
                        val first = ranked.first()
                        val chip = visibleRow(field, ranked).first { it.matches(first) }
                        val hit = Rect().also(chip::getBoundsInScreen)
                        tapAt(hit.exactCenterX(), hit.exactCenterY())
                        val fieldCenter = Rect().also(await(field)::getBoundsInScreen).centerY()
                        await("$first applied to $field") { node ->
                            node.matches(first) &&
                                kotlin.math.abs(Rect().also(node::getBoundsInScreen).centerY() - fieldCenter) <= 8
                        }
                    }
                    chooseFromRow("افراد مرتبط", people)
                    chooseFromRow("برچسب‌ها", tags)
                    capture("quick-transaction-details")
                    passed++
                }
                "frequentLoan", "frequentNote", "frequentBudget", "frequentFilter" -> {
                    stage = section
                    fun bounds(node: AccessibilityNodeInfo) = Rect().also(node::getBoundsInScreen)
                    fun lookupShortcut(field: String, value: String): AccessibilityNodeInfo? {
                        val visible = nodes()
                        val row = visible.firstOrNull { it.matches(field) } ?: return null
                        val caption = visible.firstOrNull { it.matches("پراستفاده‌ها") &&
                            bounds(it).top >= bounds(row).bottom } ?: return null
                        return visible.firstOrNull { it.matches(value) &&
                            kotlin.math.abs(bounds(it).centerY() - bounds(caption).centerY()) < 50 }
                    }
                    fun shortcut(field: String, value: String): AccessibilityNodeInfo {
                        repeat(12) {
                            lookupShortcut(field, value)?.let { return it }
                            val list = nodes().firstOrNull { node ->
                                val rect = bounds(node)
                                node.isScrollable && rect.height() > rect.width() / 2
                            }
                            if (list == null || !list.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) {
                                capture("frequent-debug")
                                error("$stage missing $value below $field. Visible: " +
                                    nodes().mapNotNull { it.text?.toString() }.joinToString(" | "))
                            }
                            SystemClock.sleep(500)
                        }
                        error("$stage missing shortcut $value below $field")
                    }
                    fun select(field: String, value: String, selected: String = value) {
                        val chip = shortcut(field, value)
                        val hit = bounds(chip)
                        tapAt(hit.exactCenterX(), hit.exactCenterY())
                        val fieldBounds = bounds(await(field))
                        await("field $field displaying $selected") { node ->
                            val rect = bounds(node)
                            node.text?.toString()?.contains(selected) == true &&
                                kotlin.math.abs(rect.centerY() - fieldBounds.centerY()) < 52
                        }
                    }
                    fun openTool(name: String) {
                        setField(await("tool search") { it.isEditable }, name)
                        tap(name)
                    }
                    when (section) {
                        "frequentLoan" -> {
                            openTool("اقساط")
                            tap("وام جدید")
                            repeat(4) { if (nodes().none { it.matches(more) }) scroll() }
                            tap(more)
                            select("برچسب‌ها", "کار")
                            select("افراد مرتبط", "مریم احمدی")
                            capture("frequent-loan")
                        }
                        "frequentNote" -> {
                            openTool("یادداشت‌ها")
                            tap("یادداشت جدید")
                            val chip = shortcut("برچسب‌ها", "کار")
                            val hit = bounds(chip)
                            tapAt(hit.exactCenterX(), hit.exactCenterY())
                            await("selected note tag") { it.text?.toString()?.contains("#کار") == true }
                            capture("frequent-note")
                            val selected = bounds(shortcut("برچسب‌ها", "کار"))
                            tapAt(selected.exactCenterX(), selected.exactCenterY())
                            check(nodes().none { it.text?.toString()?.contains("#کار") == true })
                        }
                        "frequentBudget" -> {
                            openTool("بودجه‌ها")
                            tap("بودجه جدید")
                            select("دسته", "خوراک")
                            capture("frequent-budget")
                        }
                        "frequentFilter" -> {
                            tap("تراکنش‌ها")
                            tap("فیلتر")
                            val chip = shortcut("منابع مالی", "ملت")
                            val hit = bounds(chip)
                            tapAt(hit.exactCenterX(), hit.exactCenterY())
                            shortcut("منابع مالی", "ملت")
                            capture("frequent-filter")
                        }
                    }
                    passed++
                }
                "filterAcceptance" -> testFilterAcceptance()
                "smsAcceptance" -> testSmsAcceptance()
                "smsDesign" -> {
                    stage = section
                    val pending = "پیامک‌های جدید (۱)"
                    val ignored = "نادیده‌گرفته‌شده‌ها (۱)"
                    val banner = "۱ پیامک بانکی در انتظار تأیید"
                    fun awaitSelectedTab(label: String) {
                        await(label) { node -> node.matches(label) &&
                            generateSequence(node) { it.parent }.any { it.isSelected }
                        }
                    }
                    tap(banner)
                    capture("sms-design-pending")
                    awaitSelectedTab(pending)

                    if (nodes().none { it.matches("دسته‌بندی") }) scroll()
                    tap("دسته‌بندی")
                    await("انتخاب دسته")
                    capture("sms-design-categories")
                    tap("حمل‌ونقل")
                    await("حمل‌ونقل")
                    check(nodes().none { it.matches("انتخاب دسته") })

                    if (nodes().none { it.matches("منبع مالی") }) scroll()
                    tap("منبع مالی")
                    await("انتخاب منبع")
                    capture("sms-design-sources")
                    tap("سامان")
                    await("سامان")
                    check(nodes().none { it.matches("انتخاب منبع") })

                    val repository = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.SmsDraftRepository>()
                    kotlinx.coroutines.runBlocking {
                        val draft = checkNotNull(repository.getSmsDraftById(1))
                        check(draft.categoryId == 7L && draft.sourceId == 2L)
                        check(repository.getSmsDraftById(2)?.ignoredAt != null)
                    }
                    if (nodes().none { it.matches(ignored) }) {
                        check(await("SMS list") { it.isScrollable }
                            .performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))
                        SystemClock.sleep(700)
                    }
                    tap(ignored)
                    awaitSelectedTab(ignored)
                    capture("sms-design-ignored")
                    tap(pending)
                    awaitSelectedTab(pending)
                    passed++
                }
                "settingsReviewDisplay", "settingsReviewCurrency", "settingsReviewBackup",
                "settingsReviewTools", "settingsReviewSupport", "settingsReviewPrivacy", "settingsReviewLocalBackup",
                "settingsReviewCloudBackup", "settingsReviewServerRestore", "settingsReviewAdvisorEndpoint",
                "settingsReviewFreshRates", "settingsReviewCloudFolder" -> {
                    stage = section
                    val moreSettings = "تنظیمات بیشتر"
                    fun reveal(label: String) {
                        repeat(10) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }
                    fun switch(label: String) {
                        var row = await(label)
                        while (!row.isCheckable) row = checkNotNull(row.parent)
                        check(row.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                        SystemClock.sleep(400)
                    }
                    tap("تنظیمات")
                    await("ویرایش پروفایل")
                    when (section) {
                        "settingsReviewDisplay" -> {
                            capture("settings-main")
                            reveal("ظاهر برنامه")
                            tap("ظاهر برنامه")
                            await("اعمال تغییرات")
                            capture("settings-theme")
                            reveal("زمان شروع")
                            tap("زمان شروع")
                            await("انتخاب ساعت")
                            capture("settings-time")
                            back()
                            tap("اعمال تغییرات")
                            tap(moreSettings)
                            await("نوار پایین")
                            capture("settings-more")
                            tap("زبان")
                            await("انتخاب زبان")
                            await("فارسی")
                            capture("settings-language")
                            back()
                            tap("تقویم")
                            await("شروع ماه مالی")
                            capture("settings-calendar")
                            tap("میلادی")
                            tap("ذخیره")
                            await("میلادی")
                            tap("تنظیمات متن")
                            await("پیش‌نمایش")
                            capture("settings-text")
                            switch("نمایش ارقام فارسی")
                            await("Latin sample") { it.text?.contains("480") == true }
                            tap("اعمال")
                            tap("نوار پایین")
                            await("ذخیره چیدمان")
                            capture("settings-bottom-bar")
                            tap("خانه")
                            await("انتقال به پایین")
                            back()
                            back()
                            await("تقویم")
                        }
                        "settingsReviewCurrency" -> {
                            reveal("واحد پول")
                            tap("واحد پول")
                            await("رایج")
                            capture("settings-currency")
                            tap("IRR")
                            await("هر تومان")
                            capture("settings-rial")
                            back()
                            tap("افزودن واحد پول سفارشی")
                            enter("کد واحد پول (مثلاً USD)", "QAQ")
                            enter("نام واحد پول", "Test currency")
                            enter("نماد (مثلاً $)", "Q")
                            tap("ذخیره")
                            await("Test currency")
                            await("QAQ")
                            back()
                            tap("واحد پول")
                            tap("سفارشی")
                            await("Test currency")
                        }
                        "settingsReviewBackup" -> {
                            tap("پشتیبان‌گیری و بازیابی")
                            await("ایجاد نسخه پشتیبان")
                            capture("settings-backup")
                            tap("تنظیمات سرور")
                            await("آزمایش اتصال")
                            capture("settings-server")
                            back()
                            tap("بازیابی از فایل")
                            SystemClock.sleep(600)
                            check(uiAutomation.rootInActiveWindow?.packageName != targetContext.packageName)
                            back()
                            await("ایجاد نسخه پشتیبان")
                            tap(moreSettings)
                            tap("بازیابی از سرور")
                            await("بازیابی اطلاعات؟")
                            capture("settings-restore")
                            tap("انصراف")
                            tap(moreSettings)
                            tap("خروجی تراکنش‌ها")
                            await("نمایش نام اشخاص")
                            capture("settings-export")
                            back()
                            await("ایجاد نسخه پشتیبان")
                        }
                        "settingsReviewServerRestore" -> {
                            val repo = org.koin.java.KoinJavaComponent.getKoin()
                                .get<com.kazemieh.domain.repository.TransactionRepository>()
                            check(kotlinx.coroutines.runBlocking { repo.getSourceById(987654) } == null)
                            tap("پشتیبان‌گیری و بازیابی")
                            repeat(2) {
                                tap(moreSettings)
                                tap("بازیابی از سرور")
                                await("بازیابی اطلاعات؟")
                                tap("بازیابی")
                                await("نتیجه بازیابی") { it.text?.contains("به‌روزشده بازیابی شد") == true }
                                val source = kotlinx.coroutines.runBlocking {
                                    kotlinx.coroutines.withTimeout(6000) {
                                        repo.observeSources().first { rows -> rows.any { it.id == 987654L } }
                                            .single { it.id == 987654L }
                                    }
                                }
                                check(source.name == "QA server restore" && source.balance == 123456L)
                            }
                            capture("cloud-services-server-restore")
                        }
                        "settingsReviewAdvisorEndpoint" -> {
                            val repo = org.koin.java.KoinJavaComponent.getKoin()
                                .get<com.kazemieh.domain.repository.AiAdvisorRepository>()
                            val config = repo.getConfig()
                            try {
                                repo.saveConfig(config.copy(enabled = true, baseUrl = "http://127.0.0.1:18756",
                                    apiKey = "qa-fixture", model = "qa-model"))
                                val reply = kotlinx.coroutines.runBlocking {
                                    kotlinx.coroutines.withTimeout(20000) { repo.generateInsight("خلاصه ساختگی QA: خرج ۱۰۰ تومان") }
                                }
                                check(reply == "پاسخ آزمایشی سرویس مشاور") { "Missing HTTP fixture response" }
                            } finally {
                                repo.saveConfig(config)
                            }
                        }
                        "settingsReviewFreshRates" -> {
                            val repo = org.koin.java.KoinJavaComponent.getKoin()
                                .get<com.kazemieh.domain.repository.AssetRepository>()
                            val before = repo.observeRates()
                            val started = kotlin.time.Clock.System.now()
                            val cached = kotlinx.coroutines.runBlocking { before.first().associateBy { it.code } }
                            val refreshed = kotlinx.coroutines.runBlocking {
                                kotlinx.coroutines.withTimeout(60000) { repo.syncRates() }
                            }
                            val fresh = refreshed.filter { quote ->
                                quote.price > 0 && quote.lastUpdate >= started &&
                                    cached[quote.code]?.lastUpdate != quote.lastUpdate
                            }
                            check(fresh.isNotEmpty()) { "No fresh market response; cached=${cached.size}, returned=${refreshed.size}" }
                            sendStatus(0, Bundle().apply { putInt("market", fresh.size) })
                        }
                        "settingsReviewCloudFolder" -> {
                            val path = "/sdcard/Documents/DarabinCloudQA"
                            fun shell(command: String) = android.os.ParcelFileDescriptor.AutoCloseInputStream(
                                uiAutomation.executeShellCommand(command)
                            ).bufferedReader().use { it.readText() }
                            shell("mkdir -p $path")
                            tap("پشتیبان‌گیری و بازیابی")
                            tap("پشتیبان ابری")
                            reveal("اتصال پوشه پشتیبان")
                            tap("اتصال پوشه پشتیبان")
                            fun folderNode(vararg names: String) = documentNode(names.joinToString(" / ")) { node ->
                                node.text?.toString() in names &&
                                    generateSequence(node) { it.parent }.any { it.isClickable }
                            }
                            fun pickFolder(node: AccessibilityNodeInfo) {
                                var row = node
                                while (!row.isClickable) row = checkNotNull(row.parent)
                                check(row.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                            }
                            val initial = folderNode("Documents", "DarabinCloudQA")
                            if (initial.text?.toString() == "Documents") {
                                pickFolder(initial)
                                pickFolder(folderNode("DarabinCloudQA"))
                            } else pickFolder(initial)
                            val useFolder = { node: AccessibilityNodeInfo ->
                                node.isEnabled && node.isClickable && (node.text?.toString()?.equals("Use this folder", true) == true ||
                                    node.viewIdResourceName?.endsWith(":id/container_save") == true ||
                                    node.matches("استفاده از این پوشه"))
                            }
                            val folderButton = documentNode("Use this folder", useFolder)
                            if (!folderButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                                val bounds = Rect()
                                folderButton.getBoundsInScreen(bounds)
                                tapAt(bounds.exactCenterX(), bounds.exactCenterY())
                            }
                            val allow = documentNode("Allow folder access") {
                                it.isClickable && (it.text?.toString()?.equals("Allow", true) == true ||
                                    it.viewIdResourceName == "android:id/button1" || it.matches("اجازه دادن"))
                            }
                            check(allow.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                            await("DarabinCloudQA")
                            back()
                            tap("پشتیبان‌گیری و بازیابی")
                            tap("پشتیبان ابری")
                            reveal("ذخیره در پوشه متصل")
                            await("DarabinCloudQA")
                            tap("ذخیره در پوشه متصل")
                            await("رمزگذاری فایل پشتیبان")
                            val passwordFields = nodes().filter { it.isEditable && it.isPassword }
                            check(passwordFields.size == 2)
                            for (field in passwordFields) {
                                check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "folder-fixture-password")
                                }))
                            }
                            tap("ادامه و ذخیره فایل")
                            await("فایل پشتیبان رمزدار در محل انتخابی ذخیره شد.")
                            val files = shell("ls $path").lineSequence()
                                .filter { it.matches(Regex("Darabin-[0-9]+[.]backup")) }.toList()
                            check(files.size == 1)
                            check(shell("head -n 1 $path/${files.single()}").trim() == "DarabinBackup/1")
                            capture("cloud-backup-connected-folder")
                            tap("قطع اتصال پوشه")
                            check(nodes().none { it.matches("DarabinCloudQA") || it.matches("ذخیره در پوشه متصل") })
                            check(shell("ls $path").contains(files.single()))
                            shell("rm -f $path/${files.single()}")
                            shell("rmdir $path")
                            reveal("ارسال به برنامه ابری")
                            tap("ارسال به برنامه ابری")
                            await("رمزگذاری فایل پشتیبان")
                            nodes().filter { it.isEditable && it.isPassword }.also { check(it.size == 2) }.forEach { field ->
                                check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "share-fixture-password")
                                }))
                            }
                            tap("ادامه و ذخیره فایل")
                            val deadline = SystemClock.elapsedRealtime() + 6000
                            fun chooserVisible(): Boolean {
                                val name = uiAutomation.rootInActiveWindow?.packageName?.toString()
                                return name == "android" || name?.contains("intentresolver") == true
                            }
                            while (!chooserVisible() && SystemClock.elapsedRealtime() < deadline) {
                                SystemClock.sleep(150)
                            }
                            check(chooserVisible())
                            val staged = File(targetContext.cacheDir, "cloud_backups").listFiles().orEmpty()
                                .maxByOrNull { it.lastModified() } ?: error("No encrypted share file")
                            check(staged.bufferedReader().use { it.readLine() } == "DarabinBackup/1")
                            back()
                            staged.delete()
                        }
                        "settingsReviewCloudBackup" -> {
                            val password = "cloud-backup-fixture-2026"
                            fun passwordField(index: Int, value: String) {
                                val field = nodes().filter { it.isEditable && it.isPassword }.getOrNull(index)
                                    ?: error("Missing editable password field $index")
                                check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
                                }))
                            }
                            tap("پشتیبان‌گیری و بازیابی")
                            tap("پشتیبان ابری")
                            reveal("انتخاب محل ذخیره ابری")
                            tap("انتخاب محل ذخیره ابری")
                            await("رمزگذاری فایل پشتیبان")
                            passwordField(0, password)
                            passwordField(1, password)
                            tap("ادامه و ذخیره فایل")
                            val name = documentNode("cloud backup filename") {
                                it.isEditable && it.text?.toString()?.matches(Regex("Darabin-[0-9]+[.]backup")) == true
                            }.text.toString()
                            val save = documentNode("Save encrypted backup") {
                                it.isClickable && (it.viewIdResourceName?.endsWith(":id/action_menu_save") == true ||
                                    it.text?.toString()?.equals("Save", ignoreCase = true) == true || it.matches("ذخیره"))
                            }
                            check(save.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                            await("فایل پشتیبان رمزدار در محل انتخابی ذخیره شد.")
                            reveal("بازیابی از فایل")
                            tap("بازیابی از فایل")
                            var selected = documentNode("saved encrypted file") { it.text?.toString() == name }
                            while (!selected.isClickable) selected = checkNotNull(selected.parent)
                            check(selected.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                            await("باز کردن پشتیبان رمزدار")
                            passwordField(0, "incorrect-fixture-password")
                            tap("باز کردن پیش‌نمایش")
                            await("رمز درست نیست یا فایل پشتیبان معتبر نیست.")
                            check(nodes().none { it.matches("جایگزینی داده‌ها") })
                            passwordField(0, password)
                            tap("باز کردن پیش‌نمایش")
                            await("بازیابی اطلاعات؟")
                            await(name)
                            capture("cloud-backup-restore-preview")
                            tap("جایگزینی داده‌ها")
                            await("بازیابی با موفقیت انجام شد")
                            uiAutomation.executeShellCommand("rm -f /sdcard/Download/$name /sdcard/Documents/$name").close()
                        }
                        "settingsReviewLocalBackup" -> {
                            tap("پشتیبان‌گیری و بازیابی")
                            tap("ایجاد نسخه پشتیبان")
                            val fileName = documentNode("backup filename") {
                                it.isEditable && it.text?.toString()?.startsWith("Darabin-") == true
                            }.text.toString()
                            documentNode("Save backup") {
                                it.isClickable && (it.viewIdResourceName?.endsWith(":id/action_menu_save") == true ||
                                    it.text?.toString()?.equals("Save", ignoreCase = true) == true || it.matches("ذخیره"))
                            }.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                            await("آخرین نسخه محلی")
                            tap("بازیابی از فایل")
                            var backupFile = documentNode("saved backup file") { it.text?.toString() == fileName }
                            while (!backupFile.isClickable) backupFile = checkNotNull(backupFile.parent)
                            check(backupFile.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                            await("بازیابی اطلاعات؟")
                            await(fileName)
                            capture("settings-local-restore")
                            tap("جایگزینی داده‌ها")
                            await("بازیابی با موفقیت انجام شد")
                            check(fileName.matches(Regex("Darabin-[0-9]+[.]backup")))
                            uiAutomation.executeShellCommand("rm -f /sdcard/Download/$fileName /sdcard/Documents/$fileName").close()
                        }
                        "settingsReviewTools" -> {
                            reveal("مدیریت ابزارها")
                            tap("مدیریت ابزارها")
                            await("خواندن پیامک بانکی")
                            capture("settings-tools")
                            switch("منابع مالی")
                            tap("بازنشانی ابزارها")
                            await("همهٔ ابزارها دوباره فعال می‌شوند.")
                            tap("تایید")
                            await("منابع مالی")
                            back()
                            reveal("تنظیمات اعلان")
                            tap("تنظیمات اعلان")
                            await("یادآوری‌های مالی")
                            capture("settings-notifications")
                            tap(moreSettings)
                            await("ساعات سکوت")
                            switch("ساعات سکوت")
                            await("زمان شروع")
                            capture("settings-notification-options")
                            tap("زمان شروع")
                            await("انتخاب ساعت")
                            back()
                        }
                        "settingsReviewSupport" -> {
                            tap(moreSettings)
                            tap("سوالات متداول")
                            await("چرا پیامک در موجودی نیست؟")
                            capture("settings-faq")
                            tap("چطور رمز را تغییر دهم؟")
                            await("در تنظیمات، حریم خصوصی و سپس تغییر رمز ورود را باز کنید. برای تعیین رمز تازه، رمز فعلی را وارد کنید.")
                            tap("ارتباط با پشتیبانی")
                            await("چطور می‌توانیم کمک کنیم؟")
                            capture("settings-support")
                            back()
                            back()
                            back()
                            reveal("شرایط استفاده")
                            tap("شرایط استفاده")
                            await("بستن")
                            capture("settings-terms")
                            back()
                        }
                        else -> {
                            tap("حریم خصوصی")
                            await("تغییر رمز ورود")
                            await("سوال امنیتی")
                            capture("settings-privacy")
                            switch("پنهان‌سازی موجودی")
                            tap("ذخیره")
                            tap("حریم خصوصی")
                            var hide = await("پنهان‌سازی موجودی")
                            while (!hide.isCheckable) hide = checkNotNull(hide.parent)
                            check(hide.isChecked)
                            fun pin(value: String) = value.forEach { tap("۰۱۲۳۴۵۶۷۸۹"[it.digitToInt()].toString()) }
                            tap("تغییر رمز ورود")
                            await("یک کد عبور جدید انتخاب کنید")
                            capture("settings-pin")
                            pin("1234")
                            await("کد عبور را دوباره وارد کنید")
                            pin("1234")
                            await("پاسخ سوال امنیتی")
                            val preferences = org.koin.java.KoinJavaComponent.getKoin().get<PreferenceUseCases>()
                            check(!preferences.getBooleanPreference(
                                com.kazemieh.preferences.FinTrackPreferences.PREF_LOCK_ENABLED, false
                            ))
                            val fields = nodes().filter { it.isEditable }
                            setField(fields.first(), "Test question")
                            val answer = nodes().filter { it.isEditable }.last()
                            check(answer.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "Test answer")
                            }))
                            tap("تایید")
                            await("قفل برنامه فعال است")
                            tap("تغییر رمز ورود")
                            await("رمز فعلی را وارد کنید")
                            pin("0000")
                            await("کد وارد شده اشتباه است")
                            pin("1234")
                            await("یک کد عبور جدید انتخاب کنید")
                            pin("4321")
                            pin("4321")
                            await("قفل برنامه فعال است")
                            tap("سوال امنیتی")
                            await("رمز فعلی را وارد کنید")
                            pin("4321")
                            await("پاسخ سوال امنیتی")
                            capture("settings-security-question")
                            back()
                        }
                    }
                    passed++
                }
                "dateTimePickerDesign" -> {
                    stage = section
                    val prefs = org.koin.java.KoinJavaComponent.getKoin().get<PreferenceUseCases>()
                    prefs.setStringPreference(com.kazemieh.preferences.FinTrackPreferences.PREF_USER_BIRTHDAY, "1405/9/18")
                    prefs.setStringPreference(com.kazemieh.preferences.FinTrackPreferences.PREF_THEME_START_TIME, "14:35")

                    fun reveal(label: String) {
                        repeat(5) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }

                    fun tapCalendarLabel(label: String) {
                        val bounds = Rect()
                        val cell = await(label)
                        check(cell.isEnabled) { "Calendar cell is disabled: $label" }
                        cell.getBoundsInScreen(bounds)
                        tapAt(bounds.exactCenterX(), bounds.exactCenterY())
                    }

                    fun openBirthday() {
                        tap("ویرایش پروفایل")
                        reveal(more)
                        tap(more)
                        reveal("تاریخ تولد")
                        tap("تاریخ تولد")
                        await("انتخاب تاریخ")
                    }

                    tap("تنظیمات")
                    openBirthday()
                    await("آذر ۱۴۰۵")
                    await("تایید ۱۸ آذر")
                    capture("picker-jalali")
                    tap("ماه بعد")
                    await("دی ۱۴۰۵")
                    tap("ماه قبل")
                    tap("آذر ۱۴۰۵")
                    tap("انتخاب سال • ۱۴۰۵")
                    tapCalendarLabel("۱۴۰۴")
                    capture("picker-months")
                    tapCalendarLabel("آذر")
                    tapCalendarLabel("۲۰")
                    tap("تایید ۲۰ آذر")
                    await("۱۴۰۴/۹/۲۰")
                    tap("ذخیره تغییرات")

                    tap("تنظیمات بیشتر")
                    tap("تقویم")
                    tap("میلادی")
                    tap("ذخیره")
                    back()
                    openBirthday()
                    await("دسامبر ۲۰۲۵")
                    capture("picker-gregorian")
                    tap("۱۲")
                    tap("تایید ۱۲ دسامبر")
                    await("۱۴۰۴/۹/۲۱")
                    tap("ذخیره تغییرات")

                    reveal("ظاهر برنامه")
                    tap("ظاهر برنامه")
                    reveal("زمان شروع")
                    tap("زمان شروع")
                    await("انتخاب ساعت")
                    await("تایید ساعت")
                    capture("picker-time")
                    tap("ساعت ۱۴")
                    tap("رقم ۲")
                    await("ساعت ۰۲")
                    val invalidHour = Rect()
                    await("رقم ۴").getBoundsInScreen(invalidHour)
                    tapAt(invalidHour.exactCenterX(), invalidHour.exactCenterY())
                    await("ساعت ۰۲")
                    tap("رقم ۳")
                    tap("دقیقه ۳۵")
                    tap("رقم ۵")
                    tap("رقم ۹")
                    capture("picker-time-keypad")
                    tap("صبح")
                    await("ساعت ۱۱")
                    tap("بعدازظهر")
                    await("ساعت ۲۳")
                    tap("تایید ساعت")
                    await("۲۳:۵۹")
                    tap("زمان شروع")
                    await("ساعت ۲۳")
                    await("دقیقه ۵۹")
                    tap("صبح")
                    tap("بستن")
                    await("۲۳:۵۹")
                    passed++
                }
                "datePickerBounds" -> {
                    stage = section
                    setField(await("tool search") { it.isEditable }, "هزینه ثابت")
                    tap("هزینه ثابت")
                    tap("هزینه ثابت جدید")
                    if (nodes().none { it.matches(more) }) scroll()
                    tap(more)
                    if (nodes().none { it.matches("تاریخ بعدی") }) scroll()
                    tap("تاریخ بعدی")
                    await("انتخاب تاریخ")
                    tap("۲۰")
                    confirmPickedDate()
                    if (nodes().none { it.matches("تاریخ پایان") }) scroll()
                    tap("تاریخ پایان")
                    await("انتخاب تاریخ")
                    for (day in listOf("۱۹", "۲۰")) {
                        val invalid = Rect()
                        await(day).getBoundsInScreen(invalid)
                        tapAt(invalid.exactCenterX(), invalid.exactCenterY())
                        await("first allowed end date") { it.text?.toString()?.startsWith("تایید ۲۱ ") == true }
                    }
                    tap("۲۲")
                    confirmPickedDate()
                    tap("تاریخ پایان")
                    await("selected end date") {
                        it.text?.toString()?.startsWith("تایید ۲۲ ") == true
                    }
                    capture("picker-date-limits")
                    back()
                    passed++
                }
                "profileDesign" -> {
                    stage = section
                    val save = "ذخیره تغییرات"
                    val name = "نام"
                    val contact = "شماره تماس"
                    fun openProfile() {
                        tap("ویرایش پروفایل")
                        await("پروفایل من")
                        await("تکمیل پروفایل")
                    }

                    tap("تنظیمات")
                    await("ویرایش پروفایل")
                    capture("profile-settings")
                    openProfile()
                    await("نام نمایشی")
                    await("هدف مالی")
                    await(save)
                    check(nodes().none { it.matches("ایمیل") })
                    capture("profile-design")

                    tap(contact)
                    await("تایید")
                    tap("۹")
                    capture("profile-phone")
                    tap("تایید")
                    await(save)

                    if (nodes().none { it.matches(more) }) scroll()
                    tap(more)
                    if (nodes().none { it.matches("تاریخ تولد") }) scroll()
                    tap("تاریخ تولد")
                    await("انتخاب تاریخ")
                    capture("profile-birthday")
                    back()
                    if (nodes().none { it.matches("ایمیل") }) scroll()
                    tap("ایمیل")
                    enter("ایمیل", "profile@example.test")
                    back()
                    await(save)
                    capture("profile-details")
                    tap(save)

                    openProfile()
                    await("۰۹۱۲ •••• ۴۲۱۹")
                    if (nodes().none { it.matches(more) }) scroll()
                    tap(more)
                    if (nodes().none { it.hasValue("profile@example.test") }) scroll()
                    await("saved email") { it.hasValue("profile@example.test") }
                    tap("بستن")

                    openProfile()
                    tap(name)
                    enter(name, "Draft")
                    back()
                    tap("بازگشت")
                    openProfile()
                    await("original profile name") { it.hasValue("سارا") }
                    check(nodes().none { it.hasValue("Draft") })
                    passed++
                }
                "periodMonthNames" -> {
                    stage = section
                    val currentMonth = monthName()
                    val previousMonth = monthName(DateFilterType.LAST_MONTH)
                    val tab = await("transactions tab") { it.matches("تراکنش‌ها") || it.matches("تراکنش") }
                    tap(checkNotNull(tab.text).toString())
                    await(currentMonth)
                    check(nodes().none { it.matches("این ماه") })
                    tap(currentMonth)
                    tap("بازه قبلی")
                    await(previousMonth)
                    check(nodes().none { it.matches("ماه قبل") })
                    capture("period-month-previous")
                    tap("بازه بعدی")
                    await(currentMonth)
                    tap("امروز")
                    await("today in period header") { it.contentDescription?.toString()?.endsWith(": امروز") == true }
                    tap("این هفته")
                    await("week in period header") { it.contentDescription?.toString()?.endsWith(": این هفته") == true }
                    tap("امسال")
                    await("year in period header") { it.contentDescription?.toString()?.endsWith(": امسال") == true }
                    tap(currentMonth)
                    await("month in period header") { it.contentDescription?.toString()?.endsWith(": $currentMonth") == true }
                    tap("فیلتر")
                    await(currentMonth)
                    check(nodes().none { it.matches("این ماه") })
                    capture("period-month-filter")
                    passed++
                }
                "periodMonthTools" -> {
                    stage = section
                    val currentMonth = monthName()
                    fun openTool(name: String) {
                        setField(await("tool search") { it.isEditable }, name)
                        tap(name)
                    }
                    openTool("بودجه‌ها")
                    tap("عملیات بودجه‌ها")
                    tap("فیلتر")
                    await(currentMonth)
                    check(nodes().none { it.matches("این ماه") })
                    capture("period-month-budget")
                    back()
                    openTool("هزینه ثابت")
                    await("هزینه ثابت جدید")
                    await(currentMonth)
                    check(nodes().none { it.matches("این ماه") })
                    tap("عملیات هزینه‌های ثابت")
                    tap("فیلتر")
                    await("بازه قبلی")
                    tap("بازه قبلی")
                    await(monthName(DateFilterType.LAST_MONTH))
                    capture("period-month-fixed")
                    passed++
                }
                "transactionSelection" -> {
                    stage = section
                    val tab = await("transactions tab") { it.matches("تراکنش‌ها") || it.matches("تراکنش") }
                    tap(checkNotNull(tab.text).toString())

                    fun reveal(label: String) {
                        repeat(10) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }

                    val cancel = "لغو انتخاب"
                    val delete = "حذف"
                    val purchase = "خرید سوپرمارکت"
                    val salary = "حقوق آذر"
                    val selectionCount = "۲ انتخاب شده"
                    val ledger = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.TransactionRepository>()
                    fun activeIds() = kotlinx.coroutines.runBlocking {
                        ledger.getAllTransactions()
                            .filterNot { it.syncStatus == com.kazemieh.common.model.SyncStatus.DELETED }
                            .map { it.id }.toSet()
                    }

                    val originalIds = activeIds()
                    reveal("انتخاب چندتایی")
                    tap("انتخاب چندتایی")
                    await("۰ انتخاب شده")
                    val disabledDeleteBounds = Rect().also(await(delete)::getBoundsInScreen)
                    tapAt(disabledDeleteBounds.exactCenterX(), disabledDeleteBounds.exactCenterY())
                    await("۰ انتخاب شده")
                    check(nodes().none { it.matches("حذف انتخاب‌شده‌ها") })
                    capture("tx-selection-empty")

                    reveal(purchase)
                    tap(purchase)
                    await("۱ انتخاب شده")
                    reveal(salary)
                    tap(salary)
                    await(selectionCount)
                    capture("tx-selection-active")

                    scroll()
                    await(cancel)
                    tap(delete)
                    await("حذف انتخاب‌شده‌ها")
                    await("۲ تراکنش حذف می‌شود") {
                        it.text?.toString()?.startsWith("۲ تراکنش حذف می‌شود") == true
                    }
                    capture("tx-selection-confirm")

                    tap("لغو")
                    await(selectionCount)
                    check(activeIds() == originalIds)
                    tap(delete)
                    await("حذف انتخاب‌شده‌ها")
                    tap(delete)
                    val remainingIds = originalIds - setOf(1L, 2L)
                    repeat(20) {
                        if (activeIds() != remainingIds) SystemClock.sleep(150)
                    }
                    check(activeIds() == remainingIds)

                    val remainingRow = await("remaining transaction") {
                        it.text?.toString()?.startsWith("تراکنش آزمایشی ") == true
                    }
                    val opener = checkNotNull(generateSequence(remainingRow) { it.parent }
                        .firstOrNull { it.isLongClickable })
                    check(opener.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK))
                    await("۱ انتخاب شده")
                    tap(cancel)
                    check(nodes().none { it.matches(cancel) })
                    check(activeIds() == remainingIds)
                    passed++
                }
                "dashboardReference" -> {
                    stage = section
                    await("۱ پیامک بانکی در انتظار تأیید")
                    val chart = "نمایش نمودار موجودی"
                    await(chart)
                    capture("dashboard-reference-start")
                    tap(chart)
                    await("پنهان کردن نمودار موجودی")
                    val sectionNames = listOf(
                        "آخرین تراکنش‌ها", "لیست خرید", "دستاوردها", "بودجه‌ها",
                        "هدف‌های پس‌انداز", "اقساط", "چک‌ها", "هزینه‌های ثابت",
                        "مشاور مالی", "دارایی‌ها", "یادداشت‌ها"
                    )
                    val contents = listOf(
                        "خرید سوپرمارکت", "شیر", "سفر به شیراز", "وام خودرو",
                        "چک اجاره", "اینترنت خانه", "طلا", "تمدید اجاره"
                    )
                    val seen = mutableSetOf<String>()
                    val headings = mutableListOf<String>()
                    val menuLabels = mutableSetOf<String>()
                    var menuVerified = false
                    val scrollable = await("dashboard list") { node ->
                        val bounds = Rect()
                        node.getBoundsInScreen(bounds)
                        node.isScrollable && bounds.height() > bounds.width()
                    }
                    repeat(12) { page ->
                        val visible = nodes()
                        for (node in visible) {
                            node.contentDescription?.toString()?.let(menuLabels::add)
                            val label = node.text?.toString() ?: continue
                            seen += label
                            if (label in sectionNames && label !in headings) headings += label
                        }
                        if (page == 0) capture("dashboard-reference-chart")
                        if (!menuVerified && visible.any { it.matches("عملیات بودجه‌ها") }) {
                            tap("عملیات بودجه‌ها")
                            await("پنهان کردن از داشبورد")
                            capture("dashboard-reference-menu")
                            back()
                            menuVerified = true
                        }
                        if (scrollable.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) SystemClock.sleep(700)
                    }
                    check(menuVerified)
                    val expectedMenus = sectionNames.map { "عملیات $it" }
                    check(menuLabels.containsAll(expectedMenus)) {
                        "Missing widget menu buttons: ${expectedMenus.filterNot { it in menuLabels }}"
                    }
                    check(headings == sectionNames) { "Unexpected dashboard sections: $headings" }
                    check(seen.containsAll(contents)) { "Missing fixture labels: ${contents.filterNot { it in seen }}" }
                    check(seen.none { it == "چیدمان خانه" || it == "نادیده‌گرفته‌شده‌ها (۱)" })
                    capture("dashboard-reference-bottom")
                    passed++
                }
                "dashboard", "dashboardIgnored" -> {
                    stage = section
                    val ignoredOnly = section == "dashboardIgnored"
                    val banner = if (ignoredOnly) "پیامک‌های شناسایی شده" else "۱ پیامک بانکی در انتظار تأیید"
                    await(banner)
                    await("آخرین تراکنش‌ها")
                    check(nodes().none { node ->
                        val label = node.text?.toString().orEmpty()
                        label in setOf("خرج", "درآمد", "انتقال", "جستجو", "چیدمان خانه") ||
                            label.startsWith("نادیده‌گرفته‌شده‌ها")
                    })
                    if (!ignoredOnly) capture("dashboard-home")
                    tap(banner)
                    val ignored = "نادیده‌گرفته‌شده‌ها (۱)"
                    await(ignored)
                    if (ignoredOnly) await("پیامک منتظر ثبت وجود ندارد.")
                    else await("نمایش متن پیامک")
                    tap(ignored)
                    await("نمایش متن پیامک")
                    tap("نمایش متن پیامک")
                    await("متن پیامک آزمایشی بایگانی")
                    capture(if (ignoredOnly) "dashboard-sms-only-ignored" else "dashboard-sms-ignored")
                    back()
                    await(banner)
                    if (!ignoredOnly) {
                        stage = "dashboard sources"
                        val add = "منبع جدید"
                        await(add)
                        val carousel = await("source carousel") { node ->
                            val bounds = Rect()
                            node.getBoundsInScreen(bounds)
                            node.isScrollable && bounds.width() > bounds.height()
                        }
                        check(carousel.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))
                        SystemClock.sleep(650)
                        check(nodes().none { it.matches(add) })
                        capture("dashboard-source-scrolled")
                        check(carousel.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))
                        SystemClock.sleep(650)
                        tap(add)
                        await("نام")
                        back()
                        await(banner)
                        stage = "dashboard footer"
                        val dashboard = await("dashboard list") { node ->
                            val bounds = Rect()
                            node.getBoundsInScreen(bounds)
                            node.isScrollable && bounds.height() > bounds.width()
                        }
                        repeat(12) {
                            if (dashboard.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) SystemClock.sleep(450)
                            check(nodes().none { it.text?.toString() == "چیدمان خانه" })
                        }
                        check(!dashboard.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))
                        capture("dashboard-footer")
                    }
                    passed++
                }
                "sourceHome" -> {
                    stage = section
                    val tile = await("account tile") { it.text?.startsWith("بانک ملت") == true }
                    tap(tile.text.toString())
                    await("تعهدات")
                    await("بانک ملت")
                    capture("026")
                    tap("اطلاعات")
                    await("ارز")
                    capture("026-info")
                    tap("تعهدات")
                    await("اقساط")
                    capture("026-related")
                    passed++
                    tap("ثبت تراکنش")
                    tap("تمام")
                    tap("منبع")
                    await("تأیید انتخاب")
                    await("بانک سامان")
                    capture("081")
                    tap("بانک سامان")
                    tap("تأیید انتخاب")
                    await("بانک سامان")
                    passed++
                }
                "sourceInfoEdits" -> {
                    stage = section
                    val repository = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.TransactionRepository>()
                    val sourceId = 2L
                    val card = "2900000000000018"
                    val iban = "IR" + "0".repeat(21) + "123"
                    val renamed = "QA-source-info"
                    val account = "0000004123"
                    val newAccount = "00000012"
                    fun readSource() = kotlinx.coroutines.runBlocking { checkNotNull(repository.getSourceById(sourceId)) }
                    fun grouped(value: String) = value.chunked(4).joinToString(" ") {
                        it.map { c -> c.digitToIntOrNull()?.let { n -> "۰۱۲۳۴۵۶۷۸۹"[n] } ?: c }.joinToString("")
                    }
                    fun reveal(label: String) {
                        repeat(7) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }
                    kotlinx.coroutines.runBlocking {
                        check(repository.updateSource(sourceId) {
                            it.copy(
                                cardNumber = card, shabaNumber = iban, accountNumber = account, cvv2 = "0123",
                                expirationMonth = "09", expirationYear = "06", branchCode = "005",
                                branchName = "شعبه نمونه", description = "یادداشت آزمایشی", smsSender = "SamanBank"
                            )
                        } == 1)
                    }
                    tap("منابع مالی")
                    tap("سامان")
                    tap("اطلاعات")
                    tap("نام")
                    enter("نام", renamed)
                    check(nodes().none { it.matches("حذف منبع") })
                    val changedBalance = readSource().balance + 100L
                    kotlinx.coroutines.runBlocking { repository.updateSource(sourceId) { it.copy(balance = changedBalance) } }
                    tap("ذخیره")
                    await(renamed)
                    check(readSource().name == renamed && readSource().balance == changedBalance)
                    reveal(grouped(card))
                    tap("شماره کارت")
                    await(grouped(card))
                    capture("source-info-card-grouping")
                    back()
                    reveal(grouped(iban))
                    reveal("شماره حساب")
                    reveal(grouped(account))
                    capture("source-info-bank")
                    tap("شماره حساب")
                    await(grouped(account))
                    tap("پاک‌کردن")
                    for (key in listOf("۰۰۰", "۰۰۰", "۱", "۲")) tap("رقم $key")
                    await(grouped(newAccount))
                    tap("تایید")
                    await(grouped(newAccount))
                    reveal("سال انقضا")
                    tap("سال انقضا")
                    await("تاریخ انقضای کارت")
                    tap("۰۷")
                    tap("تایید")
                    await("۰۷")
                    val saved = readSource()
                    check(saved.accountNumber == newAccount && saved.cardNumber == card && saved.shabaNumber == iban)
                    check(saved.balance == changedBalance && saved.cvv2 == "0123")
                    check(saved.expirationMonth == "09" && saved.expirationYear == "07")
                    check(saved.branchCode == "005" && saved.branchName == "شعبه نمونه" && saved.smsSender == "SamanBank")
                    passed++
                }
                "descriptionDirection" -> {
                    stage = section
                    check("-123".separateWithCommas() == "-123")
                    check("+1234.50".separateWithCommas() == "+1,234.50")
                    check(Long.MIN_VALUE.separateWithCommas() == "-9,223,372,036,854,775,808")
                    val sample = "Rent\nاجاره"
                    fun characterBounds(node: AccessibilityNodeInfo, index: Int): android.graphics.RectF {
                        val key = AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_KEY
                        check(node.refreshWithExtraData(key, Bundle().apply {
                            putInt(AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_START_INDEX, index)
                            putInt(AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_LENGTH, 1)
                        })) { "Cannot measure character $index" }
                        return checkNotNull(node.extras.getParcelableArray(key)?.firstOrNull() as? android.graphics.RectF) {
                            "Missing bounds for character $index"
                        }
                    }
                    fun checkParagraphs(node: AccessibilityNodeInfo) {
                        val bounds = Rect()
                        node.getBoundsInScreen(bounds)
                        val english = characterBounds(node, 0).centerX()
                        val persian = characterBounds(node, sample.indexOf('\n') + 1).centerX()
                        check(english < bounds.centerX() && persian > bounds.centerX()) {
                            "Expected English on the left and Persian on the right of $bounds, got $english and $persian"
                        }
                    }
                    fun checkSign(amount: String) {
                        val value = await(amount)
                        check(characterBounds(value, 0).centerX() < characterBounds(value, 1).centerX())
                    }

                    tap("منابع مالی")
                    tap("منبع جدید")
                    enter("نام", "QA-bidi")
                    tap("مانده اولیه")
                    tap("رقم ۱")
                    tap("رقم ۲")
                    tap("رقم ۳")
                    checkSign("+۱۲۳")
                    capture("bidi-positive")
                    tap("±")
                    checkSign("-۱۲۳")
                    capture("bidi-negative")
                    tap("تمام")
                    checkSign("-۱۲۳")
                    tap("مانده اولیه")
                    tap("±")
                    tap("تمام")
                    checkSign("+۱۲۳")
                    tap("مانده اولیه")
                    tap("±")
                    tap("تمام")

                    if (nodes().none { it.matches(more) }) scroll()
                    tap(more)
                    if (nodes().none { it.matches("توضیحات") }) scroll()
                    enter("توضیحات", sample)
                    fun descriptionField() = await("mixed description input") {
                        it.isEditable && it.text?.toString() == sample
                    }
                    val fieldBounds = Rect()
                    descriptionField().getBoundsInScreen(fieldBounds)
                    var save = await("ذخیره منبع")
                    while (!save.isClickable) save = checkNotNull(save.parent)
                    val saveBounds = Rect()
                    save.getBoundsInScreen(saveBounds)
                    if (fieldBounds.bottom >= saveBounds.top - 24) scroll()
                    capture("bidi-description-input")
                    checkParagraphs(descriptionField())
                    tap("ذخیره منبع")
                    tap("QA-bidi")
                    await("negative saved balance") { it.text?.toString()?.trimStart('\u200E') == "-۱۲۳" }
                    tap("اطلاعات")
                    repeat(4) { if (nodes().none { it.matches(sample) }) scroll() }
                    val savedDescription = await(sample)
                    capture("bidi-description-detail")
                    checkParagraphs(savedDescription)
                    val repository = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.TransactionRepository>()
                    kotlinx.coroutines.runBlocking {
                        val source = repository.observeSources().first().single { it.name == "QA-bidi" }
                        check(source.description == sample && source.balance == -123L)
                    }
                    passed++
                }
                "sharedAmountSheet" -> {
                    stage = section
                    tap("منابع مالی")
                    tap("ملت")
                    tap("ثبت تراکنش")
                    await("رقم ۱")
                    val transactionBottom = amountFooterBottom()
                    tap("رقم ۲")
                    tap("رقم ۵")
                    capture("amount-shared-transaction")
                    tap("تمام")
                    await("۲۵")
                    back()
                    await("تعهدات")
                    back()
                    tap("منبع جدید")
                    tap("مانده اولیه")
                    await("رقم ۱")
                    check(kotlin.math.abs(amountFooterBottom() - transactionBottom) <= 8)
                    await("ماشین‌حساب")
                    tap("±")
                    tap("رقم ۲")
                    tap("رقم ۵")
                    capture("amount-shared-source")
                    tap("تمام")
                    tap("مانده اولیه")
                    await("-۲۵")
                    tap("پاک‌کردن")
                    tap("رقم ۳")
                    back()
                    tap("مانده اولیه")
                    await("-۲۵")
                    back()
                    passed++
                }
                "sourceNumberKinds" -> {
                    stage = section
                    val calculator = "ماشین‌حساب"
                    val expiry = "تاریخ انقضای کارت"
                    val shaba = "شماره شبا (بدون IR)"
                    val year = "۰۶"
                    val ledger = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.TransactionRepository>()

                    fun reveal(label: String) {
                        repeat(6) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }

                    fun pressCell(label: String) {
                        val cell = await(label)
                        val bounds = Rect()
                        cell.getBoundsInScreen(bounds)
                        tapAt(bounds.exactCenterX(), bounds.exactCenterY())
                    }

                    fun digits(vararg keys: String) {
                        for (key in keys) tap("رقم " + key.map { "۰۱۲۳۴۵۶۷۸۹"[it.digitToInt()] }.joinToString(""))
                    }

                    fun openNumber(label: String, amount: Boolean = false) {
                        reveal(label)
                        tap(label)
                        await("رقم ۱")
                        if (amount) await(calculator) else check(nodes().none { it.matches(calculator) })
                        val ime = android.os.ParcelFileDescriptor.AutoCloseInputStream(
                            uiAutomation.executeShellCommand("dumpsys input_method")
                        ).bufferedReader().use { it.readText() }
                        check("mInputShown=true" !in ime)
                    }

                    tap("منابع مالی")
                    tap("منبع جدید")
                    enter("نام", "QA-number-card")
                    openNumber("شماره کارت")
                    digits("2", "9", "000", "000", "000", "000", "1", "8")
                    tap("تایید")
                    openNumber("مانده اولیه", amount = true)
                    capture("number-amount-calculator")
                    back()

                    reveal(more)
                    tap(more)
                    openNumber("CVV2")
                    digits("0", "1", "2", "3")
                    capture("number-cvv2")
                    tap("تایید")

                    reveal("ماه")
                    tap("ماه")
                    await(expiry)
                    check(nodes().none { it.matches(calculator) || it.matches("رقم ۱") })
                    capture("number-expiry-month")
                    pressCell("آذر")
                    await("ماه آذر · سال —")
                    pressCell(year)
                    await("ماه آذر · سال ۰۶")
                    capture("number-expiry-year")
                    tap("تایید")
                    reveal("سال")
                    tap("سال")
                    await("ماه آذر · سال ۰۶")
                    back()

                    openNumber(shaba)
                    digits("000", "000", "000", "000", "000", "000", "000", "1", "2", "3")
                    capture("number-shaba")
                    tap("تایید")
                    openNumber("شماره حساب")
                    digits("0", "4", "2")
                    tap("تایید")
                    openNumber("کد شعبه")
                    digits("0", "0", "5")
                    tap("تایید")
                    tap("ذخیره منبع")
                    await("QA-number-card")
                    val source = kotlinx.coroutines.runBlocking {
                        ledger.observeSources().first().single { it.name == "QA-number-card" }
                    }
                    check(source.cardNumber == "2900000000000018")
                    check(source.cvv2 == "0123")
                    check(source.expirationMonth == "09" && source.expirationYear == "06")
                    check(source.shabaNumber == "0".repeat(21) + "123")
                    check(source.accountNumber == "042" && source.branchCode == "005")

                    tap("QA-number-card")
                    tap("عملیات QA-number-card")
                    tap("ویرایش")
                    reveal(more)
                    tap(more)
                    reveal("ماه")
                    tap("ماه")
                    await("ماه آذر · سال ۰۶")
                    pressCell("دی")
                    back()
                    tap("ذخیره تغییرات")
                    await("عملیات QA-number-card")
                    val saved = kotlinx.coroutines.runBlocking {
                        ledger.observeSources().first().single { it.name == "QA-number-card" }
                    }
                    check(saved.expirationMonth == "09" && saved.expirationYear == "06")
                    passed++
                }
                "sources" -> {
                    stage = section
                    tap("منابع مالی")
                    await("بانک سامان")
                    await("عملیات بانک سامان")
                    capture("025")
                    passed++
                    tap("عملیات بانک سامان")
                    await("ویرایش")
                    capture("source-manage")
                    back()
                    tap("بانک سامان")
                    await("تعهدات")
                    tap("عملیات بانک سامان")
                    tap("ویرایش")
                    await("ذخیره تغییرات")
                    capture("065")
                    tap(more)
                    enter("توضیحات", "QA-source")
                    tap(more)
                    tap("ذخیره تغییرات")
                    await("تعهدات")
                    tap("اطلاعات")
                    repeat(4) { if (nodes().none { it.matches("QA-source") }) scroll() }
                    await("QA-source")
                    passed++
                    back()
                    await("منبع جدید")
                    tap("منبع جدید")
                    await("ذخیره منبع")
                    capture("source-add")
                    tap("ذخیره منبع")
                    await("لطفاً نام منبع را وارد کنید")
                    passed++
                    enter("نام", "QA-wallet")
                    tap("نقدی")
                    await("مانده اولیه")
                    enter("مانده اولیه", "125000")
                    capture("source-cash")
                    tap("ذخیره منبع")
                    await("QA-wallet")
                    tap("QA-wallet")
                    await("تعهدات")
                    capture("source-empty")
                    val ledger = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.TransactionRepository>()
                    val account = kotlinx.coroutines.runBlocking { ledger.observeSources().first().single { it.name == "QA-wallet" } }
                    check(account.balance == 125000L)
                    tap("ثبت تراکنش")
                    tap("تمام")
                    await("QA-wallet")
                    capture("source-entry")
                    tap("منبع")
                    await("تأیید انتخاب")
                    tap("بانک ملت")
                    val screen = Rect()
                    uiAutomation.rootInActiveWindow.getBoundsInScreen(screen)
                    await("fully visible confirmation") {
                        val bounds = Rect()
                        it.getBoundsInScreen(bounds)
                        it.matches("تأیید انتخاب") && bounds.bottom < screen.bottom - 32
                    }
                    capture("081-three")
                    tap("تأیید انتخاب")
                    await("بانک ملت")
                    passed++
                }
                "expenseReportReference" -> {
                    stage = section
                    val repository = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.TransactionRepository>()
                    val range = checkNotNull(com.kazemieh.common.DateFilterHelper.getRange(
                        com.kazemieh.common.DateFilterType.THIS_MONTH
                    ))
                    val totals = kotlinx.coroutines.runBlocking {
                        repository.observeExpenseCategoryTotals(range.start, range.end).first()
                    }
                    check(totals.groupBy { it.currencyCode }.mapValues { (_, items) -> items.sumOf { it.amount } } ==
                        mapOf("IRT" to 12400000L, "EUR" to 31L))
                    tap(if (nodes().any { it.matches("تراکنش‌ها") }) "تراکنش‌ها" else "تراکنش")
                    tap("گزارش هزینه‌ها")
                    await("۱۲,۴۰۰,۰۰۰")
                    capture("expense-report-reference")
                    tap("هفته")
                    tap("ماه")
                    await("۱۲,۴۰۰,۰۰۰")
                    tap("خروجی گزارش")
                    await("CSV ساده")
                    back()
                    await("گزارش هزینه‌ها")
                    passed++
                }
                "firstTransactionReference" -> {
                    stage = section
                    await("اولین تراکنش")
                    await("هنوز تراکنشی ندارید")
                    capture("first-transaction-reference")
                    tap("افزودن منبع")
                    await("ذخیره منبع")
                    back()
                    await("اولین تراکنش")
                    passed++
                }
                "marketRefreshReference" -> {
                    stage = section
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val repository = koin.get<com.kazemieh.domain.repository.AssetRepository>()
                    val unavailable = object : com.kazemieh.domain.repository.AssetRepository by repository {
                        override suspend fun syncRates(): List<com.kazemieh.common.model.AssetRate> = emptyList()
                    }
                    koin.declare<com.kazemieh.domain.repository.AssetRepository>(unavailable)

                    setField(await("tool search") { it.isEditable }, "نرخ ارز")
                    tap("نرخ ارز")
                    await("دلار آمریکا")
                    val refresh = await("refresh after initial request") {
                        it.matches("به‌روزرسانی") && it.isEnabled
                    }
                    val bounds = Rect().also(refresh::getBoundsInScreen)
                    tapAt(bounds.exactCenterX(), bounds.exactCenterY())
                    fun awaitFailure() {
                        repeat(120) {
                            if (nodes().any { it.matches("به‌روزرسانی ناموفق") }) return
                            SystemClock.sleep(250)
                        }
                        error("Manual refresh did not show the failure sheet")
                    }
                    awaitFailure()
                    await("cached snapshot time") { it.text?.contains("نرخ‌های نمایش‌داده‌شده") == true }
                    capture("market-refresh-reference")
                    tap("تلاش مجدد")
                    awaitFailure()
                    tap("بستن")
                    await("دلار آمریکا")
                    passed++
                }
                "advisorReference" -> {
                    stage = section
                    setField(await("tool search") { it.isEditable }, "مشاور")
                    tap("مشاور مالی")
                    await("مازاد درآمد ماه") { it.text?.startsWith("مازاد درآمد ماه") == true }
                    await("پیشنهاد بر اساس هزینه‌های شما")
                    capture("advisor-reference")
                    tap("دیدن بودجهٔ خوراک")
                    await("بودجهٔ خوراک")
                    back()
                    if (nodes().none { it.matches("عملیات مشاور مالی") }) back()
                    tap("عملیات مشاور مالی")
                    tap("تنظیمات تحلیل هوشمند")
                    await("تحلیل روی دستگاه")
                    back()
                    await("پیشنهاد بر اساس هزینه‌های شما")
                    passed++
                }
                "advisor" -> {
                    stage = section
                    check(await("search") { it.isEditable }.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "مشاور")
                    }))
                    SystemClock.sleep(600)
                    tap("مشاور مالی")
                    tap("عملیات مشاور مالی")
                    tap("تنظیمات تحلیل هوشمند")
                    await("تحلیل روی دستگاه")
                    capture("097")
                    tap("تنظیمات بیشتر")
                    await("آدرس سرویس (Base URL)")
                    back()
                    passed++
                }
                "groupLedger" -> kotlinx.coroutines.runBlocking {
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val repository = koin.get<com.kazemieh.domain.repository.TransactionRepository>()
                    val backup = koin.get<com.kazemieh.domain.repository.BackupRepository>()
                    suspend fun balance() = repository.getSourceById(1)!!.balance
                    val start = balance()
                    val count = repository.getAllTransactions().size
                    val sample = com.kazemieh.common.model.GroupBill(
                        id = 3117L, name = "QA", title = "QA bill", currency = "IRT", account = "QA",
                        transactionId = null, timestamp = System.currentTimeMillis(), payer = 0,
                        members = listOf("", "A", "B"), shares = listOf(400000L, 400000L, 400000L), sourceId = 1)
                    val group = repository.saveGroupBill(sample)
                    check(balance() == start - 1200000)
                    check(repository.getAllTransactions().single { it.id == group.transactionId }.amount == 400000L)
                    check(runCatching { repository.saveGroupBill(sample) }.isFailure)
                    check(balance() == start - 1200000)
                    passed++
                    repository.settleGroupShare(group.id, 1)
                    repository.settleGroupShare(group.id, 1)
                    check(balance() == start - 800000)
                    check(repository.getAllTransactions().size == count + 1)
                    val data = backup.getBackupData()
                    check(data.groupBills.single().remaining == 400000L)
                    check(backup.getDeltaBackupData(0).groupBills == data.groupBills)
                    repository.deleteTransactionsWithBalance(setOf(requireNotNull(group.transactionId)))
                    check(balance() == start && repository.observeGroupBills().first().isEmpty())
                    passed++
                    backup.restoreBackupData(data)
                    check(balance() == start - 800000 && repository.observeGroupBills().first().single().remaining == 400000L)
                    repository.settleGroupShare(group.id, 2)
                    check(balance() == start - 400000)
                    passed++
                    val other = repository.saveGroupBill(sample.copy(id = 3118L, payer = 1))
                    repository.settleGroupShare(other.id, 2)
                    check(balance() == start - 400000)
                    repository.settleGroupShare(other.id, 0)
                    repository.settleGroupShare(other.id, 0)
                    check(balance() == start - 800000)
                    passed++
                }
                "planningMath" -> {
                    check(billShares(1_200_000, ShareMode.EQUAL, List(3) { "" }) == List(3) { 400_000L })
                    check(billShares(1000, ShareMode.PERCENT, listOf("25", "75")) == listOf(250L, 750L))
                    check(billShares(1000, ShareMode.PERCENT, listOf("80", "30")) == null)
                    check(billShares(1000, ShareMode.AMOUNT, listOf("1", "999")) == listOf(1L, 999L))
                    check(billShares(Long.MAX_VALUE, ShareMode.AMOUNT, listOf(Long.MAX_VALUE.toString(), "1")) == null)
                    passed++
                    val three = List(3) { "" }
                    check(billShares(100000, ShareMode.EQUAL, three) == null)
                    check(billShares(100000, ShareMode.EQUAL, three, true) == listOf(33334L, 33333L, 33333L))
                    check(billShares(101, ShareMode.PERCENT, listOf("25", "75"), true) == listOf(25L, 76L))
                    check(billShares(Long.MAX_VALUE, ShareMode.PERCENT, listOf("1", "99"), true)?.sum() == Long.MAX_VALUE)
                    check(previewBillShares(100000, ShareMode.EQUAL, three)?.first() == BillShare(33333, 1, 3, 33334))
                    passed++
                    val base = Source(1, "QA", 42_850_000, colorId = 0, iconId = 0)
                    val schedule = BalanceSchedule(listOf(base, base.copy(id = 2, currencyCode = "USD")),
                        listOf(-3_000_000L, -4_000_000L, -6_000_000L, -350_000L, 7_000_000L).mapIndexed { i, n ->
                            ScheduledAmount(i.toLong(), 1, "IRT", "QA", n, if (n > 0) 17 else null)
                        })
                    val original = schedule.project("IRT", null, true, emptySet())
                    check(original.closing == 36_500_000L)
                    check(original.steps.first { it.balance < 30_000_000 }.balance == 29_850_000L)
                    check(original.shortfall(30_000_000) == 500_000L)
                    check(schedule.project("IRT", 1, true, setOf(17)).closing == 29_500_000L)
                    check(schedule.project("IRT", 1, false, emptySet()).closing == 29_500_000L)
                    check(base.balance == 42_850_000L)
                    passed++
                }
                "split", "splitManual", "forecast", "splitRestore", "forecastRestore" -> {
                    stage = section
                    val label = if (section.startsWith("split")) "تقسیم هزینه" else "پیش‌بینی مانده"
                    check(await("search") { it.isEditable }.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, label)
                    }))
                    SystemClock.sleep(650)
                    tap(label)
                    if (section == "splitRestore") {
                        await("شام همکاران")
                        tap("شام همکاران")
                        await("همه سهم‌ها پرداخت شد")
                        check(nodes().none { it.matches("ثبت دریافت از علی") })
                        passed++
                    } else if (section == "forecastRestore") {
                        await("کاهش مانده")
                        tap("کاهش مانده")
                        await("دیدن سررسیدها")
                        passed++
                    } else if (section == "split" || section == "splitManual") {
                        await("گروه جدید")
                        tap("تقسیم یک تراکنش")
                        await("ثبت سهم‌ها")
                        tap("ثبت سهم‌ها")
                        await("نام، اعضا و مجموع سهم‌ها را بررسی کنید.")
                        passed++
                        enter("نام گروه", "شام همکاران")
                        repeat(2) { if (nodes().none { it.matches("نام عضو") }) scroll() }
                        enter("نام عضو", "علی")
                        if (nodes().none { it.matches("افزودن عضو") }) scroll()
                        tap("افزودن عضو")
                        if (nodes().none { it.matches("علی") }) scroll()
                        await("علی")
                        await("گرد کردن سهم‌ها")
                        val ledger = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.TransactionRepository>()
                        val original = kotlinx.coroutines.runBlocking { ledger.getAllTransactions().single { it.id == 1L }.amount }
                        if (original % 2 != 0L) {
                            await("half unit") { it.text?.toString()?.contains("۱/۲") == true }
                            capture("P2-exact")
                        }
                        val manual = section == "splitManual"
                        val mine = if (manual) original / 2 - 1 else original - original / 2
                        if (manual) {
                            check(original % 2 != 0L)
                            if (nodes().none { it.matches("ورود مبلغ دقیق") }) scroll()
                            tap("ورود مبلغ دقیق")
                            fun editAmount(index: Int, amount: Long) {
                                val fields = nodes().filter { it.hasValue((original / 2).toString()) }
                                check(fields[index].performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, amount.toString())
                                }))
                                await("manual share") { it.hasValue(amount.toString()) }
                            }
                            editAmount(1, original - mine)
                            editAmount(0, mine)
                            capture("P2-manual")
                        } else {
                            tap("گرد کردن سهم‌ها")
                            await("rounded preview") { it.text?.contains("گرد شده") == true }
                            capture("P2")
                        }
                        tap("ثبت سهم‌ها")
                        await("ثبت دریافت از علی")
                        fun account() = kotlinx.coroutines.runBlocking { ledger.getSourceById(1)!!.balance }
                        val before = account()
                        val txs = kotlinx.coroutines.runBlocking { ledger.getAllTransactions() }
                        check(txs.single { it.id == 1L }.amount == mine)
                        capture("P3")
                        passed++
                        tap("ثبت دریافت از علی")
                        tap("لغو")
                        await("ثبت دریافت از علی")
                        tap("ثبت دریافت از علی")
                        await("تأیید تسویه")
                        val button = nodes().last { it.matches("تأیید تسویه") }
                        val bounds = Rect()
                        button.getBoundsInScreen(bounds)
                        tapAt(bounds.exactCenterX(), bounds.exactCenterY())
                        await("همه سهم‌ها پرداخت شد")
                        check(account() == before + (original - mine))
                        val bill = kotlinx.coroutines.runBlocking { ledger.observeGroupBills().first().single() }
                        kotlinx.coroutines.runBlocking {
                            ledger.settleGroupShare(bill.id, 1)
                            check(ledger.getAllTransactions().size == txs.size)
                        }
                        check(account() == before + (original - mine))
                        capture("P4")
                        tap("بازگشت به گروه‌ها")
                        await("شام همکاران")
                        capture("P1")
                        tap("تسویه‌ها")
                        await("شام همکاران")
                        passed++
                    } else {
                        await("بررسی تأخیر چک")
                        tap("با دریافت‌ها")
                        capture("P5")
                        tap("بررسی تأخیر چک")
                        await("سناریوی تأخیر چک")
                        capture("P6")
                        passed++
                        tap("تنظیم هشدار مانده")
                        await("ذخیره هشدار")
                        tap("حد امن • تومان")
                        "۵۰۰۰۰۰۰۰".forEach { tap("رقم $it") }
                        tap("تمام")
                        val toggle = await("balance switch") { it.isCheckable && !it.isChecked }
                        check(toggle.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                        SystemClock.sleep(400)
                        capture("P7")
                        tap("ذخیره هشدار")
                        await("کسری نسبت به حد امن") { it.text?.startsWith("کسری نسبت به حد امن") == true }
                        val manager = targetContext.getSystemService(android.app.NotificationManager::class.java)
                        if (forecastPermissionDenied) {
                            check(!manager.areNotificationsEnabled())
                            runForecastAlertWorker()
                            check(manager.activeNotifications.none { it.id == 615008 })
                            val preferences = org.koin.java.KoinJavaComponent.getKoin().get<PreferenceUseCases>()
                            check(preferences.getStringPreference("last_balance_alert_v1", "").isBlank())
                            capture("P7-permission-denied")
                            passed++
                        } else {
                            val deadline = SystemClock.elapsedRealtime() + 15000
                            while (manager.activeNotifications.none { it.id == 615008 } && SystemClock.elapsedRealtime() < deadline) {
                                SystemClock.sleep(250)
                            }
                            val alert = manager.activeNotifications.singleOrNull { it.id == 615008 }
                                ?: error("Balance alert was not delivered")
                            verifyForecastAlertIsNotRepeated(alert.postTime)
                            checkNotNull(alert.notification.contentIntent).send()
                            await("دیدن سررسیدها")
                            uiAutomation.waitForIdle(500, 3000)
                            capture("P8")
                            tap("دیدن سررسیدها")
                            await("بررسی تأخیر چک")
                            await("کاهش مانده")
                            passed++
                        }
                    }
                }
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
                "goalDesign" -> {
                    stage = "goals"
                    tap("هدف‌ها")
                    await("هدف‌های مالی")
                    await("سفر به شیراز")
                    capture("012")
                    tap("سفر به شیراز")
                    await("افزایش پس‌انداز")
                    capture("goal-detail")
                    tap("افزایش پس‌انداز")
                    enterSheetAmount("مبلغ به تومان", "1000000")
                    await("enabled contribution") { it.matches("افزودن به این هدف") && it.isEnabled }
                    uiAutomation.waitForIdle(300, 5000)
                    capture("085")
                    tap("افزودن به این هدف")
                    await("هدف‌های مالی")
                    val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.GoalRepository>()
                    kotlinx.coroutines.runBlocking {
                        kotlinx.coroutines.withTimeout(5000) {
                            repo.observeGoals().first { goals ->
                                goals.any { it.name == "سفر به شیراز" && it.savedAmount == 16000000L }
                            }
                        }
                    }
                    passed++
                    tap("افزودن هدف")
                    await("ساخت هدف")
                    check(nodes().filter { it.matches("ساخت هدف") }.none { it.isEnabled && it.isClickable })
                    tap("کاهش بدهی")
                    tap("پس‌انداز")
                    enterSheetAmount("مبلغ هدف تومان", "25000000")
                    enter("عنوان", "پس‌انداز آموزشی")
                    capture("038")
                    if (nodes().none { it.matches(more) }) scroll()
                    tap(more)
                    await("شروع")
                    capture("goal-more")
                    tap("ساخت هدف")
                    await("هدف‌های مالی")
                    if (nodes().none { it.matches("پس‌انداز آموزشی") }) scroll()
                    tap("پس‌انداز آموزشی")
                    await("افزایش پس‌انداز")
                    tap("عملیات پس‌انداز آموزشی")
                    await("حذف")
                    capture("record-actions-goal")
                    tap("ویرایش")
                    await("ذخیره هدف")
                    await("persisted target") { it.matches("۲۵,۰۰۰,۰۰۰") || it.matches("۲۵٬۰۰۰٬۰۰۰") }
                    passed++
                }
                "goalRecordActions" -> {
                    stage = section
                    val title = "سفر"
                    val repo = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.GoalRepository>()
                    val id = kotlinx.coroutines.runBlocking { repo.observeGoals().first().single { it.name == title }.id }
                    setField(await("tool search") { it.isEditable }, "هدف‌ها")
                    tap("هدف‌ها")
                    tap(title)
                    tap("عملیات $title")
                    capture("record-actions-goal")
                    tap("ویرایش")
                    await("ذخیره هدف")
                    back()
                    tap(title)
                    tap("عملیات $title")
                    tap("حذف")
                    tap("لغو")
                    await("افزایش پس‌انداز")
                    kotlinx.coroutines.runBlocking { check(repo.getGoalById(id) != null) }
                    tap("عملیات $title")
                    tap("حذف")
                    tap("تایید")
                    kotlinx.coroutines.runBlocking {
                        kotlinx.coroutines.withTimeout(5000) {
                            repo.observeGoals().first { goals -> goals.none { it.id == id } }
                        }
                    }
                    passed++
                }
                "converterRecordActions" -> {
                    stage = section
                    val pair = "یورو به تومان"
                    setField(await("tool search") { it.isEditable }, "مبدل ارز")
                    tap("مبدل ارز")
                    await("از دلار آمریکا")
                    if (nodes().none { it.matches("عملیات $pair") }) scroll()
                    fun openActions() = tap("عملیات $pair")
                    openActions()
                    await("ویرایش جفت ارزی")
                    capture("record-actions-converter")
                    tap("ویرایش جفت ارزی")
                    await("ارز مقصد")
                    back()
                    openActions()
                    tap("حذف از منتخب‌ها")
                    tap("لغو")
                    await("عملیات $pair")
                    openActions()
                    tap("حذف از منتخب‌ها")
                    tap("تایید")
                    await("عملیات دلار آمریکا به تومان")
                    check(nodes().none { it.matches("عملیات $pair") })
                    passed++
                }
                "toolRecordActions" -> {
                    fun verify(
                        tool: String,
                        listTitle: String,
                        record: String,
                        detail: String,
                        key: String,
                        open: () -> Unit = { tap(record) }
                    ) {
                        stage = "$section $tool"
                        setField(await("tool search") { it.isEditable }, tool)
                        tap(tool)
                        open()
                        await(detail)
                        tap("عملیات $record")
                        await("ویرایش")
                        await("حذف")
                        capture("record-actions-$key")
                        tap("حذف")
                        tap("لغو")
                        await(detail)
                        back()
                        await("عملیات $listTitle")
                        back()
                        await("ابزارها")
                        passed++
                    }
                    verify("هزینه ثابت", "هزینه‌های ثابت", "اجاره خانه", "افزودن به تراکنش‌ها", "fixed")
                    verify("لیست خرید", "لیست خرید", "شیر", "علامت‌گذاری به‌عنوان خریداری‌شده", "shopping")
                    verify("بدهی و طلب", "بدهی و طلب", "مریم احمدی", "مشاهده شخص", "debt")
                    verify("چک‌ها", "چک‌ها", "مریم احمدی", "تغییر وضعیت", "check")
                    verify("اقساط", "اقساط", "وام مسکن", "برنامه اقساط", "installment") {
                        tap("عملیات اقساط")
                        tap("فیلتر")
                        tap("قراردادها")
                        tap("وام مسکن")
                    }
                }
                "assetRecordActions" -> {
                    stage = section
                    val title = "طلای ۱۸ عیار"
                    val repo = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.AssetRepository>()
                    val record = kotlinx.coroutines.runBlocking { repo.observeAssets().first().single { it.name == title } }
                    setField(await("tool search") { it.isEditable }, "دارایی‌ها")
                    tap("دارایی‌ها")
                    tap(title)
                    tap("عملیات $title")
                    await("ویرایش")
                    await("حذف")
                    capture("record-actions-asset")
                    tap("حذف")
                    tap("تایید")
                    await("پاک کردن تراکنش مرتبط")
                    await("خیر، فقط دارایی")
                    back()
                    await("ویرایش دارایی")
                    kotlinx.coroutines.runBlocking { check(repo.observeAssets().first().any { it.id == record.id }) }
                    tap("عملیات $title")
                    tap("ویرایش")
                    await("مقدار / تعداد")
                    passed++
                }
                "noteRecordActions" -> {
                    stage = section
                    val title = "یادداشت آزمایشی"
                    val repo = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.NoteRepository>()
                    val id = kotlinx.coroutines.runBlocking {
                        repo.addNote(com.kazemieh.common.model.Note(title = title, content = "متن آزمایشی"))
                    }
                    setField(await("tool search") { it.isEditable }, "یادداشت‌ها")
                    tap("یادداشت‌ها")
                    tap("عملیات $title")
                    await("حذف")
                    capture("record-actions-note")
                    tap("ویرایش")
                    await("ویرایش یادداشت")
                    tap("عملیات $title")
                    tap("حذف")
                    tap("لغو")
                    await("ویرایش یادداشت")
                    kotlinx.coroutines.runBlocking { check(repo.getNoteById(id) != null) }
                    tap("عملیات $title")
                    tap("حذف")
                    tap("تایید")
                    await("یادداشت جدید")
                    kotlinx.coroutines.runBlocking { check(repo.getNoteById(id) == null) }
                    passed++
                }
                "commonListOptions" -> {
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val shopping = koin.get<com.kazemieh.domain.repository.ShoppingRepository>()
                    kotlinx.coroutines.runBlocking {
                        shopping.addShoppingItem(com.kazemieh.common.model.ShoppingItem(name = "نان آزمایشی", position = 1))
                    }
                    fun openTool(name: String) {
                        setField(await("tool search") { it.isEditable }, name)
                        tap(name)
                    }
                    fun leave() {
                        back()
                        await("ابزارها")
                    }
                    fun options(title: String) {
                        tap("عملیات $title")
                        await("بستن")
                    }
                    stage = "$section shopping"
                    openTool("لیست خرید")
                    await("شیر")
                    options("لیست خرید")
                    await("فیلتر")
                    await("مرتب‌سازی")
                    await("جابه‌جایی")
                    capture("common-menu-shopping")
                    tap("مرتب‌سازی")
                    await("اولویت")
                    capture("common-menu-sort")
                    tap("اولویت")
                    await("عملیات لیست خرید")
                    options("لیست خرید")
                    tap("فیلتر")
                    await("فیلترها ترکیبی اعمال می‌شوند")
                    await("ذخیره")
                    capture("common-menu-filter")
                    back()
                    options("لیست خرید")
                    tap("جابه‌جایی")
                    await("تمام")
                    val initial = listOf("شیر", "نان آزمایشی").sortedBy { name ->
                        Rect().also(await(name)::getBoundsInScreen).top
                    }
                    fun moveFirstDown() {
                        val titleBounds = Rect().also(await(initial.first())::getBoundsInScreen)
                        val arrow = nodes().filter { it.isClickable && it.isEnabled }.map { node ->
                            Rect().also(node::getBoundsInScreen)
                        }.filter {
                            it.right <= titleBounds.left && it.top <= titleBounds.centerY() &&
                                it.bottom >= titleBounds.centerY()
                        }.minBy { it.left }
                        tapAt(arrow.exactCenterX(), arrow.exactCenterY())
                    }
                    moveFirstDown()
                    back()
                    await("عملیات لیست خرید")
                    kotlinx.coroutines.runBlocking {
                        check(shopping.observeShoppingItems().first().sortedBy { it.position }.first().name == initial.first())
                    }
                    options("لیست خرید")
                    tap("جابه‌جایی")
                    moveFirstDown()
                    capture("common-menu-reorder")
                    tap("تمام")
                    kotlinx.coroutines.runBlocking {
                        check(shopping.observeShoppingItems().first().sortedBy { it.position }.first().name == initial.last())
                    }
                    leave()
                    passed++

                    for ((tool, title) in listOf(
                        "هزینه ثابت" to "هزینه‌های ثابت",
                        "بودجه‌ها" to "بودجه‌ها",
                        "اقساط" to "اقساط",
                        "چک‌ها" to "چک‌ها",
                        "بدهی و طلب" to "بدهی و طلب",
                        "دارایی‌ها" to "دارایی‌ها"
                    )) {
                        stage = "$section $title"
                        openTool(tool)
                        options(title)
                        tap("فیلتر")
                        when (title) {
                            "هزینه‌های ثابت", "بودجه‌ها" -> await("بازه قبلی")
                            "دارایی‌ها" -> {
                                await("فیلترها ترکیبی اعمال می‌شوند")
                                await("ذخیره")
                                back()
                            }
                            else -> {
                                tap("فیلتر")
                                await("ذخیره")
                                back()
                            }
                        }
                        leave()
                        passed++
                    }
                    stage = "$section notes"
                    openTool("یادداشت‌ها")
                    options("یادداشت‌ها")
                    tap("مرتب‌سازی")
                    await("عنوان")
                    tap("عنوان")
                    await("یادداشت قفل‌شده")
                    leave()
                    passed++
                    stage = "$section goals"
                    openTool("هدف‌ها")
                    options("هدف‌های مالی")
                    tap("جستجو")
                    await("goal search") { it.isEditable }
                    leave()
                    passed++
                }
                "budgetListOrder" -> {
                    stage = section
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val repository = koin.get<com.kazemieh.domain.repository.BudgetRepository>()
                    kotlinx.coroutines.runBlocking {
                        val current = checkNotNull(repository.getBudgetWithProgressById(1L)).budget
                        val other = checkNotNull(repository.getBudgetWithProgressById(2L)).budget
                        check(repository.updateBudget(other.copy(startAt = current.startAt)) == 1)
                    }
                    val menu = "عملیات بودجه‌ها"
                    val names = listOf("خوراک", "حمل‌ونقل")
                    fun rowOrder(): List<String> = names.map { name ->
                        val bounds = Rect()
                        await(name).getBoundsInScreen(bounds)
                        name to bounds.top
                    }.sortedBy { it.second }.map { it.first }
                    fun moveDown(name: String) {
                        val text = Rect().also(await(name)::getBoundsInScreen)
                        val arrow = nodes().filter { it.isClickable && it.isEnabled }.map { node ->
                            Rect().also(node::getBoundsInScreen)
                        }.filter { hit ->
                            hit.right <= text.left && hit.top <= text.centerY() && hit.bottom >= text.centerY()
                        }.minBy { it.left }
                        tapAt(arrow.exactCenterX(), arrow.exactCenterY())
                    }
                    tap("بودجه‌ها")
                    val original = rowOrder()
                    check(nodes().none {
                        it.matches("روزانه") || it.matches("هفتگی") || it.matches("ماهانه") ||
                            it.matches("سالانه") || it.matches("بازه قبلی") || it.isEditable
                    })
                    capture("budget-list-without-tabs")
                    tap(menu)
                    await("فیلتر")
                    await("جابه‌جایی")
                    capture("budget-list-actions")
                    tap("فیلتر")
                    await("بازه قبلی")
                    await("search") { it.isEditable }
                    capture("budget-list-period")
                    tap("این هفته")
                    await("بودجه جدید")
                    tap(monthName())
                    check(rowOrder() == original)
                    val search = await("search") { it.isEditable }
                    setField(search, "خوراک")
                    await("خوراک")
                    check(nodes().none { it.matches("حمل‌ونقل") })
                    setField(await("search") { it.isEditable }, "")
                    await("حمل‌ونقل")
                    passed++

                    tap(menu)
                    tap("جابه‌جایی")
                    await("تمام")
                    moveDown(original.first())
                    check(rowOrder() == original.reversed())
                    capture("budget-list-reorder")
                    back()
                    await(menu)
                    check(rowOrder() == original)
                    passed++

                    tap(menu)
                    tap("جابه‌جایی")
                    moveDown(original.first())
                    check(rowOrder() == original.reversed())
                    tap("تمام")
                    check(rowOrder() == original.reversed())
                    back()
                    await("ابزارها")
                    tap("بودجه‌ها")
                    check(rowOrder() == original.reversed())
                    capture("budget-list-saved-order")
                    passed++
                }
                "budgetDetailDelete", "budgetDetailDeleteSeries" -> {
                    stage = section
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val budgets = koin.get<com.kazemieh.domain.repository.BudgetRepository>()
                    val transactions = koin.get<com.kazemieh.data_contract.datasource.TransactionLocalDataSource>()
                    val deleteSeries = section == "budgetDetailDeleteSeries"
                    val (otherPeriodId, transactionIds) = kotlinx.coroutines.runBlocking {
                        val budget = checkNotNull(budgets.getBudgetWithProgressById(1L)).budget
                        check(budgets.updateBudget(budget) == 1)
                        val otherId = budgets.addBudget(budget.copy(
                            id = null,
                            startAt = budget.startAt - 45L * 86_400_000L,
                            seriesId = budget.resolvedSeriesId()
                        ))
                        otherId to transactions.getAllTransactions().map { it.id }.toSet()
                    }
                    tap("بودجه‌ها")
                    tap("خوراک")
                    await("خرید سوپرمارکت")
                    val menu = "عملیات بودجهٔ خوراک"
                    fun openDelete() {
                        tap(menu)
                        tap("حذف")
                        await("حذف بودجه")
                        await("فقط این دوره")
                        await("همهٔ دوره‌های این بودجه")
                    }
                    tap(menu)
                    tap("ویرایش")
                    await("ذخیره تغییرات")
                    back()
                    tap("خوراک")
                    await("خرید سوپرمارکت")
                    tap(menu)
                    capture("budget-detail-delete-menu")
                    tap("حذف")
                    await("حذف بودجه")
                    capture("budget-detail-delete-confirmation")
                    tap("لغو")
                    await("خرید سوپرمارکت")
                    kotlinx.coroutines.runBlocking { check(budgets.getBudgetWithProgressById(1L) != null) }
                    passed++

                    openDelete()
                    tap(if (deleteSeries) "همهٔ دوره‌های این بودجه" else "فقط این دوره")
                    tap("حذف")
                    await("به تفکیک دسته")
                    check(nodes().none { it.matches("خوراک") })
                    kotlinx.coroutines.runBlocking {
                        check(budgets.getBudgetWithProgressById(1L) == null)
                        check((budgets.getBudgetWithProgressById(otherPeriodId) == null) == deleteSeries)
                        check(budgets.getBudgetWithProgressById(2L) != null)
                        check(transactions.getAllTransactions().map { it.id }.toSet() == transactionIds)
                    }
                    passed++
                }
                "budgets", "budgetForm" -> {
                    stage = section
                    tap("بودجه‌ها")
                    await("به تفکیک دسته")
                    await("خوراک")
                    fun enterBudgetAmount(vararg digits: String) {
                        val input = await("budget amount") { it.contentDescription?.startsWith("سقف هزینه") == true }
                        val bounds = Rect().also(input::getBoundsInScreen)
                        tapAt(bounds.exactCenterX(), bounds.exactCenterY())
                        await("تمام")
                        if (nodes().any { it.isEnabled && it.matches("پاک‌کردن") }) tap("پاک‌کردن")
                        for (digit in digits) tap("رقم $digit")
                        tap("تمام")
                    }
                    if (section == "budgets") {
                        capture("010")
                        tap("عملیات بودجه‌ها")
                        tap("فیلتر")
                        for (period in listOf("امروز", "این هفته", "امسال", monthName())) {
                            tap(period)
                            await("بودجه جدید")
                        }
                        await("خوراک")
                        passed++
                        tap("خوراک")
                        await("خرید سوپرمارکت")
                        capture("011")
                        tap("ویرایش بودجه")
                        await("ذخیره تغییرات")
                        capture("budget-edit")
                        enterBudgetAmount("۴", "۵", "۰", "۰", "۰۰۰")
                        tap("ذخیره تغییرات")
                        await("به تفکیک دسته")
                        val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.BudgetRepository>()
                        kotlinx.coroutines.runBlocking {
                            check(repo.getBudgetWithProgressById(1L)?.budget?.amount == 4500000L)
                        }
                        passed++
                        if (nodes().none { it.isEditable }) {
                            tap("عملیات بودجه‌ها")
                            tap("فیلتر")
                        }
                        setField(await("search") { it.isEditable }, "خوراک")
                        await("budget filter applied") { node ->
                            node.matches("خوراک") && nodes().none { it.matches("رفت‌وآمد") }
                        }
                        capture("budget-search")
                        passed++
                    } else {
                        tap("بودجه جدید")
                        await("ذخیره بودجه")
                        tap("ذخیره بودجه")
                        await("لطفاً دسته را انتخاب کنید.")
                        capture("budget-required")
                        passed++
                        fun choose(name: String) {
                            tap("دسته")
                            await("تأیید انتخاب")
                            tap(name)
                            tap("تأیید انتخاب")
                            await("ذخیره بودجه")
                        }
                        choose("خوراک")
                        tap("ذخیره بودجه")
                        await("سقف هزینه باید بیشتر از صفر باشد.")
                        enterBudgetAmount("۴", "۰۰۰", "۰۰۰")
                        capture("037")
                        tap("ذخیره بودجه")
                        await("برای این دسته در این دوره قبلاً بودجه ثبت شده است.")
                        capture("budget-duplicate")
                        passed++
                        choose("اجاره / وام")
                        tap("آستانه هشدار")
                        await("غیرفعال")
                        if (nodes().none { it.matches(more) }) scroll()
                        tap(more)
                        capture("budget-more")
                        tap("ذخیره بودجه")
                        await("به تفکیک دسته")
                        val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.BudgetRepository>()
                        kotlinx.coroutines.runBlocking {
                            val result = repo.observeBudgetsWithProgress(0, Long.MAX_VALUE).first().single { it.budget.categoryId == 8L }
                            check(!result.budget.isAlertEnabled && result.budget.amount == 4000000L)
                        }
                        passed++
                    }
                }
                "copy", "budgetCopy" -> {
                    stage = "100"
                    tap("بودجه‌ها")
                    tap("کپی از ماه قبل")
                    await("کپی ۳ بودجه")
                    capture(stage)
                    tap(if (section == "copy") "اجاره / وام" else "رفت‌وآمد")
                    await("کپی ۲ بودجه")
                    back()
                    await("کپی از ماه قبل")
                    passed++
                }
                "shopDesign" -> {
                    stage = section
                    tap("لیست خرید")
                    await("شیر")
                    capture("033")
                    tap("خریداری‌شده")
                    await("نان")
                    check(nodes().none { it.matches("شیر") })
                    tap("همه")
                    tap("افزودن کالا")
                    await("قیمت واحد")
                    fun priceField(): AccessibilityNodeInfo {
                        val label = Rect()
                        await("قیمت واحد").getBoundsInScreen(label)
                        return await("editable price") {
                            val bounds = Rect()
                            it.getBoundsInScreen(bounds)
                            it.isEditable && bounds.top <= label.centerY() && bounds.bottom >= label.centerY()
                        }
                    }
                    fun checkIme() {
                        val dump = android.os.ParcelFileDescriptor.AutoCloseInputStream(
                            uiAutomation.executeShellCommand("dumpsys input_method")
                        ).bufferedReader().use { it.readText() }
                        check("mInputShown=true" in dump) { "The numeric keyboard did not open" }
                    }
                    fun openPrice() {
                        val bounds = Rect()
                        priceField().getBoundsInScreen(bounds)
                        tapAt(bounds.exactCenterX(), bounds.exactCenterY())
                        check(priceField().isFocused)
                        checkIme()
                    }
                    openPrice()
                    capture("shop-keyboard")
                    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_7)
                    await("keyboard entry") { it.hasValue("7") }
                    back()
                    val summary = Rect()
                    await("summary amount") { it.hasValue("7") && !it.isFocused }.getBoundsInScreen(summary)
                    tapAt(summary.exactCenterX(), summary.exactCenterY())
                    val summaryField = await("focused summary") { it.hasValue("7") && it.isFocused }
                    checkIme()
                    setField(summaryField, "۷۵۰۰۰۰", "750000")
                    back()
                    passed++
                    enter("نام کالا", "برنج")
                    enter("مقدار", "۲٫۵", "2.5")
                    enter("واحد", "کیلوگرم")
                    setField(priceField(), "۳۰۰٬۰۰۰", "300000")
                    await("derived total") { it.hasValue("750000") }
                    uiAutomation.waitForIdle(300, 5000)
                    capture("034")
                    tap("ذخیره کالا")
                    await("لیست خرید")
                    if (nodes().none { it.matches("برنج") }) scroll()
                    tap("برنج")
                    await("علامت‌گذاری به‌عنوان خریداری‌شده")
                    capture("shop-detail")
                    tap("عملیات برنج")
                    await("حذف")
                    capture("record-actions-shopping")
                    tap("ویرایش")
                    await("prefilled total") { it.hasValue("750000") }
                    await("prefilled unit price") { it.hasValue("300000") }
                    await("prefilled unit") { it.hasValue("کیلوگرم") }
                    val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.ShoppingRepository>()
                    kotlinx.coroutines.runBlocking {
                        val records = repo.observeShoppingItems().first()
                        val rice = records.single { it.name == "برنج" }
                        check(rice.estimatedPrice == 750000.0 && rice.quantity == 2.5 && rice.unit == "کیلوگرم" && rice.unitPrice == 300000.0)
                        val legacy = records.single { it.name == "شیر" }
                        check(legacy.estimatedPrice == 90000.0 && legacy.quantity == null && legacy.unitPrice == null &&
                            legacy.note == "۲ بطری")
                        check(repo.getShoppingItemById(rice.id) == rice)
                    }
                    android.database.sqlite.SQLiteDatabase.openDatabase(
                        targetContext.getDatabasePath("fintrack.db").path, null,
                        android.database.sqlite.SQLiteDatabase.OPEN_READONLY
                    ).use { database ->
                        database.rawQuery("PRAGMA user_version", null).use { check(it.moveToFirst() && it.getInt(0) >= 42) }
                        database.rawQuery("PRAGMA integrity_check", null).use { check(it.moveToFirst() && it.getString(0) == "ok") }
                    }
                    passed++
                }
                "fixedExpenseFilterIcon" -> {
                    stage = section
                    val label = "فیلتر دسته، منبع، شخص و برچسب"
                    val expense = "اینترنت خانه"
                    tap("هزینه ثابت")
                    await(expense)
                    check(nodes().none { it.matches(label) })
                    tap("عملیات هزینه‌های ثابت")
                    tap("فیلتر")
                    await("بازه قبلی")
                    val button = await(label) { it.contentDescription?.toString() == label }
                    check(button.text.isNullOrBlank())
                    capture("fixed-expense-filter-icon")
                    tap(label)
                    await("فیلترها ترکیبی اعمال می‌شوند")
                    capture("fixed-expense-filter-icon-sheet")
                    repeat(4) {
                        if (nodes().any { it.matches("ملت") }) return@repeat
                        scroll()
                    }
                    tap("ملت")
                    tap("ذخیره")
                    await("active filter") { node ->
                        node.matches(label) && generateSequence(node) { it.parent }.any {
                            it.stateDescription?.toString() == "۱ انتخاب شده"
                        }
                    }
                    await("expense hidden by source") { item ->
                        item.matches(label) && nodes().none { it.matches(expense) }
                    }
                    tap("عملیات هزینه‌های ثابت")
                    tap("فیلتر")
                    await(label)
                    check(nodes().none { it.matches("بازه قبلی") })
                    capture("fixed-expense-filter-icon-active")
                    passed++

                    tap(label)
                    tap("پاک کردن همه")
                    tap("ذخیره")
                    await(expense)
                    check(nodes().none { it.matches(label) })
                    passed++
                }
                "fixedDesign" -> {
                    stage = "fixedDesign"
                    tap("هزینه ثابت")
                    await("monthly commitment") { it.text?.startsWith("تعهد ماهانه") == true }
                    await("اینترنت خانه")
                    capture("023")
                    tap("ثبت‌شده")
                    check(nodes().none { it.matches("اینترنت خانه") })
                    tap("آینده")
                    tap(monthName())
                    tap("اینترنت خانه")
                    await("افزودن به تراکنش‌ها")
                    capture("fixed-detail")
                    tap("افزودن به تراکنش‌ها")
                    await("تأیید و ثبت")
                    uiAutomation.waitForIdle(300, 5000)
                    capture("101")
                    back()
                    await("افزودن به تراکنش‌ها")
                    val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.FixedExpenseRepository>()
                    kotlinx.coroutines.runBlocking { check(repo.getFixedExpensePostings(1L).isEmpty()) }
                    passed++
                    back()
                    tap("هزینه ثابت جدید")
                    await("تاریخ بعدی")
                    setField(await("fixed amount") { it.isEditable }, "۳۵۰۰۰۰", "350000")
                    enter("عنوان", "اینترنت پشتیبان")
                    tap("دسته‌بندی را انتخاب کنید")
                    tap("قبوض")
                    if (nodes().any { it.matches("تأیید انتخاب") }) tap("تأیید انتخاب")
                    tap("منبع مالی را انتخاب کنید")
                    tap("ملت")
                    if (nodes().any { it.matches("تأیید انتخاب") }) tap("تأیید انتخاب")
                    await("entered title") { it.hasValue("اینترنت پشتیبان") }
                    uiAutomation.waitForIdle(300, 5000)
                    capture("024")
                    if (nodes().none { it.matches(more) }) scroll()
                    tap(more)
                    if (nodes().none { it.matches("تاریخ پایان") }) scroll()
                    await("تاریخ پایان")
                    capture("fixed-more")
                    tap("ذخیره")
                    await("هزینه‌های ثابت")
                    if (nodes().none { it.matches("اینترنت پشتیبان") }) scroll()
                    tap("اینترنت پشتیبان")
                    tap("عملیات اینترنت پشتیبان")
                    await("حذف")
                    capture("record-actions-fixed")
                    tap("ویرایش")
                    await("saved amount") { it.hasValue("350000") }
                    kotlinx.coroutines.runBlocking {
                        val saved = repo.observeAllFixedExpenses().first().single { it.title == "اینترنت پشتیبان" }
                        check(saved.amount == 350000L && saved.sourceId == 1L && saved.categoryId == 9L)
                    }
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
                "debtDesign" -> {
                    stage = section
                    setField(await("tool search") { it.isEditable }, "بدهی")
                    tap("بدهی و طلب")
                    await("مریم احمدی")
                    capture("019")
                    tap("مریم احمدی")
                    await("مشاهده شخص")
                    capture("debt-detail")
                    tap("عملیات مریم احمدی")
                    await("حذف")
                    capture("record-actions-debt")
                    tap("ویرایش")
                    await("prefilled amount") { it.hasValue("4000000") }
                    back()
                    await("مشاهده شخص")
                    tap("پرداخت")
                    await("تسویه با مریم احمدی")
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val debts = koin.get<com.kazemieh.domain.repository.DebtRepository>()
                    val ledger = koin.get<com.kazemieh.domain.repository.TransactionRepository>()
                    val original = kotlinx.coroutines.runBlocking { checkNotNull(debts.getDebtById(1)) }
                    val startingBalance = kotlinx.coroutines.runBlocking { checkNotNull(ledger.getSourceById(1)).balance }
                    tap("بخشی")
                    enter("مبلغ پرداختی", "۴۰۰۰۰۰۰", "4000000")
                    await("مبلغ تسویهٔ بخشی باید بیشتر از صفر و کمتر از مانده باشد.")
                    enter("مبلغ پرداختی", "۱۰۰۰۰۰۰", "1000000")
                    tap("ثبت در تراکنش‌ها")
                    if (nodes().none { it.text?.contains("بدهی پس از پرداخت") == true }) scroll()
                    await("remaining debt") { it.text?.contains("بدهی پس از پرداخت") == true }
                    uiAutomation.waitForIdle(350, 5000)
                    capture("040")
                    tap("تأیید پرداخت")
                    await("مشاهده شخص")
                    kotlinx.coroutines.runBlocking {
                        val remaining = checkNotNull(debts.getDebtById(1))
                        check(!remaining.isSettled && remaining.amount == 3000000L)
                        check(ledger.getSourceById(1)?.balance == startingBalance - 1000000L)
                        val stale = ledger.settleDebtAtomically(1, true, 1, 8, "stale QA",
                            System.currentTimeMillis(), settlementAmount = 1000000L, expectedDebt = original)
                        check(stale == com.kazemieh.common.model.DebtSettlementResult.DebtChanged)
                    }
                    android.database.sqlite.SQLiteDatabase.openDatabase(
                        targetContext.getDatabasePath("fintrack.db").path, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY
                    ).use { database ->
                        database.rawQuery("SELECT amount, type FROM transactions WHERE relatedDebtId = 1 AND syncStatus != 2", null).use {
                            check(it.moveToFirst() && it.getLong(0) == 1000000L && it.getInt(1) == 2 && !it.moveToNext())
                        }
                    }
                    passed++
                    back()
                    tap("ثبت بدهی")
                    await("لطفاً شخص را انتخاب کنید")
                    setField(await("debt amount") { it.isEditable }, "۴۰۰۰۰۰۰", "4000000")
                    tap("لطفاً شخص را انتخاب کنید")
                    tap("مریم احمدی")
                    if (nodes().any { it.matches("تأیید انتخاب") }) tap("تأیید انتخاب")
                    tap("سررسید")
                    await("انتخاب تاریخ")
                    tap("۲۰")
                    confirmPickedDate()
                    enter("توضیحات", "قرض")
                    if (nodes().none { it.matches("منبع مالی را انتخاب کنید") }) scroll()
                    tap("منبع مالی را انتخاب کنید")
                    tap("ملت")
                    if (nodes().any { it.matches("تأیید انتخاب") }) tap("تأیید انتخاب")
                    uiAutomation.waitForIdle(350, 5000)
                    capture("020")
                    if (nodes().none { it.matches("نوع") }) {
                        check(await("debt form list") { it.isScrollable }.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))
                        SystemClock.sleep(750)
                    }
                    tap("نوع")
                    tap("طلب")
                    setField(await("debt amount") { it.isEditable }, "۵۰۰۰۰۰", "500000")
                    enter("توضیحات", "طلب آزمایشی")
                    capture("debt-credit-add")
                    tap("ذخیره")
                    await("بدهی و طلب")
                    tap("طلب‌ها")
                    await("طلب آزمایشی") { it.text?.contains("طلب آزمایشی") == true }
                    val credit = kotlinx.coroutines.runBlocking {
                        debts.observeAllDebts().first().single { it.debt.description == "طلب آزمایشی" }.debt
                    }
                    check(credit.type == com.kazemieh.common.model.DebtType.OWED_TO_ME && credit.amount == 500000L)
                    check(com.kazemieh.common.persiandatetime.domain.PersianDateTime.parse(checkNotNull(credit.dueDate)).day == 20)
                    tap("مریم احمدی")
                    tap("وصول")
                    tap("بخشی")
                    enter("مبلغ پرداختی", "۱۰۰۰۰۰", "100000")
                    tap("تأیید وصول")
                    await("مشاهده شخص")
                    kotlinx.coroutines.runBlocking {
                        val remaining = checkNotNull(debts.getDebtById(credit.id))
                        check(!remaining.isSettled && remaining.amount == 400000L)
                        check(ledger.getSourceById(1)?.balance == startingBalance - 1000000L)
                    }
                    tap("وصول")
                    tap("تأیید وصول")
                    await("مشاهده شخص")
                    kotlinx.coroutines.runBlocking { check(debts.getDebtById(credit.id)?.isSettled == true) }
                    passed++
                }
                "loanCalculatorDesign" -> {
                    stage = section
                    fun findTool(name: String) {
                        setField(await("tool search") { it.isEditable }, name)
                        tap(name)
                    }
                    fun calculatorInputs() {
                        enter("مبلغ وام", "۱۲۰۰۰۰۰۰", "12000000")
                        enter("تعداد کل اقساط", "۱۲", "12")
                        await("automatic installment") { it.hasValue("1000000") }
                        enter("مبلغ قسط", "۱۱۵۰۰۰۰", "1150000")
                        await("repayment total") {
                            it.matches("۱۳,۸۰۰,۰۰۰") || it.matches("13,800,000")
                        }
                        await("interest total") {
                            val text = it.text?.toString().orEmpty()
                            "۱,۸۰۰,۰۰۰" in text || "1,800,000" in text
                        }
                    }
                    findTool("محاسبه‌گر وام")
                    await("کل بازپرداخت • تومان")
                    calculatorInputs()
                    uiAutomation.waitForIdle(300, 5000)
                    capture("loan-calculator")
                    enter("مبلغ قسط", Long.MAX_VALUE.toString())
                    await("مبلغ بازپرداخت بیش از حد مجاز است.")
                    capture("loan-calculator-overflow")
                    back()
                    passed++
                    findTool("اقساط")
                    tap("وام جدید")
                    if (nodes().none { it.matches(more) }) scroll()
                    tap(more)
                    repeat(3) { if (nodes().none { it.matches("محاسبه‌گر وام") }) scroll() }
                    tap("محاسبه‌گر وام")
                    repeat(3) { if (nodes().none { it.matches("مبلغ وام") }) scroll() }
                    calculatorInputs()
                    if (nodes().none { it.matches("اعمال در فرم") }) scroll()
                    capture("loan-calculator-inline")
                    tap("اعمال در فرم")
                    repeat(5) {
                        if (nodes().none { it.hasValue("13800000") }) {
                            val list = await("loan form list") { it.isScrollable }
                            list.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
                            SystemClock.sleep(750)
                        }
                    }
                    await("applied loan total") { it.hasValue("13800000") }
                    await("applied installment count") { it.hasValue("12") }
                    passed++
                }
                "loanListMenu" -> {
                    stage = section
                    setField(await("tool search") { it.isEditable }, "اقساط")
                    tap("اقساط")
                    tap("وام خودرو")
                    await("برنامه اقساط")
                    tap("عملیات وام خودرو")
                    await("بستن")
                    await("ویرایش")
                    await("حذف")
                    back()
                    await("برنامه اقساط")
                    check(nodes().none { it.matches("حذف") })
                    passed++
                }
                "loanDesign" -> {
                    stage = section
                    setField(await("tool search") { it.isEditable }, "اقساط")
                    tap("اقساط")
                    await("وام خودرو")
                    capture("017")
                    tap("وام خودرو")
                    await("برنامه اقساط")
                    capture("039")
                    tap("پرداخت قسط ۵")
                    await("ثبت پرداخت")
                    uiAutomation.waitForIdle(300, 5000)
                    capture("102")
                    back()
                    await("برنامه اقساط")
                    val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.InstallmentRepository>()
                    kotlinx.coroutines.runBlocking { check(repo.getInstallmentById(1L)?.paidInstallments == 4) }
                    back()
                    tap("وام جدید")
                    await("تعداد کل اقساط")
                    val countBounds = Rect()
                    val countRow = Rect()
                    await("تعداد کل اقساط").getBoundsInScreen(countRow)
                    await("editable count") {
                        it.getBoundsInScreen(countBounds)
                        it.isEditable && countBounds.top <= countRow.centerY() && countBounds.bottom >= countRow.centerY()
                    }.getBoundsInScreen(countBounds)
                    tapAt(countBounds.exactCenterX(), countBounds.exactCenterY())
                    val dump = android.os.ParcelFileDescriptor.AutoCloseInputStream(
                        uiAutomation.executeShellCommand("dumpsys input_method")
                    ).bufferedReader().use { it.readText() }
                    check("mInputShown=true" in dump) { "The installment count keyboard did not open" }
                    capture("loan-keyboard")
                    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_8)
                    await("typed count") { it.hasValue("8") }
                    back()
                    tap("اولین قسط")
                    await("انتخاب تاریخ")
                    capture("loan-date")
                    tap("۲۰")
                    confirmPickedDate()
                    await("اولین قسط")
                    passed++
                    enter("عنوان قسط", "وام نمونه")
                    val amountNode = await("installment amount") { it.isEditable && !it.hasValue("وام نمونه") }
                    setField(amountNode, "۳۰۰۰۰۰۰", "3000000")
                    enter("تعداد کل اقساط", "8")
                    if (nodes().none { it.matches("منبع مالی را انتخاب کنید") }) scroll()
                    tap("منبع مالی را انتخاب کنید")
                    tap("ملت")
                    if (nodes().any { it.matches("تأیید انتخاب") }) tap("تأیید انتخاب")
                    if (nodes().none { it.matches("دسته‌بندی را انتخاب کنید") }) scroll()
                    tap("دسته‌بندی را انتخاب کنید")
                    tap("اجاره / وام")
                    if (nodes().any { it.matches("تأیید انتخاب") }) tap("تأیید انتخاب")
                    capture("018")
                    if (nodes().none { it.matches(more) }) scroll()
                    tap(more)
                    if (nodes().none { it.matches("اقساط پرداخت شده") }) scroll()
                    enter("اقساط پرداخت شده", "2")
                    capture("loan-more")
                    tap("ذخیره")
                    await("اقساط")
                    val saved = kotlinx.coroutines.runBlocking {
                        kotlinx.coroutines.withTimeout(7000) {
                            repo.observeInstallments().first { records -> records.any { it.installment.title == "وام نمونه" } }
                                .single { it.installment.title == "وام نمونه" }.installment
                        }
                    }
                    check(saved.totalInstallments == 8 && saved.paidInstallments == 2 && saved.installmentAmount == 3000000L &&
                        saved.totalAmount == 24000000L && saved.sourceId == 1L && saved.categoryId == 8L)
                    check(com.kazemieh.common.persiandatetime.domain.PersianDateTime.parse(saved.startDate).day == 20)
                    passed++
                }
                "schedule" -> {
                    stage = "039"
                    scroll()
                    tap("اقساط")
                    tap("وام مسکن")
                    val pay = "پرداخت قسط ۵"
                    await(pay)
                    capture(stage)
                    tap(pay)
                    await("ثبت پرداخت")
                    capture("039-review")
                    back()
                    await(pay)
                    back()
                    await("وام مسکن")
                    passed++
                }
                "checkDesign" -> {
                    stage = "check list"
                    fun reveal(label: String) {
                        repeat(4) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }
                    fun openChecks() {
                        setField(await("tool search") { it.isEditable }, "چک")
                        tap("چک‌ها")
                    }

                    openChecks()
                    await("چک اجاره")
                    capture("021")
                    val repository = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.CheckRepository>()
                    val legacy = kotlinx.coroutines.runBlocking { checkNotNull(repository.getCheckById(1)) }
                    check(legacy.serialNumber == null && legacy.reminderDaysBefore == 0)
                    android.database.sqlite.SQLiteDatabase.openDatabase(
                        targetContext.getDatabasePath("fintrack.db").path, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY
                    ).use { database ->
                        check(database.version >= 43)
                        database.rawQuery("PRAGMA integrity_check", null).use {
                            check(it.moveToFirst() && it.getString(0) == "ok")
                        }
                    }
                    passed++

                    stage = "check registration"
                    tap("چک جدید")
                    await("شماره چک")
                    setField(await("amount") { it.isEditable }, "۶۰۰۰۰۰۰", "6000000")
                    enter("شماره چک", "۰۲۴۵۱", "02451")
                    tap("گیرنده")
                    tap("مریم احمدی")
                    if (nodes().any { it.matches("تأیید انتخاب") }) tap("تأیید انتخاب")
                    tap("تاریخ وصول")
                    await("انتخاب تاریخ")
                    tap("۲۰")
                    confirmPickedDate()
                    reveal("منبع")
                    tap("منبع")
                    tap("ملت")
                    if (nodes().any { it.matches("تأیید انتخاب") }) tap("تأیید انتخاب")
                    reveal("یادآور")
                    tap("یادآور")
                    reveal("زمان یادآوری")
                    tap("زمان یادآوری")
                    reveal("یک روز قبل")
                    tap("یک روز قبل")
                    await("یک روز قبل")
                    capture("check-reminder")
                    repeat(3) {
                        nodes().firstOrNull { it.isScrollable }
                            ?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
                        SystemClock.sleep(550)
                    }
                    tap("یادآور")
                    capture("022")
                    tap("ذخیره")
                    await("چک‌ها")
                    val created = kotlinx.coroutines.runBlocking {
                        repository.observeAllChecks().first().single { it.serialNumber == "02451" }
                    }
                    check(created.amount == 6000000L && created.sourceId == 1L && !created.isIncoming &&
                        created.reminderEnabled && created.reminderDaysBefore == 1)
                    val reminderAt = created.dueDate - 86_400_000L
                    val notificationId = "check_${created.id}".hashCode()
                    check(com.kazemieh.domain.notification.resolveCheckReminder(
                        listOf(created), created.id, notificationId, reminderAt, reminderAt
                    ) == created)
                    check(com.kazemieh.domain.notification.resolveCheckReminder(
                        listOf(created), created.id, notificationId, created.dueDate, created.dueDate
                    ) == null)
                    passed++

                    stage = "check details and clearance"
                    tap("مریم احمدی")
                    val actionBounds = Rect()
                    await("تغییر وضعیت").getBoundsInScreen(actionBounds)
                    val display = checkNotNull(uiAutomation.takeScreenshot())
                    try {
                        check(actionBounds.bottom <= display.height - 48) {
                            "Check details action overlaps the navigation bar: $actionBounds"
                        }
                    } finally {
                        display.recycle()
                    }
                    capture("check-detail")
                    tap("عملیات مریم احمدی")
                    await("حذف")
                    capture("record-actions-check")
                    tap("ویرایش")
                    await("prefilled check number") { it.hasValue("02451") }
                    back()
                    tap("تغییر وضعیت")
                    tap("وصول")
                    reveal("ثبت پرداخت در تراکنش‌ها")
                    tap("ثبت پرداخت در تراکنش‌ها")
                    capture("078")
                    back()
                    await("تغییر وضعیت")
                    kotlinx.coroutines.runBlocking { check(repository.getCheckById(created.id) == created.copy(personName = null)) }
                    tap("تغییر وضعیت")
                    tap("وصول")
                    tap("تأیید وصول")
                    await("تغییر وضعیت")
                    kotlinx.coroutines.runBlocking {
                        val cleared = checkNotNull(repository.getCheckById(created.id))
                        check(cleared.status == com.kazemieh.common.model.CheckStatus.PASSED && cleared.serialNumber == "02451")
                        check(com.kazemieh.domain.notification.resolveCheckReminder(
                            listOf(cleared), cleared.id, notificationId, reminderAt, reminderAt
                        ) == null)
                    }
                    back()
                    tap("وصول‌شده")
                    await("مریم احمدی")
                    passed++
                }
                "status" -> {
                    stage = "078"
                    setField(await("tool search") { it.isEditable }, "چک")
                    tap("چک‌ها")
                    tap("مریم احمدی")
                    tap("تغییر وضعیت")
                    tap("وصول")
                    tap("ثبت پرداخت در تراکنش‌ها")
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
                    tap("آینده")
                    tap(monthName())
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
                    tap("عملیات لیست خرید")
                    tap("مرتب‌سازی")
                    tap("اولویت")
                    passed++
                    back()
                    scroll()

                    stage = "017"
                    tap("اقساط")
                    await("وام جدید")
                    capture(stage)
                    tap("عملیات اقساط")
                    tap("فیلتر")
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
                    tap("عملیات بدهی و طلب")
                    tap("فیلتر")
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
                    tap("عملیات چک‌ها")
                    tap("فیلتر")
                    tap("نمایش بر اساس وضعیت")
                    await("ابطال شده")
                    passed++
                }
                "collections" -> {
                    stage = "035"
                    tapAt(150f, 974f)
                    await("یادداشت قفل‌شده")
                    check(nodes().none { it.matches("PRIVATE_NOTE") || it.matches("PRIVATE_TEXT") })
                    capture(stage)
                    tap("عملیات یادداشت‌ها")
                    tap("مرتب‌سازی")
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
                    await("ویرایش دارایی")
                    capture(stage)
                    tap("نمودار سود و زیان طلای ۱۸ عیار")
                    await("سود / زیان بر اساس قیمت خرید")
                    capture("087-chart")
                    passed++
                }
                "portsPhone" -> {
                    stage = "international phone keypad"
                    setField(await("tool search") { it.isEditable }, "اشخاص")
                    tap("اشخاص")
                    tap("شخص جدید")
                    tap("تلفن")
                    await("رقم ۱")
                    tap("+")
                    for (digit in "98912") tap("رقم " + "۰۱۲۳۴۵۶۷۸۹"[digit.digitToInt()])
                    tap("تایید")
                    await("+۹۸۹۱۲")
                    passed++
                }
                "portsForms", "portsNumbers" -> {
                    fun openTool(search: String, label: String) {
                        setField(await("tool search") { it.isEditable }, search)
                        tap(label)
                    }
                    fun reveal(label: String) {
                        repeat(4) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }
                    fun assertNoSystemKeyboard() {
                        val ime = android.os.ParcelFileDescriptor.AutoCloseInputStream(
                            uiAutomation.executeShellCommand("dumpsys input_method")
                        ).bufferedReader().use { it.readText() }
                        check("mInputShown=true" !in ime) { "System keyboard opened" }
                    }
                    fun keypad(digits: String, key: String? = null, amount: Boolean = true) {
                        val digit = await("custom keypad") { it.contentDescription?.startsWith("رقم ") == true }
                        check(digit.isVisibleToUser)
                        assertNoSystemKeyboard()
                        if (amount) {
                            await("ماشین‌حساب")
                            amountFooterBottom()
                        } else check(nodes().none { it.matches("ماشین‌حساب") })
                        if (key != null) capture(key)
                        if (nodes().any { it.isEnabled && it.matches("پاک‌کردن") }) tap("پاک‌کردن")
                        for (char in digits) {
                            tap(if (char == '.') "٫" else "رقم " + "۰۱۲۳۴۵۶۷۸۹"[char.digitToInt()])
                        }
                        tap(if (amount) "تمام" else "تایید")
                        assertNoSystemKeyboard()
                    }
                    if (section == "portsForms") {
                        stage = "fixed expense form validation"
                        openTool("هزینه ثابت", "هزینه ثابت")
                        tap("هزینه ثابت جدید")
                        tap("ذخیره")
                        await("visible validation") {
                            it.text?.contains("این موارد را تکمیل کنید") == true &&
                                it.text?.contains("عنوان") == true && it.text?.contains("مبلغ") == true
                        }
                        capture("forms-validation")
                        enter("عنوان", "هزینه آزمایشی")
                        val amount = Rect()
                        await("amount opener") { it.contentDescription?.startsWith("مبلغ به") == true }.getBoundsInScreen(amount)
                        tapAt(amount.exactCenterX(), amount.exactCenterY())
                        keypad("125000", "forms-keypad")
                        stage = "direct selection and details anchor"
                        reveal("منبع")
                        tap("منبع")
                        tap("ملت")
                        await("هزینه ثابت جدید")
                        check(nodes().none { it.matches("تأیید انتخاب") })
                        reveal("دسته")
                        tap("دسته")
                        tap("قبوض")
                        await("هزینه ثابت جدید")
                        check(nodes().none { it.matches("تأیید انتخاب") })
                        reveal(more)
                        val before = Rect()
                        await(more).getBoundsInScreen(before)
                        tap(more)
                        val after = Rect()
                        await(more).getBoundsInScreen(after)
                        check(kotlin.math.abs(before.top - after.top) <= 4) { "Details jumped from ${before.top} to ${after.top}" }
                        capture("forms-details")
                        tap("ذخیره")
                        await("هزینه ثابت جدید")
                        back()
                        stage = "management menu"
                        openTool("منابع", "منابع مالی")
                        await("ملت")
                        check(nodes().none { it.matches("ویرایش و مرتب‌سازی") })
                        tap("عملیات منابع")
                        await("بستن")
                        await("جابه‌جایی")
                        check(nodes().none { it.matches("ویرایش و مرتب‌سازی") })
                        capture("forms-management")
                        passed++
                    } else {
                        stage = "converter numeric sheet"
                        openTool("مبدل ارز", "مبدل ارز")
                        await("از دلار آمریکا")
                        tap("مبلغ")
                        keypad("250.5", "forms-converter")
                        await("۲۵,۰۵۰,۰۰۰")
                        tap("مبلغ")
                        tap("ماشین‌حساب")
                        await("C")
                        assertNoSystemKeyboard()
                        tap("C")
                        tap("۲")
                        tap("+")
                        tap("۳")
                        tap("OK")
                        await("رقم ۱")
                        tap("تمام")
                        await("۵۰۰,۰۰۰")
                        back()
                        stage = "installment numeric sheet"
                        openTool("اقساط", "اقساط")
                        tap("وام جدید")
                        reveal("تعداد کل اقساط")
                        tap("تعداد کل اقساط")
                        keypad("12", "forms-installment", amount = false)
                        await("۱۲")
                        passed++
                    }
                }
                "marketDesign" -> {
                    stage = "market list"
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val cache = koin.get<com.kazemieh.data_contract.datasource.AssetLocalDataSource>()
                    kotlinx.coroutines.runBlocking {
                        check(cache.getCachedRates().none { it.code == "btc" })
                        val now = kotlin.time.Clock.System.now()
                        cache.cacheRates(listOf(com.kazemieh.common.model.AssetRate(
                            com.kazemieh.common.model.AssetType.CRYPTO, "btc", "بیت‌کوین", 9_000_000_000L, now
                        )))
                    }
                    setField(await("tool search") { it.isEditable }, "نرخ ارز")
                    tap("نرخ ارز")
                    await("دلار آمریکا")
                    await("یورو")
                    await("بدون تغییر")
                    await("cached market change") { it.text?.startsWith("رشد") == true }
                    capture("057")
                    tap("طلا")
                    await("طلای ۱۸ عیار")
                    check(nodes().none { it.matches("دلار آمریکا") })
                    capture("market-gold")
                    tap("رمزارز")
                    await("بیت‌کوین")
                    capture("market-crypto")
                    tap("ارز")
                    setField(await("market search field") { it.isEditable }, "EUR")
                    await("یورو")
                    check(nodes().none { it.matches("دلار آمریکا") })
                    setField(await("market search field") { it.isEditable }, "نرخ ناموجود")
                    await("نرخی در این گروه پیدا نشد.")
                    setField(await("market search field") { it.isEditable }, "")
                    await("دلار آمریکا")
                    passed++

                    stage = "market details and add asset"
                    tap("دلار آمریکا")
                    await("نمودار نرخ دلار آمریکا")
                    capture("market-detail")
                    tap("روز")
                    await("بالاترین نرخ")
                    back()
                    await("نرخ بازار")
                    tap("دلار آمریکا")
                    tap("افزودن دارایی")
                    await("ثبت دارایی")
                    await("dollar quote prefilled") { it.hasValue("100000") }
                    enter("مقدار / تعداد", "۲٫۵", "2.5")
                    tap("ثبت دارایی")
                    await("نرخ بازار")
                    val repository = koin.get<com.kazemieh.domain.repository.AssetRepository>()
                    kotlinx.coroutines.runBlocking {
                        val asset = repository.observeAssets().first().single { it.marketCode == "usd" }
                        check(asset.type == com.kazemieh.common.model.AssetType.FX && asset.quantity == 2.5 &&
                            asset.purchasePrice == 100_000L && asset.totalPurchaseValue == 250_000L)
                    }
                    passed++

                    stage = "market converter"
                    tap("تبدیل ارز")
                    await("از دلار آمریکا")
                    val valueField = await("converter amount") { it.isEditable }
                    val bounds = Rect()
                    valueField.getBoundsInScreen(bounds)
                    tapAt(bounds.exactCenterX(), bounds.exactCenterY())
                    val ime = android.os.ParcelFileDescriptor.AutoCloseInputStream(
                        uiAutomation.executeShellCommand("dumpsys input_method")
                    ).bufferedReader().use { it.readText() }
                    check("mInputShown=true" in ime) { "Converter numeric keyboard did not open" }
                    setField(await("converter amount") { it.isEditable }, "۲۵۰", "250")
                    back()
                    await("۲۵,۰۰۰,۰۰۰")
                    capture("058")
                    tap("جابه‌جایی ارزها")
                    await("از تومان")
                    await("۰.۰۰۲۵")
                    tap("از تومان")
                    await("ارز مبدأ")
                    setField(await("picker search") { it.isEditable }, "EUR")
                    tap("یورو")
                    await("از یورو")
                    tap("افزودن به منتخب‌ها")
                    await("حذف از منتخب‌ها")
                    tap("حذف از منتخب‌ها")
                    await("افزودن به منتخب‌ها")
                    passed++
                }
                "converterDesign", "converterRestore" -> {
                    stage = "converter open"
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val repository = koin.get<com.kazemieh.domain.repository.AssetRepository>()
                    val fixtureRates = object : com.kazemieh.domain.repository.AssetRepository by repository {
                        override suspend fun syncRates() = repository.observeRates().first()
                    }
                    koin.declare<com.kazemieh.domain.repository.AssetRepository>(fixtureRates)
                    fun openConverter() {
                        setField(await("tool search") { it.isEditable }, "مبدل ارز")
                        tap("مبدل ارز")
                        await("از دلار آمریکا")
                    }
                    fun reveal(label: String) {
                        repeat(4) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }
                    fun chooseCurrency(side: String, code: String, name: String) {
                        tap(side)
                        await(side)
                        setField(await("currency search") { it.isEditable }, code)
                        tap(name)
                    }
                    openConverter()
                    if (section == "converterRestore") {
                        stage = "saved pair after process restart"
                        reveal("یورو به پوند")
                        tap("یورو به پوند")
                        await("از یورو")
                        await("به پوند")
                        check(nodes().none { it.matches("یورو به دلار آمریکا") })
                        passed++
                    } else {
                        stage = "converter amount"
                        enterSheetAmount("مبلغ", "250.5")
                        await("۲۵,۰۵۰,۰۰۰")
                        enterSheetAmount("مبلغ", "250")
                        await("۲۵,۰۰۰,۰۰۰")
                        await("حذف از منتخب‌ها")
                        capture("058")
                        passed++

                        stage = "converter add a pair"
                        tap("گزینه‌های تبدیل ارز")
                        tap("افزودن جفت ارزی")
                        await("این جفت قبلاً به منتخب‌ها افزوده شده است.")
                        chooseCurrency("ارز مبدأ", "EUR", "یورو")
                        chooseCurrency("ارز مقصد", "EUR", "یورو")
                        await("ارز مبدأ و مقصد باید متفاوت باشند.")
                        tap("ارز مقصد")
                        await("ارز مقصد")
                        capture("converter-picker")
                        setField(await("currency search") { it.isEditable }, "USD")
                        tap("دلار آمریکا")
                        capture("converter-pair-add")
                        tap("افزودن به منتخب‌ها")
                        await("از دلار آمریکا")
                        reveal("یورو به دلار آمریکا")
                        tap("یورو به دلار آمریکا")
                        await("از یورو")
                        await("به دلار آمریکا")
                        await("۲۹۰")
                        passed++

                        stage = "converter edit a saved pair"
                        reveal("یورو به دلار آمریکا")
                        var row = await("یورو به دلار آمریکا")
                        while (!row.isLongClickable) row = checkNotNull(row.parent)
                        check(row.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK))
                        tap("ویرایش جفت ارزی")
                        chooseCurrency("ارز مقصد", "GBP", "پوند")
                        tap("ذخیره")
                        reveal("یورو به پوند")
                        tap("یورو به پوند")
                        await("از یورو")
                        await("به پوند")
                        check(nodes().none { it.matches("یورو به دلار آمریکا") })
                        passed++
                    }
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
                "financeTransfer" -> {
                    val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.TransactionRepository>()
                    for (fee in listOf(0L, 350L)) {
                        stage = "$section $fee"
                        val before = ledgerSnapshot()
                        tap("افزودن تراکنش")
                        await("تمام")
                        tap("۲")
                        tap("۰۰۰")
                        tap("تمام")
                        tap("انتقال")
                        tap("به")
                        tap("سامان")
                        if (fee > 0) {
                            tap("کارمزد")
                            for (digit in listOf("۳", "۵", "۰")) tap("رقم $digit")
                            tap("تمام")
                        }
                        if (fee == 0L) capture("finance-072-plain") else capture("finance-072-fee")
                        confirmTwice("ذخیره تراکنش")
                        waitForLedger(before.copy(source = before.source - 2000 - fee,
                            destination = before.destination + 2000, transactions = before.transactions + 1))
                        val recorded = kotlinx.coroutines.runBlocking { repo.getAllTransactions().maxBy { it.id } }
                        check(recorded.type == TransactionType.TRANSFER && recorded.amount == 2000L &&
                            recorded.amountTransfer == fee && recorded.sourceId == 1L && recorded.sourceEndId == 2L)
                        reportFinancial("072", before, "fee=$fee")
                        await("افزودن تراکنش")
                        passed++
                    }
                }
                "financeDelete" -> {
                    stage = section
                    val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.TransactionRepository>()
                    val purchase = "خرید سوپرمارکت"
                    val record = kotlinx.coroutines.runBlocking { repo.getAllTransactions().single { it.description == purchase } }
                    val before = ledgerSnapshot()
                    tap("تراکنش‌ها")
                    if (nodes().none { it.matches(purchase) }) scroll()
                    tap(purchase)
                    tap("عملیات رسید تراکنش")
                    tap("حذف تراکنش")
                    await("حذف این تراکنش؟")
                    capture("finance-076")
                    confirmTwice("حذف تراکنش")
                    waitForLedger(before.copy(source = before.source + record.amount, transactions = before.transactions - 1))
                    kotlinx.coroutines.runBlocking { com.kazemieh.domain.usecase.DeleteTransactionUseCase(repo)(record) }
                    check(ledgerSnapshot() == before.copy(source = before.source + record.amount, transactions = before.transactions - 1))
                    check(kotlinx.coroutines.runBlocking {
                        repo.getAllTransactions().none { it.id == record.id && it.syncStatus != SyncStatus.DELETED }
                    })
                    reportFinancial("076", before, "removed=${record.id}, replay=unchanged")
                    passed++
                }
                "financeCurrency" -> {
                    stage = section
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val repo = koin.get<com.kazemieh.domain.repository.TransactionRepository>()
                    val before = ledgerSnapshot()
                    val rows = kotlinx.coroutines.runBlocking { repo.getAllTransactions().associateBy { it.id } }
                    tap("تنظیمات")
                    tap("واحد پول")
                    setField(await("currency search") { it.isEditable }, "IRR")
                    tap("IRR")
                    await("هر تومان")
                    capture("finance-099")
                    tap("تایید تبدیل")
                    confirmTwice("تایید و اعمال تبدیل")
                    waitForLedger(before.copy(source = before.source * 10, destination = before.destination * 10))
                    kotlinx.coroutines.runBlocking {
                        val after = repo.getAllTransactions().associateBy { it.id }
                        check(after.keys == rows.keys && rows.all { (id, old) ->
                            val converted = checkNotNull(after[id])
                            converted.amount == old.amount * 10 && converted.amountTransfer == old.amountTransfer * 10 &&
                                converted.currencyCode == "IRR"
                        })
                        check((1L..2L).all { repo.getSourceById(it)?.currencyCode == "IRR" })
                    }
                    reportFinancial("099", before, "IRT→IRR")
                    passed++
                }
                "financeBudget" -> {
                    stage = section
                    val repo = org.koin.java.KoinJavaComponent.getKoin().get<com.kazemieh.domain.repository.BudgetRepository>()
                    fun budgets() = kotlinx.coroutines.runBlocking {
                        repo.observeBudgetsWithProgress(0, Long.MAX_VALUE).first().map { it.budget }
                    }
                    val before = ledgerSnapshot()
                    val originals = budgets()
                    check(originals.size == 3)
                    tap("بودجه‌ها")
                    tap("کپی از ماه قبل")
                    await("کپی ۳ بودجه")
                    capture("finance-100")
                    confirmTwice("کپی ۳ بودجه")
                    await("خوراک")
                    SystemClock.sleep(600)
                    val all = budgets()
                    val copies = all.filter { candidate -> originals.none { it.id == candidate.id } }
                    check(all.size == 6 && copies.size == 3 && all.containsAll(originals))
                    check(copies.associate { it.categoryId to it.amount } == originals.associate { it.categoryId to it.amount })
                    val current = checkNotNull(DateFilterHelper.getRange(DateFilterType.THIS_MONTH))
                    check(copies.all { it.startAt in current.start..current.end })
                    check(nodes().none { it.matches("کپی از ماه قبل") })
                    check(ledgerSnapshot() == before)
                    reportFinancial("100", before, "budgets=${originals.size}→${all.size}")
                    passed++
                }
                "financeFixed" -> {
                    stage = section
                    val repo = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.FixedExpenseRepository>()
                    val before = ledgerSnapshot()
                    val item = kotlinx.coroutines.runBlocking { checkNotNull(repo.getFixedExpenseById(1)) }
                    check(kotlinx.coroutines.runBlocking { repo.getFixedExpensePostings(1).isEmpty() })
                    tap("هزینه ثابت")
                    tap("اینترنت خانه")
                    tap("افزودن به تراکنش‌ها")
                    await("تأیید و ثبت")
                    capture("finance-101")
                    confirmTwice("تأیید و ثبت")
                    waitForLedger(before.copy(source = before.source - item.amount, transactions = before.transactions + 1))
                    kotlinx.coroutines.runBlocking {
                        val posted = repo.getFixedExpensePostings(1).single()
                        check(!posted.isRepeat && posted.periodDueDate == item.nextDueDate)
                        check(checkNotNull(repo.getFixedExpenseById(1)).nextDueDate > item.nextDueDate)
                    }
                    reportFinancial("101", before, "postings=0→1")
                    passed++
                }
                "financeInstallment" -> {
                    stage = section
                    val koin = org.koin.java.KoinJavaComponent.getKoin()
                    val repo = koin.get<com.kazemieh.domain.repository.InstallmentRepository>()
                    val before = ledgerSnapshot()
                    val plan = kotlinx.coroutines.runBlocking { checkNotNull(repo.getInstallmentById(1)) }
                    check(plan.paidInstallments == 4)
                    setField(await("tool search") { it.isEditable }, "اقساط")
                    tap("اقساط")
                    tap("وام خودرو")
                    tap("پرداخت قسط ۵")
                    await("ثبت پرداخت")
                    capture("finance-102")
                    confirmTwice("ثبت پرداخت")
                    waitForLedger(before.copy(source = before.source - plan.installmentAmount,
                        transactions = before.transactions + 1))
                    val paid = kotlinx.coroutines.runBlocking { checkNotNull(repo.getInstallmentById(1)) }
                    check(paid.paidInstallments == 5 && paid.nextDueDate > plan.nextDueDate)
                    val replayViewModel = koin.get<InstallmentViewModel>()
                    runOnMainSync { replayViewModel.onIntent(InstallmentIntent.Init) }
                    kotlinx.coroutines.runBlocking {
                        kotlinx.coroutines.withTimeout(5000) {
                            replayViewModel.state.first { state ->
                                (state.upcomingMonth + state.overdue).any {
                                    it.isPayable && it.installmentWithRelations.installment == paid
                                }
                            }
                        }
                    }
                    runOnMainSync {
                        replayViewModel.onIntent(InstallmentIntent.MarkAsPaid(plan, "QA replay", "", ""))
                    }
                    waitForLedger(before.copy(source = before.source - plan.installmentAmount,
                        transactions = before.transactions + 1))
                    check(kotlinx.coroutines.runBlocking { repo.getInstallmentById(1) } == paid)
                    reportFinancial("102", before, "paid=${plan.paidInstallments}→${paid.paidInstallments}, replay=unchanged")
                    passed++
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
                "assetDesign" -> {
                    stage = "asset list"
                    fun reveal(label: String) {
                        repeat(5) {
                            if (nodes().any { it.matches(label) }) return
                            scroll()
                        }
                        await(label)
                    }
                    fun checkAssetIme(label: String) {
                        val ime = android.os.ParcelFileDescriptor.AutoCloseInputStream(
                            uiAutomation.executeShellCommand("dumpsys input_method")
                        ).bufferedReader().use { it.readText() }
                        check("mInputShown=true" in ime) { "Numeric keyboard did not open for $label" }
                    }
                    fun openNumber(label: String, tapValue: Boolean) {
                        fun field(focused: Boolean = false): AccessibilityNodeInfo {
                            val title = Rect()
                            await(label).getBoundsInScreen(title)
                            return await("editable $label") {
                                val bounds = Rect()
                                it.getBoundsInScreen(bounds)
                                it.isEditable && (!focused || it.isFocused) &&
                                    title.centerY() in bounds.top..bounds.bottom
                            }
                        }
                        if (tapValue) {
                            val bounds = Rect()
                            field().getBoundsInScreen(bounds)
                            tapAt(bounds.exactCenterX(), bounds.exactCenterY())
                        } else tap(label)
                        field(focused = true)
                        checkAssetIme(label)
                    }
                    setField(await("tool search") { it.isEditable }, "دارایی")
                    tap("دارایی‌ها")
                    await("طلای ۱۸ عیار")
                    await("دلار آمریکا")
                    capture("013")
                    tap("طلا")
                    check(nodes().none { it.matches("دلار آمریکا") })
                    tap("همه")
                    tap("طلای ۱۸ عیار")
                    await("ارزش امروز")
                    await("ویرایش دارایی")
                    capture("087")
                    tap("نمودار سود و زیان طلای ۱۸ عیار")
                    await("سود / زیان بر اساس قیمت خرید")
                    capture("087-chart")
                    back()
                    val repository = org.koin.java.KoinJavaComponent.getKoin()
                        .get<com.kazemieh.domain.repository.AssetRepository>()
                    val legacy = kotlinx.coroutines.runBlocking { repository.observeAssets().first().single { it.id == 1L } }
                    check(legacy.purchaseDate == null && legacy.purchaseSourceId == null)
                    android.database.sqlite.SQLiteDatabase.openDatabase(
                        targetContext.getDatabasePath("fintrack.db").path, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY
                    ).use { database ->
                        check(database.version >= 44)
                        database.rawQuery("PRAGMA integrity_check", null).use {
                            check(it.moveToFirst() && it.getString(0) == "ok")
                        }
                    }
                    passed++

                    stage = "asset numeric input"
                    tap("دارایی جدید")
                    tap("نوع")
                    tap("طلا")
                    tap("طلای آزمایشی")
                    openNumber("مقدار / تعداد", tapValue = true)
                    capture("asset-keyboard-quantity")
                    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_2)
                    await("number from keyboard") { it.hasValue("2") }
                    enter("مقدار / تعداد", "۲٫۵", "2.5")
                    back()
                    openNumber("قیمت هر گرم", tapValue = false)
                    capture("asset-keyboard-price")
                    enter("قیمت هر گرم", "۸۰۰۰۰۰۰", "8000000")
                    back()
                    val summary = Rect()
                    await("purchase summary") { it.text?.startsWith("ارزش خرید") == true }.getBoundsInScreen(summary)
                    tapAt(summary.exactCenterX(), summary.exactCenterY())
                    await("price focused from summary") { it.hasValue("8000000") && it.isFocused }
                    checkAssetIme("ارزش خرید")
                    back()
                    await("ثبت دارایی")
                    passed++

                    stage = "asset registration"
                    reveal("منبع پرداخت")
                    tap("منبع پرداخت")
                    tap("ملت")
                    if (nodes().any { it.matches("تأیید انتخاب") }) tap("تأیید انتخاب")
                    reveal("تاریخ خرید")
                    tap("تاریخ خرید")
                    await("انتخاب تاریخ")
                    tap("۲۰")
                    confirmPickedDate()
                    uiAutomation.waitForIdle(300, 5000)
                    capture("014")
                    tap("ثبت دارایی")
                    await("دارایی جدید")
                    val saved = kotlinx.coroutines.runBlocking {
                        repository.observeAssets().first().single { it.name == "طلای آزمایشی" }
                    }
                    check(saved.quantity == 2.5 && saved.purchasePrice == 8_000_000L && saved.totalPurchaseValue == 20_000_000L)
                    check(saved.purchaseSourceId == 1L)
                    val date = checkNotNull(saved.purchaseDate)
                    val actual = kotlinx.datetime.Instant.fromEpochMilliseconds(date)
                        .toPersianDateTime(kotlinx.datetime.TimeZone.currentSystemDefault())
                    check(actual.day == 20)
                    tap("طلای آزمایشی")
                    tap("ویرایش دارایی")
                    await("quantity in edit") { it.hasValue("2.5") }
                    await("price in edit") { it.hasValue("8000000") }
                    reveal("ملت")
                    reveal(more)
                    tap(more)
                    reveal("توضیحات")
                    enter("توضیحات", "یادداشت آزمایشی")
                    tap("ذخیره")
                    await("دارایی جدید")
                    kotlinx.coroutines.runBlocking {
                        val updated = repository.observeAssets().first().single { it.id == saved.id }
                        check(updated.purchaseDate == date && updated.purchaseSourceId == 1L && updated.description == "یادداشت آزمایشی")
                    }
                    passed++
                }
                "asset" -> {
                    stage = "014"
                    scroll()
                    tap("دارایی‌ها")
                    tapAt(390f, 1550f)
                    await("ثبت به عنوان تراکنش")
                    capture(stage)
                    tap(more)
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
                    confirmPickedDate()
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
