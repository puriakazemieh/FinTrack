package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.common.separateWithCommas
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackHeadlineSmallText
import com.kazemieh.designsystem.component.calculator.CalculatorBottomSheet
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.currentFontFamily
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.a11y_delete_digit
import fintrack.core.designsystem.generated.resources.confirm
import fintrack.core.designsystem.generated.resources.label_calculator
import fintrack.core.designsystem.generated.resources.form_invalid_number
import fintrack.core.designsystem.generated.resources.number_clear
import fintrack.core.designsystem.generated.resources.number_digit_key
import fintrack.core.designsystem.generated.resources.number_toggle_sign
import org.jetbrains.compose.resources.stringResource

class NumberEntryState internal constructor(private val visible: MutableState<Boolean>) {
    val isOpen: Boolean get() = visible.value
    fun open() { visible.value = true }
    fun close() { visible.value = false }
}

@Composable
fun rememberNumberEntryState(): NumberEntryState {
    val visible = rememberSaveable { mutableStateOf(false) }
    return remember(visible) { NumberEntryState(visible) }
}

@Composable
fun rememberOpenNumberEntry(state: NumberEntryState): () -> Unit {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    return {
        focus.clearFocus(force = true)
        keyboard?.hide()
        state.open()
    }
}

private val numberRows = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "000", "0", null).chunked(3)

@Composable
fun NumberKeypad(
    modifier: Modifier = Modifier,
    fractional: Boolean = false,
    signed: Boolean = false,
    showClear: Boolean = false,
    phonePrefix: Boolean = false,
    isKeyEnabled: (String?) -> Boolean = { true },
    onKey: (String?) -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            numberRows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        NumberKey(key, Modifier.weight(1f), isKeyEnabled(key)) { onKey(key) }
                    }
                }
            }
            if (fractional || signed || showClear || phonePrefix) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (signed) NumberKey("-", Modifier.weight(1f), isKeyEnabled("-")) { onKey("-") }
                    if (phonePrefix) NumberKey("+", Modifier.weight(1f), isKeyEnabled("+")) { onKey("+") }
                    if (fractional) NumberKey(".", Modifier.weight(1f), isKeyEnabled(".")) { onKey(".") }
                    if (showClear) NumberKey("", Modifier.weight(1f), isKeyEnabled("")) { onKey("") }
                }
            }
        }
    }
}

@Composable
private fun NumberKey(key: String?, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val keyLabel = when {
        key == "-" -> stringResource(Res.string.number_toggle_sign)
        key != null && key.isNotEmpty() && key.all(Char::isDigit) ->
            stringResource(Res.string.number_digit_key, localizedDigits(key))
        else -> null
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(15.dp),
        color = LocalFintrackColors.current.cardSurface,
        modifier = modifier.heightIn(min = if (key in setOf("-", ".", "")) 44.dp else 52.dp)
            .then(if (keyLabel == null) Modifier else Modifier.semantics { contentDescription = keyLabel })
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (key) {
                null -> Icon(DesignIcons.Delete, stringResource(Res.string.a11y_delete_digit))
                "" -> FintrackHeadlineSmallText(stringResource(Res.string.number_clear), fontSize = 15.sp)
                "-" -> FintrackHeadlineSmallText("±")
                "." -> FintrackHeadlineSmallText(localizedDecimalPoint())
                else -> FintrackHeadlineSmallText(localizedDigits(key))
            }
        }
    }
}

@Composable
private fun localizedDecimalPoint() = if (localizedDigits("0") == "0") "." else "٫"

@Composable
fun NumericReadout(value: String, modifier: Modifier = Modifier, textSize: Int = 37) {
    BasicText(
        text = localizedDigits(value.ifEmpty { "0" }).replace(".", localizedDecimalPoint()),
        modifier = modifier,
        style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = currentFontFamily(),
            color = LocalFintrackColors.current.accentDeep,
            textAlign = TextAlign.Center,
            textDirection = TextDirection.Ltr,
            fontSize = textSize.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = (textSize + 8).sp
        ),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = textSize.sp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NumberEntrySheet(
    state: NumberEntryState,
    label: String,
    value: String,
    onChange: (String) -> Unit,
    fractional: Boolean = false,
    signed: Boolean = false,
    maxLength: Int = 19,
    calculator: Boolean = true,
    maskReadout: Boolean = false,
    startWithCalculator: Boolean = false,
    groupDigits: Boolean = true,
    phonePrefix: Boolean = false,
    fourDigitGroupPrefix: String? = null,
    acceptInput: (String) -> Boolean = { true }
) {
    if (!state.isOpen) return
    val initial = value.map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
    var draft by if (maskReadout) remember { mutableStateOf(initial) }
        else rememberSaveable { mutableStateOf(initial) }
    var calculating by rememberSaveable { mutableStateOf(startWithCalculator) }
    var calculatorError by rememberSaveable { mutableStateOf(false) }
    fun close() = state.close()
    val plain = !calculator && !groupDigits
    val validNumber = if (plain && !fractional && !signed) {
        val digits = if (phonePrefix) draft.removePrefix("+") else draft
        draft.isEmpty() || (digits.isNotEmpty() && digits.all { it in '0'..'9' })
    } else draft.isEmpty() || draft.toDoubleOrNull()?.isFinite() == true
    val valid = validNumber && acceptInput(draft)
    fun confirm() {
        onChange(draft.removeSuffix("."))
        close()
    }
    fun canEnter(key: String?) = draft.withNumberKey(key, maxLength) != draft
    fun enter(key: String?) {
        calculatorError = false
        draft = draft.withNumberKey(key, maxLength)
    }
    val preview = when {
        maskReadout -> "•".repeat(draft.length)
        fourDigitGroupPrefix != null -> draft.groupDigitsByFour(fourDigitGroupPrefix)
        signed && groupDigits -> draft.separateWithCommas().showPositiveSign()
        groupDigits -> draft.separateWithCommas()
        else -> draft
    }
    if (!startWithCalculator && plain) {
        SheetFrame(
            title = label,
            onDismiss = ::close,
            primaryButtonText = stringResource(Res.string.confirm),
            primaryEnabled = valid,
            onPrimaryClick = ::confirm,
            closeAtEnd = true
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NumericReadout(preview, Modifier.fillMaxWidth().padding(vertical = 8.dp))
                NumberKeypad(
                    fractional = fractional,
                    signed = signed,
                    showClear = true,
                    phonePrefix = phonePrefix,
                    isKeyEnabled = ::canEnter,
                    onKey = ::enter
                )
            }
        }
    } else if (!startWithCalculator) {
        AmountKeypadSheet(
            onDismiss = ::close,
            onDone = ::confirm,
            onKey = ::enter,
            isKeyEnabled = ::canEnter,
            doneEnabled = valid,
            fractional = fractional,
            signed = signed
        ) {
            ScreenHeader(title = label, onClose = ::close, titleMaxLines = 2) {
                if (calculator) IconButton(onClick = { calculating = true }) {
                    Icon(DesignIcons.Calculator, stringResource(Res.string.label_calculator))
                }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                NumericReadout(preview, Modifier.fillMaxWidth().padding(horizontal = 48.dp, vertical = 8.dp))
                IconButton(
                    onClick = { enter("") },
                    enabled = canEnter(""),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(DesignIcons.RotateCcw, stringResource(Res.string.number_clear))
                }
            }
            if (calculatorError) com.kazemieh.designsystem.component.FintrackInlineFeedback(
                stringResource(Res.string.form_invalid_number, label), isError = true
            )
        }
    }
    if (calculating) {
        CalculatorBottomSheet(
            initialAmount = draft.ifEmpty { "0" },
            onConfirm = { result ->
                val normalized = result.map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
                val next = if (!fractional) normalized.removeSuffix(".0") else normalized
                val unsigned = next.removePrefix("-")
                if ((signed || !next.startsWith('-')) && next.length <= maxLength &&
                    unsigned.count { it == '.' } <= 1 &&
                    unsigned.all { it in '0'..'9' || fractional && it == '.' } &&
                    next.toDoubleOrNull()?.isFinite() == true
                ) {
                    if (startWithCalculator) {
                        onChange(next)
                        close()
                    } else {
                        draft = next
                    }
                    calculatorError = false
                } else {
                    calculatorError = true
                }
                if (!startWithCalculator || !calculatorError) calculating = false
            },
            onDismiss = { if (startWithCalculator) close() else calculating = false }
        )
    }
}

internal fun String.withNumberKey(key: String?, maxLength: Int): String {
    val candidate = when (key) {
        null -> dropLast(1)
        "" -> ""
        "-" -> if (startsWith('-')) drop(1) else "-$this"
        "+" -> if (startsWith('+')) drop(1) else "+$this"
        "." -> if ('.' in this) this else if (isEmpty() || this == "-") "${this}0." else "$this."
        else -> this + key
    }
    return candidate.takeIf { it.length <= maxLength } ?: this
}

internal fun String.showPositiveSign(): String =
    if (firstOrNull()?.isDigit() == true && any { (it.digitToIntOrNull() ?: 0) > 0 }) "+$this" else this

fun String.groupDigitsByFour(prefix: String = ""): String =
    if (isEmpty()) "" else (prefix + this).chunked(4).joinToString(" ")
