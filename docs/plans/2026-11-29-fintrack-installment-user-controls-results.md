# QA-N4b4 — حفظ کنترل کاربر بر اعلان قسط

۲۹نوامبر۲۰۲۶؛ HEAD مبنا `7070cd51ad38a9c3a182529501fd6e46bbd8947a`، DirectDebug6.9.0(15)، FinTrack_QA_API31 / API31، فارسی، GLASS_DARK. تغییر کد لازم نبود؛ این مرحله پذیرش رفتار موجود است. شبکهٔ امولاتور خاموش و Firebase استفاده نشد.

## پیش‌شرط و روش

APK محصول و ابزار از checkout فعلی آفلاین ساخته و نصب شدند: `:app:assembleDirectDebug :app:assembleDirectDebugAndroidTest -PfintrackTestRunner=com.kazemieh.fintrack.InstallmentNotificationAcceptanceInstrumentation`؛ BUILD SUCCESSFUL در۱۱ثانیه،623کار/41اجرا. SHA256 محصول همان `cd505fb3422a57500b188425757e0866c9c5d657e4623a0f70430e3df8a793c5` از پذیرش مقصد است.

snapshot کامل اختصاصی قبل از fixture گرفته شد. دو قسط واقعی A/B با مبلغ۱۰۰۰/۲۰۰۰تومان، سه دوره، ثبت تراکنش روشن و منبع مصنوعی با موجودی۱۰۰۰۰ از UseCase و Scheduler/Worker واقعی موعد نزدیک گرفتند. پیش از هر حالت، کارها/کارت‌های قبلی fixture لغو و موعد تازه ساخته شد. انتخاب Silent و Show notifications از تنظیمات واقعی کانال اندروید انجام شد؛ runner تازه، مقدار انتخاب‌شده را پس از راه‌اندازی DI و ایجاد کانال‌ها حفظ کرد.

## انتظار و نتیجهٔ واقعی

| حالت | نتیجه و شواهد محلی |
|---|---|
| Silent، importance2، zen0 | هر دو Worker موفق و۲کارت مستقل در بخش Silent پنل؛ importance2 و userLockedFields4 پس از شروع تازهٔ runner حفظ شدند. ویدئو و۴۷فریمِ بازهٔ تحویل ثبت شد؛ در فریم‌های مشاهده‌شده بنری نبود. `n4e-silent-*`، `n06qa-e-silent-delivery-result.json` |
| Show notifications کانال خاموش، importance0 | هر دو Worker موفق و صفر کارت؛ اهمیت صفر پس از شروع تازهٔ runner حفظ شد. صفحهٔ سیستم صریحاً مسدودسازی این دسته به درخواست کاربر را نشان داد. `n4e-channel-blocked.xml/png`، `n4e-blocked-settings/after-cold-channel.json` و `n06qa-e-blocked-delivery-result.json` |
| کانال مجدداً Default با Pop on screen روشن، importance4؛ DND بدون وقفه | `cmd notification set_dnd none`، zen2، bypassDnd=false؛ دو Worker موفق و دو کارت، هر دو mIntercept=true و suppressedVisualEffects511. ویدئو و۴۵فریم ثبت شد و بنری در فریم‌های مشاهده‌شده نبود. `n4e-dnd-*` و `n06qa-e-dnd-delivery-result.json` |

در تمام inspectها، پرداخت هر دو صفر، تراکنش مرتبط با منبع صفر و موجودی۱۰۰۰۰ بود؛ `n4e-acceptance-result.json` شمارش کارت‌ها و کنترل مالی هر سه حالت و interception دو کارت DND را جدا تأیید می‌کند. اهمیت۴ پیش از DND عمداً از UI بازگردانده شد تا سایلنت‌بودن کانال علت سرکوب نباشد. helper مشترک createChannel همان شناسه را به Android می‌دهد؛ مقدار userLockedFields توسط سیستم حفظ می‌شود و این آزمون آن را در تحویل واقعی کنترل کرد.

## مرز شواهد و تلاش‌های نامعتبر

ویدئوها و contact sheetها در مسیر محلی `.artifacts/fintrack-2026-11-25/` هستند؛ تصاویر مشاهده شدند. گزارش نبود بنر محدود به بازهٔ ضبط و فریم‌های ثبت‌شده است؛ از dumpsys به‌تنهایی ادعای مشاهدهٔ بصری یا شنیدن صدا نمی‌شود. در بیشتر فریم‌های DND فقط پس‌زمینه و نوار سیستم رسم شده و در فریم‌های پایانی اجزای لانچر نیز دیده می‌شوند؛ ناحیهٔ بنر بدون کارت بود. بررسی صدا در این نوبت تکرار نشد؛ تأیید QA-AUDIO قبلی مستقل و محفوظ است.

تلاش نخست ورود به صفحهٔ تنظیمات پشت پنل باز اعلان ماند؛ کنترل Show notifications پیدا نشد و importance0 نیز تأیید نشد، بنابراین آن تلاش پذیرفته نشد. پنل صریحاً بسته، تنظیمات مشاهده و سناریوی مسدودسازی از ابتدا با پیش‌شرط معتبر اجرا شد. پس از انتخاب Default، importance3 بود؛ تا روشن‌کردن Pop on screen و مشاهدهٔ importance4، DND شروع نشد. تحویل بعضی یادآورها حدود۳۵ثانیه بعد از موعد درخواستی رخ داد؛ ضبط تا مشاهدهٔ واقعی دو کارت و۸٫۵ثانیه پس از آن ادامه یافت.

این مرحله، مسدودسازی کلی اعلان اپ، مجوز runtime API33، ارتقای کانال قدیمی، حریم خصوصی قفل یا حذف/ویرایش هم‌زمان هنگام تحویل را نمی‌بندد. API/زبان/تم دوم طبق تصمیم کاربر آزموده نشد. QA-N4 و QA-N4b و QA-N10 برای شرایط باقی‌مانده بازند؛ کار دستی برای QA-N4b4 لازم نیست.

## بازیابی

snapshot اختصاصی `FTQA_N4E_1795952486493` برگشت؛۳۵جدول با baseline تازهٔ همین نوبت برابر، prefs بایت‌به‌بایت یکسان، zen0 و بدونPIN بازیابی شدند. خط کامل NotificationChannel شامل importance، userLockedFields، sound و bypassDnd دقیقاً با خط baseline برابر بود (`n4e-restored-channel-result.json`). خانهٔ تعاملی مشاهده و snapshot فقط پس از تأیید بازیابی حذف شد. `n4e-session.json`، `n4e-restore.log`، `n4e-final-check.json` و `n4e-original-notifications.txt` شواهد بازیابی‌اند. فایل‌های داده و رسانه به Git اضافه نمی‌شوند.
