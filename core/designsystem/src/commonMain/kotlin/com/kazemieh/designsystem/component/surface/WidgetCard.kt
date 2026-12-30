package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.localizedInteger
import androidx.compose.foundation.layout.heightIn
import fintrack.core.designsystem.generated.resources.add_new_item
import fintrack.core.designsystem.generated.resources.entity_actions
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.more_details
import org.jetbrains.compose.resources.stringResource

/**
 * 2.4 WidgetCard — dashboard section card
 */
@Composable
fun WidgetCard(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    badge: String? = null,
    accent: Color? = null,
    more: String? = stringResource(Res.string.more_details),
    onMore: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val space = LocalSpacing.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space.small)
        ) {
            accent?.let { Box(Modifier.size(8.dp).background(it, CircleShape)) }
            FintrackTitleSmallText(
                text = title,
                modifier = Modifier.weight(1f),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            count?.let {
                FintrackLabelSmallText(
                    text = localizedInteger(it),
                    modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            badge?.let { FintrackLabelSmallText(it, color = MaterialTheme.colorScheme.primary) }
            onAdd?.let {
                IconButton(onClick = it) {
                    Icon(Icons.Default.Add, stringResource(Res.string.add_new_item), tint = MaterialTheme.colorScheme.primary)
                }
            }
            onMenu?.let {
                IconButton(onClick = it) {
                    Icon(Icons.Default.MoreVert, stringResource(Res.string.entity_actions, title),
                        tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        FintrackCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                content()
                if (more != null && onMore != null) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onMore),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FintrackLabelSmallText(more, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
