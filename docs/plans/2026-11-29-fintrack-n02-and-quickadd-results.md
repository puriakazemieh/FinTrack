# N-02 و QA-N2 — اهمیت و اولویت اعلان‌ها و میان‌بر ثبت سریع

۲۹ نوامبر ۲۰۲۶؛ مبنا `21398612cf9d807af1f52dec6c1bd025fbd97777`، DirectDebug `6.9.0(15)`، `FinTrack_QA_API31` / API 31، فارسی و `GLASS_DARK`. شبکهٔ امولاتور خاموش ماند و هیچ دسترسی Firebase انجام نشد. تغییر کد محصول لازم نبود؛ رفتار فعلی بررسی و آزموده شد.

## ممیزی سورس برای N-02

- در `AndroidNotificationManager.kt`، متد `createChannels()` هر ۹ کانال (`budget_reminders`، `installment_reminders_v4`، `cheque_reminders`، `debt_reminders`، `sms_detection`، `shopping_reminders`، `note_reminders`، `quick_add`، `fixed_expense_reminders`) را با `IMPORTANCE_HIGH` (API 26+) ایجاد می‌کند.
- هر چهار مسیر انتشار (`showNotification` عمومی، `showStickyNotification` برای SMS، `showInstallmentNotification` برای اقساط و `showQuickAddNotification` برای ثبت سریع) از `NotificationCompat.PRIORITY_HIGH` و `Notification.DEFAULT_ALL` استفاده می‌کنند و در هیچ‌کدام و در `AndroidManifest.xml` خبری از `PRIORITY_LOW`، `PRIORITY_DEFAULT`، `IMPORTANCE_LOW`، `IMPORTANCE_DEFAULT`، `setFullScreenIntent` یا `USE_FULL_SCREEN_INTENT` نیست.
- **حدود پوشش نسخه:** طبق سیاست تک‌نسخه‌ای ۲۳ نوامبر ۲۰۲۶ کاربر (`FinTrack_QA_API31` / API 31)، اجرای عملی روی API 24–25 انجام نشده است (اجرانشده ثبت می‌شود) و پشتیبانی `PRIORITY_HIGH` + `DEFAULT_ALL` پیش از API 26 بر اساس ممیزی سورس تأیید است.

## نتایج دستگاهی روی FinTrack_QA_API31 / API 31

| بررسی | نتیجهٔ واقعی و مدرک محلی |
|---|---|
| هر ۹ کانال در سیستم | هر ۹ کانال با `mImportance=4`، `mSound=content://settings/system/notification_sound`، `mDeleted=false` و `mBypassDnd=false` در `n02-channels-dump.txt` ثبت شدند. |
| بنر heads-up و خواص میان‌بر `quick_add` | با روشن‌کردن کلید واقعی «نوتیفیکیشن ثبت سریع» در تنظیمات اعلان، بنر heads-up («ثبت سریع تراکنش / برای ثبت یک تراکنش جدید ضربه بزنید / افزودن») در `n02-quickadd-banner.mp4` و `n02-quickadd-frames/frame-04.png` دیده شد. در `n02-quickadd-dump.txt`: `importance=4`، `pri=1`، `flags=0x18` (بدون ongoing/noClear)، `fullscreenIntent=null`. |
| سوایپ پنل و شروع سرد میان‌بر | سوایپ از پنل (`n02-panel-before-swipe.png` ← `n02-panel-after-swipe.png`) کارت را حذف و `quick_add_dismissed=true` را در `n02-delivery-prefs-after-swipe.xml` ذخیره کرد؛ پس از کشتن اپ و شروع سرد `MainActivity` کارت برنگشت. |
| لمس اکشن و بدنهٔ میان‌بر | با خاموش/روشن‌کردن کلید در تنظیمات، کارت برگشت؛ لمس اکشن «افزودن» (`n02-quickadd-action-form.png`) و لمس بدنهٔ کارت (`n02-quickadd-body-form.png`) هر دو فرم خالی «ثبت تراکنش جدید» را بدون پرشدن از پیش‌نویس SMS باز کردند. |
| خاموش‌کردن کلید در تنظیمات | کارت فعال `quick_add` بلافاصله از `NotificationManager` حذف شد (`activeBeforeOff=true`, `activeAfterOff=false`). |
| پیامک بانکی واقعی (`sms_detection`) | با ارسال پیامک بانکی به ورودی تلفنی امولاتور، `NotificationRecord` در `n02-sms-dump.txt` دارای `importance=4`، `pri=1`، `flags=0x18`، `fullscreenIntent=null` و دو اکشن «ویرایش»/«نادیده گرفتن» بود. بنر heads-up و اکشن‌های اقساط و هزینهٔ ثابت پیش‌تر در `QA-N4` و `QA-N9` پذیرفته شده‌اند. |

## بازیابی و حدود پذیرش

پس از آزمون‌ها، snapshot اختصاصی `FTQA_N02_1795957492663` بازیابی و حذف شد؛ هر ۳۵ جدول SQLite برابر، فایل تنظیمات بایت‌به‌بایت یکسان و `MainActivity` در صفحهٔ خانه بررسی شدند. شواهد محلی در `.artifacts/fintrack-2026-11-25/` با پیشوند `n02-*` نگهداری می‌شوند. این پذیرش، تکمیل `N-04` (ساعات سکوت و ارتقای کانال قدیمی)، `N-05`/`N-07` و سایر انواع ماتریس اعلان‌ها را نمی‌بندد.
