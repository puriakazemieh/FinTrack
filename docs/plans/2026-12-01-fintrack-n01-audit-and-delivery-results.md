# N-01 — بازسرشماری تولیدکنندگان اعلان و آزمون تحویل واقعی

۱ دسامبر ۲۰۲۶؛ مبنا `59ed5abc5fad5802062267220ae34fc6cb8b67f4` (شاخهٔ `codex/fintrack-design-unification`)، ساخت `DirectDebug` (SHA-256: `6e8d154e4bd3faaf9c7a43a47a5d1613f5f8e28e3dae4d57d7a0d8fde04705f2`) روی `FinTrack_QA_API31` / API 31 (`emulator-5554`)، زبان فارسی (`fa`)، تم `GLASS_DARK`، شبکه خاموش و `zen_mode=0`.

## ۱. ممیزی کامل سورس و تغییرات نسبت به ۱۷ نوامبر

- کل کد مخزن (`NotificationManager.kt`، `AndroidNotificationManager.kt`، `NotificationWorker.kt`، `NotificationActionReceiver.kt`، `BottombarNavigation.kt`، `MainActivity.kt` و همهٔ تولیدکنندگان) بررسی شد: **۹ نوع اعلان** در سیستم وجود دارد و هیچ نوع دهمی اضافه نشده است.
- همهٔ کارت‌ها با `notificationTag(channelId, id, recordId)` (`fintrack:<canonicalChannel>:<recordId|id>`) در `NotificationIdentity.kt` هویت مستقل دارند و `isChannelAllowed()` قبل از انتشار، خاموش‌بودن ابزار/اعلان و `QuietHours` را کنترل می‌کند.
- هر ۹ کانال در `AndroidNotificationManager.createChannels()` با `IMPORTANCE_HIGH` (در سیستم API 31 همگی `mImportance=4` و صدای پیش‌فرض سیستم) ساخته می‌شوند و تمام مسیرهای انتشار از `PRIORITY_HIGH` و `DEFAULT_ALL` استفاده می‌کنند.
- پیشرفت‌های اصلی سورس نسبت به [فهرست ۱۷ نوامبر](2026-11-17-fintrack-notification-inventory.md):
  - **بودجه:** `AddTransactionUseCase.checkBudgetThreshold` اکنون `budgetId`، `periodStartMillis` و `budgetAmount` را ارسال می‌کند و دیپ‌لینک به `fintrack://budget/detail?budgetId=$id` می‌رود.
  - **قسط:** `NotificationWorker` پس از `resolveInstallmentReminder()` متد اختصاصی `showInstallmentNotification()` را با snapshot/نسخهٔ قفل‌شده، اکشن `ثبت سریع` (`setAuthenticationRequired(true)`) + `نادیده گرفتن` و دیپ‌لینک `fintrack://installment/detail?installmentId=$id` صدا می‌زند (مورد fallback قدیمی `CHANNEL_INSTALLMENT -> "fintrack://installment"` در `AndroidNotificationManager.kt:325` بلااستفاده است و توسط Worker صدا زده نمی‌شود).
  - **چک، بدهی و طلب، هزینهٔ ثابت، خرید و یادداشت:** همگی در `NotificationWorker` رکورد زنده را از repository بازخوانی (`resolve*Reminder`) کرده، `extraId` دقیق را می‌فرستند و به مسیر `detail`/`note?noteId=` همان رکورد هدایت می‌شوند.

| نوع | تولیدکننده و Worker | کانال واقعی | شناسهٔ کارت و tag | اکشن‌ها | deep link و مقصد UI |
|---|---|---|---|---|---|
| پیامک بانکی | `SmsReceiver.onReceive` → `SmsDraftRepository.addSmsDraft` → `showStickyNotification` | `sms_detection` | `id=draftId.toInt()`, `fintrack:sms_detection:<draftId>` | `ویرایش`، `نادیده گرفتن` (`SmsActionReceiver`) | `fintrack://dashboard?showAddTransaction=true&smsDraftId=<id>` ← فرم پیش‌پرشدهٔ تراکنش |
| میان‌بر ثبت | `App.kt` هنگام اجرا و `NotificationSettingsViewModel.ToggleQuickAddNotif` → `showQuickAddNotification` | `quick_add` | `id=9001`, `fintrack:quick_add:9001` | `افزودن` | `fintrack://dashboard?showAddTransaction=true` ← فرم خالی «ثبت تراکنش جدید» |
| بودجه | `AddTransactionUseCase.checkBudgetThreshold` → `showBudgetAlert` → `showNotification` | `budget_reminders` | `id=effectiveId.toInt()`, `fintrack:budget_reminders:<budgetId>` | — | `fintrack://budget/detail?budgetId=<id>` ← «ویرایش بودجه» |
| قسط | `InstallmentUseCases` → `AndroidNotificationScheduler` → `NotificationWorker` → `showInstallmentNotification` | `installment_reminders_v4` | `id="installment_$id".hashCode()`, `fintrack:installment_reminders_v4:<id>` | `ثبت سریع` (PIN)، `نادیده گرفتن` | `fintrack://installment/detail?installmentId=<id>` ← ویرایش قسط |
| چک | `CheckUseCases` → `AndroidNotificationScheduler` → `NotificationWorker` → `showNotification` | `cheque_reminders` | `id="check_$id".hashCode()`, `fintrack:cheque_reminders:<id>` | `مدیریت`، `نادیده گرفتن` | `fintrack://check/detail?checkId=<id>` ← ویرایش چک |
| بدهی و طلب | `DebtUseCases` → `AndroidNotificationScheduler` → `NotificationWorker` → `showNotification` | `debt_reminders` | `id="debt_$id".hashCode()`, `fintrack:debt_reminders:<id>` | `مدیریت`، `نادیده گرفتن` | `fintrack://debt/detail?debtId=<id>` ← ویرایش بدهی/طلب |
| خرید | `ShoppingViewModel.scheduleReminder` → `AndroidNotificationScheduler` → `NotificationWorker` → `showNotification` | `shopping_reminders` | `id="shopping_$id".hashCode()`, `fintrack:shopping_reminders:<id>` | — | `fintrack://shopping/detail?shoppingId=<id>` ← ویرایش آیتم خرید |
| یادداشت | `NoteEditViewModel.syncReminder` → `AndroidNotificationScheduler` → `NotificationWorker` → `showNotification` | `note_reminders` | `id="note_$id".hashCode()`, `fintrack:note_reminders:<id>` | — | `fintrack://note?noteId=<id>` ← «ویرایش یادداشت» |
| هزینهٔ ثابت | `FixedExpenseUseCases` → `AndroidNotificationScheduler` → `NotificationWorker` → `showNotification` | `fixed_expense_reminders` | `id="fixed_expense_$id".hashCode()`, `fintrack:fixed_expense_reminders:<id>` | — | `fintrack://fixed-expense/detail?expenseId=<id>` ← ویرایش هزینهٔ ثابت |

## ۲. نتایج آزمون تحویل واقعی روی FinTrack_QA_API31 / API 31

تمام ۹ نوع از مسیر واقعی کاربر (پیامک تلفنی امولاتور، تنظیمات، ثبت تراکنش و فرم‌های ابزارها + `NotificationWorker` واقعی) تحریک و بررسی شدند؛ اکشن‌های سوایپ، قفل و شرایط مرزی کامل‌تر همچنان در ردیف‌های `N-05`/`N-07`/`QA-N*` پیگیری می‌شوند.

- **پیامک بانکی (`sms_detection`) و OTP:** پیام OTP فیلتر شد و هیچ کارتی نساخت (`۰` کارت). پیامک بانکی معتبر `بلوبانک برداشت مبلغ 240,000 ریال کارت 2222 QA-N01-SMS` کارت `id=35`, `tag=fintrack:sms_detection:35`, `importance=4`, `pri=1` را با بنر heads-up (ضبط‌شده در `n01-sms-banner.mp4`) ساخت و لمس آن فرم پیش‌پرشدهٔ «ثبت تراکنش جدید» (`۲۴,۰۰۰` تومان، `خوراک`، `Blu Work`) را باز کرد.
- **بودجه (`budget_reminders`):** با ذخیرهٔ همان تراکنش هزینه و عبور بودجه از آستانهٔ ۸۰٪ (`۸۹٪`)، کارت `id=1`, `tag=fintrack:budget_reminders:1`, `importance=4`, `pri=1` همراه با بنر heads-up (`n01-budget-banner.mp4`) صادر شد و لمس آن صفحهٔ «ویرایش بودجه» را باز کرد.
- **میان‌بر ثبت (`quick_add`):** روشن‌کردن کلید در تنظیمات کارت `id=9001`, `tag=fintrack:quick_add:9001`, `importance=4`, `pri=1` را ساخت و لمس آن فرم خالی «ثبت تراکنش جدید» را باز کرد.
- **۶ نوع زمان‌بندی‌شده از UI و `NotificationWorker` واقعی:**
  - `installment_reminders_v4`: `id=-941127955`, `tag=fintrack:installment_reminders_v4:3`, `QA_N01_INST2 · ۱۰,۰۰۰ تومان`، دو اکشن «ثبت سریع»/«نادیده گرفتن» مشاهده شدند؛ لمس بدنه صفحهٔ ویرایش `QA_N01_INST2` را باز کرد.
  - `fixed_expense_reminders`: `id=543178500`, `tag=fintrack:fixed_expense_reminders:6`, `QA_N01_FIX2 · ۱۵,۰۰۰ تومان`؛ لمس بدنه صفحهٔ ویرایش `QA_N01_FIX2` را باز کرد.
  - `cheque_reminders`: `id=742313659`, `tag=fintrack:cheque_reminders:2`, `پرداخت چک به TestPerson · ۲۰,۰۰۰ تومان`، دو اکشن «مدیریت»/«نادیده گرفتن» مشاهده شدند؛ لمس بدنه صفحهٔ ویرایش چک `۲۰,۰۰۰` تومان را باز کرد.
  - `debt_reminders`: `id=-1335742583`, `tag=fintrack:debt_reminders:5`, `موعد تسویه TestPerson (۲۵,۰۰۰ تومان)` (`actions=2`)؛ لمس بدنه صفحهٔ ویرایش بدهی `۲۵,۰۰۰` تومان را باز کرد.
  - `shopping_reminders`: `id=-314490082`, `tag=fintrack:shopping_reminders:5`, `QA_N01_SHOP`؛ لمس بدنه صفحهٔ ویرایش `QA_N01_SHOP` را باز کرد.
  - `note_reminders`: `id=-1039694042`, `tag=fintrack:note_reminders:3`, `QA_N01_NOTE`؛ لمس بدنه صفحهٔ «ویرایش یادداشت» برای `QA_N01_NOTE` را باز کرد.

## ۳. بازیابی مبنا

پس از اتمام آزمون‌ها، snapshot مبنای `FTQA_N01_1796109367850` بازیابی و حذف شد؛ تطابق کامل هر ۳۵ جدول SQLite و `shared_prefs` (`preferencesIdentical=true`) تأیید شد. شواهد و خروجی‌های خام در `.artifacts/fintrack-2026-12-01/` نگهداری می‌شوند.
