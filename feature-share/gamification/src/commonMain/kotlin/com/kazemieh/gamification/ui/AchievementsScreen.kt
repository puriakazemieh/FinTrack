package com.kazemieh.gamification.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.TextButton
import com.kazemieh.designsystem.component.localizedInteger
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Achievement
import com.kazemieh.common.model.AchievementType
import com.kazemieh.common.toPersianDigits
import com.kazemieh.designsystem.FintrackAmber
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.FintrackGreen
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackLabelLargeText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FintrackScreen
import androidx.compose.material3.LinearProgressIndicator
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.runtime.Composable

@Composable
fun AchievementsScreen(
    viewModel: GamificationViewModel = koinViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val spacing = LocalSpacing.current

    val earned = state.achievements.filter { it.isUnlocked }
    val locked = state.achievements.filterNot { it.isUnlocked }
    val weekly = locked.firstOrNull { it.type == AchievementType.ONE_WEEK_STREAK && it.target > 0 }
    val next = weekly ?: locked.maxByOrNull { it.progress.toFloat() / it.target.coerceAtLeast(1) }
    var expanded by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        FintrackScreen(title = stringResource(Res.string.achievements_title), onBack = onBack) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = spacing.pageInset, vertical = 16.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    StreakHero(streak = state.streak, target = weekly?.target)
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    if (weekly != null) WeeklyProgress(state.streak.currentStreak, weekly.target)
                    else LevelHeader(state.streak)
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FintrackLabelLargeText(
                            text = stringResource(Res.string.earned_badges),
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Bold
                        )
                        if (locked.isNotEmpty()) {
                            TextButton(onClick = { expanded = !expanded }) {
                                FintrackLabelMediumText(
                                    text = stringResource(if (expanded) Res.string.a11y_close else Res.string.view_all),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                if (earned.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FintrackLabelMediumText(
                            text = stringResource(Res.string.badges_label_summary,
                                localizedInteger(earned.size), localizedInteger(state.achievements.size))
                        )
                    }
                }
                items(if (expanded) earned + locked else earned, key = { it.type.name }) {
                    AchievementBadge(it)
                }
                if (next != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FintrackLabelLargeText(stringResource(Res.string.next_badge), fontWeight = FontWeight.Bold)
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val (label, icon) = getAchievementDisplay(next.type)
                        FintrackCard {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(icon, null, tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.shapes.medium).padding(11.dp).size(22.dp))
                                Column(Modifier.weight(1f)) {
                                    FintrackLabelLargeText(stringResource(label), fontWeight = FontWeight.Bold)
                                    FintrackLabelMediumText(
                                        text = localizedInteger(next.points) + " " + stringResource(Res.string.label_xp_unit),
                                        color = LocalFintrackColors.current.text2
                                    )
                                }
                                Icon(Icons.Default.Lock, null, tint = LocalFintrackColors.current.text2,
                                    modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                if (weekly != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) { LevelHeader(state.streak) }
                }
            }
        }
    }
}

@Composable
private fun WeeklyProgress(days: Int, target: Int) {
    val progress = days.coerceIn(0, target).toFloat() / target
    FintrackCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FintrackLabelLargeText(stringResource(Res.string.achievement_one_week_streak),
                    modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                FintrackLabelMediumText(localizedInteger((progress * 100).toInt()) + "%")
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(MaterialTheme.shapes.small),
                color = MaterialTheme.colorScheme.primary,
                trackColor = LocalFintrackColors.current.border
            )
            FintrackLabelSmallText(
                text = stringResource(Res.string.badge_days_progress, localizedInteger(days), localizedInteger(target)),
                color = LocalFintrackColors.current.text2
            )
        }
    }
}

@Composable
private fun LevelHeader(streak: com.kazemieh.common.model.Streak) {
    val spacing = LocalSpacing.current
    val colors = LocalFintrackColors.current

    FintrackCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FintrackLabelLargeText(
                    text = stringResource(Res.string.label_level_n, streak.level.toString().toPersianDigits()),
                    fontWeight = FontWeight.Bold
                )
                FintrackLabelSmallText(
                    text = "${streak.xp % 1000} / 1000 ${stringResource(Res.string.label_xp_unit)}".toPersianDigits(),
                    color = colors.text2
                )
            }
            Spacer(modifier = Modifier.height(spacing.small))
            LinearProgressIndicator(
                progress = { streak.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.small),
                color = MaterialTheme.colorScheme.primary,
                trackColor = colors.border
            )
        }
    }
}

@Composable
private fun AchievementBadge(achievement: Achievement) {
    val spacing = LocalSpacing.current
    val surfaceColors = LocalFintrackColors.current

    val (labelRes, icon, color) = getAchievementDisplay(achievement.type)

    FintrackCard(
        modifier = Modifier.heightIn(min = 96.dp),
        padding = 8.dp,
        tone = CardTone.Default
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth().heightIn(min = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        if (achievement.isUnlocked) MaterialTheme.colorScheme.primaryContainer else surfaceColors.bg0
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (achievement.isUnlocked) icon else Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = if (achievement.isUnlocked) color else surfaceColors.text2
                )
            }

            Spacer(modifier = Modifier.height(spacing.small))

            FintrackLabelSmallText(
                text = stringResource(labelRes),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                color = if (achievement.isUnlocked) surfaceColors.text else surfaceColors.text2
            )

            if (!achievement.isUnlocked && achievement.target > 1) {
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { achievement.progress.toFloat() / achievement.target },
                    modifier = Modifier.fillMaxWidth(0.8f).height(4.dp).clip(MaterialTheme.shapes.extraSmall),
                    color = color,
                    trackColor = surfaceColors.border
                )
            }
        }
    }
}

@Composable
private fun getAchievementDisplay(type: AchievementType): Triple<StringResource, androidx.compose.ui.graphics.vector.ImageVector, Color> {
    return when (type) {
        AchievementType.FIRST_TRANSACTION -> Triple(Res.string.achievement_first_transaction, Icons.Default.Check, FintrackGreen)
        AchievementType.ONE_WEEK_STREAK -> Triple(Res.string.achievement_one_week_streak, Icons.Default.Flag, FintrackGreen)
        AchievementType.FIRST_BUDGET -> Triple(Res.string.achievement_first_budget, Icons.Default.AccountBalanceWallet, FintrackGreen)
        AchievementType.SAVER -> Triple(Res.string.achievement_saver, Icons.Default.AdsClick, FintrackAmber)
        AchievementType.HUNDRED_TRANSACTIONS -> Triple(Res.string.achievement_hundred_transactions, Icons.Default.EmojiEvents, FintrackAmber)
        AchievementType.NO_EXTRA_EXPENSE -> Triple(Res.string.achievement_no_extra_expense, Icons.Default.Shield, FintrackBlue)
        AchievementType.SIX_MONTHS_ACTIVE -> Triple(Res.string.achievement_six_months_active, Icons.Default.Star, FintrackAmber)
        AchievementType.ZERO_DEBT -> Triple(Res.string.achievement_zero_debt, Icons.Default.SentimentSatisfied, FintrackGreen)
        AchievementType.BUDGET_MASTER -> Triple(Res.string.achievement_budget_master, Icons.Default.MilitaryTech, FintrackAmber)
    }
}
