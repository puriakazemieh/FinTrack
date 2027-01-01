package com.kazemieh.gamification.ui

import com.kazemieh.common.model.AchievementType
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.localizedInteger
import com.kazemieh.designsystem.component.surface.*
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import com.kazemieh.common.model.Achievement
import com.kazemieh.designsystem.FintrackStreakProgress

@Composable
fun AchievementWidget(
    streak: com.kazemieh.common.model.Streak,
    achievements: List<Achievement>,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    onMenu: (() -> Unit)? = null
) {
    val weekly = achievements.firstOrNull { it.type == AchievementType.ONE_WEEK_STREAK && !it.isUnlocked }
    val target = weekly?.target?.takeIf { it > streak.currentStreak }
    val (ink, fill) = ToolTone.Debt.iconColors()
    WidgetCard(dashboard = true, leadingChevron = true, title = stringResource(Res.string.achievements_title), modifier = modifier, onMore = onMore, onMenu = onMenu) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onMore).padding(vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.widget_streak, localizedInteger(streak.currentStreak)),
                        color = LocalFintrackColors.current.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (target != null) stringResource(Res.string.days_until_badge, localizedInteger(target - streak.currentStreak))
                        else stringResource(Res.string.streak_record, localizedInteger(streak.bestStreak)),
                        color = LocalFintrackColors.current.text2, fontSize = 14.sp
                    )
                }
                Box(Modifier.size(52.dp).background(fill, RoundedCornerShape(21.dp)), contentAlignment = Alignment.Center) {
                    Icon(DesignIcons.Trophy, null, Modifier.size(22.dp), tint = ink)
                }
            }
            Spacer(Modifier.height(10.dp))
            WidgetProgress(target?.let { streak.currentStreak.toFloat() / it } ?: streak.progress, FintrackStreakProgress, thickness = 7.dp)
        }
    }
}
