# نتیجهٔ PP-01 — ساخت و آزمون‌های خودکار اندروید

۸ دسامبر۲۰۲۶ · **PASS، هر شش معیار این فاز انجام شد.** این نتیجه قبولی build و آزمون‌های انتخاب‌شده است؛ ماتریس UI/اعلان‌ها و آمادگی پوش هنوز در فازهای بعد بررسی می‌شوند.

## نسخه و محیط

- commit ورودی: `e5a97f058cd23f771d36bcf09952f0ee215a9caa`؛ workspace هنگام شروع پاک بود و سورس محصول در این فاز تغییر نکرد.
- APK: DirectDebug، SHA-256=`3a4abde73d9f1e59a0e24f0314932647ae4525cee60051a6fab6f0530ad41d00`. خروجی همان build کپی و نصب شد؛ hash فایل base.apk نصب‌شده از روی دستگاه با نامزد برابر بود. یکسان‌ماندن hash با build قبلی به علت تغییر صرف مستندات/ثبات سورس است؛ artifact worktree دیگر استفاده نشد.
- FinTrack_QA_API31/API31، فارسی، GLASS_DARK و فونت1.0؛ serial=127.0.0.1:5555 روی adb5038. دستگاه فیزیکی هدف قرار نگرفت.
- build با --offline و guard منع taskهای upload مربوط به Firebase/Crashlytics؛ شبکهٔ امولاتور خاموش بود و دسترسی Firebase انجام نشد.

## معیارها

| معیار | نتیجهٔ واقعی | وضعیت |
|---|---|---|
| ساخت و نصب | assembleDirectDebug، testDirectDebugUnitTest و verifyTranslationFormats در build موفق3m26 اجرا شدند؛ APK نصب و خانهٔ فارسی با ناوبری/کارت‌ها روی تصویر و XML مشاهده شد | PASS |
| منطق مشترک و SQLite | ۳۹۵ آزمون در۱۶ماژول، صفر failure/error/skipped؛ شمار annotations سورس نیز۳۹۵ و timestamps XML تازه‌اند | PASS |
| حذف پوشش دسکتاپ | DesktopUnversionedMigrationTest و JvmPlatformExporterTest اجرا نشدند؛ init-script فیلتر و force اجرای تازهٔ Test را ثبت کرده است | PASS |
| قراردادهای مالی/پیامک | تست‌های atomic/upsert/generatedID/rollback/replay، عکس و موجودی، رسید هزینه ثابت، بدهی، بودجه، OTP و۱۳تست NoteReminderDelivery در مجموعهٔ موفق قرار دارند | PASS |
| runner صحیح | سه testAPK جدا با fintrackTestRunner ساخته و component با pm list instrumentation تطبیق داده شد؛ runnerها و Gradle هم‌زمان اجرا نشدند | PASS |
| نتیجه خام |۱۸تست native واقعی مطابق۱۸فراخوانی test در سورس؛ تمام failures=0 و INSTRUMENTATION_CODE=-1؛۸خروجی privacy نیزtrue | PASS |

**NO-SOURCE:** app:testDirectDebugUnitTest و feature-share:fixed-expense:jvmTest تست مستقل ندارند؛ شمار آن‌ها صفر است و تست پاس‌شده محسوب نشده‌اند. قرارداد هزینه ثابت در domain/database آزموده شد؛ تست اختصاصی Worker/UI آن متعلق به PP-10 است. کامپایل مشترک JVM، اجرای اپ یا تست exporter دسکتاپ نیست.

## شمار دقیق آزمون‌های تازه

| ماژول | تعداد XML | تعداد آزمون | annotations سورس | failure/error/skipped |
|---|---|---|---|---|
| `core/money` | 1 | 2 | 2 | 0/0/0 |
| `core/designsystem` | 1 | 3 | 3 | 0/0/0 |
| `core/domain` | 29 | 165 | 165 | 0/0/0 |
| `core/data` | 7 | 27 | 27 | 0/0/0 |
| `core/database` | 19 | 118 | 118 | 0/0/0 |
| `feature-share/ledger` | 2 | 20 | 20 | 0/0/0 |
| `feature-share/source` | 3 | 12 | 12 | 0/0/0 |
| `feature-share/category` | 1 | 2 | 2 | 0/0/0 |
| `feature-share/tags` | 2 | 6 | 6 | 0/0/0 |
| `feature-share/person` | 2 | 6 | 6 | 0/0/0 |
| `feature-share/budget` | 1 | 5 | 5 | 0/0/0 |
| `feature-share/debt` | 1 | 3 | 3 | 0/0/0 |
| `feature-share/asset` | 1 | 2 | 2 | 0/0/0 |
| `feature-share/notes` | 1 | 7 | 7 | 0/0/0 |
| `feature-share/shopping` | 1 | 3 | 3 | 0/0/0 |
| `feature-share/sms-reader` | 4 | 14 | 14 | 0/0/0 |

آزمون‌های source/main دست‌نخورده‌اند. همهٔ Taskهای Test با outputs.upToDateWhen=false و cacheIf=false اجرا شدند؛ استفادهٔ cache در compile/resource وظایف دیگر، اجرای تازهٔ این تست‌ها را جایگزین نکرده است.

## native منتخب

| runner | انتظار از سورس فعلی | اجرا / شکست / code | hash testAPK |
|---|---|---|---|
| `NotificationIdentityInstrumentation` | 9 | 9 / 0 / -1 | `28bb24a207bd28cda85c8815f216b7a498900ea004ea7900f43523457d704cdb` |
| `TranslationFormatInstrumentation` | 4 | 4 / 0 / -1 | `d71873c163dd99cd5ead7df3121ac2e39a02e6809536753866b0de179c93d024` |
| `N07SingleAlertAndPrivacyInstrumentation` | 5 | 5 / 0 / -1 | `88aaff6f06f6d6255c89701fb901318c13915f2341aa64ef4b1fc5825b54bdac` |

Translation فقط با language=fa اجرا شد. بررسی ایستای قالب۴۵۲۹رشته در۳فایل locale، تست اجرایی زبان دیگر نیست. Native identity و privacy، شاهد کامل بنر گذرا، صدای تازه یا سوایپ واقعی صفحه قفل نیستند؛ آن‌ها در PP-08 باقی‌اند. سایر runnerهای تخصصی، از جمله NoteDelivery هفت‌تایی، طبق بستهٔ PP-09/10 اجرا خواهند شد و اینجا پاس نشده‌اند.

## تلاش نامعتبر و اصلاح آن

اولین فرمان ساخت identity به علت شکستن property نقطه‌دار توسط PowerShell با پیام Task .kazemieh.fintrack.NotificationIdentityInstrumentation not found رد شد. این خطای فرمان مجری بود و با quote کل آرگومان `'-PfintrackTestRunner=...'` اصلاح شد؛ نه خطای اپ و نه تست قرمز محصول. اجرای معتبر جدا در identity-build-corrected.log ذخیره شد. پس از آن build هر سه ابزار native موفق بود.

## حفاظت داده و شواهد

Snapshot اختصاصی `FTQA_PP01_1796733614661` قبل از نصب ساخته شد؛ اثر انگشت ورودی با PP-00 برابر بود. پس از تست‌ها snapshot load شد و 35جدول، 4فایلprefs، 9کانال اعلان و app-op/تنظیمات با مبنا برابر بودند؛ سپس فقط snapshot همین فاز حذف شد. snapshot ذخیره‌شدهٔ PP-00 حذف یا مصرف نشده است؛ پیش از استفادهٔ آتی باید تغییرنکردن داده کنترل شود. فایل core/data/test.db که توسط تست تولید شد، به artifacts منتقل شد و وارد commit نشد.

رسیدهای خصوصی/محلی در `.artifacts/prepush-2026-12-08/pp01/`: build-and-tests.log، android-only.init.gradle، unit-test-summary.json (جزئیات تمام suiteها و hash XML)، candidate/app-direct-debug.apk، installed-apk-proof.json، candidate-install.txt، candidate-launch.txt، candidate-home.xml/png، سه فایل *-native.txt و *-result.json، session.json و restoration-result.json. داده و APK در Git ثبت نمی‌شوند.

**مانع یا شکست محصول در PP-01 یافت نشد.** قدم بعد PP-02 است؛ فازهای بعد و پذیرش نهایی ردیف‌های جدول هنوز تیک نخورده‌اند.
