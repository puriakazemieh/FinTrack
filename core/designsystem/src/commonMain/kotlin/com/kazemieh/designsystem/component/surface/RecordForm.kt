package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.ContentText
import com.kazemieh.designsystem.component.withContentAlignment
import fintrack.core.designsystem.generated.resources.label_required_marker

import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.NumberCommaTransformation
import com.kazemieh.designsystem.picker.PickableIcon
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_calculator
import fintrack.core.designsystem.generated.resources.label_zero
import fintrack.core.designsystem.generated.resources.record_appearance
import fintrack.core.designsystem.generated.resources.record_confirm
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun RecordHero(icon: PickableIcon?, onClick: () -> Unit, swatch: Color? = null,
    fallback: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    val colors = LocalFintrackColors.current
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(74.dp).background(colors.balanceSurface, RoundedCornerShape(30.dp)), contentAlignment = Alignment.Center) {
            if (icon != null) Icon(painterResource(icon.resource), null, Modifier.size(32.dp),
                tint = if (icon.isTintable) colors.highlight else Color.Unspecified)
            else if (fallback != null) Icon(fallback, null, Modifier.size(32.dp), tint = colors.highlight)
            if (swatch != null) Box(Modifier.align(Alignment.BottomEnd).size(18.dp)
                .background(swatch, RoundedCornerShape(9.dp)))
        }
        Text(stringResource(Res.string.record_appearance), fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold, color = colors.accent)
    }
}

@Composable
fun RecordGroup(inset: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    RecordGroup(first = true, last = true, inset = inset, content = content)
}

@Composable
internal fun RecordGroup(
    first: Boolean,
    last: Boolean,
    inset: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val top = if (first) 22.dp else 0.dp
    val bottom = if (last) 22.dp else 0.dp
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(LocalFintrackColors.current.cardSurface)
            .padding(
                start = if (inset) 16.dp else 0.dp,
                end = if (inset) 16.dp else 0.dp,
                top = if (first) 6.dp else 0.dp,
                bottom = if (last) 6.dp else 0.dp
            ),
        content = content
    )
}

@Composable
fun RecordRow(label: String, onClick: (() -> Unit)? = null, showArrow: Boolean = true, required: Boolean = false, content: @Composable () -> Unit) {
    val colors = LocalFintrackColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label + if (required) stringResource(Res.string.label_required_marker) else "", Modifier.widthIn(max = 106.dp), fontSize = 14.sp, color = colors.text2)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { content() }
        if (onClick != null && showArrow) Icon(DesignIcons.ChevronRight, null,
            Modifier.size(17.dp), tint = colors.text2)
    }
}

@Composable
fun RecordSelectionRow(
    label: String,
    value: String,
    error: Boolean = false,
    required: Boolean = false,
    onClick: (() -> Unit)?
) {
    RecordRow(label, onClick, required = required) {
        Text(
            value,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (error) MaterialTheme.colorScheme.error else LocalFintrackColors.current.text,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RecordDescription(label: String, value: String) {
    RecordRow(label) {
        ContentText(value, Modifier.fillMaxWidth(), color = LocalFintrackColors.current.text)
    }
}

@Composable
fun RecordInput(
    label: String,
    value: String,
    placeholder: String = "",
    keyboard: KeyboardType = KeyboardType.Text,
    transformation: VisualTransformation = VisualTransformation.None,
    multiline: Boolean = false,
    maskCard: Boolean = false,
    focus: FocusRequester = remember { FocusRequester() },
    showKeyboardOnRowTap: Boolean = false,
    required: Boolean = false,
    numberEntryState: NumberEntryState? = null,
    numberMaxLength: Int = 19,
    allowNegative: Boolean = false,
    numberPrefix: String = "",
    fourDigitGroupPrefix: String? = null,
    allowNumberCalculator: Boolean = false,
    showNumberCalculator: Boolean = true,
    onChange: (String) -> Unit
) {
    if (keyboard == KeyboardType.Number || keyboard == KeyboardType.Decimal || keyboard == KeyboardType.Phone) {
        val entry = numberEntryState ?: rememberNumberEntryState()
        val open = rememberOpenNumberEntry(entry)
        val prefix = numberPrefix
        val sensitive = transformation is androidx.compose.ui.text.input.PasswordVisualTransformation
        val calculatorAllowed = allowNumberCalculator && !maskCard && !sensitive &&
            keyboard != KeyboardType.Phone && prefix.isEmpty()
        val calcEntry = rememberNumberEntryState()
        val openCalc = rememberOpenNumberEntry(calcEntry)
        val display = when {
            value.isEmpty() -> placeholder
            maskCard && value.length > 4 -> "•••• ${value.takeLast(4)}"
            fourDigitGroupPrefix != null -> value.removePrefix(prefix).groupDigitsByFour(fourDigitGroupPrefix)
            keyboard == KeyboardType.Phone && value.length > 8 ->
                "${value.take(4)} ${"•".repeat(value.length - 8)} ${value.takeLast(4)}"
            else -> transformation.filter(androidx.compose.ui.text.AnnotatedString(value)).text.text
        }
        fun update(entered: String) = onChange(if (entered.isEmpty()) "" else prefix + entered)
        RecordRow(label, onClick = open, required = required) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (calculatorAllowed && showNumberCalculator) {
                    IconButton(onClick = openCalc) {
                        Icon(DesignIcons.Calculator, stringResource(Res.string.label_calculator),
                            tint = LocalFintrackColors.current.accent)
                    }
                }
                val text = if (allowNegative && value.isNotEmpty()) display.showPositiveSign() else display
                val localized = com.kazemieh.designsystem.component.localizedDigits(text)
                val displayText = buildAnnotatedString {
                    withStyle(ParagraphStyle(textDirection = TextDirection.Ltr)) {
                        append(localized)
                    }
                }
                FintrackBodyMediumText(displayText, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        val fractional = keyboard == KeyboardType.Decimal
        NumberEntrySheet(entry, label, value.removePrefix(prefix), ::update,
            fractional = fractional,
            signed = allowNegative,
            maxLength = numberMaxLength,
            calculator = calculatorAllowed,
            maskReadout = sensitive,
            groupDigits = calculatorAllowed,
            phonePrefix = keyboard == KeyboardType.Phone,
            fourDigitGroupPrefix = fourDigitGroupPrefix)
        if (calculatorAllowed && showNumberCalculator) {
            NumberEntrySheet(calcEntry, label, value.removePrefix(prefix), ::update,
                fractional = fractional, signed = allowNegative, maxLength = numberMaxLength,
                startWithCalculator = true)
        }
        return
    }
    var focused by remember { mutableStateOf(false) }
    val colors = LocalFintrackColors.current
    var editing by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val current = if (editing.text == value) editing else TextFieldValue(value, TextRange(value.length))
    val phone = if (keyboard == KeyboardType.Phone && !focused && value.length > 8) {
        com.kazemieh.designsystem.component.localizedDigits(
            value.take(4) + "•".repeat(value.length - 8) + value.takeLast(4)
        )
    } else null
    val keyboardController = LocalSoftwareKeyboardController.current
    val textStyle = MaterialTheme.typography.bodyMedium.copy(
        color = colors.text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    )
    val fieldStyle = if (multiline) textStyle.withContentAlignment() else textStyle.copy(
        textAlign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Left else TextAlign.Right,
        textDirection = TextDirection.Content
    )
    RecordRow(label, required = required, onClick = {
        focus.requestFocus()
        if (showKeyboardOnRowTap) keyboardController?.show()
    }) {
        BasicTextField(
            value = current, onValueChange = { editing = it; onChange(it.text) },
            modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label },
            singleLine = !multiline, maxLines = if (multiline) 5 else 1,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            visualTransformation = if (phone != null) VisualTransformation {
                TransformedText(androidx.compose.ui.text.AnnotatedString(phone), OffsetMapping.Identity)
            } else if (maskCard && !focused && value.length > 4) VisualTransformation { text ->
                val masked = "•••• " + text.text.takeLast(4)
                TransformedText(androidx.compose.ui.text.AnnotatedString(masked), object : OffsetMapping {
                    override fun originalToTransformed(offset: Int) = if (offset == 0) 0 else masked.length
                    override fun transformedToOriginal(offset: Int) = if (offset == 0) 0 else text.length
                })
            } else transformation,
            cursorBrush = SolidColor(colors.accent),
            textStyle = fieldStyle,
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterEnd) {
                    if (multiline) {
                        Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) {
                            if (value.isEmpty()) {
                                ContentText(placeholder, color = colors.text2,
                                    style = fieldStyle.copy(fontSize = 13.sp), maxLines = 1)
                            }
                            field()
                        }
                    } else {
                        if (value.isEmpty()) Text(placeholder, color = colors.text2, fontSize = 13.sp, maxLines = 1)
                        field()
                    }
                }
            }
        )
    }
}

@Composable
fun PickerActions(addLabel: String, onAdd: () -> Unit, enabled: Boolean, onConfirm: () -> Unit) {
    val palette = LocalFintrackColors.current
    Column(Modifier.fillMaxWidth().padding(horizontal = com.kazemieh.designsystem.LocalSpacing.current.pageInset,
        vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onAdd, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accentSoft, contentColor = palette.accentDeep)
        ) { Text(addLabel, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        Button(
            onClick = onConfirm, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = palette.action, contentColor = palette.onAction)
        ) { Text(stringResource(Res.string.record_confirm), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
fun RecordAmount(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    onCalculator: () -> Unit,
    fractional: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            RecordInput(
                label = label,
                value = value,
                placeholder = stringResource(Res.string.label_zero),
                keyboard = if (fractional) KeyboardType.Decimal else KeyboardType.Number,
                transformation = if (fractional) VisualTransformation.None else NumberCommaTransformation(),
                numberMaxLength = 12,
                allowNumberCalculator = true,
                showNumberCalculator = false,
                onChange = { text ->
                    if (text.length <= 12 && text.all { it.isDigit() || (fractional && it == '.') } &&
                        text.count { it == '.' } <= 1) onChange(text)
                }
            )
        }
        IconButton(onClick = onCalculator) {
            Icon(DesignIcons.Calculator, stringResource(Res.string.label_calculator), tint = LocalFintrackColors.current.accent)
        }
    }
}

@Composable
fun <T> RecordChoice(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var choosing by remember { mutableStateOf(false) }
    val colors = LocalFintrackColors.current
    Column(modifier) {
        RecordRow(label, onClick = { choosing = !choosing }) {
            Text(options.firstOrNull { it.first == selected }?.second.orEmpty(),
                color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        if (choosing) {
            FormTypeSelector(options, selected) {
                onSelect(it)
                choosing = false
            }
        }
    }
}

@Composable
fun RecordSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalFintrackColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), fontSize = 14.sp, color = colors.text2)
        Switch(on = checked, onToggle = onChange, interactive = false)
    }
}
