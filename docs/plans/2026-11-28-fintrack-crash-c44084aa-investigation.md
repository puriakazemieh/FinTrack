# CRASH-01 — c44084aa665874c66bb8cbb92542dd68

درخواست کاربر،۲۸نوامبر۲۰۲۶: بررسی و اصلاح علت واقعی کرش در Firebase project=`fintrack-9d768`، App ID=`1:612847985062:android:91e5e678f9ef2b66942f67`. این پرونده به برنامهٔ جاری اضافه شد؛ دریافت telemetry پیش‌نیاز نتیجه‌گیری دربارهٔ همین issue است.

## وضعیت دسترسی

ابتدا ابزار Firebase در نشست فعال نبود و CLI15.37.0 حساب نداشت. سپس کاربر وارد شد و **جداگانه اتصال VPN آمریکا را صریح تأیید کرد**. Firebase MCP موقت با `mcp --only crashlytics` متصل و issue/events خوانده شدند؛ پاسخ کامل REST نیز با کلاینت رسمی CLI دریافت شد تا محدودیت۲۰فریم خروجی متنی MCP باعث حذف شواهد نشود. credential/token و telemetry خام در Git ثبت نمی‌شوند.

قاعدهٔ دائمی کاربر: پیش از هر نشست تازهٔ Firebase، کاربر مطلع و اتصال VPN آمریکا تأیید شود؛ ورود حساب، تأیید VPN نیست. در قطع/تغییر/ابهام اتصال، درخواست متوقف و دوباره هماهنگ شود. این دستور در AGENTS دائمی ذخیره شد. نشست دریافت داده‌ها اکنون بسته است؛ برای دسترسی بعدی تأیید تازه لازم است. پروژه/سرویسی ساخته و issue در Firebase بسته یا ویرایش نشد. امولاتور هنگام fault injection آفلاین بود تا کرش عمدی ارسال نشود.

## نتیجهٔ telemetry و اصلاح محلی

| دادهٔ دریافتی | مقدار |
|---|---|
| issue | FATAL، OPEN؛ یک variant=`a2eaeeceb03782aeac3808e392edb591` |
| نسخه | firstSeenVersion/lastSeenVersion=5.1.0؛ هر۱۳event دریافتی5.1.0(11) |
| دستگاه/OS | Samsung SM-A032F، ARMV7، Android13؛ نام OS در سرویس UNKNOWN_OSNAME و displayVersion=13 است |
| بازه |۷روز پیش‌فرض:صفر؛ بازهٔ۸۹روز:۱۳event در۱۰تا۱۱نوامبر۲۰۲۶ UTC |
| buildStamp | `06ebfd75ed0e7a9498396baf6e96b8b6c9bcfbdd`، commit محلی موجود و ancestor HEAD |
| SDK/حالت | Crashlytics20.1.0؛ processState=BACKGROUND در نمونه |
| log / breadcrumb / customKeys | در پاسخ خام هر۱۳event موجود نبودند؛ داده‌ای برای تفسیر آن‌ها نداریم |

این۱۳، تعداد پاسخ همین issue/بازه است، نه گزارش همهٔ کرش‌ها یا شمارش کاربران. استک کامل خام از FinTrackApplication.onCreate(:24) و AndroidNotificationManager.createChannels(Java:82) به getString، ResourceReader.readPart/getResourceAsStream، getInstrumentedAssets، AndroidContextProviderKt.getAndroidInstrumentedContext و InstrumentationRegistry.getInstrumentation(:45) می‌رسد. سورس Kotlin surrounding code در revision دقیق گزارش و HEAD خوانده شد؛ نام Java فریم، فایل Java محلیِ جداگانه نیست.

Context سازنده در هر دو نسخه استاندارد است؛ Context **جداگانهٔ خوانندهٔ منابع Compose** به provider خودکار وابسته بود. وقتی این مقداردهی در دسترس نیست، reader به instrumentation fallback می‌رود. اصلاح حداقلی در FinTrackApplication.onCreate، بلافاصله پس از super و قبل از Koin/رشته‌ها/کانال‌ها، `setResourceReaderAndroidContext(applicationContext)` است. وابستگی مستقیم app به Compose resources برای همین API صریح شد. catch، null check، متن ثابت جایگزین یا حذف استثنا اضافه نشد. این API در خود dependency برای نبود مقداردهی provider مستند است؛ [تغییر رسمی](https://github.com/JetBrains/compose-multiplatform/pull/5434).

استک قدیمی بین Context ناآماده و asset واقعاً غایب تمایز قطعی نمی‌دهد؛ علت فیزیکی همان نصب5.1.0 بدون APK آن قابل اثبات نیست. مسیر Context ناآماده روی نسخهٔ فعلی بازتولید و رفع و وجود فایل رشتهٔ مربوط در APK فعلی بررسی شد. ادعای بازتولید دقیق پیام IllegalStateException در artifact فعلی نداریم: کلاس تست در runtime فعلی موجود نیست و همان مسیر به MissingResourceException با پیام صریح «Android context is not initialized» می‌رسد.

## پذیرش اجرایی خارج از instrumentation

FinTrack_QA_API31/API31، فارسی/GLASS_DARK، adb5038/serial127.0.0.1:5557. alias کنسول emulator-5556/5037 با AVD و boot_id تطبیق داشت. شروع‌ها با am start/broadcast عادی بودند، نه am instrument.

| سناریو | نتیجه |
|---|---|
| APK مبنا، provider در حالت default | شروع COLD و خانهٔ قابل تعامل |
| همان APK، provider عمداً disabled | کرش createChannels→ResourceReader با «Android context is not initialized» و مسیر واقعی strings.commonMain.cvr |
| APK اصلاح‌شده، همان provider خاموش | شروع COLD و صفحهٔ خانه با رشته‌ها/دادهٔ فارسی |
| شروع سرد دوم با provider خاموش | PID8280→8401؛ disabledComponents همچنان provider را نشان داد و خانه باز شد |
| شروع سرد پس‌زمینه از receiver واقعی | نبود PID قبل از broadcast، سپس PID8616؛ ACTION_DISMISSED مصنوعی/کانال QA، فوکوس Launcher، بدون بازشدن Activity و بدون instrumentation |
| پیش از restore | هر۳۵جدول کسب‌وکار برابر؛ هر۹کانال از نظر نام/اهمیت/صدا/userLockedFields یکسان |

pm disable از UID پوسته مجاز نبود؛ run-as با UID خود اپ روی امولاتور استفاده شد. تلاش OTP شرط سردبودن نداشت و پذیرفته نشد؛ اعتبار تست SMS به این مرحله داده نمی‌شود. به‌جای آن broadcast بی‌اثر مالی با include-stopped آزمایش شد. فوکوس با selector درست dumpsys window و Launcher تأیید شد. خروجی unsupported dumpsys instrumentation شاهد نبود runner نیست؛ شروع عادی با فرایند تازه و فرمان‌های بدون instrumentation مدرک اجرا هستند.

ساخت DirectDebug۵۴ثانیه،۵۹۱کار،۴۵اجرایی/۵۴۶به‌روز. SHA256 مبنا=`820c1b74970dc61e6dbcb2cfc11715eab15940b1ceef001082d0483a764c8b75`؛ اصلاح‌شده=`bdda1463407b8bca60606c2b0eb3a56ea085026db38200649f79bd980354ca59`.

snapshot کامل `FTQA_CRASH01_1795866932983` بازگردانده شد: همهٔ جدول‌ها و prefs برابر و تنظیم provider/گزارش کرش عمدی برگشتند. فقط snapshot خود آزمون حذف شد. پس از restore، screencap و نصب streaming گیر کردند؛ آن تلاشِ نهایی پذیرفته نشد. بازاتصال/بازراه‌اندازی سرور اختصاصی5038 مشکل را رفع نکرد، بنابراین همان AVD بدون پاک‌کردن userdata و بدون بارگذاری/ذخیرهٔ snapshot سرد راه افتاد. boot و Package Manager آماده شدند؛ APK با push install نصب، hash دقیقbdda1463 تأیید و خانهٔ قابل تعامل با provider=default مشاهده شد. مدرک نهایی crash01-final-result.json/PNG/XML است. اینترنت QA عمداً آفلاین باقی است؛ مقدار قبلی Wi-Fi/data در crash01-network-before.json ثبت است و برای اتصال Firebase دوباره VPN هماهنگ شود.

شواهد محلی در `.artifacts/fintrack-2026-11-25/`: پاسخ MCP و `crash-events-raw.json`/summary، `crash01-baseline-crash.txt`، لاگ ساخت، تصاویر/XML خانه، fixed-repeat/background-result، مقایسهٔ۳۵جدول/۹کانال و session/snapshot receipts. دادهٔ خام و شناسهٔ نصب وارد Git نمی‌شود. CRASH-01a/b پذیرش محلی دارند؛ تأیید نسخهٔ منتشرشده و در صورت دسترسی بررسی APK5.1.0 در CRASH-01-VERIFY باز می‌ماند. وضعیت issue سرور تغییر نکرده است؛ کارهای مستقل N-06b ادامه یابند.

## کارهای لازم و معیار پذیرش

1. issue و نمونه‌های event نمایندهٔ هر variant را دریافت و در شواهد محلی نگه دار؛ stack کامل و cause chain، log، breadcrumbs، custom keys و نسخه/بیلد اپ، distribution، OS/API و دستگاه را بخوان. نبود هر فیلد را صریح ثبت کن؛ حدس را telemetry نخوان.
2. نسخهٔ آسیب‌دیده و mapping/R8 همان build را با سورس محلی تطبیق بده؛ فریم‌های بالایی را به فایل و خطوط واقعی و مسیر lifecycle/DI/منابع برسان. شاخه/HEAD فعلی لزوماً نسخهٔ کرش‌کرده نیست.
3. علت را بازتولید کن، اصلاح حداقلی در ماژول مالک بده و همان سناریو را بعد از اصلاح تکرار کن. exception را نبلع، blanket null check یا catch عمومی برای پنهان‌کردن کرش اضافه نکن.
4. شروع سرد عادی اپ و ساخت کانال‌ها را **خارج از اجرای instrumentation** روی API31/فارسی/تم فعلی تست کن. در صورت ارتباط با بسته‌بندی، asset واقعی APK متاثر و flavor مربوط را بررسی کن. همان یک نسخهٔ اندروید کافی است؛ release/debug متفاوت، نسخهٔ دوم اندروید محسوب نمی‌شوند.
5. حفظ نام/تنظیم کانال‌ها و انتخاب دستی کاربر، مسیرهای Worker و نبود وابستگی مستقیم کد محصول به تست بررسی شود. تست instrumentation به‌تنهایی مدرک رفع «No instrumentation registered» در شروع عادی نیست.
6. نتیجه، آزمون‌ها، محدودیت‌ها و شواهد در همین پرونده و چک‌لیست ثبت و اصلاح با کامیت مستقل بسته شود. صرف انتشار نسخه، مدرک صفرشدن رخدادهای Crashlytics نیست؛ تأیید telemetry پس از انتشار جدا ثبت شود.

## یادداشت بررسی اولیه، پیش از دریافت telemetry

توضیح ارسالی کاربر دربارهٔ گرفتن Context از InstrumentationRegistry **فرضیه** است. AndroidNotificationManager فعلی از سازنده Context استاندارد می‌گیرد؛ createChannels آن از FinTrackApplication و App فراخوانی می‌شود. جست‌وجوی کد محصول استفادهٔ مستقیم از InstrumentationRegistry/androidx.test نشان نداد؛ وابستگی‌های instrumentation در app در androidTestImplementation هستند.

سورس محلی dependency `org.jetbrains.compose.components:components-resources-android:1.10.0` مسیر دیگری نشان می‌دهد: ResourceReader.android.kt پس از FileNotFoundException در assets اصلی، به instrumentedAssets رجوع می‌کند؛ AndroidContextProvider.kt آن را از InstrumentationRegistry.getInstrumentation().context می‌گیرد. این مسیر فقط NoClassDefFoundError را می‌گیرد، نه IllegalStateException نبود runner. بنابراین نبود asset/مسیر resource می‌تواند همین پیام ثانویه را ایجاد کند؛ استک کامل و بستهٔ واقعی برای تأیید این احتمال لازم‌اند. تعویض دوبارهٔ Context یا حذف کورکورانهٔ همهٔ کتابخانه‌های تست علت asset گمشده را اثبات یا اصلاح نمی‌کند.

APK فعلی DirectDebug دارای۳۴۴ورودی composeResources و فایل‌های strings دیزاین‌سیستم است؛ وجود این ورودی‌ها نبود resource در نسخهٔ آسیب‌دیده را رد یا تأیید نمی‌کند. APK قدیمی `app/direct/release/fintrack.apk` هنگام بررسی دیگر در مسیر نبود؛ بازکردن آن شکست خورد و آن تلاش را «APK بدون assets» حساب نمی‌کنیم. چهار خروجی untracked انتشار که در کامیت قبلی حفظ و hash شده بودند، اکنون بیرون از تغییرات این کار در مسیرهای قبلی موجود نیستند؛ وضعیت جدید ثبت شد و هیچ بازگردانی/حذفی روی آن‌ها انجام نشد. فایل متأثر باید با metadata واقعی event تعیین شود.

مرجع: [Crashlytics MCP](https://firebase.google.com/docs/crashlytics/ai-assistance-mcp)، [REST issues/events](https://firebase.google.com/docs/reference/crashlytics/rest). این منابع قرارداد دریافت telemetry را توضیح می‌دهند؛ دادهٔ این پروژه از آن‌ها دریافت نشده است.
