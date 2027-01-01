package com.kazemieh.designsystem.component

import androidx.compose.ui.unit.dp

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import fintrack.core.designsystem.generated.resources.amount
import org.jetbrains.compose.resources.stringResource

import com.kazemieh.designsystem.component.surface.NumberEntrySheet
import com.kazemieh.designsystem.component.surface.rememberNumberEntryState
import com.kazemieh.designsystem.component.surface.rememberOpenNumberEntry
import com.kazemieh.designsystem.component.surface.RecordGroup


import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.toPersianPrice
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.LocalSpacing

@Composable
fun FintrackOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit = {},
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    label: @Composable (() -> Unit)? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    containerColor: Color = MaterialTheme.colorScheme.background,
    disabledBorderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    disabledContainerColor: Color = MaterialTheme.colorScheme.background,
    focusedBorderColor: Color = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    cursorColor: Color = MaterialTheme.colorScheme.primary,
    errorColor: Color = MaterialTheme.colorScheme.error,
    shape: Shape = RoundedCornerShape(LocalSpacing.current.mediumLarge),
    enabled: Boolean = true,
    singleLine: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    isPrice: Boolean = false,
    isPersianNumber: Boolean = false,
    isFourDigitGroup: Boolean = false,
    minLine : Int = 1,
    maxLine : Int = if (singleLine) 1 else Int.MAX_VALUE,
    prefix: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    onClick: () -> Unit = {},
) {

    val visualTransformation = when {
        isPrice -> NumberCommaTransformation()
        isPersianNumber -> PersianNumberTransformation()
        isFourDigitGroup -> FourDigitGroupingTransformation()
        else -> VisualTransformation.None
    }

    val finalKeyboardOptions = if (isPrice || isPersianNumber || isFourDigitGroup) {
        keyboardOptions.copy(keyboardType = KeyboardType.Number)
    } else {
        keyboardOptions
    }

    if (!readOnly && finalKeyboardOptions.keyboardType in setOf(KeyboardType.Number, KeyboardType.Decimal, KeyboardType.Phone)) {
        val entry = rememberNumberEntryState()
        val open = rememberOpenNumberEntry(entry)
        RecordGroup {
            androidx.compose.foundation.layout.Row(
                modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(enabled = enabled, onClick = open),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
            ) {
                label?.invoke()
                if (value.isEmpty()) placeholder?.invoke()
                else FintrackBodyMediumText(visualTransformation.filter(AnnotatedString(value)).text.text.withLRM())
            }
        }
        NumberEntrySheet(entry, stringResource(fintrack.core.designsystem.generated.resources.Res.string.amount),
            value, onValueChange, fractional = finalKeyboardOptions.keyboardType == KeyboardType.Decimal,
            signed = isPrice, calculator = isPrice,
            groupDigits = isPrice,
            phonePrefix = finalKeyboardOptions.keyboardType == KeyboardType.Phone)
        return
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        minLines = minLine,
        maxLines = maxLine,
        visualTransformation = visualTransformation,
        modifier = modifier
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                onClick()
            },
        shape = shape,
        textStyle = textStyle.copy(color = textColor),
        label = label,
        enabled = enabled,
        singleLine = singleLine,
        readOnly = readOnly,
        isError = isError,
        keyboardOptions = finalKeyboardOptions,
        keyboardActions = keyboardActions,
        prefix = prefix,
        suffix = suffix,
        placeholder = placeholder,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            focusedBorderColor = focusedBorderColor,
            unfocusedBorderColor = unfocusedBorderColor,
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            disabledBorderColor = if (isError) errorColor else disabledBorderColor,
            disabledContainerColor = disabledContainerColor,
            cursorColor = cursorColor
        )
    )


}

/**
 * Shared colors for the clean, borderless form text fields used across the app (tags, category,
 * source, person, notes …). Keeps every text field visually identical: transparent container,
 * no indicator underline, green cursor. Text/placeholder colors are supplied via `textStyle`
 * and the `placeholder` slot at the call site.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun fintrackTextFieldColors(): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    errorContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent,
    cursorColor = com.kazemieh.designsystem.FintrackGreen
)

class NumberCommaTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val originalText = text.text
        val transformedText = originalText.toPersianPrice()
        val signLength = if (originalText.firstOrNull() in listOf('+', '-', '−')) 1 else 0
        val integerLength = originalText.substringBefore('.').length - signLength

        return TransformedText(
            text = AnnotatedString(transformedText),
            offsetMapping = object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int {
                    if (offset <= 0) return 0
                    if (offset >= originalText.length) return transformedText.length

                    val digitsBefore = (offset - signLength).coerceIn(0, integerLength)
                    if (digitsBefore == 0) return offset
                    val commasBefore = (integerLength - 1) / 3 - (integerLength - digitsBefore) / 3
                    return (offset + commasBefore).coerceAtMost(transformedText.length)
                }

                override fun transformedToOriginal(offset: Int): Int {
                    if (offset <= 0) return 0
                    if (offset >= transformedText.length) return originalText.length

                    var commasBefore = 0
                    for (i in 0 until offset) {
                        if (i < transformedText.length && transformedText[i] == ',') {
                            commasBefore++
                        }
                    }
                    return (offset - commasBefore).coerceIn(0, originalText.length)
                }
            }
        )
    }
}

class PersianNumberTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val transformedText = text.text.toPersianDigits()
        return TransformedText(
            text = AnnotatedString(transformedText),
            offsetMapping = OffsetMapping.Identity
        )
    }
}

class FourDigitGroupingTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val originalText = text.text
        val transformedText = originalText.chunked(4).joinToString("-").toPersianDigits()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                val dashes = (offset - 1) / 4
                return (offset + dashes).coerceAtMost(transformedText.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 0) return 0
                val dashes = offset / 5
                return (offset - dashes).coerceAtMost(originalText.length)
            }
        }

        return TransformedText(AnnotatedString(transformedText), offsetMapping)
    }
}

