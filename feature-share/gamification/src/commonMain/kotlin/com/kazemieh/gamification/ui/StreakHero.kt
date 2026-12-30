package com.kazemieh.gamification.ui

import androidx.compose.runtime.Composable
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
    modifier: Modifier = Modifier
) {
    val colors = LocalFintrackColors.current
    FinancialSummaryCard(
        title = stringResource(Res.string.streak_heading),
        value = stringResource(Res.string.streak_days_label, localizedInteger(streak.currentStreak)),
        unit = null,
        modifier = modifier
    ) {
        FintrackLabelMediumText(
            text = stringResource(Res.string.streak_record, localizedInteger(streak.bestStreak)),
            color = colors.highlight
        )
    }
}
