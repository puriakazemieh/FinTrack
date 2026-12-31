package com.kazemieh.utilities.ui.planning

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.*
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun amountText(value: Long): String =
    if (LocalHideBalance.current) "••••••"
    else localizedDigits(MoneyFormatter.format(value, includeSymbol = false))

@Composable
internal fun planDate(millis: Long) = localizedDigits(formatCalendarDate(millis, LocalCalendarSystem.current))

@Composable
internal fun PlanPage(title: String, back: () -> Unit, action: String? = null, submit: () -> Unit = {},
                      trailing: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        PlatformBackHandler(onBack = back)
        FintrackScreen(title = title, onBack = back, trailingContent = trailing) {
            Column(Modifier.fillMaxSize().imePadding().padding(horizontal = LocalSpacing.current.pageInset)) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
                if (action != null) FintrackButton(text = action, onClick = submit, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 54.dp))
            }
        }
    }
}

@Composable
internal fun PlanCard(tone: CardTone = CardTone.Default, content: @Composable ColumnScope.() -> Unit) {
    FintrackCard(Modifier.fillMaxWidth(), tone, padding = 12.dp) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
}

@Composable
internal fun PlanRow(title: String, value: String = "", sub: String? = null, click: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = if (sub == null) 48.dp else 60.dp)
        .then(if (click != null) Modifier.clickable(onClick = click) else Modifier).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            FintrackTitleMediumText(title)
            if (sub != null) FintrackBodyMediumText(sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BoxWithConstraints {
            FintrackBodyMediumText(value, modifier = Modifier.widthIn(max = maxWidth * .55f),
                color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun PlanField(label: String, text: String, number: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(text, { next ->
        if (!number) change(next.take(100))
        else if (next.length <= 19 && next.all { it.isDigit() }) change(next.map { it.digitToInt() }.joinToString(""))
    }, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text))
}

@Composable
internal fun <T> PlanChoice(label: String, options: List<T>, value: T, name: @Composable (T) -> String, select: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        PlanRow(label, name(value), click = { expanded = true })
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            options.forEach { item ->
                DropdownMenuItem(text = { Text(name(item)) }, onClick = { expanded = false; select(item) })
            }
        }
    }
}

@Composable
internal fun PlanHint(text: String = stringResource(Res.string.plan_empty)) {
    PlanCard(CardTone.Strong) { FintrackBodyMediumText(text) }
}
