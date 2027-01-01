package com.kazemieh.designsystem.component.surface

import com.kazemieh.common.DateFilterHelper
import com.kazemieh.designsystem.jalaliMonthNameResource
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import androidx.compose.runtime.Composable
import com.kazemieh.common.DateFilterType
import com.kazemieh.common.DateRangeLabel
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.custom_range
import fintrack.core.designsystem.generated.resources.label_this_year
import fintrack.core.designsystem.generated.resources.last_week
import fintrack.core.designsystem.generated.resources.last_year
import fintrack.core.designsystem.generated.resources.next_week
import fintrack.core.designsystem.generated.resources.next_year
import fintrack.core.designsystem.generated.resources.this_week
import fintrack.core.designsystem.generated.resources.today
import fintrack.core.designsystem.generated.resources.tomorrow
import fintrack.core.designsystem.generated.resources.yesterday
import org.jetbrains.compose.resources.stringResource

/**
 * Resolves a [DateRangeLabel] to a user-facing string. Covers EVERY [DateFilterType] so that
 * navigating to an adjacent period (e.g. tapping "previous" from "این هفته") shows the correct
 * label ("هفته قبل") instead of falling back to "همه".
 */
@Composable
fun dateRangeLabelText(label: DateRangeLabel?, rangeStart: Long? = null): String = when (label) {
    is DateRangeLabel.Text -> label.value
    is DateRangeLabel.Filter -> datePeriodLabelText(label.type, rangeStart)
    null -> ""
}

@Composable
fun datePeriodLabelText(type: DateFilterType, rangeStart: Long? = null): String = when (type) {
    DateFilterType.TODAY -> stringResource(Res.string.today)
    DateFilterType.YESTERDAY -> stringResource(Res.string.yesterday)
    DateFilterType.TOMORROW -> stringResource(Res.string.tomorrow)
    DateFilterType.THIS_WEEK -> stringResource(Res.string.this_week)
    DateFilterType.LAST_WEEK -> stringResource(Res.string.last_week)
    DateFilterType.NEXT_WEEK -> stringResource(Res.string.next_week)
    DateFilterType.THIS_MONTH, DateFilterType.LAST_MONTH, DateFilterType.NEXT_MONTH ->
        stringResource(monthFilterNameResource(type, rangeStart))
    DateFilterType.THIS_YEAR -> stringResource(Res.string.label_this_year)
    DateFilterType.LAST_YEAR -> stringResource(Res.string.last_year)
    DateFilterType.NEXT_YEAR -> stringResource(Res.string.next_year)
    DateFilterType.CUSTOM_RANGE -> stringResource(Res.string.custom_range)
}

/** Monthly filter ranges use Jalali month boundaries. Label the range they actually query. */
fun monthFilterNameResource(
    type: DateFilterType,
    rangeStart: Long? = null,
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): StringResource {
    val start = rangeStart ?: checkNotNull(DateFilterHelper.getRange(type, timeZone = timeZone)).start
    return jalaliMonthNameResource(DateFilterHelper.persianDateFromMillis(start, timeZone).month)
}
