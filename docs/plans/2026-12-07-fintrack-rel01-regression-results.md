# REL-01 — ممیزی، رفع رگرسیون‌های پایداری داده، مسیرهای مالی، مهاجرت و آزمون زنده روی اندروید

۷ دسامبر ۲۰۲۶؛ مبنای کد `db5242be` (همراه با اصلاحات `REL-01` پیش از کامیت نهایی)، `DirectDebug`، امولاتور `FinTrack_QA_API31` (`emulator-5554` / API 31)، زبان فارسی (RTL)، تم `GLASS_DARK`. APK آزموده‌شده: `app/build/outputs/apk/direct/debug/app-direct-debug.apk` با SHA-256 `56C63C79169418EA6BF9DF937EF2AE62BA69164157C0A29B3145B57A11FC6806`.

> طبق دستور صریح کاربر («فقط روی اندروید کار کن و نسخه‌های دیگر اولویتم نیست الان»)، تمرکز این بسته روی لایه‌های مشترک KMP و اجرای زنده روی اندروید بود.

---

## ۱. ایرادهای ریشه‌ای یافته‌شده و اصلاحات انجام‌شده

### ۱.۱. محافظت از یکپارچگی SQLite، کلیدهای خارجی و مهاجرت
- **حذف `INSERT OR REPLACE` مخرب روی جدول‌های دارای `ON DELETE CASCADE` یا کلید خارجی:**
  - در `Category.sq`، `Source.sq`، `Tag.sq`، `Person.sq`، `Transaction.sq`، `Debt.sq`، `Installment.sq`، `Asset.sq`، `Shopping.sq`، `Note.sq` و پیاده‌سازی‌های `*LocalDataSourceImpl.kt`، عملیات upsert به‌صورت **بررسی وجود رکورد + `update*` یا `insert*` درون تراکنش** بازنویسی شدند تا با بازیابی/همگام‌سازی رکوردهای قدیمی، پیوندهای `transactions` / `transaction_tag` / `transaction_person` / `budget` / `asset_history` / `installment_payment` به‌طور آبشاری حذف نشوند.
- **بازگرداندن شناسهٔ صحیح درج (`last_insert_rowid()`) داخل یک تراکنش واحد:**
  - در [`AssetLocalDataSourceImpl.addAsset`](method://com.kazemieh.database.datasource.AssetLocalDataSourceImpl#addAsset)، [`SmsDraftLocalDataSourceImpl.insertSmsDraft`](method://com.kazemieh.database.datasource.SmsDraftLocalDataSourceImpl#insertSmsDraft)، [`InstallmentLocalDataSourceImpl.insertInstallment`](method://com.kazemieh.database.datasource.InstallmentLocalDataSourceImpl#insertInstallment) و درج‌های [`TransactionLocalDataSourceImpl`](class://com.kazemieh.database.datasource.TransactionLocalDataSourceImpl) (`addCategory`، `addSource`، `addTag`، `addPerson`)، دستور `INSERT` و `last_insert_rowid()` زیر `db.transactionWithResult` یکپارچه شدند.
- **اصلاح حذف فیزیکی آیتم خرید و محافظت از حذف/ویرایش تکراری:**
  - در [`ShoppingLocalDataSourceImpl.physicallyDeleteShoppingItem`](method://com.kazemieh.database.datasource.ShoppingLocalDataSourceImpl#physicallyDeleteShoppingItem) به‌جای soft-delete اشتباه، فراخوانی مستقیم `queries.physicallyDeleteShoppingItem(id)` برقرار شد.
  - در [`TransactionLocalDataSourceImpl`](class://com.kazemieh.database.datasource.TransactionLocalDataSourceImpl)، محافظت اتمی در برابر **حذفِ دوباره** (عدم بازگشت مجدد مانده روی تراکنش `syncStatus = 2`) و جلوگیری از اعمال تأثیر مانده روی ویرایش تراکنشِ ازپیش‌حذف‌شده اضافه گردید.

### ۱.۲. جلوگیری از دوبار‌لمس، شکست میانی و باطل‌سازی داده در پشتیبان/همگام‌سازی
- **محافظ `hasAnyData()` در بازیابی و همگام‌سازی دلتا:**
  - افزودن [`BackupData.hasAnyData`](method://com.kazemieh.domain.repository.BackupData#hasAnyData) در [BackupRepository.kt](../../core/domain/src/commonMain/kotlin/com/kazemieh/domain/repository/BackupRepository.kt) و اعمال آن در [`SyncRepositoryImpl`](class://com.kazemieh.data.repository.SyncRepositoryImpl) و [`ServerSyncManager`](class://com.kazemieh.sync.ServerSyncManager) تا همگام‌سازی خالی/بی‌تغییر داده‌های کاربر را پاک یا بازنویسی نکند.
- **پایداری ViewModelها در برابر دوبار لمس و پاک‌سازی فایل عکس در شکست میانی:**
  - افزودن محافظت در برابر ارسال هم‌زمان / دوبار لمس و پاک‌سازی عکس ذخیره‌شده هنگام شکست ثبت تراکنش در [`AddTransactionViewModel`](class://com.kazemieh.transaction.ui.add.AddTransactionViewModel).
  - محافظت عملیات هم‌زمان و حالت شکست میانی در [`BackupExportViewModel`](class://com.kazemieh.backup_export.ui.BackupExportViewModel) و [`SyncViewModel`](class://com.kazemieh.sync.ui.SyncViewModel).
  - در [`AssetViewModel`](class://com.kazemieh.asset.ui.AssetViewModel): اصلاح ترتیب آرگومان‌های جابه‌جاشدهٔ `tags`/`persons` هنگام ثبت تراکنش دارایی، افزودن `isSubmittingAsset` در برابر دوبار لمس، و پشتیبانی از بازگردانی ماندهٔ تراکنش مرتبط در [`deleteAsset`](method://com.kazemieh.asset.ui.AssetViewModel#deleteAsset) (`deleteTransaction = true`).

### ۱.۳. رفع باگ کشف‌شده حین QA زنده: کسر دو برابری انتقال بدون کارمزد
- **علت ریشه‌ای:** در [`AddTransactionViewModel.submitTransaction`](method://com.kazemieh.transaction.ui.add.AddTransactionViewModel#submitTransaction)، هنگام ثبت انتقال (`TransactionType.TRANSFER`) وقتی کاربر کارمزد جداگانه وارد نمی‌کرد، مقدار `amountTransferValue` اشتباهاً برابر `amountValue` قرار می‌گرفت؛ در حالی‌که [`balanceImpact`](method://com.kazemieh.database.datasource.TransactionLocalDataSourceImpl#balanceImpact) فیلد `amountTransfer` را به‌عنوان **کارمزد انتقال** (`source -= amount + amountTransfer; dest += amount`) محاسبه می‌کند. این موضوع در تست زنده باعث کسر دو برابری `۳۰,۰۰۰` تومان از `TestBank` هنگام انتقال `۱۵,۰۰۰` تومانی شده بود. همچنین [`TxRow`](../../core/designsystem/src/commonMain/kotlin/com/kazemieh/designsystem/component/TxRow.kt) و [`TransactionDetailBottomSheet`](class://com.kazemieh.transaction.ui.detail.TransactionDetailBottomSheet) برای انتقال مقدار `amountTransfer` را نمایش می‌دادند.
- **اصلاح:**
  - در [AddTransactionViewModel.kt](../../feature-share/ledger/src/commonMain/kotlin/com/kazemieh/transaction/ui/add/AddTransactionViewModel.kt)، مقداردهی `amountTransferValue` به `current.amountTransfer?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L` تغییر یافت.
  - در [TxRow.kt](../../core/designsystem/src/commonMain/kotlin/com/kazemieh/designsystem/component/TxRow.kt) و [TransactionDetailBottomSheet.kt](../../feature-share/ledger/src/commonMain/kotlin/com/kazemieh/transaction/ui/detail/TransactionDetailBottomSheet.kt)، مبلغ نمایشی انتقال به `item.transaction.amount.toLong()` اصلاح شد (در [TransactionListByFilterScreen.kt](../../feature-share/ledger/src/commonMain/kotlin/com/kazemieh/transaction/ui/filter/TransactionListByFilterScreen.kt) جمع خالص روزانه عمداً کارمزد `amountTransfer` را کسر می‌کند و دست‌نخورده باقی ماند).

---

## ۲. تست‌های رگرسیون افزوده‌شده و نتایج آزمون‌های خودکار

- **تست‌های جدید اضافه‌شده در `REL-01`:**
  - [TransactionAtomicRegressionTest.kt](../../core/database/src/jvmTest/kotlin/com/kazemieh/database/TransactionAtomicRegressionTest.kt) (۴ تست: دوبار حذف تراکنش، ویرایش تراکنش حذف‌شده، انتقال و کارمزد، upsert بدون CASCADE wipe)
  - [InstallmentInsertIdentityTest.kt](../../core/database/src/jvmTest/kotlin/com/kazemieh/database/InstallmentInsertIdentityTest.kt) (۵ تست: یکتایی شناسهٔ درج قسط)
  - [SyncRegressionTest.kt](../../core/data/src/jvmTest/kotlin/com/kazemieh/data/repository/SyncRegressionTest.kt) (۲ تست: `hasAnyData()` و محافظت دلتای خالی)
  - به‌روزرسانی [MigrationTest.kt](../../core/database/src/jvmTest/kotlin/com/kazemieh/database/MigrationTest.kt) و [BackupRestoreTest.kt](../../core/data/src/jvmTest/kotlin/com/kazemieh/data/repository/BackupRestoreTest.kt)
  - [AssetViewModelRegressionTest.kt](../../feature-share/asset/src/jvmTest/kotlin/com/kazemieh/asset/ui/AssetViewModelRegressionTest.kt) (۲ تست: ترتیب `tags`/`persons`، `isSubmittingAsset`، بازگشت مانده در حذف با تراکنش)
  - [AddTransactionViewModelRegressionTest.kt](../../feature-share/ledger/src/jvmTest/kotlin/com/kazemieh/transaction/ui/add/AddTransactionViewModelRegressionTest.kt) (۴ تست، از جمله `transfer without separate fee defaults amountTransfer to zero and debits source once`)

- **اجراهای Gradle تأییدشده پس از آخرین تغییر هر ماژول:**
  - `:core:domain:jvmTest` (**۱۶۳** تست پاس) · `:core:database:jvmTest` (**۱۱۶** تست پاس) · `:core:data:jvmTest` (**۲۷** تست پاس) · `:core:designsystem:jvmTest` (**۳** تست پاس) · `:core:money:jvmTest` (**۲** تست پاس)
  - `:feature-share:ledger:jvmTest` (**۱۷** تست پاس پس از اصلاح انتقال) · `:feature-share:sms-reader:jvmTest` (**۱۴**) · `:feature-share:source:jvmTest` (**۱۲**) · `:feature-share:notes:jvmTest` (**۷**) · `:feature-share:person:jvmTest` (**۶**) · `:feature-share:tags:jvmTest` (**۶**) · `:feature-share:budget:jvmTest` (**۵**) · `:feature-share:backup-export:jvmTest` (**۴**) · `:feature-share:debt:jvmTest` (**۳**) · `:feature-share:shopping:jvmTest` (**۳**) · `:feature-share:asset:jvmTest` (**۲**) · `:feature-share:category:jvmTest` (**۲**)
  - **مجموع تست‌های JVM پاس‌شده: ۳۹۴ تست (۰ شکست، ۰ خطا، ۰ ردشده)**
  - `:core:designsystem:verifyTranslationFormats` ✅ (**۴۵۲۰ رشته** در ۳ فایل زبان)
  - `:app:testDirectDebugUnitTest` ✅ · `:app:assembleDirectDebug` ✅ (`56C63C79...`)

---

## ۳. نتایج QA زنده روی دستگاه اندروید (`FinTrack_QA_API31` / API 31، فارسی RTL، `GLASS_DARK`)

1. **خطای اعتبارسنجی مبلغ خالی:** ذخیره مسدود شد و تعداد تراکنش‌ها (`4`) و ماندهٔ `TestBank = -150000` بدون تغییر ماند.
2. **انتقال مالی پس از اصلاح + دوبار لمس + ویرایش + دوبار حذف:**
   - انتقال `۱۵,۰۰۰` تومان از `TestBank` به `Blu Work` با دوبار لمس سریع «ذخیره» فقط **۱** تراکنش (`id=5, amount=15000, amountTransfer=0, type=3`) ثبت کرد؛ `TestBank = -165000` و `Blu Work = -122000`، جمع کل خانه `‎-۲۸۷,۰۰۰` و متن ردیف `انتقال | TestBank | ۱۵,۰۰۰ تومان` ثبت شد.
   - ویرایش انتقال به مبدأ/مقصد یکسان (`TestBank -> TestBank`) رد شد (`sourceEndId=3` حفظ شد).
   - دوبار لمس سریع «حذف» و «تایید»، مانده‌ها را دقیقاً به `TestBank = -150000` و `Blu Work = -137000` بازگرداند (`syncStatus=2`).
3. **دارایی (`Asset`) + پیوند شخص/تگ + شروع سرد + حذف همراه تراکنش:**
   - ثبت `QAGold2` (`۲` گرم × `۱۰,۰۰۰` = `۲۰,۰۰۰` تومان، `ثبت به عنوان تراکنش` روشن، `TestBank`، شخص `TestPerson`، تگ `#سرمایه‌گذاری`) با **دوبار لمس سریع «ذخیره»**: فقط **۱** دارایی (`asset.id=2`) و **۱** تراکنش (`id=7`, توضیح `خرید دارایی QAGold2 asset:2`, `TestBank = -170000`) ساخته شد.
   - جدول‌های `transaction_tag` (`7 → tagId=8` سرمایه‌گذاری) و `transaction_person` (`7 → personId=1` `TestPerson`) بدون جابه‌جایی ثبت شدند.
   - پس از `am force-stop` و شروع سرد (`monkey`)، هم جمع کل خانه (`‎-۳۰۷,۰۰۰` / `TestBank = -۱۷۰,۰۰۰`) و هم `QAGold2` در `دارایی‌ها` (`۲۰,۰۰۰ تومان`) پایدار ماندند.
   - حذف `QAGold2` با «بله، پاک شود» (و دوبار لمس سریع تایید) دارایی (`asset.id=2`) و تراکنش مرتبط (`id=7`) را soft-delete (`syncStatus=2`) و ماندهٔ `TestBank` را دقیقاً به `-150000` برگرداند.
4. **سلامت کلید خارجی دیتابیس زنده (`PRAGMA foreign_key_check`):** در طول آزمون‌ها هیچ خطای FK جدیدی ایجاد نشد (۴ سطر قدیمی `fixed_expense` با `rowid 1, 2` پیش از شروع آزمون و در دیتابیس مبنای `42ed9119...` از قبل موجود بودند).

---

## ۴. مرزهای صریح پوشش و بازیابی محیط

- **صفحهٔ پشتیبان‌گیری/همگام‌سازی در UI تنظیمات:** کارت `SyncCard` در [SettingsScreen.kt](../../feature-container/settings/src/commonMain/kotlin/com/kazemieh/settings/SettingsScreen.kt) زیر نظر تیم محصول فعلاً کامنت (`// todo disable`) است؛ بنابراین مسیر Backup/Restore و Server Sync از طریق تست‌های کامل لایه‌های `core:database`، `core:data`، `core:domain` و `feature-share:backup-export` / `sync` تأیید شدند و نیازمند سرور زندهٔ همگام‌سازی نیستند.
- **بازیابی امولاتور:** snapshot موقت `qa_rel01_pre` روی `FinTrack_QA_API31` بازیابی، یکپارچگی `databases/fintrack.db` (`SHA-256 = 42ed9119892a05e308d66497865664795c024c5fa3a9a47516a91ef29a69e5c9`) تأیید، snapshot `qa_rel01_pre` حذف، فایل موقت `core/data/test.db` پاک و امولاتور خاموش شد.
