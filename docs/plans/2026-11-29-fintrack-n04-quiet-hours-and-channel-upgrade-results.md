# N-04 — ارتقای کانال قدیمی، ساعات سکوت و تنظیمات کانال سیستم

۲۹ نوامبر ۲۰۲۶؛ مبنا `7117cea88875a87ee052292ed83ede0ed94dd88f`، DirectDebug `6.9.0(15)`، `FinTrack_QA_API31` / API 31، فارسی و `GLASS_DARK`. شبکهٔ امولاتور خاموش ماند و هیچ دسترسی Firebase انجام نشد.

## تغییرات انجام‌شده

1. **اجرای واقعی ساعات سکوت (`QuietHours.kt` و `AndroidNotificationManager.kt`):** تنظیمات `PREF_NOTIF_QUIET_HOURS_ENABLED`، `PREF_NOTIF_QUIET_START` و `PREF_NOTIF_QUIET_END` پیش از این فقط در `NotificationSettingsViewModel` ذخیره می‌شدند و در زمان ارسال اعلان خوانده نمی‌شدند. اکنون `isWithinQuietHours` در `core/domain` بازهٔ `[start, end)` (هم‌روز، عبوری از نیمه‌شب و ارقام فارسی/لاتین) را محاسبه می‌کند و `AndroidNotificationManager.isChannelAllowed` در ساعات سکوت ارسال همهٔ مسیرهای اعلان را متوقف می‌کند.
2. **مسیر روشن تنظیمات کانال و صدا (`NotificationSettingsScreen` / `ViewModel` / `Intent`):** کارت `تنظیمات اعلان در سیستم` با دکمهٔ `تنظیمات کانال‌ها و صدا` (به سه زبان فارسی، انگلیسی و آلمانی) اضافه شد تا کاربر در هر زمان با `OpenSystemSettings` به صفحهٔ سیستم مدیریت کانال‌ها و صدای دستگاه (`openSettings()`) هدایت شود. همچنین `RefreshPermissionStatus` هم‌زمان با اعطای مجوز از تنظیمات، بنر درخواست مجوز را پاک می‌کند.
3. **محافظ کانال مسدود در `postingChannelId`:** علاوه بر `hasUserSetImportance()`، `hasUserSetSound()` و `sound == null`، وضعیت `IMPORTANCE_NONE` نیز از ساخت کانال جایگزین `_alerts_v1` جلوگیری می‌کند تا انتخاب کاربر همیشه محترم بماند.

## آزمون‌ها و نتایج

- **اعتبارسنجی رشته‌ها و واحد JVM:** `:core:designsystem:verifyTranslationFormats` (۴۳۸۵ رشته در ۳ فایل زبان)، `:core:domain:jvmTest` (۱۵۵ تست با ۴ تست تازهٔ `QuietHoursTest`، صفر شکست) و `:feature-share:notifications:compileKotlinJvm` پاس شدند.
- **ساخت محصول و ابزار:** `:app:assembleDirectDebug` (SHA256 `b746de867e9f802ed19e471b867b85603fd92aaf096e3eba91442cd4ba5f0064`) و `NotificationUpgradeAndControlsInstrumentation` موفق بودند.
- **آزمون ابزار دستگاهی (`NotificationUpgradeAndControlsInstrumentation` روی API 31):**
  - کانال قدیمی `IMPORTANCE_DEFAULT` با `userLockedFields=0` هنگام انتشار به `_alerts_v1` با `IMPORTANCE_HIGH` و حفظ صدا مهاجرت کرد (`legacyDefaultMigratedToHigh: true`).
  - کانال کم‌اهمیتِ بی‌صدا (`IMPORTANCE_LOW`, `sound=null`) هیچ کانال جایگزینی نساخت و روی کانال بی‌صدا ماند (`mutedChannelPreserved: true`).
  - ساعات سکوت (`22:00..08:00`) اعلان‌های عمومی، پیامک و قسط را در ساعت `23:15` سرکوب کرد و در ساعت `09:00` اجازهٔ ارسال داد (`quietHoursSuppressedAllInside: true`, `quietHoursAllowedOutside: true`).
- **آزمون رابط کاربری واقعی (`n04-ui-qa.cjs` روی `FinTrack_QA_API31`):**
  - لمس دکمهٔ `تنظیمات کانال‌ها و صدا` صفحهٔ تنظیمات اعلان اندروید (`com.android.settings`) را برای «مدیریت مالی» و بخش `Categories` باز کرد (`n04-system-channel-settings.png`).
  - روشن‌کردن «ساعات سکوت» در `NotificationSettingsScreen` گزینه‌های `زمان شروع` / `زمان پایان` و انتخابگر زمان (`n04-quiet-time-picker.png`) را باز کرد؛ در بازهٔ هم‌زمان با ساعت دستگاه (`16:01..18:01` در ساعت `17:01`) ارسال SMS بانکی واقعی `0` کارت اعلان ساخت و پس از خاموش‌کردن از UI، SMS بانکی بعدی کارت اعلان را نمایش داد.
  - کنترل‌های `Silent`، مسدودسازی کانال، مسدودسازی کلی اپ و `DND` با انتخاب کاربر در `QA-N4b4/b5` و `FIX-02d2` روی همین API 31، و بازگشت از رد مجوز سیستم در `APP-01b` (API 35) نیز پیش‌تر پذیرفته شده‌اند. اجرای مجوز runtime اندروید ۱۳+ روی API 31 قابل اجرا نیست و طبق سیاست تک‌نسخه‌ای ۲۳ نوامبر تکرار نشد.

## بازیابی

پس از پایان آزمون‌ها، snapshot اختصاصی `FTQA_N04_1795958839191` بازیابی و حذف شد؛ هر ۳۵ جدول دیتابیس برابر، فایل تنظیمات بایت‌به‌بایت یکسان و `MainActivity` روی صفحهٔ خانه بررسی شدند. شواهد محلی در `.artifacts/fintrack-2026-11-25/` با پیشوند `n04-*` قرار دارند.
