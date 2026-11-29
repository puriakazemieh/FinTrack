# بازبینی سه کامیت محلی اعلان‌ها — ۲۹نوامبر۲۰۲۶

سطح بازبینی دقیق: `0182076bb54f1cd0399bb5884593fb9826eda6a9..661723f2921965449d7f46fb36bb75a33be3e237`؛ سه کامیت21398612،7117cea8 و661723f2 روی شاخهٔ codex/fintrack-design-unification. working tree در شروع پاک بود؛ هیچ push یا دسترسی Firebase انجام نشد. بازبینی ترکیبی correctness/security/coverage/architecture روی diff کامل۱۵فایل، callerهای مشترک و شواهد ثبت‌شده انجام شد.

## یافته‌ها و اصلاح

1. **P2، NotificationSettingsScreen:** مسیر جدید تنظیمات سیستم به تازه‌سازی واقعی وضعیت مجوز در بازگشت متصل نبود. `rememberShouldShowNotificationRationale` برای همان Context مقدار ثابت نگه می‌دارد؛ `LaunchedEffect(shouldShowRationale)` هنگام resume دوباره اجرا نمی‌شود. پس حتی با اصلاح شاخهٔ RefreshPermissionStatus در ViewModel، بنر رد مجوز بعد از اعطا در تنظیمات می‌توانست باقی بماند. با `LifecycleEventEffect(ON_RESUME)` همان intent موجود در هر بازگشت اجرا می‌شود؛ قرارداد MVI و منطق درخواست مجوز تغییر نکردند.
2. **P2، تست NotificationUpgradeAndControlsInstrumentation:** قسط88203 رکورد نداشت؛ ناشر حتی خارج ساعات سکوت نیز آن را حذف می‌کرد، پس این بخش از نتیجهٔ مثبت آزمون، سکوت قسط را ثابت نمی‌کرد. درگاه repository کنترل‌شده با مدل معتبر بدون نوشتن DB و کنترل مثبت ارسال بیرون بازه اضافه شد؛ سپس نبود همان کارت داخل بازه سنجیده می‌شود.

در تغییر احراز هویت اکشن قسط و بستهٔ N-02/QA-N2 ایراد تازهٔ قابل‌اثباتی پیدا نشد. setAuthenticationRequired به اکشن پرداخت محدود است و هویت snapshot/درگاه پرداخت اتمیک تغییر نکرده‌اند. guard کانال IMPORTANCE_NONE نیز درست است. محاسبهٔ بازهٔ سکوت با شرح فعلی UI («هیچ اعلانی ارسال نخواهد شد») مطابقت دارد.

## اعتبارسنجی مستقل

- بیلد اندرویدِ HEAD کاربر قبل از اصلاح موفق؛155تست `:core:domain:jvmTest` بدون failure/error/skipped. تست جدید helper ساعات سکوت در همین مجموعه بود.
- تست دستگاهی تقویت‌شده با صفحهٔ بدون اصلاح، دقیقاً با `Granted permission stayed stale after returning from settings` شکست خورد؛ کنترل مثبت قسط و آزمون‌های کانال/سکوت قبلاً پاس شده بودند (`review3-red-retry-native.txt`). تلاش نخست پس از boot با DeadObjectException سرویس سیستم معتبر نبود و تکرار شد؛ آن را خطای محصول حساب نکردیم.
- همان تست با اصلاح ON_RESUME، failures=0 و permissionRefreshedOnRealResume=true؛ legacyDefaultMigratedToHigh، mutedChannelPreserved، quietHoursSuppressedAllInside، quietHoursAllowedOutside و validInstallmentPositiveControl نیز true (`review3-green-native.txt`).
- بازگشت lifecycle واقعی با MainActivity و صفحهٔ تنظیمات اندروید انجام شد؛ وضعیت مجوز از port کنترل‌شدهٔ NotificationManager خوانده شد تا روی API31 قابل‌آزمون باشد. این آزمون ادعای اجرای دیالوگ runtime اندروید۱۳ ندارد. build محصول و ابزار و build نهایی پس از اصلاح موفق‌اند.
- فقط FinTrack_QA_API31/API31، فارسی و GLASS_DARK؛ شبکه خاموش. snapshot اختصاصی FTQA_REVIEW3_1795966463371 پس از بازیابی حذف شد؛۳۵جدول برابر، prefs بایت‌به‌بایت یکسان و خانهٔ تعاملی مشاهده شد. APK اصلاح‌شده پس از بازیابی نصب شد. گزارش‌های review3-* در `.artifacts/fintrack-2026-11-25/` محلی و نادیده‌گرفته‌شده‌اند.

## مرز بازبینی

تست ارتقای کانال، شرایط NMS کانال قدیمی را در APK فعلی بازسازی می‌کند؛ نصب APK قدیمی و ارتقای واقعی در این بازبینی اجرا نشد. آزمون‌های بصری/صدای قبلی از مستندات بررسی شدند، دوباره همگی اجرا نشدند. گراف GitNexus با PDG کامل بازسازی و context/callerهای مشترک با سورس تطبیق داده شدند؛ explain برای ناشر finding ذخیره‌شده نداشت، اما نبود finding اثبات امنیت نیست. PDG درون‌تابعی جای بررسی احراز هویت توسط SystemUI و callback/lifecycle را نمی‌گیرد؛ ایراد lifecycle با تست اجرایی اثبات شد. این اصلاح backlog بعدی را شروع یا تغییر نمی‌دهد.
