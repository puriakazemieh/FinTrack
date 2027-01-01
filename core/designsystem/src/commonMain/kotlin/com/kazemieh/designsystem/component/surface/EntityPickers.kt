package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_most_used
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

data class FrequentChipItem<T>(
    val value: T,
    val label: String,
    val color: Color,
    val isSelected: Boolean = false
)

/**
 * Shared single-entity picker field with an optional row of compact frequent-item chips beneath it.
 * Visual reference: AddTransactionBottomSheet Category / Source pickers.
 */
@Composable
fun <T> EntityPickerField(
    label: String,
    valueText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    enabled: Boolean = true,
    error: Boolean = false,
    hint: String? = null,
    selectedIconRes: DrawableResource? = null,
    selectedIconVector: ImageVector? = null,
    selectedIconTint: Color = LocalFintrackColors.current.text,
    frequentItems: List<FrequentChipItem<T>> = emptyList(),
    onFrequentItemClick: ((T) -> Unit)? = null
) {
    val surfaceColors = LocalFintrackColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Field(
            label = label,
            required = required,
            hint = hint,
            error = error,
            enabled = enabled,
            onClick = onClick
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FintrackBodyMediumText(
                    text = valueText,
                    fontWeight = FontWeight.SemiBold,
                    color = surfaceColors.text
                )
                when {
                    selectedIconRes != null -> Icon(
                        painter = painterResource(selectedIconRes),
                        contentDescription = null,
                        tint = selectedIconTint,
                        modifier = Modifier.size(20.dp)
                    )
                    selectedIconVector != null -> Icon(
                        imageVector = selectedIconVector,
                        contentDescription = null,
                        tint = selectedIconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (frequentItems.isNotEmpty() && onFrequentItemClick != null) {
            FrequentChipsRow(
                items = frequentItems,
                enabled = enabled,
                onItemClick = onFrequentItemClick
            )
        }
    }
}

/**
 * Shared compact "Most used" chip row with per-item semantic color and readable contrast in all themes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> FrequentChipsRow(
    items: List<FrequentChipItem<T>>,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String = stringResource(Res.string.label_most_used)
) {
    if (items.isEmpty()) return
    val surfaceColors = LocalFintrackColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FintrackLabelSmallText(
            text = label,
            fontSize = 10.sp,
            color = surfaceColors.text2
        )
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                Chip(
                    color = item.color,
                    active = item.isSelected,
                    enabled = enabled,
                    onClick = { onItemClick(item.value) }
                ) {
                    FintrackLabelSmallText(
                        text = item.label,
                        color = surfaceColors.text,
                        fontWeight = if (item.isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

/**
 * Shared multi-entity selector section (Tags / Persons) wrapping SectionContainer + FrequentChipsRow.
 */
@Composable
fun <T> MultiEntitySelectorSection(
    title: String,
    addLabel: String,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    sub: String? = null,
    enabled: Boolean = true,
    frequentItems: List<FrequentChipItem<T>> = emptyList(),
    onFrequentItemClick: ((T) -> Unit)? = null,
    selectedContent: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SectionContainer(
            title = title,
            sub = sub,
            onAddClick = onAddClick,
            addLabel = addLabel
        ) {
            selectedContent()
        }

        if (frequentItems.isNotEmpty() && onFrequentItemClick != null) {
            FrequentChipsRow(
                items = frequentItems,
                enabled = enabled,
                onItemClick = onFrequentItemClick
            )
        }
    }
}


@Composable
fun <T> RecordQuickChoices(
    items: List<T>,
    name: (T) -> String,
    selected: (T) -> Boolean = { false },
    enabled: Boolean = true,
    onSelect: (T) -> Unit
) {
    val color = LocalFintrackColors.current.accent
    FrequentChipsRow(
        items.take(3).map { FrequentChipItem(it, name(it), color, selected(it)) },
        enabled = enabled,
        onItemClick = onSelect
    )
}
