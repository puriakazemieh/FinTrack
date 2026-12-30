package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.FintrackRed
import com.kazemieh.designsystem.FintrackText3
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * 2.8 Field — cardSurface form row
 */
@Composable
fun Field(
    label: String,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    hint: String? = null,
    error: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailingAction: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    children: @Composable () -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    FintrackCard(
        modifier = modifier.fillMaxWidth(),
        padding = 16.dp,
        enabled = enabled,
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FintrackLabelMediumText(
                        text = label,
                        color = if (error) MaterialTheme.colorScheme.error else surfaceColors.text3
                    )
                    if (required) {
                        FintrackLabelSmallText(
                            text = stringResource(Res.string.label_required_marker),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    } else if (hint == null) {
                        FintrackLabelSmallText(
                            text = " (${stringResource(Res.string.label_optional)})",
                            color = surfaceColors.text2,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                    trailingAction?.invoke()
                }

                Box(Modifier.weight(1f, fill = false)) {
                    children()
                }
            }

            hint?.let {
                FintrackLabelSmallText(
                    text = it,
                    color = surfaceColors.text2
                )
            }
        }
    }
}
