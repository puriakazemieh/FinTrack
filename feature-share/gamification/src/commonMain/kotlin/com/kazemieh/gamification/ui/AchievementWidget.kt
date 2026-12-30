package com.kazemieh.gamification.ui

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
import com.kazemieh.designsystem.FintrackAmber

@Composable
fun AchievementWidget(
    streak: com.kazemieh.common.model.Streak,
    achievements: List<Achievement>,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unlocked = achievements.count { it.isUnlocked }
    val (ink, fill) = ToolTone.Debt.iconColors()
    WidgetCard(title = stringResource(Res.string.achievements_title), modifier = modifier, onMore = onMore) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onMore).padding(vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.widget_streak, localizedInteger(streak.currentStreak)),
                        color = LocalFintrackColors.current.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(Res.string.badges_label_summary, localizedInteger(unlocked),
                        localizedInteger(achievements.size)), color = LocalFintrackColors.current.text2, fontSize = 14.sp)
                }
                Text(stringResource(Res.string.label_level_n, localizedInteger(streak.level)),
                    color = ink, fontSize = 12.sp)
                Box(Modifier.size(52.dp).background(fill, RoundedCornerShape(21.dp)), contentAlignment = Alignment.Center) {
                    Icon(DesignIcons.Trophy, null, Modifier.size(22.dp), tint = ink)
                }
            }
            Spacer(Modifier.height(10.dp))
            WidgetProgress(unlocked.toFloat() / achievements.size.coerceAtLeast(1), FintrackAmber)
        }
    }
}
