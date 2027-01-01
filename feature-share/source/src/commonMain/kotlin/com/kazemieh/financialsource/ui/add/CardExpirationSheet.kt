package com.kazemieh.financialsource.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.Tabs
import com.kazemieh.designsystem.jalaliMonthNameResource
import com.kazemieh.common.persiandatetime.extensions.nowInTehran
import kotlin.time.Clock
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

internal enum class ExpirationPart { MONTH, YEAR }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CardExpirationSheet(
    initialMonth: String?,
    initialYear: String?,
    initialPart: ExpirationPart,
    onDismiss: () -> Unit,
    onSelect: (month: String?, year: String?) -> Unit
) {
    val colors = LocalFintrackColors.current
    var month by rememberSaveable(initialMonth) { mutableStateOf(expirationNumber(initialMonth)?.takeIf { it in 1..12 }) }
    var year by rememberSaveable(initialYear) { mutableStateOf(expirationNumber(initialYear)?.takeIf { it in 0..99 }) }
    var part by rememberSaveable(initialPart) { mutableIntStateOf(initialPart.ordinal) }
    val selectingMonth = part == ExpirationPart.MONTH.ordinal
    val yearStart = ((year ?: (Clock.System.nowInTehran.year % 100)) / 4 - 1).coerceAtLeast(0) * 4
    val yearGrid = rememberLazyGridState(initialFirstVisibleItemIndex = yearStart)

    SheetFrame(
        title = stringResource(Res.string.card_expiration_title),
        onDismiss = onDismiss,
        closeAtEnd = true,
        primaryButtonText = stringResource(Res.string.confirm),
        primaryEnabled = month != null && year != null,
        onPrimaryClick = {
            val selectedMonth = month
            val selectedYear = year
            if (selectedMonth != null && selectedYear != null) {
                onSelect(formatExpiryNumber(selectedMonth), formatExpiryNumber(selectedYear))
                onDismiss()
            }
        },
        secondaryButtonText = if (initialMonth.isNullOrEmpty() && initialYear.isNullOrEmpty()) null
            else stringResource(Res.string.action_clear),
        onSecondaryClick = { onSelect(null, null); onDismiss() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val shownMonth = month?.let { stringResource(jalaliMonthNameResource(it)) } ?: "—"
            val shownYear = year?.let { localizedDigits(formatExpiryNumber(it)) } ?: "—"
            FintrackBodyMediumText(
                stringResource(Res.string.card_expiration_preview, shownMonth, shownYear),
                Modifier.fillMaxWidth(),
                color = colors.text,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Tabs(
                listOf(stringResource(Res.string.label_exp_month), stringResource(Res.string.label_exp_year)),
                active = part,
                onChange = { part = it }
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (selectingMonth) 3 else 4),
                modifier = Modifier.fillMaxWidth().heightIn(max = 232.dp),
                state = if (selectingMonth) rememberLazyGridState() else yearGrid,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(if (selectingMonth) 12 else 100) { index ->
                    val number = if (selectingMonth) index + 1 else index
                    val selected = number == if (selectingMonth) month else year
                    val shape = RoundedCornerShape(14.dp)
                    Surface(
                        modifier = Modifier.clip(shape)
                            .selectable(selected, role = Role.RadioButton) {
                                if (selectingMonth) {
                                    month = number
                                    if (year == null) part = ExpirationPart.YEAR.ordinal
                                } else {
                                    year = number
                                    if (month == null) part = ExpirationPart.MONTH.ordinal
                                }
                            },
                        color = if (selected) colors.action else colors.cardSurface,
                        shape = shape
                    ) {
                        Box(Modifier.heightIn(min = 46.dp).padding(4.dp), contentAlignment = Alignment.Center) {
                            FintrackBodyMediumText(
                                if (selectingMonth) stringResource(jalaliMonthNameResource(number))
                                else localizedDigits(formatExpiryNumber(number)),
                                color = if (selected) colors.onAction else colors.text,
                                textAlign = TextAlign.Center,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun expirationNumber(value: String?): Int? = value?.trim()?.map { it.digitToIntOrNull()?.digitToChar() ?: it }
    ?.joinToString("")?.toIntOrNull()

private fun formatExpiryNumber(value: Int): String = value.toString().padStart(2, '0')
