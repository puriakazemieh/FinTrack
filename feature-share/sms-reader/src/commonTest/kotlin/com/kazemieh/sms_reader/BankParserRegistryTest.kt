package com.kazemieh.sms_reader

import com.kazemieh.common.model.BankIdentity
import com.kazemieh.common.model.TransactionType
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BankParserRegistryTest {
    @BeforeTest
    fun initializeParsers() {
        BankParserRegistry.init(listOf(BluParser(), MellatParser()), GenericBankParser())
    }

    @Test
    fun purchaseOtpIsNotATransaction() {
        assertNull(BankParserRegistry.parse("989100001234", "رمز پویا 123456 برای خرید مبلغ 500,000 ریال بانک تست"))
        assertNull(BankParserRegistry.parse("blubank", "بلوبانک رمز دوم: 123456 مبلغ: 500,000 ریال"))
        assertNull(BankParserRegistry.parse("BANK", "OTP: 123456 Purchase 500,000 ریال"))
        assertNull(BankParserRegistry.parse("blubank", "بلوبانک کد تایید خرید اینترنتی: 847291 مبلغ: 350,000 ریال"))
        assertNull(BankParserRegistry.parse("BankMellat", "بانک ملت کد تأیید ورود: 654321 مبلغ 250,000 ریال"))
        assertNull(BankParserRegistry.parse("BankMellat", "بانک ملت کد یکبار مصرف خرید مبلغ 250,000 ریال: 918273"))
        assertNull(BankParserRegistry.parse("BANK", "Verification code: 123456 purchase 500,000 ریال"))
        // Middle East Bank real OTP SMS with bare "رمز <digits>"
        assertNull(
            BankParserRegistry.parse(
                "KH M BANK",
                "بانک خاورمیانه\nخرید\nاسنپ فود\nمبلغ 127,752,000\nرمز 2989683"
            )
        )
        assertNull(
            BankParserRegistry.parse(
                "KH M BANK",
                "بانک خاورمیانه\nخرید\nمبلغ 127,752,000\nرمز: ۲۹۸۹۶۸۳"
            )
        )
        assertNull(
            BankParserRegistry.parse(
                "BANK",
                "بانک سامان\nخرید مبلغ 200,000 ریال\nپویا: 654321"
            )
        )
        assertNull(
            BankParserRegistry.parse(
                "BANK",
                "بانک تجارت\nرمز اینترنتی 884422 مبلغ 900,000 ریال"
            )
        )
    }

    @Test
    fun actualPurchaseKeepsAmountAndDirection() {
        val draft = assertNotNull(
            BankParserRegistry.parse("989100001234", "بانک تست برداشت مبلغ 120,000 ریال کد پیگیری 998877 موجودی 900,000 ریال")
        )
        assertEquals(120_000L, draft.amount)
        assertEquals(TransactionType.EXPENSE, draft.type)
    }

    @Test
    fun actualKhavarmianehPurchaseAndFeeWordAreNotFilteredAsOtp() {
        val khDraft = assertNotNull(
            BankParserRegistry.parse(
                "KH M BANK",
                "بانک خاورمیانه\nخرید\nاسنپ فود\nمبلغ 127,752,000 ریال\nمانده 500,000,000 ریال"
            )
        )
        assertEquals(127_752_000L, khDraft.amount)
        assertEquals(TransactionType.EXPENSE, khDraft.type)
        assertEquals(BankIdentity.Khavarmianeh, BankIdentity.fromName(khDraft.bankName))

        val feeDraft = assertNotNull(
            BankParserRegistry.parse(
                "BankMellat",
                "بانک ملت برداشت مبلغ 500,000 ریال کارمزد 6000 ریال مانده 1,200,000 ریال"
            )
        )
        assertEquals(500_000L, feeDraft.amount)
        assertEquals(TransactionType.EXPENSE, feeDraft.type)
    }

    @Test
    fun specificParserWithoutAnAmountDoesNotProduceADraft() {
        assertNull(BankParserRegistry.parse("blubank", "بلوبانک اطلاعیه خدمات"))
    }
}
