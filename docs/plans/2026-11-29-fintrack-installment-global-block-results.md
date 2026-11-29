# QA-N4b5 — مسدودسازی کلی اعلان‌های اپ

۲۹نوامبر۲۰۲۶؛ مبنای کد `6009a822cbce44b95e0e884159d0d8b92e9a00a4`، DirectDebug6.9.0(15)، FinTrack_QA_API31 / API31، فارسی و GLASS_DARK. رفتار موجود صحیح بود؛ تغییر کد لازم نشد.

## روش و نتیجه

APK محصول و ابزار از checkout فعلی آفلاین ساخته و نصب شدند؛ `:app:assembleDirectDebug :app:assembleDirectDebugAndroidTest -PfintrackTestRunner=com.kazemieh.fintrack.InstallmentNotificationAcceptanceInstrumentation` موفق در۱۴ثانیه،623کار/41اجرا. SHA256 محصول `cd505fb3422a57500b188425757e0866c9c5d657e4623a0f70430e3df8a793c5` است.

پس از snapshot کامل، دو قسط واقعی A/B با مبلغ۱۰۰۰/۲۰۰۰تومان، سه دوره، ثبت تراکنش روشن و منبع مصنوعی با موجودی۱۰۰۰۰ ساخته شدند. UseCase/Scheduler/Worker واقعی در حالت مجاز هر دو کارت را تحویل دادند (کنترل مثبت). سپس کلید **All مدیریت مالی notifications** از تنظیمات واقعی اندروید خاموش شد؛ UI پیام مسدودسازی کل اپ به درخواست کاربر را نشان داد. این آزمون به تغییر خام appops متکی نیست.

کار/کارت قبلی fixture لغو و موعد تازهٔ۱۰ثانیه‌ای برای هر دو قسط تعیین شد. هر دو Worker به SUCCEEDED رسیدند؛ inspect صفر کارت فعال و noFinancialEffect=true گزارش داد: پرداخت هر دو صفر، تراکنش مرتبط صفر و موجودی۱۰۰۰۰. مشاهدهٔ تنظیمات و تصویر آن نیز مسدودسازی را تأیید کرد.

برای اجرای سرد، Home و `am kill` روی همان serial امولاتور اجرا و نبود PID با کد۱/خروجی خالی کنترل شد؛ force-stop در این پیش‌شرط استفاده نشد. MainActivity اجرا شد، صفحهٔ خانهٔ تعاملی دیده شد و پس از برگشت به تنظیمات، کلید کلی همچنان خاموش و پیام مسدودسازی حاضر بود. کنترل مالی مجدد بعد از اجرای سرد نیز موفق و activeIds خالی بود. اپ انتخاب کاربر را روشن نکرد.

## شواهد و بازیابی

شواهد محلی در `.artifacts/fintrack-2026-11-25/`:

- `n4f-build.log`، `n4f-session.json` و `n06qa-f-baseline-delivery-result.json`: نسخه، snapshot و کنترل مثبت دو کارت.
- `n4f-global-off.xml/png` و `n06qa-f-global-off-delivery-result.json`: کلید خاموش، دو Worker موفق و صفر کارت.
- `n4f-cold.cjs`، `n4f-cold.log`، `n4f-global-off-cold-home.xml/png`، `n4f-global-off-after-cold.xml/png` و `n4f-acceptance-result.json`: نبود پردازش، اجرای سرد و حفظ انتخاب کاربر. تصویر بررسی شد.
- `n06qa-f-after-cold-result.json`: بی‌اثری مالی و نبود کارت پس از اجرای سرد.
- `n4f-restore.log`، `n4f-final-check.json` و `n4f-settings-restored-result.json`: بازیابی۳۵جدول با baseline تازهٔ همین نوبت و prefs byte-identical، بازگشت کلید کلی به روشن، برابری دقیق۷۳خط کانال در dump سیستم، zen0 و بدونPIN؛ خانهٔ تعاملی مشاهده شد. snapshot اختصاصی `FTQA_N4F_1795953224055` فقط پس از تأیید بازیابی حذف شد.

شبکهٔ امولاتور خاموش بود و Firebase استفاده نشد. رسانه/دادهٔ آزمایشی وارد Git نمی‌شوند. این پذیرش فقط مسدودسازی کلی در API31 است؛ مجوز runtime اندروید۱۳، ارتقای کانال قدیمی، حذف/ویرایش هنگام تحویل و سایر شرایط را پاس‌شده حساب نمی‌کند. QA-N4/QA-N4b/QA-N10 برای شرایط باقی‌مانده بازند. صدا و ماتریس API/زبان/تم دوباره آزموده نشدند. برای این زیرمرحله کار دستی لازم نیست.
