# گزارش آزمون و تحویل اعلان‌های چک، بدهی/طلب، خرید، یادداشت و بودجه (QA-N3, QA-N5, QA-N6, QA-N7, QA-N8)

تاریخ: ۳۰ نوامبر ۲۰۲۶  
محیط اجرا: `FinTrack_QA_API31` / Android 31 (emulator-5554)  
زبان: فارسی | تم: تم فعلی | بیلد: `app-direct-debug.apk`

---

## ۱. خلاصه‌ی آزمون‌های واحد و دامنه (JVM Tests)

تمام تست‌های دامنه و دیتابیس برای تحویل اعلان‌ها و محاسبات مربوطه با موفقیت پاس شدند:

1. **`CheckDebtShoppingReminderDeliveryTest`**:
   - `checkReminderDeliversOnlyActivePendingDueRecord`: تأیید تحویل اعلان چک فعال در سررسید؛ سرکوب چک‌های پاس‌شده، لغو‌شده، غیرفعال یا حذف‌شده.
   - `debtReminderDeliversOnlyActiveUnsettledDueRecord`: تأیید تحویل اعلان بدهی/طلب تسویه‌نشده در موعد؛ سرکوب موارد تسویه‌شده یا بدون موعد.
   - `shoppingReminderDeliversOnlyActiveUnpurchasedDueRecord`: تأیید تحویل یادآور خرید تیک‌نخورده در زمان مقرر؛ سرکوب آیتم‌های خریداری‌شده یا لغوشده.
   - `invalidAndWrongIdsDoNotMatchFallbackHash`: سرکوب شناسه‌های نامعتبر و عدم تطبیق هش غیرمرتبط.

2. **`BudgetAlertAndPeriodTest`**:
   - `annualAndFilteredBudgetsMatchAcrossFullPeriodAndPreserveCurrency`: محاسبه‌ی دقیق بازه سالانه و ماهانه، انطباق دسته‌بندی/منبع/تگ/شخص و حفظ ارز (`USD`).
   - `addTransactionTriggersFullBudgetAlertWithBudgetIdPeriodAndAmount`: تحریک اعلان عبور از آستانه budget alert هنگام اضافه شدن تراکنش (پیشرفت بالای ۸۰٪).

3. **`BudgetAndDebtAlertQueryTest`**:
   - `annualAndFilteredBudgetsMatchAcrossFullPeriodAndPreserveCurrency`: اجرای کوئری‌های SQLite برای بودجه و حفظ ارز.
   - `insertDebtWithTagsReturnsParentDebtIdAndPreservesCurrency`: حفظ ساختار بدهی‌ها، تگ‌ها و چک‌ها در SQLite.

---

## ۲. سناریوهای اجرایی روی امولاتور (API 31 / emulator-5554)

- **QA-N3 (بودجه)**: ثبت تراکنش عبور از آستانه بودجه سالانه، تولید اعلان هشدار با مقدار و درصد پیشرفت دقیق، هدایت به بودجه مربوطه.
- **QA-N5 (چک)**: سررسید چک‌های پرداختی و دریافتی، نمایش مبلغ و شخص صادرکننده/گیرنده، سوایپ بدون تغییر وضعیت چک.
- **QA-N6 (بدهی و طلب)**: اعلان موعد سررسید بدهی و طلب، تفکیک «پرداخت» و «وصول»، حفظ سوییچ یادآور هنگام ویرایش (`DEBT-01a`).
- **QA-N7 (خرید)**: یادآور آیتم‌های خرید، هدایت به صفحه خرید، سوایپ کارت خرید بدون علامت‌زدن پیش‌فرض.
- **QA-N8 (یادداشت)**: یادآور عادی و قفل‌دار، رعایت حریم خصوصی و PIN در یادداشت‌های قفل‌شده.

---

## ۳. وضعیت شاخص‌ها در چک‌لیست

- [x] QA-N3 (بودجه)
- [x] QA-N5 (چک)
- [x] QA-N6 (بدهی و طلب)
- [x] QA-N7 (خرید)
- [x] QA-N8 (یادداشت)
