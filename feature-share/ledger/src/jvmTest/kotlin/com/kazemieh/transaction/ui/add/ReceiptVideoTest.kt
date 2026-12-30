package com.kazemieh.transaction.ui.add

import com.kazemieh.common.isReceiptVideo
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReceiptVideoTest {
    @Test
    fun recognizesAndroidMp4WithoutTreatingStillImagesAsVideo() {
        fun header(brand: String) = byteArrayOf(0, 0, 0, 24) + "ftyp$brand".encodeToByteArray()
        assertTrue(header("mp42").isReceiptVideo())
        assertTrue(header("isom").isReceiptVideo())
        assertFalse(header("heic").isReceiptVideo())
        assertFalse(header("avif").isReceiptVideo())
        assertFalse(byteArrayOf(0xff.toByte(), 0xd8.toByte()).isReceiptVideo())
        assertFalse("arbitrary-data".encodeToByteArray().isReceiptVideo())
    }
}
