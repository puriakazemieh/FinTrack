# BUD-01 — فیلتر خوانا، بازه در هدر و جست‌وجوی فارسی بدون پرش cursor

۵ دسامبر ۲۰۲۶؛ مبنای کد `e093c1dd` (با اصلاحات uncommitted بستهٔ `BUD-01`)، `DirectDebug`، امولاتور `FinTrack_QA_API31` / API 31، زبان فارسی (RTL)، تم فعلی `GLASS_DARK`، شبکه خاموش (`wifi_on=0`، `mobile_data=0`، `zen_mode=0`) و بدون دسترسی Firebase. APK آزموده‌شده: `app/build/outputs/apk/direct/debug/app-direct-debug.apk` با SHA-256 `60CA1213D94C6044E5BD6F3CFDE91C4B3E34FFEABA26772F4B9F7B8E4C41CB0A`.

> طبق سیاست آزمون تک‌نسخه‌ای ۲۳ نوامبر ۲۰۲۶، آزمون دستگاهی روی همان نسخهٔ منتخب (`FinTrack_QA_API31` / API 31)، فارسی و تم فعلی انجام شد.

## ریشه‌یابی و اصلاحات پیاده‌سازی‌شده

1. **کنتراست فیلتر فعال و بازهٔ خوانا در هدر (`PeriodNavigator` و `BudgetScreen`):**
   - در [PeriodNavigator.kt](../../core/designsystem/src/commonMain/kotlin/com/kazemieh/designsystem/component/glass/PeriodNavigator.kt) رنگ متن و حاشیهٔ `Chip` فعال به‌جای `bg0` به `MaterialTheme.colorScheme.primary` تغییر داده شد تا روی پس‌زمینهٔ شیشه‌ای خوانایی کامل داشته باشد و `contentDescription` (`label_previous_period` / `label_next_period` در [strings.xml](../../core/designsystem/src/commonMain/composeResources/values/strings.xml)، انگلیسی و آلمانی) به فلش‌های بازهٔ قبلی/بعدی اضافه شد.
   - در [BudgetScreen.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/list/BudgetScreen.kt) بازهٔ فعلی به‌عنوان دکمهٔ قابل‌لمس در `trailingContent` هدر قرار گرفت و بازهٔ تاریخ شمسی در زیرعنوان هدر نمایش داده می‌شود؛ با لمس دکمه، `PeriodNavigator` با `AnimatedVisibility` باز و بسته می‌شود.
   - دکمهٔ «تراکنش‌ها» در هر ردیف بودجه با برچسب خوانا (`Res.string.navigation_transactions`) و آیکون، و همچنین `contentDescription` برای آیکون‌های ویرایش و حذف تکمیل شد. کلیدهای پایدار `stickyHeader(key = ...)` و `items(key = ...)` در `LazyColumn` اضافه شدند.
2. **ذخیره و بازیابی بازه بدون تصرف ویجت داشبورد:**
   - کلید `PREF_BUDGET_SELECTED_RANGE` در [FinTrackPreferences.kt](../../core/preferences/src/commonMain/kotlin/com/kazemieh/preferences/FinTrackPreferences.kt) اضافه شد.
   - در [BudgetViewModel.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/list/BudgetViewModel.kt) متد `RestoreSavedRange` فقط هنگام باز شدن `BudgetScreen` (و بدون `initialBudgetId`) فراخوانی می‌شود تا [BudgetWidget.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/component/BudgetWidget.kt) روی `THIS_MONTH` بماند و انتخاب کاربر در صفحهٔ بودجه پس از بستن و بازکردن حفظ شود.
3. **جست‌وجوی فارسی بدون پرش cursor و باگ همگام‌سازی async:**
   - در [SearchBar.kt](../../core/designsystem/src/commonMain/kotlin/com/kazemieh/designsystem/component/glass/SearchBar.kt) با نگهداری صف `sentQueries` و مقایسهٔ `newValue.text != previousText`، برگشت async مقدار قبلی از `StateFlow` باعث بازنویسی `TextFieldValue` و پرش `selection` هنگام تایپ سریع یا ویرایش وسط واژه نمی‌شود.
   - در [BudgetViewModel.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/list/BudgetViewModel.kt) `UpdateSearchQuery` بلافاصله `_state` را همگام به‌روز می‌کند و بررسی `canCloneDaily/Weekly/Monthly/Yearly` و `prepareCloneFromPrevious` با `budgetPeriodRange` در برابر بازهٔ انتخابی و فیلتر جست‌وجو اصلاح شد تا بودجه‌های سالانه در ماه جاری پیشنهاد کپی کاذب نسازند.
4. **دامنهٔ محاسبهٔ مصرف و حذف نرم در SQLDelight:**
   - در [Transaction.sq](../../core/database/src/commonMain/sqldelight/com/kazemieh/database/Transaction.sq) شرط `AND t.syncStatus != 2` به `getSpentAmountByFilter` اضافه شد.
   - در [BudgetLocalDataSourceImpl.kt](../../core/database/src/commonMain/kotlin/com/kazemieh/database/datasource/BudgetLocalDataSourceImpl.kt) محاسبهٔ `spent` برای هر ردیف در `observeBudgetsWithProgress` از بازهٔ اختصاصی `budgetPeriodRange(model.startAt, model.period, timeZone)` استفاده می‌کند.

## آزمون‌های خودکار و بیلد

- `.\gradlew.bat :core:domain:jvmTest :core:database:jvmTest :feature-share:budget:jvmTest :app:assembleDirectDebug --offline --max-workers=2 --console=plain` (`exitCode=0`):
  - [BudgetViewModelTest.kt](../../feature-share/budget/src/jvmTest/kotlin/com/kazemieh/budget/ui/list/BudgetViewModelTest.kt): **۳ از ۳** پاس (`RestoreSavedRange` بدون تصرف `BudgetWidget`، جست‌وجوی فارسی همگام بدون کپی کاذب، عدم پیشنهاد کپی وقتی بودجهٔ سالانه بازهٔ ماه جاری را پوشش می‌دهد).
  - [BudgetAndDebtAlertQueryTest.kt](../../core/database/src/jvmTest/kotlin/com/kazemieh/database/BudgetAndDebtAlertQueryTest.kt): **۳ از ۳** پاس (از جمله حذف نرم تراکنش و محاسبهٔ مصرف در بازهٔ اختصاصی دورهٔ بودجه).
  - `:core:domain:jvmTest` و `:app:assembleDirectDebug`: هر دو موفق.

## نتایج آزمون دستگاهی روی `FinTrack_QA_API31` / API 31

| سناریو | نتیجهٔ واقعی |
|---|---|
| دکمهٔ بازه در هدر، زیرعنوان شمسی و کنتراست چیپ فعال | دکمهٔ «این ماه» در هدر `PeriodNavigator` را باز/بسته کرد؛ انتخاب «امسال» عنوان بازه (`امسال`)، زیرعنوان (`۱۴۰۵/۰۱/۰۱ تا ۱۴۰۵/۱۲/۲۹`) و جمع‌های `SummaryHeader` (`۴۳۰,۰۰۰` / `۱۳۷,۰۰۰` / `۲۹۳,۰۰۰`) را به‌روزرسانی کرد و چیپ فعال با رنگ primary خوانا نمایش داده شد. |
| حفظ بازه بعد از بستن و بازکردن و استقلال `BudgetWidget` | پس از `am force-stop com.kazemieh.fintrack` و بازکردن `fintrack://budget`، بازهٔ «امسال» حفظ شده بود. در تب `خانه`، `BudgetWidget` همچنان فقط بودجهٔ ماهانه (`۲۵۰,۰۰۰ تومان`) را نشان داد و تصرف نشد. |
| تغییر به «این ماه» و پیمایش ماه قبل (`آبان`) | تغییر به «این ماه» زیرعنوان `۱۴۰۵/۰۹/۰۱ تا ۱۴۰۵/۰۹/۳۰` و جمع `۲۵۰,۰۰۰ / ۰ / ۲۵۰,۰۰۰` را نشان داد؛ پیمایش به `آبان` (`۱۴۰۵/۰۸/۰۱ تا ۱۴۰۵/۰۸/۳۰`) بدون نمایش دکمهٔ کپی کاذب برای بودجهٔ سالانهٔ «خوراک» انجام شد. |
| تایپ سریع فارسی و ویرایش وسط واژه با کیبورد واقعی فارسی (`LatinIME`, `mLocale=fa`) | با افزودن بودجهٔ موقت `حمل‌ونقل` (`۲۵۰,۰۰۰`) کنار `خوراک`، عبارت `خاک` سریع تایپ شد، مکان‌نما به وسط واژه (بعد از `خ`) منتقل شد و `م`/`ن` (`خمناک`) و دو `BACKSPACE` + `م` (`خماک`) و جایگزینی با `ور` (`خوراک`) بدون هیچ پرش مکان‌نما یا از دست رفتن فوکوس انجام شد؛ فهرست از حالت خالی به ردیف `خوراک` (`۷۶٪`) و `SummaryHeader` از `۰` به `۱۸۰,۰۰۰ / ۱۳۷,۰۰۰ / ۴۳,۰۰۰` به‌روزرسانی شد. |
| دکمهٔ «تراکنش‌ها» روی ردیف بودجه | لمس «تراکنش‌ها» روی `خوراک` صفحهٔ تراکنش‌ها را با فیلتر فعال `خرج` + `خوراک` باز کرد و در بازهٔ `امسال` هر `۴ تراکنش` (`۱۳۷,۰۰۰ تومان`) را نمایش داد. |

## بازیابی نهایی محیط

پس از پایان QA، snapshot پیش‌زمینهٔ `qa_bud01_pre` بازیابی و حذف شد، وضعیت دستگاه (`wifi_on=0`، `mobile_data=0`، `zen_mode=0`) و دیتابیس مبنا (`budget` تک‌رکورد `id=1|categoryId=6|180000|YEARLY`) بررسی شد و APK بیلد شده (`60CA1213...`) روی امولاتور نصب شد.
