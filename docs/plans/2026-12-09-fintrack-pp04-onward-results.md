# اجرای ادامهٔ آزمون پیش از پوش — ۹ دسامبر ۲۰۲۶

این گزارش نتیجهٔ اجرای واقعی است و هم‌زمان با ادامهٔ کار تکمیل می‌شود. بسته یا ردیفِ فاقد شاهد کامل پذیرفته نیست. پوش/انتشار انجام نشده است.

## نسخه، حفظ داده و شواهد

- شروع: `d9f5e40cdd5cd31455d39f711a3e4a09f1201b60`؛ درخت Git پاک بود. اصلاح این نوبت: `725b02f4`، حفظ شناسهٔ ذخیرهٔ منبع/دسته و رد نتیجهٔ صفر.
- APK اصلاح‌شده: SHA-256=`10ca69b0d7839bad69ba8ecf2f5cf17c13841267e9cc0590c93139605db56e6e`؛ build از دو فایل تغییر مؤثرِ همین کامیت انجام و APK با `install -r` نصب شد. manifest تغییرات و hash diff در `candidate/identity.json` است. تست‌های افزوده‌شده در APK محصول وارد نمی‌شوند.
- `FinTrack_QA_API31`، API31، فارسی، `GLASS_DARK`، فونت پیش‌فرض، scale=1.0؛ فقط serial=`127.0.0.1:5555`، سرور5038. alias console روی5037/emulator-5554 با boot ID یکسان کنترل شد. شبکهٔ اپ خاموش؛ درخواست Firebase اجرا نشد.
- snapshot تازهٔ `FTQA_PP04_20261209` با پاسخ `OK` ذخیره شد. علاوه بر آن، tar کامل دادهٔ اپ در حالت force-stop قبل از تغییر گرفته شد؛ رسید و hash در `session.json` و `snapshot-receipt.json` هستند. snapshotها و داده‌های قبلی حذف نشدند. بازیابی نهایی PP-15 هنوز انجام نشده است.
- شواهد خام و خصوصی فقط محلی: `.artifacts/prepush-2026-12-08/pp04/`؛ نام شواهد زیر نسبت به همین مسیر است. DB، APK، tar و تصاویر وارد Git نمی‌شوند.

## آزمون‌های مشترک و اصلاح مرتبط

۳۸۶ تست تازه در انتخاب محدود به کد مشترک/SQLite: domain165، database125، data29، ledger21، source20، category6، person6، tags6، debt3، budget5؛ failure/error صفر. `unit-summary.json` نام suite و timestamp را نگه می‌دارد. installment و fixed-expense آزمون JVM دارای سورس نداشتند و به این شمار افزوده نشده‌اند. desktop و JvmPlatformExporterTest از انتخاب حذف شدند؛ اجرای دسکتاپ انجام نشد. build DirectDebug، unit task اندروید و verifyTranslationFormats موفق‌اند؛ task بدون تست به معنی یک تست موفق نیست.

باگ `PP04-SAVE-ID`: UpdateSource/UpdateCategory تعداد ردیف تغییرکرده را به جای ID برمی‌گرداندند؛ VM آن را به عنوان ID منتشر می‌کرد و صفر را هم موفق می‌دانست. هشت تست جدید (چهار برای هر فرم) روی نسخهٔ قبلی شش شکست واقعی داشتند: ID17→1 و موفقیت کاذب insert/update صفر. پس از اصلاح، هر هشت سبز شدند؛ همان resource فارسی `entity_save_failed` در شکست استفاده و draft حفظ می‌شود. edit observer منبع پس از موفقیت لغو می‌شود. شواهد: `identity-red.log`، `identity-green-build.log`، `consumer-tests.log`، `data-budget-tests.log`. GitNexus روی HEAD آغازین بررسی شد؛ query با خطای FTS ویندوز degraded بود، context/impact با UID دقیق کار کردند. impact دو save را CRITICAL گزارش کرد؛ مصرف‌کنندگان مستقیم فرم‌ها، pickerها و فیلترهای مرتبط بازبینی و تست شدند. detect_changes پیش از commit دو فایل محصول/هشت symbol را بدون partial گزارش کرد؛ این جای پذیرش همهٔ UIها نیست.

## PP-04 — نتیجهٔ اجراشده و حدود آن

| سناریو | نتیجهٔ اجراشده | شاهد و نتیجهٔ واقعی | باقی‌مانده برای پذیرش کامل ردیف |
|---|---|---|---|
| PP04-1 / DS-05b | PASS در شیت منبع/دسته | `source-actions` و `category-actions`، گزینهٔ پیش‌فرض ابتدا، سپس تراکنش/ویرایش/حذف؛ نشان48px معادل16dp؛ انتخاب پیش‌فرض، حفظ پس از ویرایش و سرد؛ ساخت رکورد اختصاصی، لغو و تأیید حذف از هر دو UI | بخش مشترک PP-11 در جدول مادر جدا باقی است |
| PP04-2 / ENT-01d,e,f | PASS برای ساخت/ویرایش مشاهده‌شده | `source-edit-saved`، `source-next-add-empty`، `source-created-query-kept`؛ query منبع حفظ شد؛ دسته ساخته/ویرایش و فرم بعدی خالی شد (`category-next-add-empty`، `category-created`). رنگ/آیکون/مانده/ارز با diff DB حفظ‌اند؛ USD واقعی id11 با$ و نام تازه پس از سرد | جست‌وجوی دسته هنگام ذخیره هنوز شاهد UI اختصاصی ندارد؛ معیار مرکب کامل بسته نشده |
| PP04-3 / ENT-01a,b,g,h | PASS لایه SQLite + UI انتخاب | SourceDefaultAtomicityTest شش و CategoryDefaultAtomicityTest هفت حالت: شناسهٔ بزرگ، هدف حذف‌شده، metadata تازه، رقابت مالی و rollback؛ UI پیش‌فرض منبع6/دسته16 و حفظ سرد. ساخت رکورد جدید پیش‌فرض تکراری نساخت | ارتقا/seed واقعی PP-13 برای ردیف‌های وابسته باز است |
| PP04-4 / ENT-01c,f | PASS | جمعIRT=-187800 و USD=50 مستقل؛ query=PUSHQA جمع را عوض نکرد؛ `source-search`؛ `usd-edit-record-currency`؛ شش SourceCurrencyBalanceTest برای overflow و privacy و جمع دقیق. منبع11، USD و مانده50 پس از ویرایش حفظ شد | آزمون UI privacy جمع‌ها در PP-11 باقی است؛ اینجا سرریز/privacy در لایهٔ مشترک آزموده شد |
| PP04-5 / ENT-01i,j,k | PASS در ترتیبِ رکوردهای آزمون | منبع6 بهposition6، دسته16 به4، شخص4 به4، تگ11 به9 رفتند؛ سپس تغییر نام و شروع سرد؛ `source-order-cold`، `category-order-cold`، `person-order-cold`، `tag-order-cold` و `metadata-diff.json`. VMهای افزودن بعد از ویرایش، position/ID قبلی را به ارث ندادند | افزودن بعدی شخص/تگ از نظر reset در VM آزموده شد؛ تصویر فرم افزودن این دو هنوز مستقل ثبت نشده |
| PP04-6 / ENT-01l، ENT-03a | PASS برای انتخاب/ویرایش هم‌نام؛ فیلترها پوشش جزئی | شخص2/3 با نامQA Same Name مستقل‌اند؛ انتخاب اول، بازگشایی، ویرایش فقط توضیح شخص2، تأیید(۱) حفظ شد (`same-name-picker-*`). شمار۰/update و ID در هشت تست person/tag + هشت source/category بررسی شد. چهار مقصد تراکنش chip صحیح داشتند (`*-transaction-filter`) | نتیجهٔ مالی غیرخالی برای تفکیک دو ID هم‌نام در فیلتر مقصد هنوز اجرا نشده؛ ENT-03a کامل PASS نیست |

`data-comparison.json` پیش از PP-05: تمام transactions و جدول‌های روابط و تمام مانده‌ها برابر مبنا؛ FKصفر، integrity=ok. فقط metadata/ترتیب/پیش‌فرض عمدی و tombstone رکوردهای تازه تغییر کردند؛ حذف نرم source17/category18 با syncStatus=2 درست ثبت شد. حذف دسته، دستهٔ انتقال id19 را با مسیر موجود lazy ساخت؛ هیچ تراکنشی نساخت. حرکت swipe در حالت reorder یک جابه‌جایی اضافی تگ9 ایجاد کرد که در metadata-diff ثبت شده و در بازیابی بازگردانده می‌شود.

## PP-05 — بودجه

| سناریو | نتیجهٔ اجراشده | شاهد |
|---|---|---|
| PP05-1 | PASS تغییر ماه/بازگشت؛ جست‌وجو و IME فقط تست VM فعلاً | آبان پس از خروج/بازگشت حفظ شد (`pp05-period-after-return`)، دورهٔ جاری/بعدی نیز ثبت شد. پنج BudgetViewModelTest سبزند؛ جست‌وجوی فارسی و مکان‌نمای میانی UI هنوز باز است |
| PP05-2 | PASS قرارداد آستانه و مسیر add/edit | بودجه2/category17/source5 با10000 و خرج7900؛ تراکنش25 ازsource6 خارج فیلتر بود و خرج ثابت ماند. تراکنش26 ازsource5 با100→8000، سپس ویرایش500→8400،1100→9000،2100→10000. در80 یک اعلان، در84 و90 هیچ اعلان تازه، در100 اعلان سطح دوم. قرارداد فعلی80/100 است و90 سطح جدید نیست. `pp05-budget-79/84/90`، `pp05-notifications-correct-80/84/90/100.txt` و پنل100/مسیر اعلان. آزمون مرز exactPercentage و گردشدن float در domain سبز است |
| PP05-3 | PASS کپی/لغو/حذف در fixture ساده؛ روابط غیرخالی در لایه مشترک | دی ماه، کپی انتخابی بودجه2→3؛ source/category/amount/seriesId یکسان وstartAt دوره بعد. لغو کپی و لغو حذف بی‌اثر؛ پس از انتخاب صریح «فقط این دوره»،3 حذف نرم شد و2 ماند؛ سپس حذف سری2. بودجهٔ سالانه1 و تراکنش‌ها حفظ شدند. `pp05-clone-select/cloned/delete-scope/period-deleted-selected/original-period-preserved/series-deleted` و `pp05-06-financial-result.json`. fixture UI فاقد شخص/تگ بود؛ حفظ روابط غیرخالی فقط آزمون مشترک است |
| PP05-4 | PASS مقصد بودجه؛ سایر قراردادها باز | بدنهٔ کارتid2 فرم همان10000/category17/source5 را باز کرد (`pp05-budget-notification-route`). privacy/قفل/سوایپ در PP-08 هنوز پذیرفته نشده |

## PP-06 — پیامک بانکی، اجرای فعلی

- `pp06-inputs.json`: دو پیام واقعی blubank با120000/130000ریال و کارت2222، یک OTP و یک پیام شخصی به console تلفنی ارسال شدند؛ alias/boot ID کنترل شد. دقیقاً draft35 و36 ساخته شدند؛ OTP/شخصی draft ندارند. source3/Blu Work و واحدIRT درست‌اند. زمان پیام در draft/تراکنش برابر است.
- `pp06-two-notifications` دو کارت مستقل12000/13000تومان را نشان می‌دهد. اکشن ویرایشB، متنB/مبلغ13000/source3 را باز کرد (`pp06-edit-B`). ثبت، transaction27 با13000 ساخت، draft36.used=1؛35.used=0 و کارتA باقی ماند (`pp06-after-B-register`). source3 از-137000 به-150000 رسید.
- این‌ها PASS سناریوهای اجراشده‌اند، **قبولی کامل PP-06 نیستند**: تضادUSD و resolver دیررس در UI، ماتریس سرد/گرم تمام اکشن‌ها، گروهی سه‌آماده+ناقص با fault واقعی اندروید و حذف همه با پیام هم‌زمان هنوز شاهد کامل ندارند. تست‌های RegisterSmsDrafts، ResolveSmsSource، ReviewSmsAmount، SQLite SMS و VM در اجرای386 تست پوشش لایه‌ای دارند؛ جای UI اجرا‌نشده گزارش نمی‌شوند.

## PP-07 — نادیده‌گرفتن

- رویداد مستقلC با140000ریال ساخته شد؛ اکشن نادیده فقط همان کارت را برد و UI تعداد1 و مبلغ14000 را در تب جدا نشان داد (`pp07-ignore-card/ignored-ui`). draft قبلیA به نادیده منتقل نشد.
- `IgnoredSmsInstrumentation`: build/install با property صحیح و component واقعی، `tests=5 / failures=0 / INSTRUMENTATION_CODE=-1`؛ `pp07-native.txt` شامل شناسه‌هاست. سناریوها: اکشن نادیدهٔ مستقل/تکرارپذیر بدون ثبت، dismiss بدون مصرف، ثبت یک‌بارهٔ نادیده و حفظ ناقص، Worker واقعی پاک‌سازی/idempotency با حفظ مالی، ID کاملLong. این runner پنج تست است، نه شمار ادعاییِ برگرفته از build.
- UI runner: تب‌ها33/6؛ پیامui-incomplete پس از انتخاب خوراک قابل ثبت سریع شد، ثبت شد و پس از شروع سرد تب نادیده5 باقی ماند (`pp07-incomplete-now-ready/ignored-registered/cold-list-counts`). native حذف رکورد منقضی با Worker واقعی را آزمود؛ مرز دقیق30روز در IgnoredSmsPersistenceTest و SmsAtomicPostingTest روی SQLite آزموده شد، نه در همان runner. اجرای native دارای fixture دقیق29روز/لحظه30روز هنوز مستقل ثبت نشده است.

## PP-08 — زیرساخت native اعلان

سه runner با build/install جدا و بدون هم‌زمانی اجرا شدند؛ component ثبت‌شده، SHA-256 هر testAPK و raw log در `native/<Runner>/` نگه‌داری می‌شوند:

| runner | اجرا/شکست | نتیجه |
|---|---|---|
| NotificationIdentityInstrumentation | 9/0، code=-1 | PASS native |
| N07SingleAlertAndPrivacyInstrumentation | 5/0، code=-1 | PASS native |
| NotificationUpgradeAndControlsInstrumentation | 1/0، code=-1 | PASS native؛ JSON شامل migrationکانال، حفظsilent، سکوت داخل/خارج ساعات، positive control قسط و resume واقعی تنظیمات |

این15 تست، پذیرش ماتریس UI نه‌نوعی نیستند. در اجرای این نوبت دو SMS و بودجه از رویداد واقعی و پنل ثبت شده‌اند؛ سایر ردیف‌های بنر/سوایپ پنل و PIN واقعی/قفل/تمام اکشن‌های مالی/کنترل UI سیستم هنوز بازند. API31 شرط runtime POST_NOTIFICATIONS ندارد؛ app-op معادل آزمون API33 معرفی نمی‌شود. تأیید شنیداری قبلی کاربر حفظ شده و ادعای شنیدن تازه مطرح نیست. صدای محصول در اصلاح725b02f4 تغییر نکرد.

## PP-09 — قراردادهای تکمیل‌شدهٔ ابزارها

همه با APK محصول725b02f4 و testAPK جدا اجرا شدند (`native/<Runner>/result.json` و `raw.txt`):

| runner | تست/شکست | نتیجهٔ اجراشده |
|---|---|---|
| InstallmentDeliveryInstrumentation | 8/0 | PASS native؛ دادهٔ جدید/قدیم و وقایع معتبر/نامعتبر طبق runner |
| InstallmentPaymentReplayInstrumentation | 1/0 | PASS اکشن واقعی PendingIntent؛ source19، پرداخت نخست9000، پرداخت دورهٔ تازه8000، دو تراکنش؛ اکشن قدیمی پس از اعلان جدید رد و اکشن جدید فقط یک‌بار مؤثر بود |
| NoteDeliveryInstrumentation | 7/0 | PASS تازه؛ هفت حالت از سورس جاری: حذف، لغو، تعویق، وقوع زودتر متفاوت، قفل‌شدن بعد ازenqueue، متن تازه و شناسهٔ قدیمی بازیابی‌شده؛ Worker واقعی و raw log تازه |
| DebtReminderFormInstrumentation | 4/0 | PASS VM/repository واقعی اندروید برای حفظ یادآور؛ این چهار حالت پذیرش ماتریس جامع تسویهٔ بدهی نیست |

قسط و یادداشت در لایهٔ native پوشش تازه دارند؛ تیک عمومی PP-09 هنوز زده نشده است: تعامل UI پرداخت از دو مقصد، تمام حالت‌های تسویهٔ بدهی/ارز/لغو/رقابت، و ویرایش/لغو موعد خرید و یادداشت در UI در این نوبت هنوز کامل ثبت نشده‌اند. NOTE-01 و SHOP-01/02 و قابلیت‌های مستقل باز خارج از دامنهٔ تکمیل این کار می‌مانند.

## پذیرش کلی فعلی

پوش هنوز آمادهٔ تأیید نیست؛ PP-08 تا PP-15 و بخش‌های باز فوق باید تکمیل یا با علت واقعی تعیین‌تکلیف شوند. هیچ مورد اجرا‌نشده‌ای با PASS بسته نشده است. این جمله وضعیت میانی است و جای گزارش نهایی را نمی‌گیرد.


## به‌روزرسانی۱۴دسامبر۲۰۲۶

[پذیرش نهایی دو سطح هزینهٔ ثابت](2026-12-14-fintrack-fixed-list-widget-results.md) معیار باقی‌ماندهٔ PP-10 و FIX-02/c/c2 را بست. ثبت از فهرست، شمار ویجت را۱ کرد؛ لغو بی‌اثر، تأیید از ویجت و بازگشت فهرست شمار۲ داد، موعد ثابت ماند. بازیابی وضعیت کامل قبل جداسازی با۳۵جدول/۴prefs/۹کانال برابر تأیید شد. این تکمیل محدود، جای پذیرش کل پلن نیست؛ ردیف‌های باز و موانع release/TalkBack/ارتقای اصیل در پلن و گزارش تازه باقی‌اند.
