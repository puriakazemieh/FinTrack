# BUD-02 — کپی انتخابی ماه قبل، حذف دقیق دوره یا سری و مهاجرت رکورد قدیمی با حفظ تراکنش‌ها

۵ دسامبر ۲۰۲۶؛ مبنای کد `e093c1dd` (همراه با اصلاحات `BUD-01` و `BUD-02`)، `DirectDebug`، امولاتور `FinTrack_QA_API31` / API 31، زبان فارسی (RTL)، تم فعلی `GLASS_DARK`، شبکه خاموش (`wifi_on=0`، `mobile_data=0`، `zen_mode=0`) و بدون دسترسی Firebase. APK آزموده‌شده: `app/build/outputs/apk/direct/debug/app-direct-debug.apk` با SHA-256 `F08312E3906B76F243B48F4426216B2602E0AC49A201725BF7D722F1177797BE`.

> طبق سیاست آزمون تک‌نسخه‌ای ۲۳ نوامبر ۲۰۲۶، آزمون دستگاهی روی همان نسخهٔ منتخب (`FinTrack_QA_API31` / API 31)، فارسی و تم فعلی انجام شد.

## ریشه‌یابی و اصلاحات پیاده‌سازی‌شده

1. **هویت سری بودجه (`seriesId`) و مهاجرت ۳۷ ← ۳۸:**
   - در [Budget.kt](../../core/common/src/commonMain/kotlin/com/kazemieh/common/model/Budget.kt) فیلد `seriesId: String = ""` (با مقدار پیش‌فرض برای سازگاری `@Serializable` پشتیبان‌های قدیمی)، `canonicalSeriesSignature()`، `resolvedSeriesId()` و `Budget.generateSeriesId()` اضافه شدند.
   - فایل مهاجرت [37.sqm](../../core/database/src/commonMain/sqldelight/com/kazemieh/database/37.sqm) ستون `seriesId TEXT NOT NULL DEFAULT ''` و اندیس `idx_budget_series` را اضافه می‌کند و برای رکوردهای قدیمی `seriesId` قطعیِ تفکیک‌شده بر پایهٔ `categoryId|period|sourceId|tagIds|personIds` می‌سازد تا سری‌های متمایز یک دسته (مثلاً `YEARLY` در برابر `MONTHLY` یا منبع متفاوت) از هم جدا بمانند.
   - در [Budget.sq](../../core/database/src/commonMain/sqldelight/com/kazemieh/database/Budget.sq)، [BudgetLocalDataSource.kt](../../core/data-contract/src/commonMain/kotlin/com/kazemieh/data_contract/datasource/BudgetLocalDataSource.kt)، [BudgetLocalDataSourceImpl.kt](../../core/database/src/commonMain/kotlin/com/kazemieh/database/datasource/BudgetLocalDataSourceImpl.kt)، [BudgetRepository.kt](../../core/domain/src/commonMain/kotlin/com/kazemieh/domain/repository/BudgetRepository.kt)، [BudgetRepositoryImpl.kt](../../core/data/src/commonMain/kotlin/com/kazemieh/data/repository/BudgetRepositoryImpl.kt) و [BudgetUseCases.kt](../../core/domain/src/commonMain/kotlin/com/kazemieh/domain/usecase/BudgetUseCases.kt) حذف کامل سری از `deleteBudgetByCategoryId` به `deleteBudgetBySeriesId` تغییر یافت تا هیچ تراکنش تاریخی یا سری دیگری در همان دسته حذف نشود.
   - در [AddBudgetViewModel.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/add/AddBudgetViewModel.kt) هنگام ساخت بودجهٔ جدید `seriesId` یکتا تولید و هنگام ویرایش `seriesId` و `currencyCode` قبلی حفظ می‌شوند.
2. **کپی انتخابی و جلوگیری از تکرار یا کپیِ غیرعمدی:**
   - در [BudgetViewModel.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/list/BudgetViewModel.kt) متد `prepareCloneFromPrevious` فقط آخرین بازهٔ قبلی دارای بودجه را می‌گیرد و هر زوج `(resolvedSeriesId(), targetStartAt)` موجود را کنار می‌گذارد.
   - `confirmCloneBudgets` با قفل همگام `isCloningInProgress` از اجرای هم‌زمان جلوگیری می‌کند، کپی انتخابی را بر پایهٔ `selectedCloneBudgetIds` با حفظ `seriesId` می‌سازد و با `Channel<BudgetEffect>(Channel.BUFFERED)` رویداد `BudgetsCloned` را می‌فرستد.
   - **باگ کشف‌شده در QA دستگاهی و رفع آن:** در اجرای اول کپیِ متوالی از `آبان` به `آذر` روی امولاتور مشخص شد که `BudgetScreen` اثر `viewModel.effect` را جمع‌آوری نمی‌کرد و `_effect = Channel<BudgetEffect>()` بدون بافر در `BudgetViewModel` باعث تعلیق همیشگی `_effect.send(BudgetEffect.BudgetsCloned)` قبل از رسیدن به `finally { isCloningInProgress = false }` می‌شد و کپی در ماه بعدی قفل می‌ماند. با تبدیل کانال به `Channel.BUFFERED` و اتصال `SnackbarHost` + `LaunchedEffect(viewModel)` در [BudgetScreen.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/list/BudgetScreen.kt) همراه رشتهٔ [strings.xml](../../core/designsystem/src/commonMain/composeResources/values/strings.xml) (`budget_clone_success` در فارسی/انگلیسی/آلمانی)، این بن‌بست برطرف و با تست رگرسیون پوشش داده شد.
   - دیالوگ کپی در [BudgetScreen.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/list/BudgetScreen.kt) خلاصهٔ تعداد (`تعداد: %1$s بودجه (%2$s مورد انتخاب‌شده)`), فهرست قابل‌اسکرول بودجه‌ها با چک‌باکس انتخابی و مبلغ `MoneyText`، دکمهٔ صریح «لغو» و دکمهٔ «کپی %1$s بودجه انتخابی» دارد.
3. **شیت حذف صریح بدون پیش‌انتخاب دامنهٔ خطرناک:**
   - در [BudgetScreen.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/list/BudgetScreen.kt) و [strings.xml](../../core/designsystem/src/commonMain/composeResources/values/strings.xml) (و `values-en` / `values-de`) شیت حذف دو گزینهٔ رادیویی («فقط این دوره» و «همهٔ دوره‌های این بودجه») با وضعیت اولیهٔ `selectedScope = null` نمایش می‌دهد؛ دکمهٔ «حذف» تا پیش از انتخاب صریح کاربر غیرفعال می‌ماند و شیت توضیح می‌دهد تراکنش‌های تاریخی حفظ می‌شوند.

## آزمون‌های خودکار و بیلد

- `.\gradlew.bat :core:domain:jvmTest :core:database:jvmTest :core:data:jvmTest :feature-share:budget:jvmTest :core:designsystem:jvmTest --rerun-tasks --offline --max-workers=2 --console=plain` (`exitCode=0`):
  - `:core:domain:jvmTest`: **۱۶۲** تست پاس (شامل تست‌های [BudgetTest.kt](../../core/domain/src/commonTest/kotlin/com/kazemieh/domain/usecase/BudgetTest.kt) و [FakeTransactionRepository.kt](../../core/domain/src/commonTest/kotlin/com/kazemieh/domain/usecase/FakeTransactionRepository.kt)).
  - `:core:database:jvmTest`: **۹۵** تست پاس (شامل `migration37To38BackfillsLegacySeriesAndSeriesDeleteKeepsOtherSeriesAndTransactions` در [BudgetAndDebtAlertQueryTest.kt](../../core/database/src/jvmTest/kotlin/com/kazemieh/database/BudgetAndDebtAlertQueryTest.kt)).
  - `:core:data:jvmTest`: **۲۳** تست پاس.
  - `:core:designsystem:jvmTest`: **۳** تست پاس (اعتبارسنجی فرمت رشته‌های سه‌زبانه).
  - `:feature-share:budget:jvmTest`: **۵** تست پاس در [BudgetViewModelTest.kt](../../feature-share/budget/src/jvmTest/kotlin/com/kazemieh/budget/ui/list/BudgetViewModelTest.kt) (از جمله حذف تیک نامزد کپی، انصراف بی‌اثر، محافظ دوبارلمس، کپی متوالی به ماه بعد و جداسازی حذف تک‌دوره در برابر حذف سریِ هم‌دسته).
- `.\gradlew.bat :feature-share:budget:clean :app:assembleDirectDebug --no-build-cache --offline --max-workers=2 --console=plain`: موفق (`BUILD SUCCESSFUL`).

## نتایج آزمون دستگاهی روی `FinTrack_QA_API31` / API 31

| سناریو | نتیجهٔ واقعی |
|---|---|
| ارتقای واقعی نسخهٔ ۳۷ ← ۳۸ روی دیتابیس مبنا | پس از نصب APK جدید روی دیتابیس v37 حاوی رکورد `id=1` (`categoryId=6`, `180000`, `YEARLY`, `sourceId=3`, `syncStatus=1`) و `۴` تراکنش فعال، `PRAGMA user_version = 38`، مقدار `seriesId = 6|YEARLY|3||` و هر ۴ تراکنش بدون دست‌خوردگی حفظ شدند. |
| کپی انتخابی، لغو بی‌اثر، محافظ دوبارلمس و کپی متوالی (`مهر` ← `آبان` ← `آذر`) | در `آبان` دیالوگ کپی دو بودجهٔ `خوراک` (`۱۸۰,۰۰۰`) و `حمل‌ونقل` (`۲۵۰,۰۰۰`) را با `تعداد: ۲ بودجه (۲ مورد انتخاب‌شده)` نشان داد. لمس «لغو» هیچ ردیفی نساخت. با برداشتن تیک `حمل‌ونقل` (`۱ مورد انتخاب‌شده`) و دو لمس سریع «کپی ۱ بودجه انتخابی»، فقط `۱` بودجهٔ `خوراک` (`id=4`) با `seriesId` همسان (`ser_1796454704730_851516`) در `آبان` ایجاد شد و مصرف واقعی `۱۳۷,۰۰۰ از ۱۸۰,۰۰۰ ت` (`۷۶٪`) را نشان داد. پس از رفع باگ کانال، کپی متوالی به `آذر` (`id=5`) با اسنک‌بار `بودجه‌های انتخابی با موفقیت کپی شدند` و دو لمس سریع بدون تکرار پاس شد. |
| شیت حذف بدون پیش‌انتخاب و حذف فقط همین دوره | در شیت حذف `خوراک` در `مهر` هیچ‌یک از دو گزینهٔ رادیویی در حالت پیش‌فرض انتخاب نبودند (`selected=false`) و دکمهٔ «حذف» غیرفعال (`enabled=false`) بود. پس از انتخاب «فقط این دوره» و حذف، تنها `id=2` (`syncStatus=2`) حذف شد و `id=4` (`آبان`)، `id=3` (`حمل‌ونقل`) و `id=1` (`YEARLY`) فعال (`syncStatus=1`) ماندند. |
| حذف سری مشخص با حفظ بودجهٔ دیگر هم‌دسته و تراکنش‌های تاریخی | در `آذر`، انتخاب «همهٔ دوره‌های این بودجه» و حذف، هر دو دورهٔ فعال سری ماهانهٔ `خوراک` (`id=4` و `id=5`) را `syncStatus=2` کرد، در حالی که بودجهٔ سالانهٔ همان دسته (`id=1`، `categoryId=6`، `YEARLY`, `seriesId=6|YEARLY|3||`) و `حمل‌ونقل` (`id=3`) با `syncStatus=1` و هر `۴` تراکنش تاریخی (`transactions = 4`) کاملاً دست‌نخورده باقی ماندند. |

## بازیابی نهایی محیط

پس از پایان QA، snapshot موقت `qa_bud02_pre` بازیابی و حذف شد، وضعیت شبکه و سکوت (`wifi_on=0`، `mobile_data=0`، `zen_mode=0`) تأیید گردید، APK نهایی (`F08312E3...`) روی امولاتور نصب و با اجرای تمیز به نسخهٔ دیتابیس `38` (`id=1|6|180000|YEARLY|1774038600000|3|6|YEARLY|3|||1` و `۴` تراکنش فعال) بازگردانده شد.
