# ادامهٔ اجرای پیش از پوش — ۱۲ دسامبر ۲۰۲۶

ادامهٔ [نتایج۹دسامبر](2026-12-09-fintrack-pp04-onward-results.md)، بدون پوش/انتشار. این گزارش در حال تکمیل است؛ وضعیت‌های باز، قبولی نیستند.

## تثبیت ادامه

- HEAD همان `725b02f4` است. تغییرات باقی‌ماندهٔ شروع این نوبت، همان توسعهٔ آزمون IgnoredSmsInstrumentation، پلن و گزارش۹دسامبر بودند؛ تغییر جدید کاربر مشاهده نشد و هیچ reset/stash/checkout اجرا نشد.
- امولاتور خاموش بود. همان `FinTrack_QA_API31` بدونwipe و بدونload snapshot قدیمی بالا آمد. API31، bootکامل، PackageManager، serial127.0.0.1:5555/port5038، aliasemulator-5554/5037 و bootIDیکسان احراز شدند. دستگاه فیزیکی متصل به5037 هدف هیچ فرمانی نبود.
- شبکهٔ QAخاموش است؛ Firebase استفاده نشد. فارسی/GLASS_DARK و ترجیحات موجود در backup تازه کنترل شدند. قبل از آزمون مجدد، tar کامل داده در حالتforce-stop و snapshot تازهٔ `FTQA_PP_CONT_20261212` با پاسخOK ذخیره شدند. شواهد این نوبت در `.artifacts/prepush-2026-12-12/` هستند.
- APKمحصول همان کامیت725b02f4 و hash ثبت‌شدهٔ۹دسامبر است؛ تغییرات تازه فقط آزمون/مستندات‌اند. testAPKهر runner مستقل build/install و hash آن در `pp04/native/<Runner>/result.json` ثبت می‌شود.

## شکست قرمز Worker و بازآزمایی

خروجی ناتمام نوبت قبل نشان داد FixedExpenseWorkerInstrumentation درline86 با `tests=0/failures=1/code=0` شکست خورده بود؛ نتیجهٔ خام و APKآزمون در `worker-red/` حفظ شدند. اجرای FixedExpenseDelivery آن نوبت rawخالی داشت و پذیرفته نشد.

علت شکست، oracle آزمون بود: `getAllTransactions()` شامل tombstoneهاست، ولی `getTransactionCount()` فقط `syncStatus!=2` را می‌شمارد. پیش از Worker، شمار کل41 و شمار فعال26 بود؛ oracle نادرست انتظار44 می‌ساخت، درحالی‌که انتظار صحیح29 است. دادهٔ حفظ‌شده دقیقاً transaction42/43/44، سه receipt با سه موعد مستقل وsource27.balance=7000 را نشان داد؛ `worker-oracle-root-cause.json` شاهد این تشخیص است.

اصلاح فقط به ذخیرهٔ `originalCount` از همان قرارداد شمار فعال و مقایسهٔ delta با آن محدود شد؛ مجموعهٔ oldIds برای شناسایی ردیف‌های تازه حفظ شد. رفتار محصول تغییر نکرد.

بازآزمایی تازه: **۸تست، صفرشکست، code=-1، retry_attempt=1**. رقابت دوWorker، catch-upسه دوره، مشاهدهٔ دوVM، replay، شکست آخرینreceipt و rollback، retryواقعی، بستن هزینهٔ یک‌باره و خاموش‌کردنautoPost همگی طی همین runner اجرا شدند. rawجدید در `pp04/native/FixedExpenseWorkerInstrumentation/raw.txt` است.

## اجرای تازهٔ هزینهٔ ثابت تا این نقطه

| runner | تست/شکست | حدود نتیجه |
|---|---|---|
| FixedExpenseAtomicInstrumentation | 5/0 | PASSnative۹دسامبر، رویAPKمحصول همین نسخه |
| FixedExpenseDomainInstrumentation | 5/0 | PASSnative۹دسامبر، شامل ارز ذخیره‌شده و snapshotکهنه |
| FixedExpensePostingUiInstrumentation | 9/0 | PASSدوVM/ثبت/rollback۹دسامبر؛ نامUiبه‌تنهایی شاهد تعامل بصری دوصفحه نیست |
| FixedExpenseWorkerInstrumentation | 8/0 | PASSبازآزمایی۱۲دسامبر پس از اصلاحoracle |
| FixedExpenseDeliveryInstrumentation | 8/0 | PASS۱۲دسامبر؛ متن تازه و7000USDدرخروجی واقعی، وقایع نامعتبر طبقrunner |
| FixedExpenseFormInstrumentation | 1/0 | PASSVM/repositoryاندروید۱۲دسامبر؛ حفظUSD، موعد، reminderخاموش درویرایش توضیح |
| FixedExpenseSchedulingInstrumentation | 8/0 | PASS۱۲دسامبر؛ delayواقعی3599881→10799827ms، ایجاد/تعویض/لغو طبقrunner |

تعامل انتخابگر ساعت/دقیقه و تمام شواهد بنر/سوایپ قفل، با این جدول به‌صورت خودکار پذیرفته نمی‌شوند.

## تکمیل آزمون‌های نادیده و پشتیبان‌گیری

- IgnoredSmsInstrumentationتوسعه‌یافته، **۵تست/صفرشکست** با testAPKhash=`4893cef2ba3ae98c69fe4b00205786d9acd33f7e89c04d357b847cfae1b0facf` روی۹دسامبر اجرا شد. Workerواقعی، fixture۲۹روزه را حفظ و رکورد مرز۳۰روز و قدیمی‌تر را حذف کرد؛ ordinary و consumed حفظ شدند. مرز دقیق با cutoffثابت در SQLite نیز قبلاً آزموده شد؛ درWorker، زمان اجرای واقعی بعد ازreferenceTimeاست.
- آزمون `BackupData hasAnyData returns true individually for each entity list` قبلاً فقط چهارفیلد را مستقل می‌سنجید. اکنون هر۱۴مجموعه، ازجملهreceiptهزینهٔ ثابت، به‌تنهایی بررسی می‌شوند. اجرای تازهٔ SyncRegressionTest، **۲تست/صفرشکست**؛ `pp12-hasAnyData.log` و XMLماژولdataشاهدند. این۲تست مجدداً به مجموع۳۸۶تست قبلی افزوده نمی‌شوند؛ همانsuiteباپوشش کامل‌ترند.
- این تغییر آزمون است و syncپنهان/شبکه/Firebase را فعال نمی‌کند. پذیرش خروجی جامع PDF/CSV/Excel و UIکاملimport/share همچنان مطابق اصلاح دامنهٔ پلن موکول است.

## بازآزمایی مانع محیطی Route/Target

پس از شروع سرد امولاتور، پنجرهٔ `System UI isn't responding / Close app / Wait` روی اپ باقی مانده بود؛ `resume-system-ui-state` و `system-ui-processes.txt` شاهدند. RouteچهارtimeoutوTargetدوtimeoutبصری داشتند. rawهای ناموفق در `ui-env-failed/` نگه‌داری شدند؛ این اجراها PASS نیستند و باگ محصول از آنها استنتاج نشد.

پس از انتخابWait و کنترل دوبارهٔ خانهٔ قابل تعامل، همانRouteوTargetبدون تغییر محصول دوباره اجرا شدند: **Route=4/0 وTarget=6/0**، codeهر دو=-1. TranslationFormatInstrumentationنیز باlanguage=fa، **4/0** بود. این شواهد معادل آزمون زبان دیگر نیستند.

## باگ واقعی PP04-STALE-ENTITY و اصلاح

بررسی انتهای زنجیرهٔ فرم نشان داد اصلاح725b02f4برای نتیجهٔ صفرVM کافی نبود: datasourceچهارموجودیت مستقل از نتیجهٔSQLهمیشه1می‌داد. بنابراین ویرایش رکورد مفقود موفقیت کاذب و ویرایش snapshotحذف‌شده، احیای tombstoneمی‌ساخت؛ درمنبع/دسته ممکن بود انتخاب پیش‌فرض معتبر دیگر را هم پاک کند.

EntityStaleEditTestباSQLiteواقعی، هشت حالت مفقود/حذف‌نرم برایsource/category/tag/personرا اجرا کرد؛ پیش ازاصلاح **8/8شکست** (`stale-entity-red.log`). اصلاح درهمانdatasourceو داخلtransactionاست: وجود و وضعیت فعال رکورد پیش از نوشتن و پیش ازclearDefaultبررسی و درصورت نبود/حذف، صفر برگردانده می‌شود. هیچschema/migrationیاقابلیت تازه اضافه نشد؛ full-upsert/importقرارداد جداگانهٔ خود را حفظ می‌کند.

اجرای کامل پس ازاصلاح: **394تست، failure=error=skipped=0** در74suite؛ شمار وtimestampدر `green-unit-summary.json`. هشت حالت تازه، پیش‌فرض و ماندهٔ رکورد معتبر را حفظ و عدم احیای حذف‌شده را تأیید کردند. buildDirectDebug، taskunitاندروید (NO-SOURCE) وverifyTranslationFormatsموفق‌اند (`stale-entity-green-build.log`). اعتباربخشی UIوAPKجدید درادامه ثبت می‌شود.

## اصلاح نمایش خطا و شواهد تکمیلی PP-04

اصلاح datasource در کامیت8402bf5c ثبت شد. سپس آزمون واقعی فرم باز و حذف‌نرم همان رکورد نشان داد Snackbar سراسری پشت شیت دیده نمی‌شود. کامیتd2ac13c1 خطای ذخیره را داخل هر چهار فرم نمایش می‌دهد؛ draft حفظ و با ویرایش یا افزودن تازه خطا پاک می‌شود. هیچ resource تازه یا رشتهٔ سخت‌کدشده اضافه نشد. ۳۸آزمون چهارماژول و assembleDirectDebug موفق‌اند؛ inline-error-final-build.log. APK آزموده‌شده SHA256=89004235c74832adf7d04482a2a2d228d55926169e0cfafd08fe1f65fc8eea9e در candidate-inline است.

چهار شاهد stale-source/category/person/tag-inline-error-green، خطای فارسی «ذخیره انجام نشد. دوباره تلاش کنید.» و draft باقی‌مانده را ثبت کردند. حذف فقط روی fixtureهای PP12QA اعمال شد؛ رکوردها احیا نشدند و پیش‌فرض معتبر حفظ شد. category-next-add-empty-latest، person-next-add-empty-latest، tag-next-add-clears-failed-draft و source-next-add-empty-latest فرم بعدی خالی را نشان می‌دهند. ویرایش موفق source6 به PUSHQA.BankB.Valid و category16 به PUSHQA.Income.Valid، فرم را بست و query را حفظ کرد.

ENT-03a = PASS: دو تراکنش واقعی از UI ساخته شدند: id77 مبلغ101/source6/category17/person2/tag11 و id78 مبلغ202/source6/category17/person3/بدونtag. دو شخص هم‌نام با شناسهٔ مستقل به‌ترتیب فقط101 و202 را نمایش دادند؛ tag11 فقط101، source6 سه‌تراکنش مجموع403، category17 پنج‌تراکنش مجموع10403. nonempty-id-filter-financial-proof.csv و person2-id-filter-nonempty، person3-id-filter-nonempty، tag11-id-filter-nonempty، source6-id-filter-nonempty و category17-id-filter-nonempty شواهدند. تگ فرم اول به فرم بعدی نشت نکرد. محیط همهٔ این موارد API31/فارسی/GLASS_DARK/font1.0، دادهٔ مصنوعی و شبکه خاموش است.

## جست‌وجوی واقعی فارسی بودجه

بودجهٔ مصنوعی100000تومانی دسته17 از فرم واقعی ساخته شد؛ مصرف10403 و مانده89597. روی کیبورد فارسی AOSP، «تست» وارد شد و نتیجه خالی بود. حرکت مکان‌نما و حذف، متن را به «تس» تبدیل کرد؛ این شاهد به‌تنهایی حذف از وسط متن را ثابت نمی‌کند و آن معیار باز می‌ماند. Enter سخت‌افزاری ارسال شد؛ شاهد software IME Search محسوب نمی‌شود. شواهد budget-search-fixture-created و budget-persian-query-keyboard، budget-persian-middle-delete، budget-persian-ime-enter. معیار کامل PP-05 هنوز PASS نیست.

## انتخابگر ساعت/دقیقه و حفظ فرم هزینهٔ ثابت

DS-04a در محدودهٔ API31/فارسی/دارک/font1.0: لمس مستقیم ساعت16 و دقیقه34 مقدار15:35 را به16:34 تغییر داد؛ تایید و بازگشایی همان مقدار را حفظ کردند. اسکرول دقیقه34→36 و انصراف، مقدار تاییدشده16:34 را تغییر نداد. شواهد fixed-time-picker-open، fixed-time-direct-tap-selected، fixed-time-confirmed، fixed-time-reopened، fixed-time-scroll-before-cancel، fixed-time-cancel-keeps-confirmed. این پیش‌نویس با gesture بسته شد و ذخیره‌شده ادعا نمی‌شود.

سپس رکورد مستقل PP12QA.Time با مبلغ700/category17/IRT، reminderروشن و autoPostخاموش ازUI ساخته شد؛ زمان16:36 تایید و ذخیره شد. id56 و reminderTime=1797080760000، fixed-time-saved.csv. ویرایش فقط یادداشت به PP12QA time metadata و ذخیره، سپس force-stop/launcher واقعی؛ رکورد و زمان و reminderEnabled=1 حفظ شدند، fixed-time-after-cold.csv و fixed-time-cold-reminder-visible. FKخالی و integrity=ok. مبلغ و ارز و دوره و nextDueDate ثابت ماندند. این شاهد PP10 فرم و زمان است؛ معادل تحویل بنر/سوایپ قفل یا پذیرش تمام FIX-01 نیست.

اصلاح نمایش خطا d2ac13c1 و توسعهٔ آزمون‌ها d9fd5828 کامیت شدند. GitNexus با --pdg --index-only روی d2ac13c1 موفق بود؛ محدودیت FTS DLL و truncation مسیرها صریحاً در final-index-pdg.log باقی است و گراف کامل ادعا نمی‌شود. تغییر d9fd5828 فقط آزمون است و APKمحصول را تغییر نمی‌دهد.

## PP08/PP10 هزینهٔ ثابت: بنر واقعی و سوایپ پنل

helper موجود FixedExpenseNotificationAcceptanceInstrumentation فقط آماده‌سازی است (testsندارد؛ PASS تست محسوب نمی‌شود). با snapshotمالکیت‌تاییدشده، source43/balance10000 و expense57=Aدستی و58=Bخودکار ایجاد شد. Workerواقعی B یک transaction79/receiptساخت و balance9000شد؛ Aبدونreceipt. دوWorkerیادآور واقعی45ثانیه بعد دوکارت مستقل باtag+idوimportance4/soundسیستم/bypassDndfalseتحویل دادند. DND=0. ضبط pp08-fixed-delivery.mp4 و contact sheet pp08-fixed-banner-contact.png بنر واقعی را درفریم‌های پس ازثانیه41 نشان می‌دهند؛ تایید شنیداری تازه ادعا نمی‌شود.

درپنل واقعی، Aبهچپ وBبراست سوایپ شدند. screenshots pp08-fixed-A-panel-left-dismissed و pp08-fixed-B-panel-right-dismissed و dumpsysمتناظر: Aحذف وBحفظ، سپسBحذف. money-before/after-panel.csv یکسان: source43=9000، فقطreceipt58وtransaction79؛ Aثبت‌نشده باقی ماند.

rescheduleهمانوقوع بعدازسوایپ کارت را برنگرداند؛ inspectدوWorkerSUCCEEDED/attempt1وهمانمانده/receiptرا نشان داد. این «قفل‌سوایپ» نیست، چون کارت تازه نداشت. PINموقت باقفل واقعی تنظیم شد؛ baselineقفلdisabled=trueبود. سپسfixtureجدید source44/expenses59,60برایقفل ایجاد شد؛ اینبخش درحالاجراست. PIN/locksettingsبایددرPP15بازیابی‌شوند.

قفل واقعی هزینهٔ ثابت تکمیل شد: fixtureتازه source44/expense59=Aو60=B، Workerواقعی باحدود15ثانیهتاخیر بهموعد دوکارت ساخت؛ تصویر pp08-fixed-lock-actual-cards رویقفلPINوlockiconاست. Aبهچپ وBبراست رویخودصفحهقفل حذف شدند؛ pp08-fixed-lock-A-left و pp08-fixed-lock-B-right. قفل باقی‌ماند. source44=9000و فقطtransaction80/receipt60 حفظ؛ Aهیچثبت/رسیدنداشت. pp08-fixed-lock-money-after.csv. سپس باPINباز شد، PINموقت پاک وdisabled=trueبه‌مبنا برگشت؛ بازیابیجامعPP15هنوزانجامنشده. جزئیاتدراینآزمونprivacyخاموشبودند؛ پذیرشprivacyروشن ادعانمی‌شود.

## یادداشت ازUI و تغییر/لغو موعد خرید

یادداشت13=PP12QA.Note باعنوان/متن مستقل و موعدامروز14:49 ازUIواقعی ساخته شد؛ reminderTime1797074340000 در note-ui-near-reminder.csv. Scheduler/Workerواقعی یککارت باعنوانهمانرکورد ساخت؛ ویدیو pp08-note-ui-delivery.mp4 و contact sheetدرردیفدومفریمچهارم بنررا نشان می‌دهند. پنل note13-delivered-panel و لمس واقعیبدنه، note13-body-opens-exact-editor حاویPP12QA.NoteوPP12QA body for reminder را بازکرد. اینتحویل عادی، قبولییادداشتقفل‌شده یا تمامسوایپ‌هانیست.

خرید6=PP12QA.Shopping ازUI، مبلغ900IRT/unchecked با موعد22آذر09:00ساخته شد. WorkName shopping_6 یکjobENQUEUED(state0) باUUID866f5517… داشت. ویرایشواقعی موعدبه23آذر09:00، jobمنحصربه‌فردرا به0b4f5a9f… باdelayجدید تعویض کرد. انصراف ازشیتحذف رکورد/موعدرا نگهداشت؛ تاییدحذفهمانرکورد، jobجدیدراCANCELLED(state5)کرد. shopping6-scheduled-work.csv، after-edit-work.csv، after-cancel-delete.csv، after-delete-work.csv و shopping6-delete-confirm/deleted-uiشواهدند. حذفازUIبود؛ تکمیلقابلیتخرید یاقبولیجامعQA-N7ادعانمی‌شود. تغییرساعت/برداشتنموعد/خریدشدن ونمایش مقصداعلانخرید هنوزبخش‌هایجداگانه‌اند.

## تسویهٔ واقعی بدهی و طلب ازUI

بدهی5/PUSHQA.Person.Edit باpostروشن/source5/category17: لغو فرم تغییری نداد (before/after-cancel برابربایتی). دوinputtapسریع رویتایید فقطtx81=5000EXPENSE ساخت؛ debt5settled1 وsource5از90000به85000. لمس دوم پسازبسته‌شدن فرم بهجزئیاتشخص زیرین رفت؛ ادعای دو callbackهم‌زمان ازاینUIنداریم.

طلب6/PUSHQA.Person باsource11/USDردشد؛ خطایinlineفارسی وdraftباز درreceivable-currency-mismatch-blocked، بدونتسویه/تراکنش. sourceجایگزین6/IRT انتخاب و تایید شد؛ tx82=6000INCOME/source6/category16، balance6از-403به5597، source11=50USDثابت. person4بهtx81 وperson5بهtx82کپی شدند؛ FKخالی، debt5-6-settled-financial-proof.csv.

بدهی3/QA Same Name باpostخاموش تسویهشد؛ تمامsourcebalanceهاوtransactions قبل/بعدبرابربایتی (debt-off-financial-before/after.csv)، فقطتسویهتغییرکرد. تلاش نخست برایطلبفاقدمنبع، به‌علتبریده‌بودنردیف4، ردیفsynthetic2/QA BASE Receivable را انتخاب کرد وtx83=4000INCOME/source3ساخت؛ ایناجرا آزموننبودمنبع نیست. پسازاسکرولبهبالا، ردیف4/60000بدونsource درست انتخاب وpostروشن/تایید شد؛ validationدرdebt4-no-source-validation-actual، سپسلغوشد. تماماینfixtureهادرPP15بازیابیمی‌شوند. جایگزینیدسته/کپیtagوهمهٔشاخه‌هایخطاهنوزباقی‌اند؛ DEBT-01کاملPASSنیست.

## PP11/PP13 آغاز دادهٔ تازه

قبل ازتغییر، snapshotجدید FTQA_PP13_20261212 باOK وtarکاملbefore-pp13-data.tarذخیرهشد؛ aliasconsole وbootIDتطبیقیافتند. ابتداpmclearرویهمینAPKانجامشد؛ اینپاک‌سازی، نصبcleanباuninstallنیست وکانال‌هاباقی‌اند. صفحه‌اولآن‌بوردینگبدونsync، تمGLASS_DARK، مجوزSMSباALLOWواقعی، رفتنصفحه‌منبع/بازگشت‌مجوز، force-stop/شروع‌سردوبازدیددوباره‌مجوزثبتشدند. pp11-permissions-package.txt اعطای واقعی RECEIVE_SMS را ثبت می‌کند؛ READ_SMS در manifest درخواست نشده است؛ API31مجوزruntimeاعلانندارد.

منبعPP13QA.Freshبا10000ساخته ویکخرج125ازفرمواقعیثبتشد؛ مانده9875/tx1/category6. pp13-fresh-financial.csv، FKخالی، integrityok، درهرنوعcategoryیکdefault. اینشاهدنصبپاکباuninstallنیست؛ آزموننصبمستقلدرادامه‌اجرامی‌شود. بازیابیمحیطداده‌دارهنوزبازاست.

## نصب پاک واقعی و ارتقای معتبر33→39

پسازآزمونداده‌تازه، uninstallوinstallواقعیهماننامزد انجامشد؛ آنبوردینگفارسی/GLASS_DARK تاخانه وخرج222ازمنبعPP13QA.Clean با20000انجامشد؛ مانده19778، tx1=222/category6، FKخالیوintegrityok. شواهد pp13-clean-install-onboarding، pp13-clean-install-first-financial وpp13-clean-financial.csv. اینبخش نصبپاکنامزدPASSاست.

سپسنامزدuninstall وAPKواقعیref69c0f531970aeb9e03081d8d2cf25b3d9a6853ad نصبواجرایاولشد. بازسازیقدیمیفقطsettings.gradle.ktsمحلیبرایresolveتغییرداشت؛ سورسمحصولهمانref. SHA256مبنا834387e8d70b64abbdfe39194dc09bc9256c76275278052572321f55c1df2171. خودنسخهقدیمی منبع30000، شخصPP13QA.Person، تگPP13QA.Tag وخرج333باهمانروابطساخت؛ مانده29667. دیتابیسuser_version33بود.

install-rنامزد بدونclear/uninstall/دستکاریداده: migration33→39 اجراشد. هر33جدولقدیمی باهمهٔستون‌هایمشترک مقایسهشد؛32جدولعینابرابر، تنهاcategoryمطابق34.sqm پیش‌فرض‌هایاضافی12ردیفرا0 وupdatedAtراMAX(now)کرد. تعداد15دسته، idوmetadataوpositionوتمامروابطمالی/شخص/تگحفظشدند. FKخالیوintegrityok. pp13-upgrade-common-columns-comparison.json، old/newDB وtarها. شروع‌سرد دوم نیزdifferentTables=[] داشت.

SDKtoolAPK: packagecom.kazemieh.fintrack/version15/6.9.0/min24/target36/چهارABI. امضایهردوDebug باcertSHA256c43f3931098d306d697129a53d84ad14ba3db35b55f6ce2970b8e15c559e7405 یکسان؛ signature/badgingفایل‌ها. اینپذیرشrelease/فروشگاهنیست. مبناکانالinstallmentv4دارد؛ نبودAPKواقعیpre-v4 همچنانBLOCKEDآنمعیاراست وکانالمصنوعیجایآناستفادهنشد. draft/receiptغیرخالیوتمامانتخاب‌هایsilent/blockدراینارتقاآزموده‌نشده‌اند؛ کلPP13PASSنیست.

بازیابیsnapshotPP13کنترلشد: هر34جدولکاربردیبدوناختلافردیفی وهر4فایلprefsبرابربایتی؛ pp13-restoration-comparison.json. مانده‌های5=85000،6=5597،43/44=9000و83تراکنش/10بدهیبرگشتند؛ font1.0 وlockdisabled=true. اینبازیابیِزیرآزمونPP13است؛ بازیابینهاییsnapshotاولیهPP15هنوزبازاست.

## بستن معیارهای کامل و ادامهٔ اجرای دسته‌ای

به درخواست کاربر، معیارهای دارای شاهد کامل در پلن تیک خوردند؛ معیار ناقص تیک نخورده است. این بخش محدودیت‌های قدیمی PP04 در گزارش۹دسامبر را با شواهد جدید تکمیل می‌کند.

| ردیف | نتیجهٔ فعلی و شاهد اختصاصی |
|---|---|
| ENT-01a، DS-05b | PASS؛ source-actions/category-actions، پیش‌فرض ابتدا، نشان16dp، ویرایش/حذف/لغو و سرد |
| ENT-01b | PASS؛ SourceDefaultAtomicityTest و انتخاب source6، حفظ metadata/مانده و هدف حذف‌شده |
| ENT-01c | PASS؛ جمع جدا و جست‌وجو/سرریز در source-search و SourceCurrencyBalanceTest؛ شاهد تازه pp04-source-totals-global-privacy هر دو جمع IRT/USD را ماسک می‌کند |
| ENT-01d | PASS؛ source-created-query-kept و source-valid-edit-query-kept، next-add-empty-latest |
| ENT-01e | PASS؛ category-query-after-create و category-valid-edit-query-kept، next-add-empty-latest |
| ENT-01f | PASS؛ usd-edit-record-currency و DB id11/USD=50، حفظ پس از سرد |
| ENT-01g | PASS؛ CategoryDefaultAtomicityTest و category16 درآمد، حفظ scope/سرد |
| ENT-01h | PASS؛ نصب پاک با یک پیش‌فرض در هر نوع؛ ارتقای واقعی33→39 و تنها اختلاف مجاز category مطابق34.sqm |
| ENT-01i | PASS؛ category16 position4، rename/cold و metadata-diff |
| ENT-01j | PASS؛ source6 position6، person4 position4، tag11 position9 پس از rename/cold؛ SQLite |
| ENT-01k | PASS؛ فرم‌های person/tag بعدی خالی و آزمون reset ID/position؛ بدون ارث‌بری draft |
| ENT-01l | PASS؛ picker هم‌نام با حفظ انتخاب، ID صحیح، نتیجه صفر و خطای داخل فرم هر چهار نوع؛ stale-*-inline-error-green |
| ENT-03a | PASS؛ فیلترهای ID غیرخالی و دو شخص هم‌نام با مبالغ مستقل101/202 و proofCSV |
| DS-04a | PASS؛ لمس مستقیم ساعت/دقیقه، اسکرول، تایید/انصراف/بازگشایی و16:36 پس از ذخیره/سرد |

PP04 هرشش معیار تکمیل شد. PP07 چهار معیار تعیین‌شده با native5/0، Worker واقعی29/30روز، SQLite و UI مستقل/سرد تکمیل‌اند؛ این به معنی تکمیل ماتریس عمومی SMS نیست. PP10 فرم/زمان و قراردادهای domain/atomic/Worker و runnerها تیک خوردند؛ دو سطح بصری widget/list و تمام قراردادهای اعلان هنوز بازند. PP12 فقط بند hasAnyData14/roundtrip لایه‌ای، PP13 فقط نصب پاک/ارتقا و مبنای قابل‌ردیابی، PP11 فقط بند قالب فارسی/نمایش واقعی تیک خوردند.

PP11-PRIVACY-BACKGROUND = FAIL بازتولیدشده: با privacy سراسری روشن، چشم موقت خانه جزئیات را نشان می‌دهد؛ خروج به ابزارها و بازگشت ماسک را برمی‌گرداند، ولی Home سیستم→launcher ماندهٔ hero/sourceها را آشکار نگه داشت. شواهد pp11-eye-reset-after-background و pp11-eye-background-red-stable. سایر تراکنش‌ها ماسک‌اند. تنظیم سراسری سپس به خاموشِ مبنا برگشت. این مورد مانع پذیرش HOME-01/PP11 تا اصلاح و بازآزمایی است.

## اصلاح PP11-PRIVACY-BACKGROUND و بازآزمایی دسته‌ای

چرخهٔ قبلی LifecycleStartEffect فقط onStopOrDispose را پوشش می‌داد. کنترل توقف۳ثانیه‌ای ماسک را برگرداند؛ بازتولید نخست بازگشت سریع، جزئیات hero/source را حفظ کرده بود و یک تکرار سریع دیگر بازتولید نشد (رفتار زمانی، نه شکست دائمی). اصلاح محدود: LifecycleResumeEffect/onPauseOrDispose؛ خروج از حالتRESUMED، همان intent موجود ResetTemporaryBalanceReveal را اجرا می‌کند. قرارداد مالی/ترجیح سراسری تغییر نکرد.

ساخت و verifyTranslationFormats و چهارماژول تست در یک Gradle اجرا موفق55s؛38تست مشترک فرم‌ها، بدون تست دسکتاپ. نامزد جدید SHA256=2dd85e0fb102640168b373e981a90d99d9ed3cb853dfafb25e53d5d39596d69f درcandidate-privacy؛ فایل محصول تغییرکرده فقطDashboardScreen.ktاست.

بازآزمایی واقعی یکجا: rapid150ms، long3000ms وtab، هرکدام ابتدا نمایش موقت +1913747 را مشاهده، سپس بازگشت را با•••••• تایید کردند. privacy-green-ui-results.json و ششPNG/XML before/after. ترجیح سراسری درطول سه‌حالت روشن ماند؛ پسازآزمون خاموشِ مبنا برگشت. خطای ثبت‌شده با این شاهد سبز شد؛ پذیرش کلPP11 یاتمامprivacyاعلان‌هاازآن نتیجه‌گیری نمی‌شود.

## PP06 اجرای دسته‌ای روی repository و SQLite واقعی اندروید

SmsBatchAcceptanceInstrumentation پنج سناریوی مستقل را در یک اجرا پوشش داد. نامزد محصول همان SHA2dd85e0f… و کامیت اصلاح حریم خصوصی6eb23234است؛ testAPK مستقل درnative-batchgreen/SmsBatchAcceptanceInstrumentation/result.json.

- [x] سه پیام آماده و یک ناقص؛ trigger محدود به منبع مصنوعی، آخرین نوشتن ماندهٔ پیام سوم را پس از دوcommit رد کرد. posted2/failed1/incomplete1، مانده97000 و دوTX؛ پس ازبرداشتنtrigger، retry فقطسومی را ثبت کرد: posted1/unavailable2/incomplete1، مانده94000 و سهTX.
- [x] لغو درcallbackپیشرفت پس از دومینcommit؛ اجرای تازه دوثبتاول را تکرار نکرد و فقط سومی ثبت شد. این شاهد لغو لایهٔ usecase است؛ لغو UI/شروع سرد واقعی ادعا نمی‌شود.
- [x] حذف با snapshotشناسه‌های تایید؛ دوپیش‌نویس مصرف‌نشده حذف، پیام تازهٔ بعدازsnapshot و پیام مصرف‌شده حفظ، شمارTX/مانده ثابت.
- [x] پیام ریالی بامنبعUSD ذخیره‌شده INCOMPLETE/CURRENCY شد؛ draftمصرف‌نشده، مانده وTXثابت.
- [x] FKخالی وintegrityok پسازسناریوها.

اجرای اول5تست/1شکست درnative-batchfastحفظ شد؛ fixtureUSD ازaddSource عملاًIRTشده بود (قرارداد ساخت ارز فعال)، پس انتظارردUSD معتبر نبود. اصلاح فقطfixture: updateSourceبهUSD وassertارز پیش ازآزمون. اجرای دوم **5تست/0شکست/code=-1**؛ build7s. محصول تغییرنکرد. triggerدرfinallyپاک می‌شود؛ تمامfixtureهادرPP15بازیابی می‌شوند. اینپنجPASSلایه‌ای، جای ماتریس UIاکشن‌های SMS و ادعای جامعSMS-05نیستند.

## UI پیامک: خطای USD و مسابقهٔ حذف گروهی

رویAPKاصلاححریمخصوصی، draftUSDصحیح ازلیست باز وذخیره زدهشد؛ فرمباقیماندوخطایفارسی «برای ثبت پیامک بانکی، منبع ریالی یا تومانی انتخاب کنید…» ظاهرشد؛ pp06-usd-draft-edit-form/save-rejected.

سربرگواقعی44پیامجدید/10نادیده داشت. انصرافازحذفهمه تمامid/isUsed/ignoredAtها را برابرنگهداشت. تاییدتازه باsnapshot44شناسه بازشد؛ درهمانحالتSMSتلفنیواقعی170000ریال/کارت2222رسید. تاییدفقط44قبلی را حذفکرد؛ draft8589934682مصرف‌نشده با17000تومان و10نادیده باقیماندند. گزارشUI «44پیامک حذف شد» و شمار1 درستبود. تمامsourcebalance/transactions/روابط قبلوبعدبرابربایتی. pp06-delete-race-remaining.csv وdelete-finance-before/after.csv، PNG/XMLهایconfirm/new-sms-survives.

متنSMSباز/بسته ازUIشد. آزمونعرض360dp باwm1080x2400/density480 وfont1.0، بهتغییرناخواستهٔ متن‌هابهانگلیسی انجامید؛ pp11-sms-header-width360-font1. عرضresetبه1344x2992شد؛ متنEnglishماند. PP11-LOCALE-RECREATE=FAIL وهنوزپذیرشعرضفارسیندارد. تم/Layoutفارسیحفظبودند. ایناجرایناخواسته، پوششزبانEnglishمحسوبنمی‌شود.

## اصلاح نهایی PP11-LOCALE-RECREATE

اندازه‌گیری callbackها نشان داد تغییرعرض، Application.onConfigurationChanged را اجرا می‌کند و Activity.onCreate/onConfigurationChanged لزوماً اجرا نمی‌شوند. دو تلاش محدودبهActivity سبزنشدند؛ عکس‌های failed-attempt1 و locale2 وlogهایprobe حفظشدند. تمامتغییراتآزمایشیMainActivityولاگموقت حذفشدند؛ diffآنفایلصفر است.

اصلاح نهایی فقطFinTrackApplication: راه‌اندازی وonConfigurationChanged هردو زبان ذخیره‌شده را درJavaLocale وAndroidLocaleList برمی‌گردانند. اینهمانمنبعترجیحفعلیاست؛ زبان/تمجدیداضافهنشد. sourceهایCompose1.10محلی تاییدکردند Locale.current ازAndroidLocaleListخوانده می‌شود.

APKنهاییاینمرحله SHA256=550b3a2564137abace7008eabd996816c8dc7739ba88de2b689153f3137600b8، candidate-locale-final. buildDirectDebug وverifyTranslationFormats موفق. UIفارسی درعرض360dp/1080x2400/density480/font1.0 وپسازreset1344x2992 حفظشد؛ pp11-locale-final-width360-fa وwidth-reset-fa. عنوانسربرگدوسطرکامل، حذفچپ وبستنراست بدونهم‌پوشانی دیدهشد.

بازآزماییnativeدسته‌ایپسازحذفلاگ‌ها: TranslationFormat=4/0، NotificationIdentity=9/0، N07SingleAlertAndPrivacy=5/0، جمع18/0؛ نتیجهٔهرrunner/testAPK/rawدرnative-locale-final. ایناجرا بهFAمحدوداست. خطایLocaleاکنونسبزشد؛ PP14TalkBackهمچنانموکولاست.

## دستهٔ مسیرهای UI روی نامزد نهایی این مرحله

NoteReminderInstrumentation=3/0 (دوWorkerواقعی، دو مقصد مستقل و رکورد حذف‌شده)، FixedExpenseRoute=4/0 و FixedExpenseTarget=6/0؛ جمع13سناریو/صفرشکست. raw/result/testAPKدرnative-routes-final. اجرای تکراری InstallmentPaymentReplay به‌دلیل guard فایلqa-installment-payment-owned.json متعلق‌به اجرای موفق۹دسامبر متوقف شد؛ tests1/failures1/code0، بدوناجرای پرداخت تازه. این اجراPASSنیست و باگ محصول ازآن نتیجه‌گیری نمی‌شود. شاهد موفق قبلی مالی به‌علت تغییرفقطlocale/lifecycleغیرمالی همچنان معتبرِدامنهٔبی‌تغییراست، ولی اجرای تازهٔاینrunner مسدوداست. قدم بعد: هنگام بازیابیsnapshotاولیه درPP15، پیش ازبازیابی‌نهایی، نامزد را موقت نصب وrunnerبدونfixtureقدیمی اجرا کن؛ سپسsnapshotاولیه را دوبارهبارگذاری و مقایسه کن. فایلguardقدیمی بی‌بررسی حذف نشد.

## تکمیل جست‌وجو و بازگشت بودجه

روی کیبوردواقعیفارسی، «تست» وارد، مکان‌نماباRightبهحرفمیانی بردهشد؛ Delete، «تت» ساخت ودرج«س» دوباره«تست»ساخت. اینشاهد واقعیوسطمتناست؛ تلاشقبلیLeftدرRTLبهوسطنرفتهبود وPASSنشدهبود. budget-persian-cursor-original، middle-correct-delete/insert. دکمهٔنرم‌افزاریSearchباایکنذره‌بین درتصویر لمسشد؛ mInputShown=false وqueryحفظشد؛ budget-software-ime-search-state.txt/PNG. queryفارسی درآبان/بازگشتماه حفظ، وبازهٔسال1405/01/01→12/29 پسازخروج/بازگشت حفظشد.

خروجکاملصفحه queryراپاکمی‌کرد و با معیارPP05ناسازگاربود. آزمون چرخهٔصفحه/ویجت/پاک‌کردن، قبل6تست/1شکست و بعد6/0؛ budget-search-reopen-red/green.log. اصلاح محدودبهکلیدprefجست‌وجوی بودجه و ذخیرهٔهمگام/restoreصریحِفهرستاست؛ VMویجت آنراrestoreنمی‌کند.

APKآزموده‌شده SHA256=2f6fdde0196271c91e89ce5ad3fd242431e53827c0fc9a976bb8dc7fba6b0363، candidate-budget. UI: queryتست پسازخروج/بازگشت وforce-stop/شروع‌سرد حفظ، پاک‌کردنآننیزپسازبازگشتخالی ماند. budget-query-persist-reopen-green/cold-green/clear-reopen-green. هم‌زمان باprefquery=تست، ویجتخانه هنوزبودجه100000/مصرف15403/15٪ را نشان داد؛ budget-widget-while-saved-persian-search وprefsمتناظر. دو عکسبا نامwidgetقبلی هنوزبهبخشبودجهنرسیدهبودند و شاهدقبولیویجتنیستند. درپایانqueryخالیوبازهماه‌جاریبرگشت. بنداولPP05اکنونPASSاست.

آزمونهایNoteNotificationTargetTest نیز7/0باXMLتازه اجراشد؛ note-target-tests.log. باnativeNoteReminder3/0، مسیرهای دوID/مقصدحذف‌شده و قراردادپاسخدیررس پوششدارند؛ اینپذیرشجامعقفل/سوایپیادداشتنیست.

## PP08 — دستهٔ قسط: تحویل و سوایپ مستقل

نامزد a248dfa4 / candidate-budget / SHA256=2f6fdde0196271c91e89ce5ad3fd242431e53827c0fc9a976bb8dc7fba6b0363؛ محیط منتخب API31/فارسی/GLASS_DARK/font1.0. fixture اختصاصی marker1797092512221، منبع53 با10000، قسط12/A1000 و13/B2000، پرداخت صفر. دو Worker واقعی با موعد1797092812860، دو کارت مستقل v4 با متن/مبلغ صحیح تحویل دادند؛ pp08-installment-public-delivered-inspect.txt. اجرای قبلی با hide-lock=true متن عمومی داشت و برای متن کامل پذیرفته نشد؛ پس از خاموش‌کردن از UI، وقوع تازه زمان‌بندی و نتیجه صحیح شد. ویدئو public-delivery نگه داشته شد؛ مشاهدهٔ بنر هنوز جداگانه تایید نشده است.

PASS محدود ژست: کارت B از پنل به چپ و A به راست حذف شد. برای قفل، publish-pair از متن cache تحویل واقعی و نسخهٔ رکورد یکسان، دو کارت تازه ساخت؛ این بازنشر مستقیم است و تحویل Worker تازه ادعا نمی‌شود. روی قفل امن PIN موقت، B به چپ و A به راست حذف شدند؛ Device locked باقی ماند. pp08-installment-B-panel-left/A-panel-right و B-lock-left/A-lock-right، raw panel-money/lock-money: هر دو paid=0، TX=0، مانده10000، activeCards=[]، failures0. PIN موقت پس از آزمون پاک و lock-disabled=true بازگردانده شد. این چهار ژست، جای ماتریس سریع۳۴گانه یا تمام QA-N4a نیستند. بازیابی کامل fixtureها در PP15 هنوز باقی است.

### ادامهٔ قسط: مقصد و اکشن مستقل

PASS محدود مقصد: A در شروع سرد فرم QA-N4-1797092512221-A/1000 و B در اجرای گرم فرم B/2000 را باز کرد؛ بستن A کارت B را حفظ کرد. pp08-installment-A-cold-body-settled، B-preserved-after-A، B-warm-body و body-money: noFinancialEffect=true. خواندن زودهنگام پنجرهٔ انتقال خالی بود؛ فقط شاهد settled مبنای پذیرش است.

QA-N4b2=PASS: pair تازهٔ بازنشر مستقیم، لمس واقعی نادیده‌گرفتن A؛ فقط B/id889804456 باقی ماند. ignore-A-only و ignore-money: رکوردهای12/13 بدون تغییر، paid0/TX0/balance10000، failures0.

مقصد قفل: لمس A درخواست PIN آورد، Back لغو کرد؛ بازکردن عادی دستگاه به launcher برگشت و فرم معلق باز نشد. سپس لمس A پشت قفل و PIN موفق، فرم A/1000؛ بستن و قفل دوباره، B حفظ بود و لمس/PIN آن فرم B/2000 را باز کرد. locked-A-pin-before/cancel، unlock-after-cancel، locked-A-authenticated-settled، locked-B-after-A/authenticated. locked-body-money noFinancialEffect=true؛ PIN پاک و disabled=true شد. این اجرا معادل kill ابزار بین لغو/بازکردن نیست؛ QA-N4b6 جامع هنوز تیک نمی‌خورد. رکورد حذف‌شده/اکشن مالی و کنترل‌های سیستم در این دسته هنوز اجرا نشده‌اند؛ QA-N4b3 و مادر نیز از این شاهد به تنهایی بسته نمی‌شوند.

### قسط: اکشن مالی با احراز هویت واقعی

کارت B تازه، روی قفل امن expand و ثبت سریع لمس شد؛ PIN area ظاهر شد. Back لغو کرد؛ pay-cancel-money نشان داد مانده10000/TX0/paid0 و noFinancialEffect=true. پس از unlock عادی، pair تازه برای ادعای مستقل ساخته شد؛ قفل دوباره، ثبت سریع B و ورود PIN موفق: تنها TX100 به مبلغ2000 برای B، منبع53 از10000 به8000، paid B=1 و موعد بعدی1799771212860؛ A paid0/موعد قبلی و کارت A مستقل حفظ شد. pay-pin-required/cancel، pay-auth-fresh-pair، pay-auth-after و pay-auth-state.txt. noFinancialEffect=false در inspect-state نتیجهٔ مورد انتظار پرداخت است، نه شکست. PIN پس از فاز پاک و disabled=true شد. دوبار لمس، replay و تغییر/حذف هم‌زمان هنوز در این اجرای UI پوشش نگرفته‌اند و QA-N4b7 جامع تیک نمی‌خورد.

### قسط: اجرای دسته‌ای کنترل‌های سیستم

Silent از UI کانال فعال شد؛ دو وقوع تازه با Worker واقعی موفق، دو کارت و importance2/UserLockedFields4 ساختند. block کانال از UI: دو Worker موفق، activeCards=[] و صفحهٔ سیستم پس از شروع instrumentation همچنان blocked بود. کلید کلی OFF از UI: دو Worker موفق و صفر کارت؛ مقدار false پس از اجرای instrumentation حفظ شد. اینها هنوز شاهد بازگشت سرد به خانهٔ واقعی در OFF نیستند و QA-N4b5 جامع بسته نمی‌شود.

DND اولیه با اهمیت3 پس از انتخاب Default و بدون فعال‌کردن Pop on screen، mIntercept=false داشت؛ موفق گزارش نشد. Pop on screen از UI روشن و اهمیت4 بازگردانده شد؛ DND واقعی دوباره ON، دو وقوع تازه، awaitWork و 2500ms انتظار برای پایدارشدن سیستم: هر دو NotificationRecord قسط mIntercept=true، importance4/bypassDnd=false. raw pp08-installment-dnd-final-workers/notifications. علت اختلاف اولین نمونه قطعی نیست؛ ضبط بنر برای این دسته انجام نشده و QA-N4b4 جامع هنوز باز است. کانال ON/Default/Pop on screen ON، کلید کلی ON و DND OFF بازگردانده شدند؛ userLockedFields تا بازیابی PP15 تغییر کرده است. در تمام کنترل‌ها منبع53=8000 و TX100 یگانه/paidB1/A0 ثابت بود؛ noFinancialEffect=false ناشی از پرداخت قبلی است و مقایسه باید با همین مبنا باشد.

GitNexus index-refresh-517dd9fb.log موفق با69332node/116201edge؛ FTS در دسترس نبود و حدود candidate cap همچنان معتبرند. کامیت‌های مستند بعدی در این گراف نیستند؛ تازه‌سازی نهایی پس از تثبیت کار باقی است.

### قسط: رد اکشن snapshot قدیمی و رفع مانع fixture

کارت A با نسخهٔ تحویل واقعی بازنشر شد؛ Repository همان رکورد12 را به عنوان EDITED/1500 و موعد+60000 ویرایش کرد. کارت قبلی همچنان1000 نشان می‌داد؛ لمس ثبت سریع آن، کارت A را حذف کرد ولی paidA=0، منبع53=8000 و تنهاTX100 قبلی باقی ماند. stale-edit-card-before/mutation/old-card/action-after/state. سپس رکورد13/B در Repository حذف شد؛ کارت قدیمی B باقی بود و لمس ثبت سریع آن نیز هیچTX/مانده‌ای را تغییر نداد و رکورد حذف‌شده زنده نشد؛ delete-B-mutation، deleted-B-old-card/action-after/state. هر دو اجرای inspect-state failures0. اینها اکشن واقعی UI پس از تغییر Repository هستند، نه ادعای ویرایش/حذف از فرم UI.

مانع runner replay دوباره بررسی شد: guard قدیمی marker1796828289796/source19/installment11 دقیقاً با title، paid2، balance8000 و دوTX1000 متناظر تطبیق داشت. guard و نتیجهٔ SQL روی میزبان ثبت و manifest اصلی بدون حذف داده به files/qa-installment-payment-owned-1796828289796-preserved.json منتقل شد. نام فایل مقصد اختصاصی است؛ DB قدیمی تغییر نکرد. بنابراین runner تازه می‌تواند fixture مستقل بسازد و تمام آن در PP15 بازیابی می‌شود. گزارش مسدود قبلی حفظ است؛ این بررسی مالکیت امکان اجرای مستقل را فراهم کرد و نیاز به انتظار تا PP15 ندارد.

### replay تازه و تطبیق تیک‌های تکمیل‌شده

native-payment-replay-verified در ریشهٔ pp04: InstallmentPaymentReplayInstrumentation یک تست/صفرشکست/code=-1، testAPK SHA256=a3ee391de4e802a176fd3b30a8418b29cb9462e5d4916c42414dfe8c254fc0f2. fixture تازه source54/installment14؛ اکشن captureشده پس از پرداخت و پس از انتشار دورهٔ تازه رد شد، کارت دورهٔ تازه حفظ و هر دوره فقط یک بار پرداخت شد. خروجی دو پرچم oldActionAfterNewPublicationRejected/newPeriodPaidExactlyOnce=true؛ SQL قبلی source19 تغییر نکرد. مانع guard قبلی اکنون رفع و این اجرای تازه پذیرفته است؛ ادعای لمس UI دوباره از native replay نتیجه‌گیری نمی‌شود.

تصویر pp08-installment-public-contact اکنون مشاهده شد: ردیف دوم، فریم‌های۵و۶ بنر واقعی سررسید قسط A/1000 روی خانهٔ واقعی را نشان می‌دهند؛ این بخش دیگر صرف وجود ویدئو نیست. کارت B متن/مبلغ در پنل و inspect تایید شده، بنر مستقل B از این contact نتیجه‌گیری نمی‌شود.

تطبیق ردیف‌ها: N-05a با هفت تست VM و سه Scheduler/Worker/Activity، N-06b1 با دوازده InstallmentAtomicPaymentTest و UI/native اکشن، QA-N3a با مسیر add/edit و مرزهای دقیق، CRASH-01b با گزارش PP02 تیک خوردند. این تیک‌ها دامنهٔ API31/فارسی/دارک/فونت پیش‌فرض را دارند؛ مادرهای اعلان، Cloud، قفل یادداشت یا نصب ارتقایی جامع از آنها نتیجه‌گیری نمی‌شوند. دو معیار آستانهٔ PP05 و هفت حالت NoteDelivery PP09 نیز اکنون با شواهد موجود تیک دارند.

## ادامهٔ۱۳دسامبر۲۰۲۶ — اجرای دسته‌ای شش یادآور

ابزار جدید فقط androidTest است: ReminderCohortInstrumentation، APK محصول همان a248dfa4/candidate-budget است. build ابزار13s موفق؛ testAPK SHA256=24ddaa267fec5c36a5aebee63426f23dc2a5a19927dd364b7363f74c64f6a88c. آماده‌سازی یک تست ابزار/صفرشکست است و شش تست UI محسوب نمی‌شود. شش fixture از مدل‌های اختصاصی PUSHQA/QA BASE در Repository واقعی ساخته، با NotificationScheduler و Worker واقعی زمان‌بندی شدند؛ فرم UI ایجادِاین شش clone ادعا نمی‌شود. manifest markerPP08-COHORT-1797094337014: note18، locked-note19، shopping7، check3، debt11 و receivable12. تمام شش Worker موفق؛ raw pp08-cohort-six-delivered، tag+id مستقل و متن صحیح. قفل‌شده فقط متن عمومی «یک یادداشت قفل‌شده یادآور دارد» داشت و SECRET/title/content روی کارت نبود.

| زیرحالت | سوایپ پنل چپ/راست | سوایپ قفل چپ/راست | شاهد مستقل |
|---|---|---|---|
| یادداشت عادی18 | PASS/PASS | PASS/PASS | pp08-cohort-{panel,lock}-{left,right}-note |
| یادداشت قفل‌شده19 | PASS/PASS | PASS/PASS | همان پیشوند با locked-note |
| خرید7 | PASS/PASS | PASS/PASS | همان پیشوند با shopping |
| چک3 | PASS/PASS | PASS/PASS | همان پیشوند با check |
| بدهی11 | PASS/PASS | PASS/PASS | همان پیشوند با debt |
| طلب12 | PASS/PASS | PASS/PASS | همان پیشوند با receivable |

هر جهت/محیط وقوع تازه داشت؛ چهار مجموعه و24ژست واقعی. گروه ابتدا expand شد تا حذف گروه به‌جای کارت به حساب نیاید. پس ازهر ژست، همان کارت غایب و شمار کارت‌ها6→5→4→3→2→1→0 شد؛ SQL تمام جدول‌های fintrack.db با مبنای همان وقوع برابر، TXcount102 ثابت. JSON inspect، PNG/XML و dumpهای before/after نگه داشته شدند. در قفل، dumpsys trust مقدار deviceLocked=1 را پس از ژست ثبت کرد؛ نمایش Device locked ممکن است با بازشدن کامل shade از XML حذف شود و معیار اصلی trust است. PIN آزمایشی در پایان پاک و lock-disabled=true بازگردانده شد. بعد از حذف مجموعهٔ اول همان وقوع دوباره ظاهر نشد؛ retry واقعی مشترک در N07 مستقل است.

دو خطای ابزار شفاف باقی‌اند: خواندن زودهنگام instrumentation در مجموعهٔ دوم، فرایند Worker را قطع کرد؛ RUNNING و صفرکارت به‌جای قبولی ثبت شد. با اجرای عادی Activity و انتظار بدون instrumentation، شش Worker در state2/SUCCEEDED و attempt3 تکمیل شدند. برای مجموعه‌های بعد ابتدا DB واقعی WorkManager بدون قطع فرایند خوانده شد. query اولیه اشتباهاً databases/androidx.work.workdb را به‌جای no_backup باز و فایل صفر‌بایتی تازه ساخت؛ فایل متعلق‌به همین query پاک می‌شود. خطای دوم closure تابع Node بود: تابع به baseline اولین مجموعه اشاره می‌کرد و برای note در right/lock-left خطای کاذب database changed داد؛ dump ذخیره‌شده با مبنای صحیح همان وقوع محتوای کاملاً برابر داشت (هیچ سطر اضافه/کم/متفاوت). تابع بعدی baseline را آرگومان صریح می‌گیرد؛ این خطا باگ محصول یا تغییر مالی نبود.

حدود: این24ژست به‌تنهایی مادر PP08 را نمی‌بندند؛ فرم ایجاد از UI، heads-up مستقل هر نوع، تمام مسیرها/اکشن‌ها، FinTrack privacy فعال و کنترل‌های هر نوع هنوز جدا لازم‌اند. ویدئوی شش تحویل pull شد ولی هنوز فریم‌ها بازبینی نشده‌اند. داده‌ها و userLockedFields تا بازیابی کامل PP15 باقی‌اند؛ آمادگی پوش اعلام نمی‌شود.

کنترل نهایی فایل صفر‌بایتی: stat روی databases/androidx.work.workdb اکنون No such file داد؛ بنابراین فرمان حذف اجرا نشد و ادعای حذف توسط عامل نداریم. DB واقعی no_backup حفظ شد. GitNexus staged دو فایل/صفرsymbol/risk low گزارش کرد؛ چون class جدید هنوز در گراف قدیمی نیست، این صفر شاهد تحلیل کامل نیست. بازبینی دستی محدودبودن تغییر به androidTest و گزارش، و build/اجرای واقعی، مبنای این کامیت است؛ index تازه پس از ثبت لازم است.

### همان مجموعه — شش مقصد و شش اکشن مستقل

شش کارت تازه: note18 در فرایند سرد واقعی (pid خالی) عنوان/body همان18 را باز کرد؛ locked-note19 در دستگاه باز، فرم19/SECRET-BODY با وضعیت قفل‌شده؛ shopping7 فرم هماننام و2000/IRT؛ check3 فرم12000/منبع5/شخص4 و نشان اختصاصی description؛ debt11/3100 و receivable12/4200 فرم نوع صحیح را باز کردند. تمام فرم‌ها با Back بدون ذخیره بسته شدند. cold-body-green، locked-note-body، shopping-warm-body، check-body/description، debt-body و receivable-body. هر کارت مصرف‌شده مستقل بود و کارت‌های دیگر حفظ شدند؛ در پایان صفرکارت وTXcount102. اختلاف dump فقط android_metadata locale ازfa بهen_US بود؛ تمام جدول‌های دادهٔ برنامه برابرند، body-data-comparison.json. این metadata سیستم در بازیابی PP15 هم باید لحاظ شود؛ قبولی برابری بایتی تمامDB ادعا نمی‌شود.

سپس وقوع‌های تازه برای اکشن: نادیده‌گرفتن واقعی check3، debt11 و receivable12، فقط همان کارت را حذف کرد؛6→5→4→3، تمامDB با مبنای همان وقوع برابر و هیچ پرداخت/وصول/تسویه/تراکنش ایجاد نشد. check/debt/receivable-ignore-state و after.sql. وقوع‌های تازهٔدیگر: اکشن «مدیریت» چک/بدهی/طلب به فرم صحیح12000/3100/4200 رفت؛ Back بی‌اثر، سه کارت یادداشت/خرید حفظ وTXcount102 ثابت. manage-before/after/state، manage-form-green. یادداشت/خرید در ناشر فعلی اکشن ثانویه ندارند؛ اکشن فرضی برایشان گزارش نمی‌شود.

خطاهای ابزار: force-stop برای سردکردن، کارت‌ها را طبق رفتار Android حذف کرد؛ آن تلاش مقصدPASS نیست. وقوع تازه تحویل و فرایندِخالی بعدازfinish ابزار مبنای شروع سرد شد. چند تلاش گسترشِکارت به‌علت گروهِبسته دکمهٔمدیریت نیافتند و عملی انجام ندادند؛ پس ازexpand گروه و دکمهٔدقیق همانکارت، شواهد سبز ثبت شد. این خطاها باگ محصول نیستند. بازشدن فرم locked-note در دستگاهِباز ادعای PIN داخلی یا پذیرش جامع NOTE-01 نیست؛ قرارداد فعال کارت فقط عدم افشای متن قفل‌شده را اینجا پوشش می‌دهد.

### حریم خصوصی فعال روی شش کارت واقعی

وقوع تازهٔ شش یادآور تحویل و از UI «تنظیمات اعلان»، مخفی‌سازی جزئیات از false بهtrue تغییر کرد. شش کارت فعال همان tag/id را حفظ کردند ولی عنوان مدیریت مالی/متن یک اعلان جدید دارید گرفتند. روی قفل امن (trust deviceLocked=1)، گروه expand و هر شش کارت فقط متن عمومی داشتند؛ هیچ عنوان/مبلغ/نام شخص/SECRET در خود کارت‌های FinTrack دیده نشد. مقدار سیستم lock_screen_allow_private_notifications=1 بود؛ تنظیم بازِسیستم حریم خصوصی برنامه را دور نزد. متن‌های Messaging ملاک رد/قبولی نیستند. شواهد privacy-active-before/after-notifications، privacy-lock-expanded PNG/XML، privacy-lock-notifications و trust. PIN پاک، disabled=true و گزینهٔحریمخصوصی ازUI بهfalse بازگردانده و XMLprefs ذخیره شد. کارت‌های ازقبل redactشده با خاموش‌کردن دوباره حاوی جزئیات نمی‌شوند؛ وقوع تازه لازم است. این اجرای مشترک برای چک/بدهی/طلب/خرید/یادداشت عادی و قفل‌شدهPASSمحدود است؛ سایر انواع از آن خودکار پذیرفته نمی‌شوند.

### کنترل‌های مشترک شش یادآور در چهار کانال

روی کانال‌های note_reminders/shopping_reminders/cheque_reminders/debt_reminders از UI سیستم Silent اعمال شد: شش Worker موفق، شش کارت باimportance2/bypassfalse، TXcount102. سپس چهار کانال ازUI مسدود: شش Worker موفق و صفرکارت. Default و Pop on screen هرچهار کانال باUI بازگردانده شدند. کلید کلی برنامهOFF: شش Worker موفق و صفرکارت؛ شروع سرد عادی خانه واقعی ثبت و کلیدOFFپسازآن حفظ شد. کلیدکلیON؛ Priority-DND ازQuickSettings فعال: شش Worker موفق/شش کارت، پسازپایداری هرشش mIntercept=true/importance4/bypassfalse. DNDازUIبهOFFبرگشت.

ساعات سکوت ازUI فعال و چرخ زمان شروع22:00→14:00 تغییرکرد؛ پایان08:00 ثابت بود و زمان واقعی دستگاه14:41داخل‌بازه. شش Workerموفق/صفرکارت/TXcount102. سپس باچرخ زمان شروع22:00بازگردانده و سوییچOFFشد؛ XMLقبل/بعد سه‌کلید quietکاملاًبرابر22:00/08:00/false. کنترل‌مثبت بعدازبازگشت مبنا ششWorkerموفق/ششکارت ساخت. تمام raw/result/work.csv و PNG/XMLهای هرمرحله باپیشوندpp08-cohort-{silent,block,global-off,dnd,quiet,controls-positive-restored} نگهداشته شد. نتیجهٔسیستم شاملعدم‌دورزدن silent/block/DND/quiet درهمین‌شش‌زیرحالتPASSمحدوداست؛ نبودبنر درضبط مستقل هرحالت و سایرنوع‌ها ازاینnative/dumpsysبه‌تنهایی ادعا نمی‌شود. userLockedFieldsتغییرکرده تاPP15باقی‌است.

### شش بنر مستقل در یک ضبط پلکانی

برای حفظ سرعت و امکان مشاهدهٔ مستقل، شش وقوع تازه به‌ترتیب note/locked-note/shopping/check/debt/receivable با25/33/41/49/57/65ثانیه زمان‌بندی شدند. رویدادها Scheduler/Worker واقعی و رکوردهای همین manifest بودند، نه notify مصنوعی. یک ویدئو pp08-cohort-staggered-hun.mp4 روی خانهٔ واقعی روشن ضبط شد. contact باfps1/2 مشاهده شد و هرشش بنر مستقل دیده شدند: note درثانیه6، locked-note16 (متن عمومی بدونSECRET)، خرید26، چک36/12000تومان، بدهی46/3100 و طلب56/4200. فریم کامل هرکدام pp08-cohort-hun-{kind}.png ذخیره شد. صدا همان تایید قبلیQA-AUDIO است و ازویدئو شنیدن جدید نتیجه‌گیری نمی‌شود. این بخش نبودشاهدِبنر همین‌شش‌زیرحالت را رفع کرد؛ برایSMS/بودجه/میان‌بر و باقیماندهٔماتریس، شاهد مستقل لازم است.

### کنترل SDK و مرز release روی نامزد واقعی

final-candidate-badging/signature: package com.kazemieh.fintrack، direct/debug، version15/6.9.0، min24/target36، چهارABI arm64-v8a/armeabi-v7a/x86/x86_64؛ debugcertSHA256=c43f3931098d306d697129a53d84ad14ba3db35b55f6ce2970b8e15c559e7405. APK واقعاً نصب‌شده از pm path دریافت و SHA256 بایتی2f6fdde0196271c91e89ce5ad3fd242431e53827c0fc9a976bb8dc7fba6b0363 با candidate-budget برابر بود؛ final-installed-apk-comparison.json. محصول پسازa248dfa4 تغییرنکرده؛ تغییرات بعدی گزارش وandroidTest هستند.

release باکلیدواقعی=BLOCKED: app/keystore.jks موجودنیست و تنهاوجود envهای KEYSTORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD بدونخواندن‌مقدار کنترل شد؛ هرسهfalse. قدم دقیق بعد: build امضاشده درمحیط امنCI/محلی باهمانref و کلیدواقعی موجود، باFirebaseuploadغیرفعال یا تاییدVPNتازه، سپس ثبتmanifest/signature/hash همانrelease. debugمعادلreleaseنیست. ایناجرایAPI31هیچ‌ادعایی دربارهٔPoco/Android14،A51/Android12،Huawei،PlayProtectیاAPKارسالی‌مایکت ندارد. APKواقعاًpre-v4نیزهمچنانموجودنیست وارتقایآنBLOCKEDاست.

### SMS و میان‌بر: چهار ژست مستقل و شروع سرد

SMS واقعی blubank/180000ریال/کارت2222 از consoleامولاتور منتخب (AVD وbootIDدوaliasبرابر) رسید؛ draftتازه و اعلان18000تومان ساخت. میان‌بر ازUIتنظیماتOFF→ONصریح، کارت تازه9001ساخت. برای پنل چپ وراست و قفل چپ وراست، هرمرتبه SMSوcardمیان‌بر تازه ساخته شد. هشت ژست مستقل سبز: pp08-sms/quick-panel-left/right و sms/quick-lock-left-retry/right؛ پسازهرکدام keyهمان‌کارت حذف، کارت دیگر حفظ و dump تمامDBدقیقاًبرابر مبنایهمانوقوع بود. draftها مصرف‌نشده باقی ماندند؛ pp08-sms-pair-final-drafts.csv. رویقفل trust deviceLocked=1پسازهرژست؛ PINدرپایانپاک وdisabled=trueشد. پسازردمیان‌بر، Home→am kill→شروع‌سرد، keyمیان‌بر برنگشت؛ سپسOFF→ONصریح کارت تازه ساخت. N-03 وN-03b دردامنهٔAPI31منتخبPASSو تیک‌دار شدند.

تلاش اول lock-left به‌علت گروه خودکار8کارت FinTrack، خودگروه را سوایپ کرد و همه8کارت حذف شدند؛ داده‌ها ثابت بود ولی این شاهد استقلالSMS/میان‌بر نیست و آن اجراPASSمستقلنشده است. تصویر pp08-pair-lock-left-before شمار8را نشانمی‌دهد. باوقوع‌های تازه ودوکارت جدا (بدنه‌هاازx204، بدونsummary) تکرار و کلید مستقل هرکارت پیش/پس بررسی شد. یک تلاشNodeبه‌علت shadowمتغیرpair پیشازژست متوقف شد؛ manifestفایل دوبارهخوانده شد و اثرمحصولی نداشت. این خطاهای ابزار پنهان نشده‌اند.

### SMS/میان‌بر: بنر و بدنهٔ واقعی

دو کارت تازه از OFF→ON واقعی میان‌بر و SMSتلفنی190000ریال ساخته شد. لمس بدنهٔSMS، فرم19000تومان/منبعBlu Work را باز کرد؛ Back؛ لمس بدنهٔمیان‌بر، فرم تازه با مبلغ خالی را باز کرد؛ Back. dumpتمامDBقبل/بعد برابر و draftمصرف‌نشده بود؛ sms-body-edit-form، quick-body-new-form، sms-quick-body-before/after.sql. این اجرا گرم است؛ شروع سرد/اکشن‌های دیگر جدا باقی‌اند.

ضبط sms-quick-hun/contact مشاهده شد: بنر میان‌بر با متن و اکشن افزودن واقعی دیده شد. برایSMS، Messaging بلافاصله بنرFinTrackرا جایگزین می‌کرد؛ نمونهٔاول باfps1برای مشاهدهٔقطعیSMSکافی نبود. تلاش خاموش‌کردن کلید کلیMessaging اثری نداشت چون default-SMSapp و سوییچglobal disabled بود؛ این خاموش‌بودن ادعا نمی‌شود. Allow interruptions واقعی موقتاًfalse و سپس با سوییچ دقیق بهtrue مبنا برگشت (messaging-baseline-restored-verified). حتی بااین‌حالت Messaging بنر داشت؛ علتپلتفرم قطعی نتیجه‌گیری نشد.

ویدئوی sms-no-competing-hun باfps10درثانیه9..15 بازبینی شد: فریم9.6 بنر خودFinTrack، آیکونFinTrack، «پیامک بانکی شناسایی شد»،21000تومان و اکشن‌های ویرایش/نادیده‌گرفتن را واضح نشان می‌دهد؛ پسازآن Messaging جایگزینش کرد. sms-own-hun-frame.png و dense-contact شاهد دیدن واقعی بنرFinTrack هستند؛ تصویر liveکهMessagingرا نشانمی‌دهد شاهدقبولیFinTrackنیست. بنابراین بنرSMS دردامنهٔواقعیبا جایگزینی رقیب دیده شد؛ ادعای باقی‌ماندن چندثانیه‌ای آن نداریم. تمام تغییراتMessagingبه مقدارخوانده‌شدهٔقبل برگشتند؛ PP15هنوزباید کانال‌ها/تنظیماتمبنا را کامل مقایسه کند.

### بودجه — چهار ژست و بنر واقعی با روابط غیرخالی

BudgetNotificationAcceptanceInstrumentation فقطandroidTestاست؛ ساخت اول به‌علت فراموش‌شدن Transaction.id درfixture کامپایل نشد، سپسid0و build43sموفق. testAPKSHA256=626e3e457e66a2ddaff9a44ed59dc274061834be3cc1f4727e5e77baf1b9a731. چهاراجرای آماده‌سازی، هرکدام1/0، چهارbudgetجدید5..8باچهارمنبع55..58وTX103..106ساختند. بودجه10000/ماه‌جاری، category6، tag11، person4 و منبع اختصاصی؛ AddTransactionUseCase واقعی8000باهمانروابط، خرج80٪ ومانده92000را ایجاد و هشدار واقعی همانBudgetIDرا منتشر کرد. اینها رویدادusecaseواقعی‌اند، نه notifyمصنوعی؛ ساختfixtureازفرمUIادعا نمی‌شود.

چهارکارت/رویدادمستقل: panel-left/right وlock-left/right، همگیPASS؛ پسازهرسوایپ کلیدهمانBudgetIDغایب، تمامdumpDBبامبنایهمانوقوعبرابر، TX/مانده/روابط حفظ. رویقفل trust deviceLocked=1؛ PINپاک وdisabled=trueشد. قبل/بعد.sql، keys/trust وPNG/XMLباپیشوندpp08-budget-*. آماده‌سازی‌های مالی عمدی‌اند و تاPP15بازمی‌گردند؛ سوایپ ثبت مالی دیگری نساخت.

ویدئوی budget-first-hun/contact بازبینی شد؛ بنر واقعی هشدار بودجه/80٪/دستهخوراک دیده شد (فریم15ثانیه، budget-own-hun-frame). پشت‌زمینه هنگامتحویل صفحهٔسیستمMessagingبود، پساینشاهد بنردرپس‌زمینه‌است و نمایشHUNرویخانهٔFinTrackازآننتیجه‌گیری نمی‌شود. SDK/زبان/دارک/فونت محصول هماننامزد منتخب‌اند. مقصد/حریمخصوصی بودجه وcloneروابطغیرخالی درUIهنوزجدا باقی‌اند.

### ویرایش وسط مبلغ در UI

فرم جدید تراکنش:12345واردشد. تلاشHome/RightدرRTLبهوسطنرفت و حذف نکرد؛ Leftنیزبهابتدارفت وبه‌جایوسط،اولینرقم راعوضکرد. اینتلاش‌هاPASSمیانی‌نیستند. مقدارواقعی92345شد؛ لمس مستقیم x1128/y845، IMEselection3ثبتکرد؛ Delete رقمسوم را حذف و9245ساخت، درج7 درهمانمکان92745ساخت. amount-middle-tap-delete/insert و وضعیتIMEشاهد واقعیوسط‌مبلغ‌اند. فرمبا«بستن»لغو، افزودن دوباره مبلغخالی داشت وTXcount102ثابتبود. دوBackفوریهنوزفرمرا بسته‌نشانندادند؛ رفتارBackکامل ازاین اجراپذیرفته نمی‌شود. after-cancel-new-empty شاهدپاک‌شدن‌draftبعدازبستن‌است.

### تکمیل clone بودجه با شخص و تگ غیرخالی

وقوع پنجم helper، budget9/source59/TX107 را باtag11/person4 ساخت. بدنهٔ اعلان فرم همان10000/خوراک/منبعPP08-BUDGET-1797161820775/شخصPUSHQA.Person.Edit/تگPUSHQA.Tag.Editرا باز کرد. بستن بهفهرستبودجه رفت. ماه بعد خالی بود؛ کپی باز و لغو شد، تمامDBبرابر. کپی‌دوباره: شش‌گزینه پیش‌فرض انتخاب‌شده بهصفررسید، فقطآخرینبودجهخوراک انتخاب و «کپی۱» تاییدشد؛ فقطbudget10برایماه‌بعد ساختهشد. تمامsource/category/amount/currency/tag11/person4/seriesId با9برابر، startAtاز1795293000000به1797885000000رفت؛ سایرپنجبودجه کپی نشدند.

حذف10 بدونپیش‌انتخاب‌دامنه بود؛ دوRadiofalse. لغو تمامDBرابرابرنگهداشت. انتخابصریح فقطاین‌دوره،10راsoft-deleteکرد و9/تراکنش107 حفظشد. بازگشتماه‌جاری، ویرایش آخرینبودجه منبع59/روابطاختصاصی رااحرازهویتکرد؛ سپس همهٔدوره‌های‌همین‌بودجه فقط9/10راsoft-deleteکرد. budget5..8سری‌های‌دیگر فعال ماندند، TX103..107/8000 وتماممنابع55..59/92000وپیوندها حفظشدند. pp05-linked-*.sql وPNG/XMLها شاهداند. محافظ درخواستتکراری در selectiveCloneUnchecksCandidateCancelsCleanlyAndGuardsAgainstRepeatRequests ازBudgetViewModelTest6/0 پوشش دارد؛ دو لمس واقعی callback ازاین اجرایUIادعا نمی‌شود.

BudgetAndDebtAlertQueryTest پنج‌تست/صفرشکست شاملmigration37To38BackfillsLegacySeriesAndSeriesDeleteKeepsOtherSeriesAndTransactions است (XML12دسامبر)، ششBudgetViewModelTestنیزسبزند. باUIجست‌وجو/بازه/کیبوردفارسی/ویجت قبلی واین اجرایروابط، BUD-01/BUD-02 و بندسومPP05 اکنونPASSو تیک‌دارند؛ مادرهشداربودجه/PP08 هنوزالزاماتمستقلخود را دارند.

### تکمیل آخرین معیار PP05 و حریم خصوصی SMS/میان‌بر/بودجه

بودجه11 تازه همراه میان‌بر9001 وSMSهای8589934691/4692 فعال بود. ازUIحریمخصوصی روشنشد؛ رویقفلsecure با deviceLocked=1 و اجازهٔنمایشجزئیاتسیستم1، هرچهارکارت درهمانtag/id فقط «مدیریت مالی/یک اعلان جدید دارید» داشتند؛ هیچمبلغ/متنSMS/عنوانبودجه درکارت‌هایFinTrack نبود. group4expandشد، تصاویرprivacy-locked/lock-expanded وrawprivacy-lock-notifications/trust ذخیرهشدند. MessagingمتنSMSرا داشت ولی همانبرنامهٔدیگراست و مثبت‌کاذب نشتFinTrack محسوبنمی‌شود. PINپاک، disabled=true و گزینهٔدرون‌برنامه‌ایازUIبهfalseبرگشت.

با مقصدبودجه9/دوره‌صحیح و چهارژست مستقل5..8، معیارچهارمPP05نیزPASSو تیک‌دارشد. **PP05درچهارمعیارمحدودخودPASSاست**؛ اینجمع‌بندی مساویQA-N3جامعنیست: کلیدfeature/notificationبودجه، تمامکنترل‌هایسیستمبودجه و لغوPIN/مسیرسردِهمانقرارداد هنوز درPP08نیازبهشاهددارند. تیکمادرQA-N3اضافهنشد.

### بهینه‌سازی اجراشدهٔ runnerها — یک APK، انتخاب جزء صریح

برای حذفبازسازی/نصبتکراری بینrunnerها، androidTest/AndroidManifest.xml اکنون25instrumentationcomponent موجود راثبت می‌کند؛ نصب هیچ‌کدام را اجرا نمی‌کند. AndroidManifest محصول تغییرنکرده و کد/هشAPKمحصولهمانa248dfa4است. build باpropertyواقعی fintrackTestRunner=NotificationIdentityInstrumentation در11sموفق؛ APKآزمونSHA256=fd185c0b3b62c09ece89ef4ba8daf25505f06eb785d4f8f4f2b027994e0310e9. نصبیک‌باره وpm list instrumentation هر25جزءهدف com.kazemieh.fintrack راتاییدکرد (multi-runner-components.txt).

بدونبازسازی/نصبمجدد، am instrument باجزءصریح TranslationFormatInstrumentation/languagefa چهار و NoteDeliveryInstrumentation هفت‌تست/صفرشکست/code=-1 اجراشدند؛ جمع11تست، rawمستقل. تلاشاولNoteDelivery ازwrapper25ثانیه‌ایمیزبانtimeoutشد وPASSنیست؛ سپس اجرایCLIباخروجی‌فایل وsessionتااتماممنتظرماند و7/0ثبتشد. فرمانdumpsys activity instrumentation درAPI31معتبرنبود؛ وضعیتفعلیازdumpsys activity processes/mInstrخواندهشد. هنگامrunnerفعالUIآزمون اجرا نشد.

اینروش تحتدرخواست۱۳دسامبرکاربربرایسرعتجایگزینبازسازیAPKبرایهرrunnerدرفازهایباقیمانده‌است؛ کنترلcomponentواقعی، SHAمشترک، خام مستقل، شمارآزمون وfailure_details همچنانالزامی‌اند. guardهایsnapshot/AVDوپیش‌شرط‌ها حذفنشده‌اند. buildtestقبلیِبه‌ازایهرrunner همچنانمدرکاجرایقبلی‌است؛ پذیرشRunnerهایانتخاب‌نشده ازاین25ثبت‌شدن نتیجه‌گیری نمی‌شود. این تغییر فقطابزارآزمون‌است و قابلیت ناتمام محصول را پیاده‌سازی نمی‌کند.

### هزینهٔ ثابت: مسیر سرد/گرم و احراز هویت بدنه

ازAPKآزمونمشترک، دوWorkerواقعی fixed59/60 باreschedule15s تحویل شدند؛ inspectهر دوSUCCEEDED/attempt1، کانالimportance4/defaultsound/bypassfalse، source44=9000، رسیدA0/B1را ثبتکرد. AدرPIDخالی ازبدنه بهفرم QA-N9-1797073996216-A/1000 و Bدرهمانفرایندگرم بهفرم B/1000 رفت؛ بستن بی‌اثر و تمامجدول‌های‌دادهٔبرنامه قبل/بعد برابر بودند. fixed-A-cold-pid/body-current، B-warm-body-current وroutes-before/after.sql.

وقوع تازه: لمسAپشتقفلPINخواست؛ Backلغوکرد؛ بدوناجرایinstrumentationبینلغووبازکردن، unlockعادی هیچEditText/فرم‌معلقی بازنکرد (launcher/صفحهٔبدونفرم). قفل‌دوباره وPINموفق، فرمA؛ بستن و قفل‌دوباره، فرمBپسازPIN. fixed-lock-body-pin-required/cancel، unlock-after-pin-cancel وlocked-A/B-authenticated. تمامجدول‌های‌دادهٔبرنامه برابر؛ source44=9000/یکTX/رسیدB1وA0ثابت. PINپاک وdisabled=trueشد. اینها لمسواقعی‌اند، nativeRoute4/Target6 قبلی مستقلحفظ‌اند.

### تکمیل حریم خصوصی هر۹نوع

دوfixed59/60 و installment12 باWorkerواقعی تازه تحویل شدند؛ سپسازUIحریمخصوصی روشن، قفلsecure، groupexpand. هرسهtag/id همان بود ولی فقط «یک اعلان جدید دارید» داشتند؛ fixed-installment-privacy-lock-notifications/trust/PNG/XML. قسط12حالاedited/1500است؛ اینمبلغ رویقفلنشت نکرد. source44=9000وsource53=8000، هرکدامیکTX و receiptفقطfixed60ثابت. PINپاک وprefازUIبهfalseبرگشت.

با شش‌زیرحالت cohort، SMS/میان‌بر/بودجه، و این fixed/قسط، معیارحریمخصوصی فعالPP08 برایهر۹نوع و زیرحالت‌های یادداشتقفل‌شده/بدهی‌وطلب اکنونPASSوتیک‌داراست؛ system-details=1 همچنانثبتشده وMessagingملاک‌نشت‌کارتFinTrackنبوده‌است. سایر معیارهایPP08 ازاین‌تیک خودکارپذیرفته نمی‌شوند.

### قسط/هزینهٔ ثابت — یک چرخهٔ کنترل مشترک، شواهد مستقل

دوrunnerازهمانAPKمشترک، fixed59/60 وinstallment12را با25sزمان‌بندی کردند؛ برایهرحالت سهWorkerواقعیSUCCEEDEDثبتشدند. SilentازUIدوکانال: سهکارت/importance2/bypassfalse؛ blockدوکانال: صفرکارت؛ globalOFFازUI: صفرکارت و حفظکلیدپسازHome→am kill→شروعسردواقعی. DefaultوPop on screen هر دوکانالON، globalON؛ DNDواقعی: سهکارت/importance4/mIntercept=true/bypassfalse. quietازUI14:00..08:00فعال: صفرکارت؛ سپس22:00..08:00/falseبازگردانده شد. کنترل‌مثبتپسازبازگشت مبنا سهکارت ساخت.

برایهرحالت، CSVتماممانده‌ها،تمامتراکنش‌ها/پیوندها/رسیدهایfixed وpaidقسط12قبل/بعد دقیقاًبرابر بود؛ صرفاًمقایسهٔیکحسابنیست. source44=9000/یکTX/رسیدA0/B1 وsource53=8000/یکTX/paidA0ثابت. family-{silent,channel-block,global-off,dnd,quiet,positive-restored}-{finance-before/after,work,keys,notifications} وcomparisonهاشاهدند. ویدئوهای48ثانیه‌ایSilent/DNDوcontactباfps1بازبینی شدند؛ هنگامتحویل سه‌رویداد رویخانه بنردیده نشد، باوضعیتسیستمimportance2یاDNDintercepttrueمطابقبود. اینمشاهدهبرایدوکانالمشخصاست، ازخاموش‌بودنصدادراینضبط ادعایشنیداری‌جدیدنداریم.

دوtimeoutمیزبان (نهfailureمحصول): مرحلهglobalOFFپسازآماده‌سازی بهحد60sخورد؛ بدونتکرارmutation، جمع‌آورینتایجپسازپایدارشدنWorkerها/صفرکارت/CSVبرابرانجامشد. تنظیمquietنیزدرحد30sپسازاعمال14:00تمامشدهبود؛ UI/prefsزندهخواندهشد وچهاراسکرولتکرارنشد. family-control.cjsمستنددرartifacts، آماده‌سازی/جمع‌آوری راجدا می‌کندتابعدازresetمیزبان مرحلهٔاعمال‌شده دوبارهانجامنشود. DND/OFF،globalON،کانال‌هاHIGHوquiet22..08/falseاکنونبرگشته‌اند؛ userLockedFieldsتاPP15تغییریافته‌است.

### تطبیق نهایی شواهد فعلی زیرردیف‌های fixed و audio

XMLهای12دسامبر: DB/domainfixed شاملInsert5،ReminderPersistence8،ReminderMigration1،OptionalLinks2+Migration3،AtomicPosting14،Scheduling11،Reminder1،PostingUseCase19،PostingStatus6،Delivery15؛ همهfailure/errorصفر. DataFixedExpensePostingBackupTest13/0شاملround-tripرسید/تکرار،JSONقدیمی،rollback،delta،migration36→37و مشاهدهٔدو مصرف‌کننده است؛ DataCurrency1/0 جداست. اینها زیرمجموعهٔاجرای۳۹۴قبلی‌اند وبه‌عنوانتعدادتستجدیدجمعنشده‌اند. NativeAtomic5/Domain5/Worker8/Delivery8/Scheduling8/Route4/Target6/PostingUI9 درگزارش۱۲دسامبر و لمس‌هایسرد/گرمفعلی بهقراردادهایهمانردیف وصلشدند.

۱۹ردیف تکمیل‌شده با ارجاع اختصاصی درجدول تیکخوردند؛ FIX01b1/فرمکامل وFIX02c2/دوUIبصری یا مادرهایی کهفرزندباقی‌دارندازاینقبولی خودکاربسته‌نشده‌اند. FIX02aصرفاًدامنهٔاصلاح‌شدهٔPP12است؛ Androidexportجامع یاupgradeجامعداده‌دارازآننتیجه‌گیری نمی‌شود. N07aباNoteDelivery7تازه بسته شد؛ N07جامع هنوزنیازبهتطبیق نهاییretry/قفلدارد.

URIصدایهر۹کانالفعلی درnine-channel-sound-check.json بررسیشد: همهimportance4،bypassfalse وcontent://settings/system/notification_sound؛ مسیرصدایمحصولتغییریدراینادامهنداشته. QA-AUDIOبر اساسدستورحفظتاییدقبلیکاربرPASSاست، نهشنیدنجدید.

### شروع مشاهدهٔ بصری دو سطح fixed

در فهرست، جست‌وجوی دقیقA59 نشان «هنوز ثبت نشده» داد. لمس «افزودن به تراکنش‌ها» ثبت اصلی را بی‌درنگ انجام داد؛ طبقrequestPostدرVM، فقط تکرار دیالوگ دارد و اینرفتارخرابی نیست. انتظارلغوپیشازثبتبرایاینbuttonمعتبرنبود و ادعایلغوآننمی‌شود. اثرعمدی: TX109/1000، رسیدprimary59برای1797073936250، source44از9000به8000؛ B60/رسید80حفظشد. سپس «ثبت دوباره» دیالوگ درست باعنوانA/1000/همان‌دوره بازکرد؛ لغو دقیقاًCSVمالیرا برابرنگهداشت. pp10-fixed-A-list-unposted، after-primary-finance، repeat-confirm/cancelled.

ویجت فعلی فقط5/10مورد بااولویتnextDueنشانمی‌دهد وfixtureهایزیادnativeقبل، A59رابهخارجاز10موردبرده‌اند. تغییراین‌قابلیتخارجازمحدوده‌است و ازنبودن‌ردیفِازقبل‌نامرئی قبولی بصری نتیجه‌گیری نمی‌شود. برایتکمیلUIبدونحذفیاپنهان‌کردندادهٔقبلی، snapshotموقتازوضعیتفعلی گرفتهو همانAVDباdatasetخلوت بازیابیمی‌شود؛ APKنامزد/testAPKهمان‌ها نصب، سپسپسازآزمون snapshotفعلی دوبارهبامقایسهٔداده/prefsبرمی‌گردد. بازیابیPP15نهایی هنوزجداست.

### مانع واقعی بازیابی snapshot مبنا و تشخیص پیکربندی

قبلجداسازی، tar17,792,512بایت وdumpDB/تنظیمات/کانال‌ها ذخیره و snapshotتازهFTQA_PP10_UI_ISOLATE_20261213 باOKگرفتهشد. تلاشloadFTQA_PP00_1796732424151 **KO: Snapshot load failure: different AVD configuration** بود؛ قبولی‌بازیابی گزارش نمی‌شود. درفرمانابتداییفقطboot1خواندهشدهبود وکنترلKOاجرانشدهبود؛ دادهٔخوانده‌شده هنوزهمانdatasetشلوغبود، نهsnapshotمبنا. دوinstallAPKهمان‌هش انجام‌شده و AMموقتاًناآماده‌بود؛ Fixedprepare اصلاًاجراداخلی نشد. بعدازپایدارشدن، dumpDBفعلیبامبنایقبلتلاش کاملاًبرابربود و25runnerهمچنانثبتبودند؛ داده‌ایازدستنرفت.

hardware.iniخودsnapshotها مقایسهشد: فقط hw.cpu.ncore=2درمبنا/4فعلی و hw.gpu.mode=lavapipeدرمبنا/swiftshaderفعلی متفاوت‌اند؛ snapshot-hardware-difference.json. برایبازیابیصحیح، همانAVDبا2هسته/lavapipeراه‌اندازیوبعدازکنترلactivitymanager/KO، snapshotمبنا بارگذاری می‌شود؛ برایبرگشتبهdatasetفعلی باید4هسته/swiftshader وsnapshotتازهرااستفادهکرد. هیچفایلsnapshotیاhardware.iniبرای‌دورزدن‌سازگاری دستکاری نشد. اینمانعPP15نیزهست و تا اثباتبازیابیسازگارآمادگیپوشاعلامنمی‌شود.


### تکمیل۱۴دسامبر: PP-10 و بازیابی امن

[گزارش نهایی فهرست/ویجت](2026-12-14-fintrack-fixed-list-widget-results.md): ثبت A از فهرست در ویجت۱، لغو تکرار بدون اثر، تأیید از ویجت و فهرست۲، موعد بدون پیشروی دوباره؛ مانده۹۰۰۰→۸۰۰۰→۷۰۰۰. سپس اسنپ‌شات کامل قبل جداسازی با برابری۳۵جدول/۴prefs/۹کانال بازیابی و اجرای سالم UI تأیید شد. PP-10 هر۶معیار و FIX-02/c/c2 پذیرفته‌اند؛ کل پلن و PP-15 نهایی هنوز بازند. نسخهٔ سازگار emulator.backup=37.3.9 علت نسخه‌ای مانع قبلی را رفع کرد؛ تلاش نخست با ActivityManager ناسالم PASS نیست. جزئیات، شواهد خام و قدم موانع واقعی در گزارش۱۴دسامبر ثبت است.
