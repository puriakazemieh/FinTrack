# REL-02c و REL-02 — تکمیل actual دسکتاپ پشتیبان‌گیری، همخوانی ظاهر تنظیمات/دارایی‌ها، قلم بزرگ، دسترسی‌پذیری و کیبورد

۷ دسامبر ۲۰۲۶؛ مبنای کد `8008d87d` (همراه با تغییرات `REL-02c` و `REL-02`)، `DirectDebug`، امولاتور `FinTrack_QA_API31` (`emulator-5554` / API 31)، زبان فارسی (RTL)، تم فعلی `GLASS_DARK`. APK آزموده‌شده: `app/build/outputs/apk/direct/debug/app-direct-debug.apk` با SHA-256 `C704082975BD5C9B57CC27708CB7665821315B6232C7D3171A9935B421A446BA`.

> طبق سیاست آزمون تک‌نسخه‌ای ۲۳ نوامبر ۲۰۲۶ و دستور صریح کاربر در پایان این مرحله («فقط روی اندروید کار کن و نسخه‌های دیگر اولویتم نیست الان»)، پذیرش نهایی `REL-02` روی نسخهٔ منتخب اندروید (`FinTrack_QA_API31` / API 31، فارسی RTL و `GLASS_DARK`) متمرکز شد.

---

## ۱. `REL-02c` — تکمیل actual دسکتاپ در `:feature-share:backup-export` و راه‌اندازی JVM

- **پیاده‌سازی JVM دسکتاپ:**
  - افزودن وابستگی‌های `jvmMain` (`fastexcel`) و `jvmTest` (`kotlin-test`, `kotlin-test-junit`) در [feature-share/backup-export/build.gradle.kts](../../feature-share/backup-export/build.gradle.kts).
  - پیاده‌سازی [`JvmExcelExporter`](class://com.kazemieh.backup_export.JvmExcelExporter) در [JvmExcelExporter.kt](../../feature-share/backup-export/src/jvmMain/kotlin/com/kazemieh/backup_export/JvmExcelExporter.kt)، [`JvmPdfExporter`](class://com.kazemieh.backup_export.JvmPdfExporter) (تولید PDF چندصفحه‌ای معتبر با نرمال‌سازی ارقام فارسی) در [JvmPdfExporter.kt](../../feature-share/backup_export/src/jvmMain/kotlin/com/kazemieh/backup_export/JvmPdfExporter.kt)، [`JvmPlatformExporter`](class://com.kazemieh.backup_export.JvmPlatformExporter) (ذخیرهٔ `.xlsx`, `.pdf`, `.json`, `.csv` و بازکردن امن فایل با fallback بدون خطا در محیط headless) در [JvmPlatformExporter.kt](../../feature-share/backup-export/src/jvmMain/kotlin/com/kazemieh/backup_export/JvmPlatformExporter.kt)، و [`platformBackupExportModule`](../../feature-share/backup-export/src/jvmMain/kotlin/com/kazemieh/backup_export/di/BackupExportModule.jvm.kt) در [BackupExportModule.jvm.kt](../../feature-share/backup-export/src/jvmMain/kotlin/com/kazemieh/backup_export/di/BackupExportModule.jvm.kt).
  - اصلاح `mainClass = "com.kazemieh.fintrack.MainKt"` در [composeApp/build.gradle.kts](../../composeApp/build.gradle.kts) و امن‌سازی مقداردهی اسکیما در [DriverFactory.jvm.kt](../../core/database/src/jvmMain/kotlin/com/kazemieh/database/DriverFactory.jvm.kt) (بررسی وجود جدول `category` در `sqlite_master` و `PRAGMA user_version` به‌جای `create` بدون قید و شرط روی دیتابیس موجود).
- **آزمون‌ها و smoke دسکتاپ:**
  - ۴ تست تازه در [JvmPlatformExporterTest.kt](../../feature-share/backup-export/src/jvmTest/kotlin/com/kazemieh/backup_export/JvmPlatformExporterTest.kt) (`exportToExcel_writesValidXlsxArchive`، `exportToPdf_writesValidMultiPagePdfDocument`، `shareText_savesJsonAndCsvByTitleAndHandlesOpenerFailure`، `koinPlatformBackupExportModule_resolvesPlatformExporter`) با خروج `0` پاس شدند.
  - `:composeApp:compileKotlinJvm` پس از تمام تغییرات `REL-02c` و `REL-02` بدون خطا بیلد شد و اجرای تعاملی اولیهٔ `:composeApp:run` پیش از ویرایش‌های UI پایانی `REL-02` با موفقیت اجرا گردید (اجرای مجدد پنجرهٔ دسکتاپ پس از آخرین ویرایش‌های UI به دستور کاربر برای تمرکز انحصاری روی اندروید متوقف و حذف شد؛ فایل‌های موقت `~/.fintrack` و `core/data/test.db` پاک شدند).

---

## ۲. `REL-02` — دسترسی‌پذیری، قلم بزرگ، کیبورد/IME، همخوانی تنظیمات و دارایی‌ها

- **رشته‌های چندزبانه و ضد هاردکد:**
  - به‌روزرسانی `export_excel_desc` و افزودن رشته‌های `a11y_back`، `a11y_close`، `a11y_biometric_auth`، `a11y_delete_digit`، `a11y_asset_history_chart`، `a11y_asset_portfolio_chart`، `title_delete_linked_transaction`، `label_asset_linked_transaction`، `btn_yes_delete`، `btn_no_asset_only`، `hint_asset_example_gold`، `label_unit_price` و `label_register_as_transaction` در [values/strings.xml](../../core/designsystem/src/commonMain/composeResources/values/strings.xml)، [values-en/strings.xml](../../core/designsystem/src/commonMain/composeResources/values-en/strings.xml) و [values-de/strings.xml](../../core/designsystem/src/commonMain/composeResources/values-de/strings.xml).
  - پاس کامل `:core:designsystem:verifyTranslationFormats` (**۴۵۲۰ رشته** در ۳ فایل زبان با جای‌نگهدارها و قالب‌بندی همخوان).
- **دیزاین‌سیستم و ناوبری:**
  - بهبود `contentDescription`، معنای دسترسی‌پذیری و واکنش به قلم بزرگ در [Switch.kt](../../core/designsystem/src/commonMain/kotlin/com/kazemieh/designsystem/component/glass/Switch.kt)، [ScreenHeader.kt](../../core/designsystem/src/commonMain/kotlin/com/kazemieh/designsystem/component/glass/ScreenHeader.kt)، [SearchBar.kt](../../core/designsystem/src/commonMain/kotlin/com/kazemieh/designsystem/component/glass/SearchBar.kt) و [FintrackNavigationBar.kt](../../composeApp/src/commonMain/kotlin/com/kazemieh/composeApp/navigation/navigationBar/FintrackNavigationBar.kt).
- **تنظیمات، اعلان‌ها و قفل:**
  - رفع تداخل معنایی ردیف‌های سوییچ (حذف گرهٔ تکراری سوییچ و چسباندن `checkable`/`checked` به ردیف)، پشتیبانی از قلم بزرگ (`150%`) و حذف بریدگی در [SettingsScreen.kt](../../feature-container/settings/src/commonMain/kotlin/com/kazemieh/settings/SettingsScreen.kt)، [TextSettingsBottomSheet.kt](../../feature-container/settings/src/commonMain/kotlin/com/kazemieh/settings/TextSettingsBottomSheet.kt)، [ThemeSettingsScreen.kt](../../feature-container/settings/src/commonMain/kotlin/com/kazemieh/settings/ThemeSettingsScreen.kt)، [CalendarSettingsBottomSheet.kt](../../feature-container/settings/src/commonMain/kotlin/com/kazemieh/settings/CalendarSettingsBottomSheet.kt)، [LanguageSettingsBottomSheet.kt](../../feature-container/settings/src/commonMain/kotlin/com/kazemieh/settings/LanguageSettingsBottomSheet.kt)، [ProfileEditScreen.kt](../../feature-container/settings/src/commonMain/kotlin/com/kazemieh/settings/ProfileEditScreen.kt)، [NotificationSettingsScreen.kt](../../feature-share/notifications/src/commonMain/kotlin/com/kazemieh/notifications/ui/NotificationSettingsScreen.kt) و افزودن `contentDescription` معنادار در [PINScreen.kt](../../feature-share/lock/src/commonMain/kotlin/com/kazemieh/lock/PINScreen.kt).
  - اصلاح رفتار IME در [CurrencySettingsScreen.kt](../../feature-container/settings/src/commonMain/kotlin/com/kazemieh/settings/CurrencySettingsScreen.kt) (`IME_ACTION_SEARCH` روی `SearchBar` و پاک‌کردن فوکوس/بستن کیبورد پس از جست‌وجو).
- **بخش دارایی‌ها (شامل دو اصلاح کشف‌شده در QA زنده روی دستگاه):**
  - همسان‌سازی ظاهر، حذف رشته‌های سخت‌کد، افزودن توضیح دسترسی‌پذیری نمودارها و چیدمان قلم بزرگ در [AssetsListScreen.kt](../../feature-share/asset/src/commonMain/kotlin/com/kazemieh/asset/ui/list/AssetsListScreen.kt)، [AddAssetScreen.kt](../../feature-share/asset/src/commonMain/kotlin/com/kazemieh/asset/ui/add/AddAssetScreen.kt)، [AssetActionsSheet.kt](../../feature-share/asset/src/commonMain/kotlin/com/kazemieh/asset/ui/component/AssetActionsSheet.kt)، [AssetHistorySheet.kt](../../feature-share/asset/src/commonMain/kotlin/com/kazemieh/asset/ui/component/AssetHistorySheet.kt)، [CustomAssetSheet.kt](../../feature-share/asset/src/commonMain/kotlin/com/kazemieh/asset/ui/component/CustomAssetSheet.kt)، [StocksPortfolio.kt](../../feature-share/asset/src/commonMain/kotlin/com/kazemieh/asset/ui/component/StocksPortfolio.kt) و [AssetWidget.kt](../../feature-share/asset/src/commonMain/kotlin/com/kazemieh/asset/ui/component/AssetWidget.kt).
  - **رفع دو ایراد واقعی حین QA روی `FinTrack_QA_API31`:**
    1. در [AssetsListScreen.kt](../../feature-share/asset/src/commonMain/kotlin/com/kazemieh/asset/ui/list/AssetsListScreen.kt): با تنظیم صریح `addLabel = stringResource(Res.string.title_add_asset)` و `emptyHint = stringResource(Res.string.title_assets_management)` روی `EntityList`، متن تکراری «برای نمایش وجود ندارد» در حالت خالی برطرف شد و برچسب FAB به «افزودن دارایی» اصلاح گردید.
    2. در [AddAssetScreen.kt](../../feature-share/asset/src/commonMain/kotlin/com/kazemieh/asset/ui/add/AddAssetScreen.kt): `autoFocus = false` برای `LargeAmountCard` قیمت واحد و تعداد تنظیم شد تا هنگام بازشدن فرم، کیبورد ناخواسته روی قیمت واحد در پایین شیت باز نشود؛ دکمهٔ نامربوط `Filter` از سربرگ حذف شد (`onFilterClick = null`) و فیلد نوع دارایی به شکل `required = true` علامت‌گذاری شد.

---

## ۳. خلاصهٔ آزمون‌های خودکار و بیلدها پس از آخرین ویرایش کد

تمامی دستورات زیر پس از آخرین تغییر کد با وضعیت `BUILD SUCCESSFUL` اجرا شدند:

1. `.\gradlew.bat :feature-share:asset:jvmTest :composeApp:compileKotlinJvm :app:testDirectDebugUnitTest :app:assembleDirectDebug --offline --console=plain`
2. `.\gradlew.bat :core:designsystem:verifyTranslationFormats :core:designsystem:jvmTest :feature-share:backup-export:jvmTest :app:testDirectDebugUnitTest --offline --console=plain`

| دامنه / ماژول | نتیجه (`TEST-*.xml`) |
|---|---|
| `:core:domain:jvmTest` | ۱۶۳ تست، ۰ خطا/ردشده |
| `:core:database:jvmTest` | ۱۰۶ تست، ۰ خطا/ردشده |
| `:core:data:jvmTest` | ۲۳ تست، ۰ خطا/ردشده |
| `:feature-share:sms-reader:jvmTest` | ۱۴ تست، ۰ خطا/ردشده |
| `:feature-share:ledger:jvmTest` | ۱۳ تست، ۰ خطا/ردشده |
| `:feature-share:budget:jvmTest` | ۵ تست، ۰ خطا/ردشده |
| `:feature-share:backup-export:jvmTest` | ۴ تست، ۰ خطا/ردشده |
| `:feature-share:debt:jvmTest` | ۳ تست، ۰ خطا/ردشده |
| `:core:designsystem:jvmTest` | ۳ تست، ۰ خطا/ردشده |
| **مجموع تست‌های پاس‌شده** | **۳۳۴ تست (۰ شکست، ۰ خطا، ۰ ردشده)** |
| قرارداد رشته‌ها (`verifyTranslationFormats`) | پاس — **۴۵۲۰ رشته** در ۳ فایل `values`, `values-en`, `values-de` |
| بیلدهای تأییدشده | `:composeApp:compileKotlinJvm` ✅ · `:app:testDirectDebugUnitTest` ✅ · `:app:assembleDirectDebug` (`C7040829...`) ✅ |

---

## ۴. نتایج QA زنده روی دستگاه اندروید (`FinTrack_QA_API31` / API 31، فارسی RTL، `GLASS_DARK`)

| # | حوزه / صفحه | موارد بررسی‌شده و نتیجه |
|---|---|---|
| ۱ | ناوبری پایین داشبورد (`100%` و `150%` قلم) | برچسب دسترسی‌پذیری `content-desc="افزودن تراکنش"`، وضعیت `selected="true"` روی تب فعال و نبود همپوشانی یا بریدگی در `font_scale=1.5` (`qa_dash.xml` / `qa_dash.png`). |
| ۲ | تنظیمات و زیرصفحه‌ها (`Settings`, `TextSettingsBottomSheet`, `ThemeSettingsScreen`, `PINScreen`) | یکتایی ردیف‌های سوییچ (`checkable="true"` روی ردیف بدون گرهٔ سوییچ تکراری)، چیدمان `FlowRow` و `RadioButton` در تنظیمات متن/تم با `font_scale=1.5` بدون بریدگی، و وجود `content-desc="حذف رقم"` + هدف لمسی دکمه‌های کیپد در صفحهٔ PIN. |
| ۳ | کیبورد و جست‌وجو (`CurrencySettingsScreen`) | `SearchBar` با `imeOptions=0x2000003` (`IME_ACTION_SEARCH`)، زدن `KEYCODE_ENTER` فوکوس را پاک و کیبورد را مخفی کرد (`mInputShown=false`) و شیت تأیید تغییر ارز بدون خطا باز شد. |
| ۴ | دارایی‌ها پس از بیلد نهایی (`AssetsListScreen`, `AddAssetScreen` در `100%` و `150%`) | حالت خالی بدون تکرار متن با FAB «افزودن دارایی» (`qa_assets.xml/png`, `qa_assets_150.xml/png`)؛ در `AddAssetScreen` با بازشدن فرم، کیبورد بسته می‌ماند (`mInputShown=false`)، آیکون اضافی سربرگ حذف شده، فیلد نام با `imeOptions=0x2000005` (`IME_ACTION_NEXT`) کار می‌کند و فرم در قلم `150%` بدون همپوشانی یا بریدگی رندر می‌شود (`qa_add_asset.xml/png`, `qa_add_asset_150.xml/png`). |
| ۵ | بررسی معنایی دسترسی‌پذیری (مرز TalkBack) | بستهٔ سرویس `com.google.android.marvin.talkback` روی ایمیج `FinTrack_QA_API31` نصب نیست؛ بنابراین بررسی دسترسی‌پذیری از طریق درخت معنایی سیستم اندروید (`uiautomator dump`) انجام شد و `content-desc`، `checkable`/`checked`/`selected` و گره‌های کلیک‌پذیر صفحات بالا تأیید شدند (گره‌های `MoreVert`/حریم خصوصی کارت‌های داشبورد خارج از محدودهٔ تغییرات تنظیمات/دارایی دست‌نخورده مانده‌اند). |

---

## ۵. وضعیت پلتفرم‌ها و مرزهای واقعی پوشش

| پلتفرم / ماژول | وضعیت | توضیح صریح و مرز پوشش |
|---|---|---|
| Android (`:app:assembleDirectDebug`) | پاس کامل ✅ | بیلد، ۳۳۴ تست واحد، ۴۵۲۰ رشته و QA زنده روی `FinTrack_QA_API31` (API 31، فارسی RTL، `GLASS_DARK`). |
| Desktop JVM (`:composeApp:compileKotlinJvm`, `:feature-share:backup-export:jvmTest`) | پاس (`REL-02c`) ✅ | پیاده‌سازی کامل `backup-export` دسکتاپ، ۴ تست JVM، `compileKotlinJvm` و اجرای تعاملی اولیه پیش از اصلاحات پایانی UI؛ اجرای مجدد پنجرهٔ دسکتاپ پس از آخرین ویرایش‌های UI به دستور کاربر («فقط روی اندروید کار کن») متوقف شد. |
| Web JS (`:composeApp:compileKotlinJs`) | مسدود (`REL-02d`) ⏸️ | از پیش در `core/storage/src/jsMain/kotlin/com/kazemieh/storage/ImageStorageImpl.js.kt` (خطاهای IndexedDB) و فقدان `klib` آفلاین `lifecycle-viewmodel-compose-js` / هدف JS برای `backup-export` متوقف است. |
| iOS (`iosX64` / `iosArm64` / `iosSimulatorArm64`) | غیرفعال روی ویندوز ⏸️ | نیاز به macOS / Xcode دارد و طبق `APP-01b-iOS` روی ویندوز قابل ساخت نیست. |
| `:server` (ماژول مستقل backend) | خارج از مسیر اپ ℹ️ | مصرف‌کنندهٔ `:composeApp` نیست و خطاهای کامپایل قدیمی دارد. |

---

## ۶. بازیابی محیط آزمایش

- snapshot موقت `qa_rel02_pre` روی `FinTrack_QA_API31` بازیابی و سپس حذف شد.
- مقدار `font_scale=1.0` و یکپارچگی دیتابیس مبنا (`SHA-256 = 42ed9119892a05e308d66497865664795c024c5fa3a9a47516a91ef29a69e5c9`) تأیید گردید.
- فایل‌های موقت `/sdcard/qa_*`، `~/.fintrack` و `core/data/test.db` پاک و امولاتور خاموش شد (شواهد تصویری/XML نهایی در `.artifacts/fintrack-2026-12-07/` نگهداری شده‌اند).
