package com.kazemieh.designsystem.component.surface

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText

/**
 * 2.8 Tabs — segmented tab control
 */
@Composable
fun Tabs(
    tabs: List<String>,
    active: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    counts: List<Int>? = null,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier.fillMaxWidth()
            .background(LocalFintrackColors.current.raisedSurface, RoundedCornerShape(16.dp))
            .padding(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val isActive = index == active
                val bgColor by animateColorAsState(
                    targetValue = if (isActive) LocalFintrackColors.current.action else Color.Transparent,
                    animationSpec = tween(200)
                )
                val textColor by animateColorAsState(
                    targetValue = if (isActive) LocalFintrackColors.current.onAction else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(200)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .selectable(selected = isActive, enabled = enabled, role = Role.Tab) { onChange(index) }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FintrackBodyMediumText(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = if (isActive) FontWeight.W700 else FontWeight.W500,
                            color = textColor,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        counts?.getOrNull(index)?.let { count ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                FintrackLabelSmallText(
                                    text = count.toLong().toPersianDigits(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.W700,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The same segmented treatment as [Tabs], with room to scroll through longer labels. */
@Composable
fun ScrollableFintrackTabs(
    tabs: List<String>,
    active: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState()
) {
    val colors = LocalFintrackColors.current
    val track = RoundedCornerShape(16.dp)
    Box(modifier.fillMaxWidth().clip(track).background(colors.raisedSurface)) {
        Row(
            Modifier.horizontalScroll(scrollState).padding(4.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                val selected = index == active
                val background by animateColorAsState(if (selected) colors.action else Color.Transparent, tween(200))
                val textColor by animateColorAsState(if (selected) colors.onAction else colors.text2, tween(200))
                Box(
                    Modifier.heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(background)
                        .selectable(selected, role = Role.Tab) { onChange(index) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FintrackBodyMediumText(
                        title, fontSize = 14.sp, maxLines = 1, color = textColor,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
