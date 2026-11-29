# QA-N4b3 — مقصد دقیق لمس بدنهٔ اعلان قسط

۲۹ نوامبر۲۰۲۶؛ مبنای خطا `f4bbf17cdeceba4aba87ae0978bb813d5cfe3180`، DirectDebug 6.9.0(15)، FinTrack_QA_API31 / API31، فارسی و GLASS_DARK. Firebase استفاده نشد؛ شبکهٔ امولاتور خاموش ماند.

## مشکل و اصلاح

پیش از اصلاح، لمس بدنهٔ اعلان واقعی قسط A صرفاً فهرست اقساط را باز کرد؛ تب پیش‌رو خالی بود و فرم خود رکورد نمایش داده نشد. ناشر فقط `fintrack://installment` را می‌فرستاد. شناسه در tag حذف اعلان وجود داشت، اما آرگومان مقصد نبود.

اکنون ناشر قسط مسیر `fintrack://installment/detail?installmentId=ID` را می‌فرستد؛ مسیر typed جدید InstallmentEdit، شناسه را به InstallmentsScreen می‌رساند. صفحه پس از مشاهدهٔ وجود رکورد، همان فرم ویرایش موجود را باز می‌کند. وضعیت انتخاب/بازشدن اولیه saveable است تا بستن فرم با بازگشت به اپ لغو نشود. شناسهٔ ناموجود فرم افزودن خالی نمی‌سازد. مسیر فهرست قبلی، اکشن پرداخت، Worker و helper مشترک PendingIntent تغییر نکردند.

## آزمون و نتیجه

دو قسط واقعی A/B، مبلغ۱۰۰۰/۲۰۰۰، سه دوره، ثبت تراکنش فعال، منبع مصنوعی با موجودی۱۰۰۰۰؛ انتشار با UpdateInstallmentUseCase و Scheduler/Worker واقعی و موعد۱۰ثانیه. نسخهٔ مبنا ابتدا آزموده شد؛ سپس APK ساخته‌شدهٔ جدید روی همان داده نصب و موعد دوباره تنظیم شد.

- اجرای سرد A: پردازش با Home و `am kill` بسته شد (pidof خروجی خالی/کد۱؛ force-stop استفاده نشد). لمس از خود پنل، فرم A با عنوان دقیق و مبلغ۱۰۰۰ را باز کرد. بررسی اولیهٔ۲٫۲ثانیه‌ای زود بود و در مشاهدهٔ بعد فرم آماده شد؛ انتظار ابزار به مشاهدهٔ واقعی با مهلت۳۰ثانیه تبدیل شد.
- اجرای باز B: با MainActivity موجود، لمس کارت B فرم B با مبلغ۲۰۰۰ را باز کرد؛ نتیجهٔ A اشتباهاً تکرار نشد.
- تکرار با دو Worker تازه: اجرای باز A و اجرای سرد B نیز موفق شدند. پس از لمس A، کنترل native فقط notificationId مربوط به B یعنی ‎-941127955 را فعال یافت؛ پس از B هیچ‌کدام فعال نبودند.
- بستن فرم B و Home/بازگشت: فرم خودبه‌خود باز نشد. مسیر شناسهٔ ناموجود999999999 فهرست اقساط را بدون فرم/دکمهٔ ذخیره نشان داد؛ حذف هم‌زمان رکورد در این نوبت آزموده نشد.
- کنترل مالی native موفق؛ پرداخت هر دو صفر، تراکنش مرتبط صفر، موجودی۱۰۰۰۰. تمام ستون‌های دو قسط و منبع قبل/بعدٔ دور نهایی دقیقاً برابر بودند.
- Build آفلاین موفق: `:app:assembleDirectDebug :app:assembleDirectDebugAndroidTest -PfintrackTestRunner=com.kazemieh.fintrack.InstallmentNotificationAcceptanceInstrumentation`؛623کار،58اجرا،565به‌روز. SHA256 APK آزموده‌شده: `cd505fb3422a57500b188425757e0866c9c5d657e4623a0f70430e3df8a793c5`.

## شواهد و بازیابی

شواهد محلی زیر در `.artifacts/fintrack-2026-11-25/` هستند؛ پایگاه داده، عکس‌ها و فایل‌های بازیابی وارد Git نشده‌اند:

- `n4d-baseline-body-A.xml/png`: بازتولید نسخهٔ مبنا.
- `n06qa-d-fixed-delivery-result.json` و `n06qa-d-repeat-delivery-result.json`: تحویل Worker واقعی.
- `n4d-cold-A-late.xml/png`، `n4d-warm-B-destination.xml/png`، `n4d-warm-a-repeat-destination.xml/png` و `n4d-cold-b-repeat-destination.xml/png`: مقصدهای مشاهده‌شده.
- `n4d-*-ui-result.json`، `n4d-edge-ui-result.json`، `n4d-cold-b-precondition.json`: پذیرش UI و پیش‌شرط اجرای سرد.
- `n06qa-d-after-a-repeat-result.json` و `n06qa-d-final-money-result.json`: تفکیک کارت‌ها و بی‌اثری مالی.
- `n4d-before-records.json` / `n4d-after-records.json`: برابری مدل‌ها؛ برداشت DB مدل‌ها این بار نام مستقل `n4d-model-*` دارد و baseline را بازنویسی نمی‌کند.
- `n4d-session.json`، `n4d-restore.log`، `n4d-final-check.json`: snapshot اختصاصی FTQA_N4D_1795951650450 برگشت و پس از تأیید حذف شد؛۳۵جدول با baseline تازهٔ همین نوبت برابر، prefs byte-identical، خانه تعاملی و تنظیم بدونPIN بازیابی شدند. نسخهٔ نصب‌شدهٔ مبنا نیز با snapshot برگشت.

این زیرمرحله تست دستی لازم ندارد. QA-N4 و QA-N4b برای شرایط باقی‌ماندهٔ اعلان قسط باز می‌مانند؛ آزمون چند API/زبان/تم یا صدا در این نوبت اجرا و پاس‌شده گزارش نشده است.
