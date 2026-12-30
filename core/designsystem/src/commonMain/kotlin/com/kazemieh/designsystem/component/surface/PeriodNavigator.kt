package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kazemieh.common.DateFilterType
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_budget_period
import fintrack.core.designsystem.generated.resources.label_next_period
import fintrack.core.designsystem.generated.resources.label_previous_period
import fintrack.core.designsystem.generated.resources.label_range
import fintrack.core.designsystem.generated.resources.label_this_year
import fintrack.core.designsystem.generated.resources.this_month
import fintrack.core.designsystem.generated.resources.this_week
import fintrack.core.designsystem.generated.resources.today
import org.jetbrains.compose.resources.stringResource

/**
 * Compact header pill chip that toggles visibility of a CollapsiblePeriodNavigator.
 */
@Composable
fun PeriodToggleChip(
    label: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val a11yLabel = stringResource(Res.string.label_budget_period) + ": " + label
    Box(
        modifier.heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle)
            .semantics { contentDescription = a11yLabel },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                .heightIn(min = 40.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(DesignIcons.CalendarDays, null, Modifier.size(18.dp), tint = accent)
            FintrackLabelMediumText(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Icon(
                imageVector = if (expanded) DesignIcons.ChevronUp else DesignIcons.ChevronDown,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun CollapsiblePeriodNavigator(
    visible: Boolean,
    currentPeriod: DateFilterType,
    periodLabel: String,
    periodSubLabel: String,
    onPeriodSelected: (DateFilterType) -> Unit,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    showTypes: Boolean = true,
    excludeCustomRange: Boolean = false
) {
    AnimatedVisibility(visible = visible) {
        PeriodNavigator(
            currentPeriod = currentPeriod,
            periodLabel = periodLabel,
            periodSubLabel = periodSubLabel,
            onPeriodSelected = onPeriodSelected,
            onPrevClick = onPrevClick,
            onNextClick = onNextClick,
            modifier = modifier,
            showTypes = showTypes,
            excludeCustomRange = excludeCustomRange
        )
    }
}

@Composable
fun PeriodNavigator(
    currentPeriod: DateFilterType,
    periodLabel: String,
    periodSubLabel: String,
    onPeriodSelected: (DateFilterType) -> Unit,
    onPrevClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    showTypes: Boolean = true,
    excludeCustomRange: Boolean = false
) {
    val activeAccent = MaterialTheme.colorScheme.primary
    val periods = listOfNotNull(
        DateFilterType.TODAY to stringResource(Res.string.today),
        DateFilterType.THIS_WEEK to stringResource(Res.string.this_week),
        DateFilterType.THIS_MONTH to stringResource(Res.string.this_month),
        DateFilterType.THIS_YEAR to stringResource(Res.string.label_this_year),
        if (excludeCustomRange) null else DateFilterType.CUSTOM_RANGE to stringResource(Res.string.label_range)
    )

    Column(modifier = modifier.fillMaxWidth()) {
        FintrackCard(
            modifier = Modifier.fillMaxWidth(),
            padding = 8.dp,
            tone = CardTone.Default
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevClick) {
                    Icon(
                        imageVector = DesignIcons.ArrowLeft,
                        contentDescription = stringResource(Res.string.label_previous_period),
                        tint = LocalFintrackColors.current.text2,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FintrackBodyLargeText(
                        text = periodLabel,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (periodSubLabel.isNotEmpty()) {
                        FintrackLabelSmallText(
                            text = periodSubLabel,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                IconButton(onClick = onNextClick) {
                    Icon(
                        imageVector = DesignIcons.ArrowRight,
                        contentDescription = stringResource(Res.string.label_next_period),
                        tint = LocalFintrackColors.current.text2,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (showTypes) {
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(periods) { (type, label) ->
                    val active = currentPeriod == type
                    Chip(
                        active = active,
                        color = activeAccent,
                        onClick = { onPeriodSelected(type) }
                    ) {
                        FintrackLabelMediumText(
                            text = label,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) activeAccent else LocalFintrackColors.current.text2
                        )
                    }
                }
            }
        }
    }
}
