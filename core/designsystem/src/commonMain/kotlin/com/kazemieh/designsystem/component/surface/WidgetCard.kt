package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.Role
import com.kazemieh.designsystem.DesignIcons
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.view_all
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
    more: String? = stringResource(Res.string.view_all),
    onMore: (() -> Unit)? = null,
    onAdd: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    tone: CardTone = CardTone.Default,
    dashboard: Boolean = false,
    leadingChevron: Boolean = false,
    bodyPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = if (dashboard) 7.dp else 6.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    if (dashboard) {
        val colors = LocalFintrackColors.current
        val menuLabel = stringResource(Res.string.entity_actions, title)
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (onAdd != null) {
                    Box(
                        Modifier.width(22.dp).heightIn(min = 36.dp).clickable(role = Role.Button, onClick = onAdd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(DesignIcons.Plus, stringResource(Res.string.add_new_item),
                            Modifier.size(19.dp), tint = colors.accent)
                    }
                } else if (leadingChevron && onMore != null) {
                    Box(
                        Modifier.width(22.dp).heightIn(min = 36.dp).clickable(role = Role.Button, onClick = onMore),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(DesignIcons.ChevronRight, title, Modifier.size(19.dp), tint = colors.accent)
                    }
                }
                val titleAction = if (onMenu != null) {
                    Modifier.combinedClickable(
                        onClick = onMore ?: onMenu,
                        onLongClickLabel = menuLabel,
                        onLongClick = onMenu
                    )
                } else Modifier
                FintrackTitleSmallText(
                    title, Modifier.weight(1f).then(titleAction).padding(vertical = 4.dp),
                    fontSize = 17.sp, fontWeight = FontWeight.Bold
                )
                if (more != null && onMore != null) {
                    Box(Modifier.heightIn(min = 36.dp).clickable(onClick = onMore),
                        contentAlignment = Alignment.Center) {
                        FintrackLabelSmallText(more, color = colors.accent, fontSize = 13.sp)
                    }
                }
                if (onMenu != null) {
                    IconButton(onClick = onMenu, modifier = Modifier.size(36.dp)) {
                        Icon(DesignIcons.EllipsisVertical, menuLabel, Modifier.size(20.dp), tint = colors.accent)
                    }
                }
            }
            FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp, tone = tone) {
                Column(Modifier.fillMaxWidth().padding(bodyPadding), content = content)
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            onAdd?.let {
                IconButton(onClick = it) {
                    Icon(DesignIcons.Plus, stringResource(Res.string.add_new_item), Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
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
            if (more != null && onMore != null) {
                Box(
                    Modifier.clip(CircleShape).clickable(onClick = onMore)
                        .heightIn(min = 48.dp).padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FintrackLabelSmallText(more, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                }
            }
            onMenu?.let {
                IconButton(onClick = it) {
                    Icon(DesignIcons.EllipsisVertical, stringResource(Res.string.entity_actions, title),
                        tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        FintrackCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp, tone = tone) {
            Column(Modifier.fillMaxWidth().padding(bodyPadding)) {
                content()
            }
        }
    }
}
