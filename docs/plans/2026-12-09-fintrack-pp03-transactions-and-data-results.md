# نتیجهٔ اجرای PP-03 — تراکنش، عکس و حفظ روابط

اجرای موارد مستقل این بسته انجام شد؛ **پذیرش کامل PP-03 برقرار نیست**: پنج معیار PASS و معیار ششم، به علت چهار ارجاع معیوبِ ازپیش‌موجود در دیتابیس QA، FAIL است. هیچ مورد اجرا‌نشده‌ای موفق معرفی نشده است. این گزارش مجوز پوش نیست.

## نسخه و محیط

- HEAD هنگام آزمون: `f9593ff63f664c4ec9bdeee138aac89681b26130`؛ اصلاح مؤثر محصول همچنان `ce8722ed973a8b078e6c223bc5516f88bb99020b` است. تغییرات این نوبت فقط پلن، گزارش و آزمون‌اند؛ کد محصول، schema و migration تغییر نکردند.
- DirectDebug نصب‌شده با SHA-256 برابر `61be1d4ad04dfd9433bd8068a64e55aea0013ad1ab7cf48b64273548cc328b0e`؛ digest خود `base.apk` روی دستگاه با APK نامزد برابر بود (`pp03/apk-identity.json`).
- `FinTrack_QA_API31` / API31، فارسی، `GLASS_DARK`، `font_scale=1.0`، فقط `adb -P 5038 -s 127.0.0.1:5555` با کنترل هویت AVD. برای console، alias با AVD و boot ID تطبیق داده شد. دستگاه شخصی هدف نبود. شبکه خاموش و Firebase استفاده نشد.
- شواهد خام محلی در `.artifacts/prepush-2026-12-08/pp03/` هستند؛ DB، prefs، APK و تصاویر خصوصی وارد Git نشده‌اند.

## نتیجهٔ شش معیار

| معیار پلن | نتیجه | عمل و انتظار و نتیجهٔ واقعی | شواهد |
|---|---|---|---|
| PP-03/1 | PASS در قرارداد موجود | UI درآمد۱۰۰۰→ویرایش۱۲۰۰→حذف و بازگشت مانده به۰؛ هزینه۱۰۰→۱۵۰→حذف با مانده۱۰۰۰→۹۰۰→۸۵۰→۱۰۰۰؛ انتقال بدون کارمزد۱۰۰→۲۰۰→حذف با دو مانده۱۰۰۰/۰→۹۰۰/۱۰۰→۸۰۰/۲۰۰→۱۰۰۰/۰. مبلغ، واحد، منبع و دسته در تصویر/XML و DB تطبیق داده شدند. ویرایشِ فقط توضیح درآمد، مبلغ/منبع/شخص/تگ/عکس را حفظ کرد. مسیر کارمزد در native معیار۳ آزموده شد؛ UI فعلی ورودی کارمزد ندارد و پذیرش چنین ورودی‌ای ادعا نمی‌شود. | `income-result.json`، `income-metadata-result.json`، `income-amount-edit-result.json`، `income-delete-result.json`؛ `expense-result.json`/`expense-edit-result.json`/`expense-delete-result.json`؛ `transfer-result.json`/`transfer-edit-result.json`/`transfer-delete-result.json` و PNG/XML متناظر |
| PP-03/2 | PASS | دو نمونهٔ مستقل `UpdateTransactionUseCase` روی Repository واقعی و SQLite اندروید: هزینه۱۰۰ از مانده۱۰۰۰→۹۰۰؛ ویرایش۲۰۰→۸۰۰؛ ویرایش۳۰۰ با آبجکت قدیمی→۷۰۰؛ حذف با آبجکت قدیمی→۱۰۰۰؛ حذف دوم بی‌اثر و ویرایش رکورد حذف‌شده مردود بود. | سناریوی اول `transactions-native.txt`؛ `TransactionAtomicRegressionTest` |
| PP-03/3 | PASS | انتقال۱۰۰+کارمزد۱۰:۸۹۰/۱۰۰؛ ویرایش قدیمی۲۰۰+۲۰:۷۸۰/۲۰۰؛ حذف قدیمی:۱۰۰۰/۰. انتقال بدون کارمزد و رد انتقال به همان منبع نیز روی اندروید اجرا شدند. این پذیرش مسیر مالی است، نه افزودن UI جدید کارمزد. | سناریوهای۲ و۳ native؛ آزمون مشترک انتقال کهنه؛ UI انتقال بدون کارمزد |
| PP-03/4 | PASS | دوبار لمس واقعی ثبت هزینه فقط یک ردیف ساخت. دو حذف مستقل مانده را دوبار برنگرداندند. trigger آزمایشی روی آخرین UPDATE موجودی، افزودن/ویرایش را واقعاً شکست داد؛ ردیف، روابط و موجودی rollback شدند؛ پس از برداشتن trigger، retry موفق بود. آزمون‌های VM نیز loading، شکست و دوبار لمس را پوشش دادند. | `expense-before-double-submit.*`، `expense-after-double-submit.*`، `expense-result.json`؛ سناریوهای۱،۵،۶ native؛ XML آزمون‌های VM/DB |
| PP-03/5 | PASS | رسید مصنوعی A از گالری اضافه، ذخیره و بازگشایی شد؛ ویرایش توضیح همان مسیر عکس را حفظ کرد؛ A با B تعویض شد و بایت‌های ذخیره‌شده با فایل B برابر بودند؛ A حذف شده بود. B پس از بازگشایی دیده و سپس از UI حذف شد؛ DB دارای `photoPath=null` و فایل B حذف شد؛ مبلغ و مانده ثابت ماندند. شکست ذخیره، پاک‌سازی فایل یتیم، شکست حذف قدیمی پس از commit، نگه‌داشتن عکس بدون ذخیرهٔ اضافه و بارگذاری دیررس قدیمی با آزمون VM پوشش داده شدند. | `receipt-a-reopened.png`، `receipt-b-reopened.png`، `income-reopened-without-photo.*`، `photo-replacement-result.json`، `photo-removal-result.json`؛ `AddTransactionViewModelRegressionTest` |
| PP-03/6 | **FAIL در شرط FK سراسری**؛ upsertها PASS | full upsert والدهای تراکنش/منبع/دسته/شخص/تگ روابط تراکنش را نگه داشت؛ metadata دارایی، history را حذف نکرد؛ upsert بدهی و قسط، tag/personهای مربوط را حفظ کرد؛ ویرایش SMS شناسه و روابط منبع/دسته را نگه داشت. `integrity_check=ok` بود، ولی `foreign_key_check` چهار ردیف قدیمی برگرداند. تعداد و هویت این خطاها قبل و بعد یکسان‌اند؛ ارجاع معیوب جدید ساخته نشد. صفر بودن کل ارجاعات ادعا نمی‌شود. | دو آزمون جدید `TransactionAtomicRegressionTest`؛ `integrity-investigation.json`، `original-row-comparison.json`، شکست سناریوی۷ native |

شناسه‌های UI: درآمد۶، هزینه۱۳، انتقال۱۴؛ منبع۶ `PUSHQA.BankB` و مقصد۸ `PUSHQA.Zero` داده‌های مصنوعی PP-02 هستند. درآمد، دسته۱۶، شخص۴ و تگ۱۱ داشت؛ هزینه، دسته۱۷ داشت. هر سه تراکنش UI پس از آزمون از خود برنامه حذف شدند و دو مانده به صفر اولیهٔ پیش از این فاز برگشتند. تراکنش‌ها و منابع native نیز متعلق به marker مستقل `PP03-1796813970157` بودند؛ هیچ منبع مالی قدیمی برای تغییر مانده به کار نرفت.

## شمار واقعی آزمون‌ها

۳۰۶ آزمون مشترک تازه: `core:domain=165`، `core:database=120`، `feature-share:ledger=21`؛ failure/error/skipped همگی صفر. این مجموعِ آخرین اجرای هر ماژول است، نه ادعای اجرای یک‌بارهٔ تمام ماژول‌های پروژه. لاگ‌ها: `financial-tests.log`، `photo-tests.log` و `upsert-tests.log`؛ شمار، timestamp و نام suiteها در `unit-summary.json` ثبت‌اند. تست‌های دسکتاپ و `JvmPlatformExporterTest` کنار گذاشته شدند.

Runner تازهٔ `TransactionAcceptanceInstrumentation` با property زیر build و سپس از component ثبت‌شده اجرا شد:

```powershell
.\gradlew.bat :app:assembleDirectDebugAndroidTest '-PfintrackTestRunner=com.kazemieh.fintrack.TransactionAcceptanceInstrumentation' --offline -I .artifacts/prepush-2026-12-08/pp01/android-only.init.gradle
# فقط پس از احراز snapshot قابل‌بازیابی و هویت امولاتور:
adb -P 5038 -s 127.0.0.1:5555 shell am instrument -w -r -e snapshotOwned true com.kazemieh.fintrack.test/com.kazemieh.fintrack.TransactionAcceptanceInstrumentation
```

build موفق بود؛ تست APK با digest `8f3e94c3c80e5ea96ce74dc63d0cee0ead83dddb0ead059727aac7053fae4362` نصب شد. **۷ سناریو اجرا شدند:۶ موفق،۱ شکست، کد پایان۰**. raw log و `transactions-native-result.json` حفظ شده‌اند؛ خروج موفق build جای نتیجهٔ شکست‌خوردهٔ runner معرفی نمی‌شود.

## علت باقی‌ماندن پذیرش

پیش از PP-02، رکوردهای `fixed_expense.id=1` (`QA-Rent`) و `id=2` (`QA-Internet`) هر دو `sourceId=0` و `categoryId=0` داشتند، درحالی‌که والدهای متناظر وجود ندارند. همین چهار violation در baseline، قبل از native و بعد از آن حضور دارند. ستون‌های این جدول `NOT NULL` و دارای FK هستند؛ حذف داده یا جایگزینی حدسی والد، اصلاح معتبر محسوب نمی‌شود. از این شاهد به‌تنهایی نمی‌توان نتیجه گرفت که مسیر فعلی فرم یا migration تولیدکنندهٔ این داده بوده است؛ patch محصول برای پنهان‌کردن خطا اضافه نشد.

برای تکرار روی DB تمیز، ابتدا تلاش شد snapshot جداگانهٔ `FTQA_PP03C_1796815292332` ساخته شود. ذخیره پس از۱۲۰ثانیه timeout شد؛ تلاش resume نیز پاسخ نداد و هیچ snapshot جدید تأییدشده‌ای روی دیسک وجود نداشت. **دیتابیس پاک نشد و اجرای تمیز انجام نشد**. فقط فرایندهای مالکیت‌تأییدشدهٔ همین AVD دوباره اجرا شدند، بدون wipe یا بارگذاری snapshot قدیمی. سپس ۳۵ جدول، چهار prefs،۹ کانال، app-op و تنظیمات با کپی پیش از همین تلاش برابر بودند؛ `clean/recovery-result.json` این بازیابی را تأیید می‌کند. این تطبیق، بازیابی نهایی PP-15 نیست.

قدم دقیق باقی‌مانده: محیط DB تمیز و قابل‌بازیابی را روی همین API31 آماده کن؛ منشأ دو fixture نامعتبر را از رسید ساخت آن‌ها مشخص و baseline QA را به‌صورت کنترل‌شده اصلاح/بازسازی کن؛ سپس همین runner و `foreign_key_check` را دوباره اجرا کن. تا شاهد صفر شدن FK وجود ندارد، معیار۶ و پذیرش کامل PP-03 باز می‌مانند. این مورد فعلاً آزمون شنیداری یا اقدام دستی کاربر نمی‌خواهد.

## حفظ داده و پایان نوبت

مقایسهٔ ردیف‌های قدیمی بر اساس PK نشان داد رکوردهای مالی و روابط قبلی دست‌نخورده‌اند. اثر مورد انتظار اجرای واقعی افزودن تراکنش روی دو ردیف achievement و یک streak ثبت شد؛ بازگرداندن آن‌ها و تمام پیش‌شرط‌های PP-02 طبق PP-15 هنوز باقی است. snapshot اولیهٔ PP-02 و snapshot PP-00 حفظ شدند؛ snapshot ناموفق جدید به‌عنوان قابل‌بازیابی معرفی نشده است. دو تصویر عمومیِ ساخته‌شده برای این آزمون پس از تطبیق hash پاک شدند و هر دو فایل داخلی رسید نیز از مسیر واقعی ویرایش حذف شدند.

تغییرات این فاز سه فایل آزمون و همین مستندات‌اند. فاز PP-04 شروع نشد. دو یافتهٔ قبلی دربارهٔ هویت effect ویرایش منبع و جمع ارزهای متفاوت برای بسته‌های مربوط باقی‌اند و در این فاز ادعای رفع ندارند. هیچ push یا انتشار انجام نشد.
