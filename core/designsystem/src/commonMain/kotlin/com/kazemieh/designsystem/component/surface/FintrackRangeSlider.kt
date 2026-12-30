package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.toSignedPersianPrice
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.unit_toman_short
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FintrackRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    title: String? = null
) {
    val surfaceColors = LocalFintrackColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (title != null) {
            FintrackLabelSmallText(
                text = title,
                color = surfaceColors.text2,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FintrackTitleSmallText(
                text = value.start.toLong().toSignedPersianPrice() + " " + com.kazemieh.designsystem.LocalCurrency.current.symbol,
                color = surfaceColors.accent,
                fontWeight = FontWeight.Bold
            )
            FintrackTitleSmallText(
                text = value.endInclusive.toLong().toSignedPersianPrice() + " " + com.kazemieh.designsystem.LocalCurrency.current.symbol,
                color = surfaceColors.accent,
                fontWeight = FontWeight.Bold
            )
        }

        RangeSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.fillMaxWidth(),
            startThumb = { RangeHandle() },
            endThumb = { RangeHandle() },
            track = { slider ->
                val span = valueRange.endInclusive - valueRange.start
                fun fraction(amount: Float) = if (span > 0f) {
                    ((amount - valueRange.start) / span).coerceIn(0f, 1f)
                } else 0f
                val start = fraction(slider.activeRangeStart)
                val end = fraction(slider.activeRangeEnd)
                Box(Modifier.fillMaxWidth().height(6.dp).background(surfaceColors.divider, CircleShape)) {
                    if (end > start) {
                        Box(Modifier.fillMaxWidth(end).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                            Box(Modifier.fillMaxWidth((end - start) / end).fillMaxHeight()
                                .background(surfaceColors.accent, CircleShape))
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun RangeHandle() {
    val colors = LocalFintrackColors.current
    Box(Modifier.size(21.dp).background(colors.onAction, CircleShape)
        .border(3.dp, colors.accent, CircleShape))
}
