package com.kazemieh.gamification.ui

import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import com.kazemieh.common.model.Streak
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.localizedInteger
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun StreakHero(
    streak: Streak,
    modifier: Modifier = Modifier,
    target: Int? = null
) {
    val colors = LocalFintrackColors.current
    FinancialSummaryCard(
        title = stringResource(Res.string.streak_heading),
        value = stringResource(Res.string.streak_days_label, localizedInteger(streak.currentStreak)),
        unit = null,
        modifier = modifier,
        titleIcon = { Icon(Icons.Default.EmojiEvents, null, tint = colors.onBalance) }
    ) {
        FintrackLabelMediumText(
            text = if (target != null && target > streak.currentStreak) {
                stringResource(Res.string.days_until_badge, localizedInteger(target - streak.currentStreak))
            } else stringResource(Res.string.streak_record, localizedInteger(streak.bestStreak)),
            color = colors.highlight
        )
    }
}
