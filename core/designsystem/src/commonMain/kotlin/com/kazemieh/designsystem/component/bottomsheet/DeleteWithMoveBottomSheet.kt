package com.kazemieh.designsystem.component.bottomsheet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.move
import fintrack.core.designsystem.generated.resources.required_star
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteWithMoveBottomSheetContent(
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    title: String? = null,
    itemName: String? = null,
    itemType: String? = null,
    deleteAllText: String,
    moveToAnotherText: String,
    targetPlaceholderText: String,
    targetValue: String?,
    isDeleteAll: Boolean,
    isTargetError: Boolean,
    onSelectDeleteAll: () -> Unit,
    onSelectMove: () -> Unit,
    onPickTarget: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmButtonText: String,
    dismissButtonText: String,
    isLoading: Boolean = false,
    targetShortcuts: (@Composable () -> Unit)? = null,
) {
    val surfaceColors = LocalFintrackColors.current
    val space = LocalSpacing.current
    DeleteBottomSheet(
        title = title, itemName = itemName, itemType = itemType,
        sheetState = sheetState, confirmButtonText = confirmButtonText,
        dismissButtonText = dismissButtonText, dismissClicked = onDismiss,
        confirmClicked = onConfirm, confirmEnabled = isDeleteAll || !targetValue.isNullOrBlank(),
        isLoading = isLoading
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Spacer(Modifier.height(space.medium))

            FintrackCard(
                onClick = onSelectDeleteAll,
                enabled = !isLoading,
                padding = 8.dp,
                tone = if (isDeleteAll) CardTone.Strong else CardTone.Default,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RadioButton(
                        selected = isDeleteAll,
                        onClick = onSelectDeleteAll,
                        enabled = !isLoading
                    )
                    Spacer(Modifier.width(space.small))
                    FintrackBodyMediumText(
                        text = deleteAllText,
                        fontWeight = if (isDeleteAll) FontWeight.Bold else FontWeight.Medium,
                        color = surfaceColors.text
                    )
                }
            }

            Spacer(Modifier.height(space.mediumSmall))

            FintrackCard(
                onClick = onSelectMove,
                enabled = !isLoading,
                padding = 8.dp,
                tone = if (!isDeleteAll) CardTone.Strong else CardTone.Default,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RadioButton(
                        selected = !isDeleteAll,
                        onClick = onSelectMove,
                        enabled = !isLoading
                    )
                    Spacer(Modifier.width(space.small))
                    FintrackBodyMediumText(
                        text = moveToAnotherText,
                        fontWeight = if (!isDeleteAll) FontWeight.Bold else FontWeight.Medium,
                        color = surfaceColors.text
                    )
                }
            }

            AnimatedVisibility(
                visible = !isDeleteAll,
                modifier = Modifier.padding(top = space.medium)
            ) {
                val hasValue = !targetValue.isNullOrBlank()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FintrackCard(
                        onClick = onPickTarget,
                        enabled = !isLoading,
                        padding = 14.dp,
                        tone = CardTone.Strong,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .then(
                                if (isTargetError) Modifier.border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.error,
                                    shape = RoundedCornerShape(16.dp)
                                ) else Modifier
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FintrackLabelSmallText(
                                        text = if (hasValue) stringResource(Res.string.move) else targetPlaceholderText,
                                        color = if (isTargetError) MaterialTheme.colorScheme.error else surfaceColors.text3
                                    )
                                    FintrackLabelSmallText(
                                        text = stringResource(Res.string.required_star),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (hasValue) {
                                    FintrackBodyMediumText(
                                        text = targetValue.orEmpty(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = surfaceColors.text
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = surfaceColors.text2,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    targetShortcuts?.invoke()
                }
            }
        }

    }
}
