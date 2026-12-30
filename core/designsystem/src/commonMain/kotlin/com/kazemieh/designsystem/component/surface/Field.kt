package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.*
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
        padding = 0.dp,
        enabled = enabled,
        onClick = onClick
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.widthIn(max = 132.dp), verticalAlignment = Alignment.CenterVertically) {
                    FintrackLabelMediumText(
                        text = label,
                        fontSize = 14.sp,
                        color = if (error) MaterialTheme.colorScheme.error else surfaceColors.text2
                    )
                    if (required) {
                        FintrackLabelSmallText(
                            text = stringResource(Res.string.label_required_marker),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                    trailingAction?.invoke()
                }

                Box(Modifier.weight(1f).padding(start = 8.dp), contentAlignment = Alignment.CenterEnd) {
                    children()
                }
                if (onClick != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(17.dp), tint = surfaceColors.text2)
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
