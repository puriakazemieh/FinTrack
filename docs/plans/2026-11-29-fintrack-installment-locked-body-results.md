# QA-N4b6 — لمس اعلان قسط روی قفل امن

۲۹نوامبر۲۰۲۶؛ HEAD مبنا `a2f34f92aafedc02c9d243d3cd9a2e7fbd70489c`، DirectDebug6.9.0(15)، FinTrack_QA_API31 / API31، فارسی/GLASS_DARK، serial127.0.0.1:5557 و adb5038. این مرحله پذیرش رفتار موجود بود و تغییر کد لازم نشد.

## روش و نتایج

ساخت آفلاین محصول و ابزار با `:app:assembleDirectDebug :app:assembleDirectDebugAndroidTest -PfintrackTestRunner=com.kazemieh.fintrack.InstallmentNotificationAcceptanceInstrumentation` موفق در۱۰ثانیه (623کار،41اجرا)؛ SHA256 محصول `cd505fb3422a57500b188425757e0866c9c5d657e4623a0f70430e3df8a793c5`.

پس از snapshot کامل، دو قسط واقعی A/B با مبلغ۱۰۰۰/۲۰۰۰تومان، سه دوره، ثبت تراکنش روشن و منبع مصنوعی با موجودی۱۰۰۰۰ ساخته شدند. UseCase/Scheduler/Worker واقعی هر دو اعلان را تحویل دادند. فقط پس از تأیید نبود credential قبلی، PIN موقت روی همین امولاتور ایجاد شد؛ deviceLocked=1 با dumpsys trust قبل از لمس تأیید شد.

| سناریو | انتظار و نتیجهٔ واقعی |
|---|---|
| لمس کارت A روی قفل، سپس Back از PIN | دروازهٔ PIN سیستم دیده شد؛ انصراف قفل را حفظ کرد. سپس قفل جداگانه باز شد؛ هیچ فرم قسط معلقی ظاهر نشد و focus روی QuickstepLauncher بود. بین انصراف و بازکردن قفل، instrumentation یا راه‌اندازی مجدد اپ اجرا نشد. هر دو کارت حفظ شدند. |
| لمس A با پردازش سرد و واردکردن PIN | Home/امکان kill پردازش پس‌زمینه، نبود PID و قفل امن کنترل شدند. لمس، ابتدا PIN درخواست کرد؛ پس از ورود موفق، فیلد قابل‌ویرایش عنوان دقیق A، مبلغ۱۰۰۰ و رکورد۲ دیده شد. قفل به deviceLocked=0 تغییر کرد. فقط کارت A حذف شد؛ B فعال ماند. |
| لمس B با پردازش موجود و واردکردن PIN | PID موجود پیش از قفل ثبت شد. ابتدا PIN و سپس فرم رکورد۳ با عنوان B و مبلغ۲۰۰۰ مشاهده شد؛ فرم A اشتباهاً نمایش داده نشد. پس از B هیچ‌کدام از دو کارت فعال نبودند. |

بعد از انصراف و هر ورود موفق، کنترل native پرداخت هر دو صفر، تراکنش مرتبط صفر و موجودی۱۰۰۰۰ را تأیید کرد. تمام ستون‌های رکورد هر دو قسط و منبع در برداشت پیش/پس برابر بودند. این آزمون، موفقیت پرداخت از اکشن یا حفظ حریم خصوصی متن کارت در تنظیم Hide sensitive content را ثابت نمی‌کند؛ آن‌ها معیارهای جداگانه‌اند.

## شواهد و بازیابی

شواهد محلی در `.artifacts/fintrack-2026-11-25/`؛ داده و تصاویر به Git اضافه نمی‌شوند:

- `n4g-build.log`، `n4g-session.json`، `n06qa-g-baseline-delivery-result.json`: نسخه، snapshot و تحویل واقعی.
- `n4g-locked-cards.xml/png` و `n4g-lock-trust.txt`: دو کارت و قفل امن.
- `n4g-cancel-clean-pin/locked/unlocked.xml/png`، `n4g-cancel-clean-result.json` و `n06qa-g-after-cancel-result.json`: دروازهٔ PIN، انصراف بدون فرم معلق و حفظ دو کارت.
- `n4g-a-cold-*` و `n4g-b-warm-*`: UI قبل/دروازه/فرم، trust قبل/بعد و نتیجهٔ شناسه/عنوان دقیق. تصویر فرم A نیز بررسی شد.
- `n06qa-g-after-a-cold-result.json` و `n06qa-g-after-b-warm-result.json`: حفظ کارت دوم، سپس نبود کارت، بدون اثر مالی.
- `n4g-before-records.json` و `n4g-after-records.json`: برابری مدل‌ها؛ برداشت‌ها نام مستقل از baseline دارند.
- `n4g-restore.log`، `n4g-final-check.json` و `n4g-restored-empty-credential.txt`: همه۳۵جدول با baseline تازه برابر، prefs بایت‌به‌بایت یکسان، zen0 و حالت اصلی بدونPIN بازیابی شدند؛ verify بدون old credential موفق و خانهٔ تعاملی دیده شد. snapshot اختصاصی `FTQA_N4G_1795953730682` پس از تأیید حذف شد.

شبکهٔ امولاتور خاموش بود؛ Firebase استفاده نشد. صدا و API/زبان/تم دوم دوباره آزموده نشدند. QA-N4b6 کار دستی لازم ندارد؛ پذیرش تجمیعی QA-N4/QA-N4b و شرایط مشترک QA-N10 همچنان جدا هستند.
