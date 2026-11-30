package com.kazemieh.designsystem

import androidx.compose.ui.text.AnnotatedString
import com.kazemieh.designsystem.component.FourDigitGroupingTransformation
import com.kazemieh.designsystem.component.NumberCommaTransformation
import com.kazemieh.designsystem.component.PersianNumberTransformation
import kotlin.test.Test
import kotlin.test.assertEquals

class FintrackTextFieldTransformationTest {

    @Test
    fun numberCommaTransformationFormatsPriceAndMapsOffsets() {
        val transform = NumberCommaTransformation()
        val result = transform.filter(AnnotatedString("150000"))
        
        // 150000 -> 150,000 in Persian digits (۱۵۰,۰۰۰)
        assertEquals("۱۵۰,۰۰۰", result.text.text)
        
        // Offset mapping: original index 0 -> transformed index 0
        assertEquals(0, result.offsetMapping.originalToTransformed(0))
        // Original index 6 (end of "150000") -> transformed index 7 (end of "۱۵۰,۰۰۰")
        assertEquals(7, result.offsetMapping.originalToTransformed(6))
        
        // Reverse mapping
        assertEquals(0, result.offsetMapping.transformedToOriginal(0))
        assertEquals(6, result.offsetMapping.transformedToOriginal(7))
    }

    @Test
    fun persianNumberTransformationConvertsDigitsIdentically() {
        val transform = PersianNumberTransformation()
        val result = transform.filter(AnnotatedString("12345"))
        
        assertEquals("۱۲۳۴۵", result.text.text)
        assertEquals(3, result.offsetMapping.originalToTransformed(3))
        assertEquals(3, result.offsetMapping.transformedToOriginal(3))
    }

    @Test
    fun fourDigitGroupingTransformationGroupsCardNumbers() {
        val transform = FourDigitGroupingTransformation()
        val result = transform.filter(AnnotatedString("6037991234567890"))
        
        // 6037-9912-3456-7890 in Persian digits
        assertEquals("۶۰۳۷-۹۹۱۲-۳۴۵۶-۷۸۹۰", result.text.text)
        
        // Original 4 -> Transformed 4
        assertEquals(4, result.offsetMapping.originalToTransformed(4))
        // Original 5 -> Transformed 6 (due to dash)
        assertEquals(6, result.offsetMapping.originalToTransformed(5))
    }
}
