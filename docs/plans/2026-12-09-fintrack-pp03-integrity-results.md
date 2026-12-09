# پذیرش نهایی یکپارچگی PP-03 — ۹ دسامبر ۲۰۲۶

PP-03 با هر شش معیار PASS بسته شد. این گزارش نتیجهٔ شکست تاریخی معیار۶ را در گزارش تراکنش‌ها supersede می‌کند؛ پذیرش کل پلن یا مجوز پوش نیست.

## علت و اصلاح

مدل دامنه و backup برای دسته/منبع انتخاب‌نشدهٔ هزینهٔ ثابت مقدار صفر دارند؛ schema قبلی این دو رابطه را اجباری و دارای FK تعریف کرده بود. دو رکورد قدیمی ساخته‌شده از فرم واقعی، چهار ارجاع صفر بدون والد داشتند. نبود انتخاب باید در SQLite با NULL نمایش داده شود.

- schema39 دو ستون اختیاری دارد؛ چهار مرز insert/update/full-upsert فقط sentinel صفر را به NULL تبدیل می‌کنند. شناسهٔ غیرصفر نامعتبر همچنان خطای FK می‌دهد.
- سه mapper مقدار NULL را برای سازگاری مدل و backup به صفر برمی‌گردانند.
- migration38→39 فقط صفرِ فاقد والد را اصلاح می‌کند؛ والد واقعی با id=0 حفظ می‌شود. روابط تگ/شخص، رسیدهای ثبت مالی، تمام فیلدها، شناسه‌ها و high-water mark حفظ می‌شوند. شکست بازگردانی child در تست، کل migration را rollback کرد. exception بلعیده نشده و والد ساختگی/منبع پیش‌فرض تخصیص داده نشد.

## آزمون‌ها و پذیرش

محیط: FinTrack_QA_API31، API31، فارسی، GLASS_DARK، فونت پیش‌فرض1.0؛ فقط serial احرازشدهٔ 127.0.0.1:5555 روی adb port5038. Firebase و دستگاه شخصی استفاده نشدند.

| آزمون | نتیجه | شاهد محلی در `.artifacts/prepush-2026-12-08/pp03-integrity/` |
|---|---|---|
| بازتولید پیش از اصلاح | درج بدون انتخاب با FK شکست خورد؛ migration قدیمی داده را اصلاح نمی‌کرد | `optional-links-red.xml`، `migration-valid-red.xml` |
| تست‌های جدید | ۵/۵ PASS: نبود انتخاب، چهار مسیر نوشتن و mapperها، رد شناسهٔ نامعتبر، حفظ داده/child/رسید/sequence و rollback migration | `optional-links-green-final.log` و XMLهای jvmTest |
| آزمون‌های مشترک مرتبط | ۳۴۰ PASS، failure/error/skipped صفر: database125، domain165، data29، ledger21؛ fixed-expense jvmTest برابر NO-SOURCE، نه PASS | `unit-summary.json`، لاگ build/test |
| ارتقای واقعی بدون پاک‌کردن داده | نصب APK جدید با install -r؛ startup عادی موفق؛ schema38→39 | `android-upgrade-result.json`، `install-upgrade.txt`، `upgrade-logcat.txt`، `upgraded-home.png/xml` |
| حفظ داده هنگام ارتقا | ۳۴ جدول برنامه/sequence دقیقاً مطابق انتظار؛ فقط چهار مقدار صفر به NULL. جدول سیستمی android_metadata با اجرای اپ فارسی از en_US به fa تغییر کرد | `android-row-comparison.json`، `migration-additional-differences.json` |
| سناریوهای مالی و rollback روی SQLite اندروید | ۷/۷ PASS، شامل stale edit/delete، انتقال با کارمزد، تکرار، شکست آخر عملیات و FK سراسری | `transactions-native-result.json`، `transactions-native.txt` |
| مسیر هزینهٔ ثابت و رسیدهای ثبت | ۵/۵ PASS روی همان APK ارتقایافته | `fixed-atomic-native-result.json`، `fixed-atomic-native.txt` |
| یکپارچگی پس از تمام nativeها | integrity_check=ok؛ foreign_key_check=[]؛ schema39؛ QA-Rent120000 و QA-Internet25000 با همان شناسه/عنوان/مبلغ و روابط اختیاری NULL باقی‌اند | `final-integrity.json`، `final-after-native.db` |

APK محصول آزموده‌شده SHA-256: `5ff388b7e6f31c1f04882e1a1fe2fb8579faa385a722e60e3b7d37c8741766c0`؛ اصلاحات بر مبنای HEAD `9082c38f6b0f1e0a52eeeffa23258a73b2b742a8` ساخته شدند. build اپ و runnerهای Android موفق بود. آزمون‌های UI مالی و عکس پنج معیار قبلی در گزارش تاریخی محفوظ‌اند؛ این اصلاح به مرز persistence هزینهٔ ثابت محدود است و ادعای تکرار UI عکس در این نوبت نمی‌شود.

## ایمنی و دامنه

پیش از ارتقا، دادهٔ جاری و prefs/files/no_backup در backup محلی با SHA-256 `20fd565ec09c1027235759c36e0f6df15aef32410619916537fdb60158585fde` نگهداری شدند؛ DB پاک نشد. snapshot اولیهٔ PP-02 نیز محفوظ است. داده‌های مصنوعی native و پاک‌سازی/بازیابی نهایی در PP-15 باقی‌اند. هنگام مقایسهٔ بازیابی و نصب APK جدید در PP-13/PP-15، تغییر مجاز schema38→39 و چهار sentinel مذکور لحاظ شود؛ برابری خام schema قدیم با schema جدید ادعا نشود. ردیف‌های والد وابسته به PP-11/PP-12 صرف بسته‌شدن PP-03 بسته نمی‌شوند. PP-04 آغاز نشد؛ پوش انجام نشد.
