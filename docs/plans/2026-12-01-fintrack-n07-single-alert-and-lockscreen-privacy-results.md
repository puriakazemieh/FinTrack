# N-07 — هشدار یک‌بارهٔ رویداد تازه و حریم خصوصی صفحهٔ قفل

۱ دسامبر ۲۰۲۶؛ مبنا `82fe7eb262817b4d2c9954621ecbb31c740c337f` (شاخهٔ `codex/fintrack-design-unification`)، محیط `FinTrack_QA_API31` / Android API 31 (`emulator-5554`)، زبان فارسی (`fa`)، تم `GLASS_DARK`، شبکه خاموش و `zen_mode=0`. بیلد اصلاح‌شدهٔ `DirectDebug`: `app/build/outputs/apk/direct/debug/app-direct-debug.apk` (SHA-256: `f0b06d5be5fda74dc095982c422f88f23f850ae6141bb3229fb58c66c0f5f748`).

---

## ۱. بازتولید اشکال پیش از اصلاح (حریم خصوصی صفحهٔ قفل)

روی نسخهٔ مبنا (`82fe7eb2`) پیش از تغییر کد (`n07-probe-live.cjs`):
- **مکان‌یابی ریشه در `AndroidNotificationManager.kt`:** متد `isLockscreenSensitiveHidden()` برابر `isHideLockscreenPrefEnabled() && isKeyguardLockedProvider()` بود. با اینکه `setPublicVersion(...)` و `VISIBILITY_PRIVATE` روی کارت‌ها ست می‌شد، در اندروید ۱۲ (API 31) مقدار پیش‌فرض سیستم `lock_screen_allow_private_notifications = 1` است؛ بنابراین SystemUI نسخهٔ `publicVersion` را نادیده گرفته و مستقیماً `android.text` کارت را روی صفحهٔ قفل نشان می‌داد.
- **بازتولید واقعی نشت روی صفحهٔ قفل (`n07-probe-l3-lockscreen.xml`):**
  - با فعال‌بودن تنظیم «مخفی‌سازی جزئیات در صفحه قفل» (`PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE = true`)، پیامک بانکی `N07-L3-UNLOCKED` (`550,000 ریال`) در حالت **باز بودن گوشی** دریافت شد (`id=37`).
  - بلافاصله پس از قفل‌کردن صفحه (`KEYCODE_POWER` + PIN `1234`)، صفحهٔ قفل متن حساس **`تراکنش بلو بانک: ۵۵,۰۰۰ تومان`** را به‌صورت آشکار نمایش داد (`L3 leaks ۵۵,۰۰۰ or بلو on lockscreen: true`).
  - همین الگو تمام هشدارهای صادرشده در حالت باز (به‌ویژه `CHANNEL_BUDGET` هنگام ثبت تراکنش در اپ، و `CHANNEL_INSTALLMENT` / `CHANNEL_CHEQUE` / `CHANNEL_DEBT` / `CHANNEL_FIXED_EXPENSE` / `CHANNEL_SHOPPING`) را هنگام قفل‌شدن بعدی صفحه در معرض نشت قرار می‌داد.

---

## ۲. تغییرات اصلاحی و پوشش آزمون

1. **`feature-share/notifications/src/androidMain/kotlin/com/kazemieh/notifications/AndroidNotificationManager.kt`:**
   - `isLockscreenSensitiveHidden()` به `isHideLockscreenPrefEnabled()` اصلاح شد تا با روشن‌شدن «مخفی‌سازی جزئیات در صفحه قفل»، متن اصلی کارت (`displayMessage`) در کنار `setPublicVersion(buildPublicVersion(channelId))` همواره محافظت شود و هرگز با تفاوت زمان رسیدن (قفل یا باز بودن گوشی هنگام تحویل) و تنظیم پیش‌فرض OS روی صفحهٔ قفل نشت نکند.
   - `NotificationManager.CHANNEL_SHOPPING` نیز به شاخهٔ پنهان‌سازی در `showNotificationInternal` اضافه شد.
2. **`app/src/androidTest/java/com/kazemieh/fintrack/N07SingleAlertAndPrivacyInstrumentation.kt`:**
   - آزمون ابزارآزمایی ۴ بخشی برای بازسازی Activity (`MainActivity.recreate()` + حذف‌شدن پس از سوایپ)، به‌روزرسانی همان کارت با `FLAG_ONLY_ALERT_ONCE` و حذف تکرار بودجه در همان سطح (۸۴٪ ← ۹۲٪ ← ۱۰۳٪ ← ۱۱۰٪)، `retry` کار زمان‌بندی‌شدهٔ `NotificationWorker` (`runAttemptCount = 1` پس از `delivered_work_<uuid> = true` حتی پس از سوایپ کارت)، و حریم خصوصی پیامک/مبلغ/یادداشت قفل‌شده.

---

## ۳. نتایج تأیید پس از اصلاح

### ۳.۱ آزمون‌های واحد و ابزارآزمایی روی بیلد اصلاح‌شده
- **`.\gradlew.bat :core:domain:jvmTest`:** **۱۶۲ از ۱۶۲ آزمون پاس** (`0` شکست، `0` خطا، `0` ردشده).
- **`N07SingleAlertAndPrivacyInstrumentation`** (`adb -s emulator-5554 shell am instrument -w com.kazemieh.fintrack.test/com.kazemieh.fintrack.N07SingleAlertAndPrivacyInstrumentation`): **۴ از ۴ پاس** (`failures=0`, `INSTRUMENTATION_CODE: -1`):
  - `activityRecreationQuickAddSingleAlert=true`
  - `sameCardUpdateOnlyAlertOnce=true`
  - `budgetSameTierDeduped=true`
  - `workRetrySuppressedAfterDelivery=true`
  - `lockedNoteRedactedEvenWhenPrefOff=true`
  - `privateModeRedactsSmsAmountsAndNotesEvenWhenUnlocked=true`
- **`NotificationIdentityInstrumentation`** (رگرسیون استقلال روی `AndroidNotificationManager` اصلاح‌شده): **۹ از ۹ پاس** (`failures=0`, `INSTRUMENTATION_CODE: -1`).

### ۳.۲ آزمون واقعی UI، چرخش صفحه، بودجه و صفحهٔ قفل با PIN (`n07-qa-full.cjs`)
1. **بازسازی Activity (`quick_add`, `id=9001`):**
   - پس از فعال‌سازی از «تنظیمات اعلان» (`mCreationTimeMs=1796131846995`, `flags=0x18`) و چرخش صفحه (`user_rotation 1 -> 0` روی `MainActivity`)، در `dumpsys notification` کارت تکراری ساخته نشد، `mCreationTimeMs` ثابت ماند، `flags=0x18` حفظ شد و **`mIsInterruptive=false`** ثبت شد (بدون بنر/صدای دوم).
2. **به‌روزرسانی همان کارت و سرکوب سطح تکراری بودجه:**
   - تراکنش اول روی `Blu Work` / `خوراک` (`۱۵,۰۰۰` تومان ← `۸۴٪`): کارت `fintrack:budget_reminders:1` با `mCreationTimeMs=1796131861552` و `mUpdateTimeMs=1796131861552` صادر شد.
   - تراکنش دوم (`۱۰,۰۰۰` تومان ← `۹۰٪` در همان آستانهٔ ۸۰–۹۹٪): `mUpdateTimeMs` و متن کارت دقیقاً روی `1796131861552` ثابت ماند و هیچ هشدار/بنر دومی تولید نشد.
   - به‌روزرسانی مستقیم همان `(tag, id)` در ابزارآزمایی نیز متن را درجا بدون ساخت کارت دوم و با حفظ `FLAG_ONLY_ALERT_ONCE` به‌روز کرد.
3. **تلاش مجدد کار زمان‌بندی‌شده (`NotificationWorker` retry):**
   - در اجرای اول (`runAttemptCount=0`) کلید `delivered_work_<uuid>=true` در `fintrack_notification_delivery` ثبت و اعلان یادداشت صادر شد؛ پس از سوایپ/لغو کارت و فراخوانی مجدد با `runAttemptCount=1` روی همان `UUID`, Worker با `Result.success()` بدون بازنشر کارت یا هشدار مجدد پایان یافت.
4. **حریم خصوصی صفحهٔ قفل (PIN `1234`, `deviceLocked=true`):**
   - **تنظیم خاموش (`PREF_NOTIF_HIDE_LOCKSCREEN_SENSITIVE=false`):** روی صفحهٔ قفل واقعی (`n07-final-l1-lockscreen.xml`) جزئیات SMS (`تراکنش بلو بانک: ۳۳,۰۰۰ تومان`) و بودجه (`شما 84 درصد از بودجه دسته خوراک را مصرف کرده‌اید.`) با `publicNotification=None` نمایش داده شدند؛ با این حال **یادداشت قفل‌شده** (`isLocked=true`) از مسیر واقعی `WorkManager` حتی با خاموش‌بودن تنظیم همواره پیام عمومی (`یک یادداشت قفل‌شده یادآور دارد.`) نشان داد و عنوان/متن مخفی را لو نداد.
   - **تنظیم روشن + دریافت در حالت قفل (`L2`, `n07-final-l2-lockscreen.xml`):** SMS `N07-FINAL-L2` (`440,000 ریال`) روی صفحهٔ قفل فقط `یک پیامک بانکی جدید شناسایی شد.` را همراه با `publicNotification` عمومی نشان داد (بدون `۴۴,۰۰۰` یا نام `بلو`).
   - **تنظیم روشن + دریافت در حالت باز و سپس قفل‌کردن صفحه (`L3`, `n07-final-l3-lockscreen.xml`):** SMS `N07-FINAL-L3` (`550,000 ریال`) روی صفحهٔ قفل فقط **`یک پیامک بانکی جدید شناسایی شد.`** را نشان داد و **هیچ اثری از `۵۵,۰۰۰` یا `بلو` روی صفحهٔ قفل دیده نشد**.
   - **تنظیم روشن + ارتقای بودجه به سطح ۲ (`۱۰۳٪`) در حالت باز و سپس قفل‌کردن (`n07-final-bud103-lockscreen.xml`):** کارت بودجه به سطح ۲ (`flags=0x10`) ارتقا یافت اما بدون درصد یا مبلغ (`مصرف بودجه دسته خوراک به آستانه هشدار رسید.`) و با `publicNotification` عمومی منتشر شد و روی قفل هیچ درصدی لو نرفت.

---

## ۴. بازیابی مبنا

پس از پایان آزمون‌ها، snapshot مبنای `FTQA_N07_1796130679546` بازیابی و حذف شد (`restored: true, tableCount: 35, preferencesIdentical: true`) و نسخهٔ اصلاح‌شدهٔ `app-direct-debug.apk` روی امولاتور نصب ماند. پوشهٔ `app/direct/release` هیچ تغییری نداشته است و تمام خروجی‌های خام و تصاویر قفل در `.artifacts/fintrack-2026-12-01/` نگهداری شده‌اند.
