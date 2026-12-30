package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.vector.ImageVector
import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.component.FintrackHeadlineSmallText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.a11y_back
import fintrack.core.designsystem.generated.resources.a11y_close
import org.jetbrains.compose.resources.stringResource

/**
 * 2.8 ScreenHeader — back button + title/sub + action buttons
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    actions: List<HeaderAction> = emptyList(),
    center: Boolean = false,
    titleMaxLines: Int = 1,
    trailingContent: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = DesignIcons.ArrowLeft,
                    contentDescription = stringResource(Res.string.a11y_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        } else if (onClose != null) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = DesignIcons.X,
                    contentDescription = stringResource(Res.string.a11y_close),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        } else if (!center) {
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start
        ) {
            FintrackHeadlineSmallText(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.W700,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = titleMaxLines
            )
            sub?.let {
                FintrackLabelSmallText(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
        }

        trailingContent()

        if (actions.isNotEmpty()) {
            Row(
                modifier = Modifier.padding(end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                actions.forEach { action ->
                    Box {
                        IconButton(onClick = action.onClick) {
                            Icon(
                                painter = action.icon,
                                contentDescription = action.label,
                                tint = action.color ?: MaterialTheme.colorScheme.primary
                            )
                        }
                        if (action.badge != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(8.dp)
                                    .background(MaterialTheme.colorScheme.error, CircleShape)
                            )
                        }
                    }
                }
            }
        } else if (onBack != null && center) {
            // Only add mirror spacer if centered and we need to balance the back button
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

data class HeaderAction(
    val icon: Painter,
    val label: String,
    val onClick: () -> Unit,
    val color: Color? = null,
    val badge: Int? = null
)

/** Keep a 48 dp touch target around the 40 dp header tile. */
@Composable
fun HeaderIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = LocalFintrackColors.current
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Box(
            Modifier.size(40.dp).background(colors.cardSurface, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, Modifier.size(21.dp), tint = colors.text)
        }
    }
}
