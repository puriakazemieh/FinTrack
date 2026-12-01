# QA-N1 — اعلان پیامک بانکی و کنترل منفی OTP

۱ دسامبر ۲۰۲۶؛ مبنای کد `7629812e` به همراه اصلاح کنترل OTP پیش از کامیت، `DirectDebug`، امولاتور `FinTrack_QA_API31` / API 31، زبان فارسی (RTL)، تم فعلی `GLASS_DARK`، شبکه خاموش (`wifi_on=0`، `mobile_data=0`، `zen_mode=0`) و بدون دسترسی Firebase. APK آزموده‌شده: `app/build/outputs/apk/direct/debug/app-direct-debug.apk` با SHA-256 `FA10A085E2BF13AE75077D6C192B86C66CD23D475FF1AB3CEF958B8F9EF99C80`.

> طبق سیاست آزمون تک‌نسخه‌ای ۲۳ نوامبر ۲۰۲۶، آزمون روی همان نسخهٔ منتخب (`FinTrack_QA_API31` / API 31)، فارسی و تم فعلی انجام شد؛ مجوز زمان اجرای `POST_NOTIFICATIONS` در API 31 وجود ندارد (اجرانشده/غیردر دسترس در این API ثبت می‌شود).

## بازتولید، ریشهٔ خطا و اصلاح کنترل منفی OTP

- **بازتولید روی مبنای `7629812e`:** ارسال پیامک‌های «کد تایید» و «کد یکبار مصرف» حاوی مبلغ ریالی ولی بدون عبارت انگلیسی `OTP` یا کلیدواژهٔ «رمز پویا/دوم»، به‌اشتباه پیش‌نویس (`sms_draft.id=38, 39`) و کارت اعلان تولید کرد.
- **اصلاح:** در [BankParser.kt](../../feature-share/sms-reader/src/commonMain/kotlin/com/kazemieh/sms_reader/BankParser.kt) الگوی `authenticationMessage` در [BankParserRegistry](class://com.kazemieh.sms_reader.BankParserRegistry) پس از یکسان‌سازی حروف عربی/فارسی (`ي/ك` ← `ی/ک`) عبارات `کد تایید/تائید`، `کد یکبار مصرف`، `کد ورود/احراز/فعال‌سازی/امنیتی`، `رمز یک‌بار مصرف/ورود/احراز/فعال‌سازی` و عبارات انگلیسی متناظر (`otp`، `one-time password`، `verification code`، `passcode`) را فیلتر می‌کند. تست‌های واحد به [BankParserRegistryTest.kt](../../feature-share/sms-reader/src/commonTest/kotlin/com/kazemieh/sms_reader/BankParserRegistryTest.kt) اضافه شدند.

## آزمون‌های خودکار (Gradle و Instrumentation)

- `.\gradlew.bat :feature-share:sms-reader:jvmTest :core:domain:jvmTest :app:assembleDirectDebug --offline --max-workers=2 --console=plain`: موفق (`exitCode=0`).
  - `:feature-share:sms-reader:jvmTest`: **۱۴ تست** (۰ خطا/ردشده — شامل `BankParserRegistryTest=3`، `SmsAmountTest=7`، `SmsIdentifierTest=1`، `SmsPresentationTest=3`).
  - `:core:domain:jvmTest`: **۱۶۲ تست** (۰ خطا/ردشده در ۲۸ مجموعه XML).
- `com.kazemieh.fintrack.test/com.kazemieh.fintrack.NotificationIdentityInstrumentation`: **۹ از ۹ تست** پاس شدند.

## نتایج آزمون دستگاهی روی FinTrack_QA_API31 / API 31

### بخش A — تحویل پایه، هم‌زمانی، اکشن‌ها، اپ باز و شروع سرد (`qan1-qa-part-a.cjs`)

| بررسی | نتیجهٔ واقعی و مدرک محلی (`.artifacts/fintrack-2026-12-01/`) |
|---|---|
| کانال `sms_detection` در وضعیت عادی | `mImportance=4`، `mBypassDnd=false`، `mSound=content://settings/system/notification_sound`، `zen_mode=0`. |
| کنترل منفی OTP (۶ نوع پیام بدون عبارت `OTP`) | ارسال ۶ نمونه (شامل هر دو الگوی نشتی قبلی، `کد تایید شما`، `رمز پویا`، `کد تأیید ورود` و `Verification code`): `cards=0` و `newDrafts=0`. |
| بنر heads-up و صدا | با پیامک `blubank` (`170,000 ریال` کارت `2222`): `HeadsUpEntry` در `SystemUIService`، `mIsInterruptive=true` و `mSoundNotificationKey` ثبت شدند؛ ویدئوی `qan1-final-headsup.mp4` و تصویر `qan1-final-a2-headsup.png`. |
| هم‌زمانی دو پیامک بانکی | هم‌زمان `id=35` (`تراکنش بلو بانک: ۱۷,۰۰۰ تومان`) و `id=36` (`تراکنش ملت: ۲۳,۰۰۰ تومان`) هر دو با `actions=yes` و `hasDeleteIntent=true` فعال ماندند. |
| لمس بدنه و اکشن «ویرایش» | لمس بدنهٔ `35` فرم «ثبت تراکنش جدید» را با `۱۷,۰۰۰ تومان`، `Blu Work` و متن `QA-N1-A` باز کرد؛ لمس «ویرایش» `36` فرم را با `۲۳,۰۰۰ تومان`، `درآمد` و `Blu Work` باز کرد؛ بازگشت بدون تغییر `txCount=4`. |
| اکشن «نادیده گرفتن» و استقلال | ارسال `C` (`۱۱,۰۰۰`)، `D` (`۱۳,۰۰۰`)، `E` (`۲۵,۰۰۰`): لمس «نادیده گرفتن» روی `C` فقط `C` را حذف و به تب «نادیده‌گرفته‌شده‌ها (۱)» منتقل کرد و کارت‌های `D` و `E` فعال ماندند. |
| «ثبت سریع» از `SmsDetectionSheet` | با انتخاب دستهٔ «خوراک» روی `D` و لمس «ثبت سریع»: یک تراکنش اتمی ثبت شد (`txCount: 4 -> 5`، ماندهٔ `Blu Work: -137,000 -> -150,000`)، `D.isUsed=1` شد و فقط کارت `D` بسته شد (`E` باقی ماند). |
| تحویل در حالت اپ باز | ارسال `QA-N1-FG` (`۱۴,۰۰۰`) هنگام نمایش داشبورد؛ کارت تحویل و با لمس فرم متناظر باز شد. |
| سوایپ پنل و شروع سرد (`am kill`) | سوایپ `E` (`۲۵,۰۰۰`) کارت را حذف و پیش‌نویس را دست‌نخورده (`isUsed=0, ignoredAt=null`) حفظ کرد. پس از `am kill`، لمس `QA-N1-COLD` (`۱۶,۰۰۰`) با شروع سرد به فرم ازپیش‌پر `۱۶,۰۰۰` رسید (`txCount=5`) و هیچ‌یک از کارت‌های `C`/`D`/`E` بازنشر نشدند. |

### بخش B — قفل امن، حریم خصوصی و شرایط مرزی (`qan1-qa-part-b.cjs`)

| شرایط مرزی | نتیجهٔ واقعی |
|---|---|
| قفل با PIN `1234` و «مخفی‌سازی جزئیات در صفحه قفل» روشن | روی صفحهٔ قفل فقط «پیامک بانکی شناسایی شد / یک پیامک بانکی جدید شناسایی شد.» بدون نام بانک و مبلغ دیده شد (`qan1-final-b1-lock1.xml`). |
| لغو PIN پس از لمس روی قفل | لمس کارت، صفحهٔ PIN را باز کرد؛ کلید بازگشت به قفل برگشت (`deviceLocked=1`)، هیچ فرمی معلق نماند و پیش‌نویس مصرف نشد (`txCount=4`). |
| سوایپ چپ و راست روی قفل امن و پس از بازکردن قفل | سوایپ چپ (`1100→20`) روی کارت اول و سوایپ راست (`220→1320`) روی کارت دوم در حالت قفل هر دو را حذف کرد، قفل حفظ شد، پیش‌نویس‌ها دست‌نخورده ماندند و پس از بازشدن قفل و شروع مجدد اپ بازنشر نشدند. |
| قفل با حریم خصوصی خاموش | نمایش «تراکنش بلو بانک: ۲۰,۰۰۰ تومان» روی قفل تأیید شد. |
| کلید «دریافت‌های بانکی» خاموش و روشن | در حالت خاموش پیش‌نویس ذخیره شد و `0` کارت منتشر گردید؛ پس از روشن‌کردن، انتشار عادی بازگشت. |
| اعلان کل برنامه از تنظیمات اندروید خاموش/روشن | در حالت خاموش `NotificationManager` `0` کارت ثبت کرد (پیش‌نویس حفظ شد) و با روشن‌کردن برگشت. |
| قابلیت «خواندن پیامک بانکی» در «مدیریت ابزارها» | در حالت خاموش `0` پیش‌نویس جدید و `0` کارت ساخته شد؛ پس از روشن‌کردن از UI، دریافت پیامک بازیابی شد. |
| کانال `sms_detection` در حالت Silent و Blocked | در Silent (`mImportance=2`): کارت بدون بنر heads-up و بدون صدا ثبت شد (`sawHeadsUp=false`, `silentSoundMatch=false`). در Blocked (`importance=0`): `0` کارت و حفظ پیش‌نویس. سپس به پیش‌فرض (`importance=4`) بازگردانده شد. |
| مزاحم‌نشدن (DND `zen_mode=1`) | با `mBypassDnd=false` اعلان با `mIntercept=true` سرکوب و بدون صدای عبور از DND ثبت شد. |
| لغو و اعطای مجدد `android.permission.RECEIVE_SMS` | با لغو مجوز `0` پیش‌نویس و `0` کارت ساخته شد؛ پس از اعطای مجدد، پیش‌نویس و اعلان `۲۹,۰۰۰ تومان` عادی ساخته شدند. |

## بازیابی نهایی محیط

پس از پایان آزمون‌ها، snapshot نشست (`FTQA_QAN1_1796132479894`) بازیابی و حذف شد (`tableCount=35` و `preferencesIdentical=true`)، نسخهٔ جدید `app-direct-debug.apk` روی امولاتور نصب شد و وضعیت شبکه/DND (`wifi_on=0`, `mobile_data=0`, `zen_mode=0`) و داشبورد تعاملی (`-۲۸۷,۰۰۰ تومان`) بررسی شدند. صدای اعلان‌های ۹گانه پیش‌تر در `QA-AUDIO` تأیید شده است.
