# QA-N3 و QA-N3a — هشدار بودجه و انطباق دقیق بازه/آستانه

۵ دسامبر ۲۰۲۶؛ مبنای کد `e093c1dd` (همراه با تغییرات `BUD-01`/`BUD-02` و اصلاحات `QA-N3a`)، `DirectDebug`، امولاتور `FinTrack_QA_API31` / API 31، زبان فارسی (RTL)، تم فعلی `GLASS_DARK`، شبکه خاموش (`wifi_on=0`، `mobile_data=0`، `zen_mode=0`) و بدون دسترسی Firebase. APK آزموده‌شده: `app/build/outputs/apk/direct/debug/app-direct-debug.apk` با SHA-256 `E0398C34F5AB2D81508AC9E31F305E6C8D48D46419AC3E97FB3604C219304977`.

> طبق سیاست آزمون تک‌نسخه‌ای ۲۳ نوامبر ۲۰۲۶، آزمون روی همان نسخهٔ منتخب (`FinTrack_QA_API31` / API 31)، فارسی و تم فعلی انجام شد؛ مجوز زمان اجرای `POST_NOTIFICATIONS` در API 31 وجود ندارد (غیردر دسترس/اجرانشده در این API) و تأیید شنیداری پیشین کاربر در `QA-AUDIO` محفوظ است.

## بازتولید، ریشه‌یابی و اصلاحات `QA-N3a`

- **زمینه و شکاف‌های واقعی کد:** کوئری `getMatchingBudgetsWithProgress` پیش‌تر بازهٔ متناسب هر دوره (`DAILY`/`WEEKLY`/`MONTHLY`/`YEARLY`) و فیلترهای منبع/تگ/شخص را پوشش می‌داد، اما دو شکاف باقی مانده بود:
  1. **خطای گردشدن ممیز شناور در آستانه و نمایش:** در `AddTransactionUseCase` بررسی آستانه با `budgetProgress.progress >= 0.8f` و محاسبهٔ درصد با `(budgetProgress.progress * 100).toInt()` انجام می‌شد (هم‌چنین در `BudgetRow` مقدار `(item.progress * 100).toInt()` استفاده می‌شد). در مبالغ بزرگ یا مرزهای دقیق، `Float` موجب گردشدن به بالا می‌شد (برای نمونه `79,999,999 / 100,000,000` در IEEE-754 به `0.8f` = `80%` و `99,999,999 / 100,000,000` به `1.0f` = `100%` گرد می‌شد).
  2. **ارزیابی‌نشدن هشدار هنگام ویرایش تراکنش:** در `UpdateTransactionUseCase` پس از ویرایش تراکنش هزینه، بررسی آستانهٔ بودجه فراخوانی نمی‌شد.
- **اصلاحات اعمال‌شده:**
  - افزودن [`exactPercentage`](method://com.kazemieh.common.model.BudgetWithProgress#exactPercentage) به [Budget.kt](../../core/common/src/commonMain/kotlin/com/kazemieh/common/model/Budget.kt) با تقسیم صحیح کف `(spentAmount * 100L) / amount` (و پشتیبان امن سرریز) برای پرهیز از خطای گردشدن `Float`.
  - یکسان‌سازی بررسی و صدور هشدار در [`triggerMatchingBudgetAlerts`](method://com.kazemieh.domain.usecase#triggerMatchingBudgetAlerts) در [AddTransactionUseCase.kt](../../core/domain/src/commonMain/kotlin/com/kazemieh/domain/usecase/AddTransactionUseCase.kt) با استفاده از `exactPercentage()` و شرط `percentage >= 80`.
  - اتصال ارزیابی هشدار بودجه در [UpdateTransactionUseCase.kt](../../core/domain/src/commonMain/kotlin/com/kazemieh/domain/usecase/UpdateTransactionUseCase.kt) (برای تراکنش هزینه پس از موفقیت ثبت) و به‌روزرسانی تزریق DI در [DomainModule.kt](../../core/domain/src/commonMain/kotlin/com/kazemieh/domain/di/DomainModule.kt).
  - هم‌راستاکردن نمایش درصد در `BudgetRow` داخل [BudgetScreen.kt](../../feature-share/budget/src/commonMain/kotlin/com/kazemieh/budget/ui/list/BudgetScreen.kt) با `item.exactPercentage()`.

## آزمون‌های خودکار (Gradle JVM / SQLite)

همهٔ آزمون‌های زیر با خروج `0` پاس شدند:

- `:core:domain:jvmTest`: **۱۶۳ تست** (۰ خطا/ردشده) — شامل تست `exactPercentageAvoidsFloatRoundingAtThresholdBoundariesAndRespectsAlertToggle` در [BudgetAlertAndPeriodTest.kt](../../core/domain/src/commonTest/kotlin/com/kazemieh/domain/usecase/BudgetAlertAndPeriodTest.kt) (پوشش مرز `79,999,999 / 100,000,000` بدون هشدار، `99,999,999 / 100,000,000` به‌صورت `99%` در سطح اول، `isAlertEnabled=false` و ویرایش از هزینه به درآمد).
- `:core:database:jvmTest`: **۹۶ تست** (۰ خطا/ردشده) — شامل تست `annualBudgetAggregatesAcrossMonthsAndMatchesAlongsideMonthlyBudget` در [BudgetAndDebtAlertQueryTest.kt](../../core/database/src/jvmTest/kotlin/com/kazemieh/database/BudgetAndDebtAlertQueryTest.kt) (تجمیع هزینه‌های ماه‌های قبل در بودجهٔ سالانه، نادیده‌گرفتن منبع اشتباه و تطبیق هم‌زمان با بودجهٔ ماهانه).
- `:core:data:jvmTest`: **۲۳ تست** (۰ خطا/ردشده).
- `:feature-share:ledger:jvmTest`: **۱۳ تست** (۰ خطا/ردشده).
- `:feature-share:budget:jvmTest`: **۵ تست** (۰ خطا/ردشده).

## نتایج آزمون دستگاهی `QA-N3` روی `FinTrack_QA_API31` / API 31

| # | سناریو و محرک واقعی | نتیجهٔ واقعی و شواهد |
|---|---|---|
| ۱ | کنترل منفی منبع اشتباه (`TestBank`، تراکنش `id=5` به مبلغ `10,000` تومان در دستهٔ `خوراک`) | `0` هشدار بودجه و `0` کلید `budget_alert_*` در ترجیحات تحویل؛ بودجهٔ سالانهٔ مبنا (`id=1` روی `Blu Work`) بدون تغییر ماند. |
| ۲ | کنترل منفی `isAlertEnabled = false` (بودجهٔ `id=2` `حمل‌ونقل` `100,000` `MONTHLY` روی `Blu Work` با هشدار خاموش، تراکنش `id=6` `85,000`) | با وجود عبور از آستانه (`85%`)، `0` هشدار و `0` کلید `budget_alert_*` تولید شد. |
| ۳ | ایجاد بودجهٔ ماهانهٔ دارای هشدار از UI (`id=3` `خوراک` `100,000` `MONTHLY` روی `Blu Work`، Alert روشن) | بودجه با `isAlertEnabled=1` در SQLite ثبت شد. |
| ۴ | آستانهٔ زیر ۸۰٪ و سپس عبور به سطح ۱ (`>=80%`) از مسیر ویرایش (`UpdateTransactionUseCase`) | تراکنش `id=7` (`6,000`، `79%` روی بودجهٔ `1`) `0` هشدار داد؛ پس از ویرایش از UI (`6,000 -> 10,000`)، اعلان سطح ۱ برای بودجهٔ `id=1` (`flags=0x18`, متن `شما 81 درصد از بودجه دسته خوراک را مصرف کرده‌اید.`) صادر شد. |
| ۵ | سرکوب هشدار تکراری در همان سطح (`Tier 1`) | با ثبت تراکنش `id=8` (`5,000`، رسیدن به `84%`) هیچ اعلان تازه‌ای جایگزین یا تکرار نشد و همان `NotificationRecord` حفظ ماند. |
| ۶ | سوایپ از پنل اعلان‌ها | سوایپ اعلان `id=1` کارت را پاک کرد (`0` اعلان فعال) و هیچ تغییر یا حذفی در دیتابیس رخ نداد. |
| ۷ | استقلال هم‌زمان دو بودجه + ارتقا به سطح ۲ (`>=100%`) | با ثبت تراکنش `id=9` (`70,000`)، هم‌زمان دو اعلان فعال صادر شد: بودجهٔ ماهانه `id=3` (`85%`, `flags=0x18`) و بودجهٔ سالانه `id=1` (`123%`, `flags=0x10`, مقدار `budget_alert_1_1774038600000="2:180000"`). |
| ۸ | لمس بدنه در حالت اپ باز | لمس اعلان `id=3` مستقیماً صفحهٔ `ویرایش بودجه` مربوط به `id=3` را باز کرد و اعلان `id=1` همچنان فعال ماند. |
| ۹ | سرکوب سطح ۲ و لمس بدنه در شروع سرد (`am kill`، بدون PID) | با تراکنش `id=10` (`15,000`)، بودجهٔ `id=1` (`131%`) سرکوب شد و بودجهٔ `id=3` به سطح ۲ (`100%`, `flags=0x10`) ارتقا یافت. پس از `am kill` (نبود فرایند)، لمس اعلان `id=3` اپ را سرد راه‌اندازی کرد و به `ویرایش بودجه` برای `id=3` رفت؛ دکمهٔ بازگشت به‌درستی به `BudgetScreen` برگشت. |
| ۱۰ | کلید درون‌برنامه‌ای «بودجه‌بندی» (`PREF_NOTIF_BUDGET_ENABLED = false`) | بودجهٔ `id=4` (`خرید` `100,000` `MONTHLY` روی `Blu Work`، Alert روشن) ساخته شد؛ با خاموش‌کردن `بودجه‌بندی` در `تنظیمات اعلان` و ثبت تراکنش `id=11` (`85,000`, `85%`)، `0` اعلان و `0` کلید `budget_alert_4_*` تولید شد؛ سپس دوباره روشن گردید. |
| ۱۱ | غیرفعال‌کردن قابلیت `ToolFeature.BUDGETS` در «مدیریت ابزارها و قابلیت‌ها» | پس از خاموش‌کردن `بودجه‌ها` و ویرایش `id=11` (`85k -> 86k`)، `0` اعلان و `0` کلید `budget_alert_4_*` تولید شد؛ سپس قابلیت دوباره روشن شد. |
| ۱۲ | ساعات سکوت درون‌برنامه‌ای (`22:00..14:00` پوشش‌دهندهٔ ساعت `12:02` دستگاه) | با فعال‌کردن `ساعات سکوت` و ویرایش `id=11` (`86k -> 87k`)، `0` اعلان و `0` کلید `budget_alert_4_*` صادر شد؛ سپس غیرفعال گردید. |
| ۱۳ | حریم خصوصی صفحهٔ قفل روشن (`pref_notif_hide_lockscreen_sensitive = true`) و سوایپ قفل | با ویرایش `id=11` (`87k -> 88k`) اعلان `id=4` (`tag=fintrack:budget_reminders:4`, `vis=PRIVATE`, متن `مصرف بودجه دسته خرید به آستانه هشدار رسید.` بدون درصد، و `publicVersion` عمومی `یک اعلان جدید دارید`) صادر شد. با PIN `1234` روی صفحهٔ قفل متن بدون درصد نمایش داده شد و سوایپ افقی با حفظ وضعیت قفل (`Device locked`, `showing=true`) و بدون دست‌خوردگی دیتابیس کارت را حذف کرد. |
| ۱۴ | لغو ورود PIN روی صفحهٔ قفل (بدون نشت مقصد) | اعلان `id=4` بازنشر شد (`101k` بودجه، `89k` هزینه، `vis=PRIVATE`)؛ دو لمس روی کارت در صفحهٔ قفل، صفحهٔ PIN (`keyguard_pin_view`) را باز کرد. با زدن `KEYCODE_BACK` دستگاه به صفحهٔ قفل (`showing=true`) برگشت و اعلان `id=4` باقی ماند؛ پس از ورود دستی PIN، اپ روی `خانه` ماند و به `ویرایش بودجه` نشت نکرد. |
| ۱۵ | حریم خصوصی صفحهٔ قفل خاموش (`pref_notif_hide_lockscreen_sensitive = false`) و ورود پس از PIN | با غیرفعال‌کردن `مخفی‌سازی جزئیات در صفحه قفل` و ارتقای مصرف (`102k` بودجه، `90k` هزینه)، کارت قفل درصد دقیق را نشان داد (`شما 88 درصد از بودجه دسته خرید را مصرف کرده‌اید.`, `publicNotification=None`) و با لمس اعلان و ورود PIN `1234` مستقیماً صفحهٔ `ویرایش بودجه` برای `id=4` (`خرید`, `۱۰۲,۰۰۰` تومان) باز شد؛ سپس قفل PIN پاک شد. |
| ۱۶ | کنترل‌های کانال و برنامه در اندروید (`Silent` / `Blocked` / `Global OFF`) | **نکتهٔ API 31:** دکمهٔ `تنظیمات کانال‌ها و صدا` صفحهٔ `AppNotificationSettingsActivity` را باز کرد که در حالت بیکار زیر `Categories` متن «این برنامه هنوز اعلانی ارسال نکرده» نشان می‌داد، ولی صفحهٔ مستقیم `CHANNEL_NOTIFICATION_SETTINGS` برای کانال `budget_reminders` (`یادآور بودجه`) و نیز `dumpsys notification` (۹ کانال) کامل در دسترس بودند. در `Silent` (`mImportance=2`، بودجه `103k`/`91k`): اعلان `id=4` با `requestedImportance=4`, `naturalImportance=2`, `mRecentlyIntrusive=false`, `airtimeCount=0` (بدون heads-up/صدا) ثبت شد. در `Blocked` (`mImportance=0`, `104k`/`92k`): `0` اعلان فعال. در خاموش‌کردن کل اپ (`importance=NONE`, `105k`/`93k`): `0` اعلان فعال. سپس هر دو بازگردانده شدند. |
| ۱۷ | حالت مزاحم‌نشدن سیستم (`zen_mode=1` / Priority DND) | با فعال‌کردن `cmd notification set_dnd priority` و ویرایش بودجه/هزینه (`106k`/`94k`)، اعلان `id=4` با `mIntercept=true`، `mSuppressedVisualEffects=511` و `airtimeCount=0` و لاگ `intercepted: ...!priority` ثبت و سپس `zen_mode=0` بازگردانده شد. |

## بازیابی نهایی محیط و تأیید سلامت پس از بازگشت

- snapshot موقت `qa_n3_pre` بازیابی و حذف شد (`avd snapshot list` تنها شامل `FTQA_N05_BASELINE`، `FTQA_CLEAN_UPGRADED` و `default_boot`).
- امولاتور به‌صورت سرد راه‌اندازی، `app-direct-debug.apk` نصب و وضعیت نهایی کنترل شد:
  - `wifi_on=0`، `mobile_data=0`، `zen_mode=0`، `locksettings get-disabled = true`، `screen_off_timeout=2147483647`.
  - `PRAGMA user_version = 38` و `35` جدول؛ در جدول `budget` تنها رکورد مبنای `1|6|180000|YEARLY|1774038600000||3||1|1795509485330|1|IRT|6|YEARLY|3||` و در `transactions` همان ۴ تراکنش مبنا (`-۲۸۷,۰۰۰` تومان روی `خانه`).
  - فایل `fintrack_notification_delivery.xml` فاقد هرگونه کلید `budget_alert_*` و `dumpsys notification` با `0` اعلان فعال بود. فایل‌های موقت `/sdcard/qa_n3*` و `scratch/qa_n3_*.png` پاک شدند.
