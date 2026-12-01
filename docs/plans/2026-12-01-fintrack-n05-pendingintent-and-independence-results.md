# N-05 — مقصدهای PendingIntent مستقیم، استقلال کارت‌ها، اکشن‌ها، لغو بازکردن قفل و سوایپ

۱ دسامبر ۲۰۲۶؛ مبنا `84641029287ef8ab59704a95a35b5ec3f98e319e` (شاخهٔ `codex/fintrack-design-unification`)، ساخت `DirectDebug` (SHA-256: `6e8d154e4bd3faaf9c7a43a47a5d1613f5f8e28e3dae4d57d7a0d8fde04705f2`) روی `FinTrack_QA_API31` / API 31 (`emulator-5554`)، زبان فارسی (`fa`)، تم `GLASS_DARK`، شبکه خاموش و `zen_mode=0`.

## ۱. بررسی معماری و پیاده‌سازی در سورس

- **`getClickPendingIntent` (`AndroidNotificationManager.kt:274-294`):** تمام مقصدهای لمس بدنه و اکشن‌های ناوبری (`ویرایش` SMS، `مدیریت` چک/بدهی و `افزودن` ثبت سریع) مستقیماً از `PendingIntent.getActivity(...)` با `FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE` و `Intent.ACTION_VIEW` روی launcher Activity (`MainActivity`) استفاده می‌کنند. هر URI همراه با `notificationTag` یکتای خود کارت ساخته می‌شود تا هم‌زمانی چند کارت با `PendingIntentRecord` مستقل حفظ شود.
- **`getDismissPendingIntent` (`AndroidNotificationManager.kt:296-309`):** callback سوایپ هر کارت با `Intent("com.kazemieh.notifications.ACTION_DISMISSED")` روی `fintrack-notification://dismiss/<tag>` و `requestCode = id + 5000` ساخته می‌شود. هیچ تراکنش، پرداخت یا مصرف پیش‌نویسی در `NotificationActionReceiver` برای `ACTION_DISMISSED` انجام نمی‌شود (`CHANNEL_QUICK_ADD` فقط `quick_add_dismissed=true` می‌گذارد).
- **اکشن‌های غیرمالی (`IGNORE`) و محافظ قفل:**
  - SMS (`SmsActionReceiver.kt`): `ignoreSmsDraft(id)` فقط `ignoredAt` را ثبت کرده و دقیقاً همان `(tag, id)` را لغو می‌کند؛ `isUsed=0` باقی می‌ماند و هیچ تراکنشی ثبت نمی‌شود.
  - چک و بدهی (`NotificationActionReceiver.kt:95-100`): فقط `cancelCard()` را برای دقیقاً همان `(tag, notification_id)` صدا می‌زنند و هیچ تغییری روی وضعیت چک/بدهی یا تراکنش‌ها نمی‌دهند.
  - قسط (`AndroidNotificationManager.kt:541-598`): `ثبت سریع` با `setAuthenticationRequired(true)` قفل امن را پیش از ارسال broadcast الزامی می‌کند؛ `نادیده گرفتن` (`requestCode = id + 3000`) با `EXTRA_INSTALLMENT_VERSION` فقط همان کارت را می‌بندد.
  - نکتهٔ ممیزی جزئی: شاخه‌های قدیمی `ACTION_MANAGE` و `ACTION_CONTENT_CLICK` در `NotificationActionReceiver.kt:59-85` بلااستفاده‌اند چون همهٔ ناوبری‌ها اکنون مستقیم با `PendingIntent.getActivity` انجام می‌شوند.

## ۲. آزمون‌های واحد و ابزارآزمایی هویت اعلان‌ها

- **آزمون واحد دامنه:** `.\gradlew.bat :core:domain:jvmTest --rerun-tasks --offline --console=plain` ← **۱۶۲ از ۱۶۲ آزمون پاس** (`0` شکست، `0` خطا، `0` ردشده؛ شامل `NotificationIdentityTest`, `SmsNotificationCleanupTest` و آزمون‌های زمان‌بندی/اقساط/بودجه).
- **آزمون ابزارآزمایی Android روی `FinTrack_QA_API31` / API 31:** `adb -s emulator-5554 shell am instrument -w com.kazemieh.fintrack.test/com.kazemieh.fintrack.NotificationIdentityInstrumentation` ← **۹ از ۹ آزمون پاس** (`failures=0`, `INSTRUMENTATION_CODE: -1`)؛ شامل هم‌زمانی ۹ نوع اعلان با `id=9001` یکسان، برخورد `id` در دو SMS با `Long > Int.MAX_VALUE` و استقلال کامل `deleteIntent` و `contentIntent`.

## ۳. آزمون‌های واقعی UI، اکشن، لغو بازکردن قفل و سوایپ روی API 31

مبنای پیش از اجرا در DB زنده: `transactions = 4`، ماندهٔ حساب‌ها: `TestBank = -150000 IRT`, `Blu Personal = 0 IRT`, `Blu Work = -137000 IRT`, `USD QA = 0 USD`. تمام مقایسه‌های DB مستقیم از `databases/fintrack.db` به همراه `-wal`/`-shm` خوانده شدند.

### ۳.۱ دو پیامک بانکی هم‌زمان (فاز A)
- ارسال هم‌زمان `N05-SMS-A` (`۱۱,۰۰۰` تومان، `draft=35`) و `N05-SMS-B` (`۲۲,۰۰۰` تومان، `draft=36`) دو کارت و `PendingIntentRecord` کاملاً مستقل در `dumpsys` ساخت (`startActivity`: `75b94d6` در برابر `381e2cc`؛ `broadcastIntent`: `cdbc357` در برابر `75364ff`).
- **دکمهٔ «نادیده گرفتن» روی SMS A:** فقط کارت `35` حذف شد و کارت `36` دست‌نخورده در پنل ماند. در DB، `draft=35` مقدار `ignoredAt` گرفت و `isUsed=0` ماند، `draft=36` بی‌تغییر ماند، `transactions = 4` و ماندهٔ تمام منابع دقیقاً ثابت ماندند.
- **دکمهٔ «ویرایش» روی SMS B:** با `PendingIntent.getActivity` مستقیماً صفحهٔ «ثبت تراکنش جدید» با مبلغ ازپیش‌پرشدهٔ `۲۲,۰۰۰` تومان باز شد. پس از بستن فرم بدون ذخیره، کارت `36` بسته شد و `transactions = 4` بدون تغییر باقی ماند.

### ۳.۲ هفت اعلان هم‌زمان + دو چک هم‌زمان + دو بدهی/طلب هم‌زمان + میان‌بر ثبت سریع (فاز B1/B2)
با تحریک مسیر واقعی UI و انتظار برای سررسید Worker واقعی (`۱۵:۵۵`):
- **۷ اعلان هم‌زمان فعال در `dumpsys` با `id`/`tag`/`contentIntent`/`deleteIntent` یکتا:**
  - `check1`: `id=742313659`, `tag=fintrack:cheque_reminders:2` (`۲۱,۰۰۰` تومان)
  - `check2`: `id=742313660`, `tag=fintrack:cheque_reminders:3` (`۲۲,۰۰۰` تومان)
  - `debt1`: `id=-1335742583`, `tag=fintrack:debt_reminders:5` (`۳۱,۰۰۰` تومان بدهی)
  - `debt2`: `id=-1335742582`, `tag=fintrack:debt_reminders:6` (`۳۲,۰۰۰` تومان طلب)
  - `installment`: `id=-941127956`, `tag=fintrack:installment_reminders_v4:2` (`QA_N05_INST` · `۱۵,۰۰۰` تومان)
  - `quick_add`: `id=9001`, `tag=fintrack:quick_add:9001`
  - `sms C`: `id=37`, `tag=fintrack:sms_detection:37` (`N05-SMS-SWIPE` · `۴۴,۰۰۰` تومان)
- **دو چک هم‌زمان:**
  - **دکمهٔ «نادیده گرفتن» روی چک اول (`۲۱,۰۰۰`):** فقط `check1` حذف شد و `check2` (`۲۲,۰۰۰`) در پنل باقی ماند؛ `check_table` هر دو `status=PENDING`، `transactions = 4` و ماندهٔ حساب‌ها بی‌تغییر ماندند.
  - **دکمهٔ «مدیریت» روی چک دوم (`۲۲,۰۰۰`):** مستقیماً صفحهٔ ویرایش چک با رقم `۲۲,۰۰۰` تومان باز شد (`transactions = 4`).
- **دو بدهی و طلب هم‌زمان:**
  - **دکمهٔ «نادیده گرفتن» روی بدهی اول (`۳۱,۰۰۰`):** فقط `debt1` حذف شد و `debt2` (`۳۲,۰۰۰` طلب) باقی ماند؛ در جدول `debt` هر دو `isSettled=0`، `transactions = 4` و مانده‌ها ثابت ماندند.
  - **دکمهٔ «مدیریت» روی طلب دوم (`۳۲,۰۰۰`):** صفحهٔ «مدیریت بدهی‌ها و مطالبات شما» روی تب «طلب (بستانکار)» با مبلغ `۳۲,۰۰۰` و شخص `TestPerson` باز شد (`transactions = 4`).
- **دکمهٔ «افزودن» روی میان‌بر ثبت سریع (`quick_add`):** فرم خالی «ثبت تراکنش جدید» را باز کرد و هیچ تراکنشی ثبت نشد (`transactions = 4`).

### ۳.۳ سوایپ در پنل + شروع سرد + لمس بدنه (فاز B2 و B4)
- **سوایپ در پنل روی `N05-SMS-SWIPE` (`draft=37`, `۴۴,۰۰۰`) و `quick_add`:** هر دو کارت از `dumpsys notification` حذف شدند؛ `quick_add_dismissed=true` ثبت شد؛ `draft=37` همچنان `isUsed=0, ignoredAt=null` باقی ماند؛ `transactions = 4` و ماندهٔ حساب‌ها کاملاً ثابت ماندند. پس از `force-stop` و **شروع سرد** (`am start -W MainActivity`) هیچ‌یک از کارت‌های سوایپ‌شده برنگشتند.
- **لمس بدنه روی `SMS 38` (`۵۵,۰۰۰` تومان):** مستقیماً «ثبت تراکنش جدید» را با زیرتیتر `پیش‌نویس از پیامک بانکی · بلو بانک` و مبلغ `۵۵,۰۰۰` تومان باز کرد؛ پس از بستن بدون ذخیره `transactions = 4` و مانده‌ها ثابت ماندند.

### ۳.۴ صفحهٔ قفل با PIN (`1234`): لغو بازکردن قفل و سوایپ روی قفل (فاز B3 و B4)
با قفل فعال PIN (`locksettings set-pin 1234`, `deviceLocked=true`) و دو اعلان فعال (`QA_N05_INST2` در `installment_reminders_v4:3` و دو SMS `N05-SMS-LOCK` / `N05-SMS-LOCK2`):
- **لمس بدنهٔ `N05-SMS-LOCK2` (`۶۶,۰۰۰`) و لغو بازکردن قفل (`KEYCODE_BACK`):** صفحه‌کلید PIN (`keyguard_pin_view`) ظاهر شد؛ پس از انصراف، دستگاه قفل ماند، کارت `۶۶,۰۰۰` در پنل/قفل باقی ماند، `transactions = 4` و مانده‌ها بدون تغییر بودند.
- **لمس دکمهٔ «ثبت سریع» قسط `QA_N05_INST2` (`setAuthenticationRequired(true)`) و لغو بازکردن قفل (`KEYCODE_BACK`):** سیستم بلافاصله درخواست PIN کرد و پس از انصراف، پرداخت اجرا **نشد** (`paidInstallments=0`, `transactions = 4`, مانده‌ها ثابت) و کارت `QA_N05_INST2` همچنان فعال ماند.
- **سوایپ روی صفحهٔ قفل (`۶۶,۰۰۰` تومان، در حالت `deviceLocked=true`):** کارت `۶۶,۰۰۰` از لیست اعلان‌ها حذف شد، `draft=39` (`isUsed=0, ignoredAt=null`)، `transactions = 4` و ماندهٔ حساب‌ها بدون تغییر ماندند.
- **دکمهٔ «نادیده گرفتن» روی `QA_N05_INST2` (پس از بازکردن قفل):** پس از ورود PIN واقعی و بازشدن صفحهٔ قفل، زدن «نادیده گرفتن» فقط کارت `QA_N05_INST2` را بست، `SMS 38` (`۵۵,۰۰۰`) باقی ماند، `paidInstallments=0`, `transactions = 4` و ماندهٔ حساب‌ها ثابت ماندند. (نکتهٔ محیط آزمون: پیش از آنکه PIN واقعاً از روی کیپد لمس شود، overlay قفل روی `NotificationShade` مانع تحویل تاچ شد که با بازکردن کامل قفل، دکمه بلافاصله کار کرد.)

## ۴. بازیابی مبنا

پس از اتمام تمام آزمون‌ها، snapshot مبنای `FTQA_N05_1796127336036` بازیابی و حذف شد؛ تطابق کامل **۳۵ جدول SQLite** و هر دو فایل `shared_prefs` (`preferencesIdentical=true`) تأیید شد. پوشهٔ `app/direct/release` هیچ تغییری نداشته است. شواهد و خروجی‌های خام در `.artifacts/fintrack-2026-12-01/` ذخیره شده‌اند.
