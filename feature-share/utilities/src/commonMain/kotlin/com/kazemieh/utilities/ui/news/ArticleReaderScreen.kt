package com.kazemieh.utilities.ui.news

import com.kazemieh.common.model.NewsItem
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.formatCalendarDate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import com.kazemieh.designsystem.component.FintrackHeadlineMediumText
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.EmptyList
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackLabelMediumText
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import com.kazemieh.designsystem.component.surface.FintrackScreen
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ArticleReaderScreen(
    articleId: String,
    onOpenGoals: () -> Unit,
    onBackClick: () -> Unit
) {
    if (articleId in NewsStringMapper.guides) {
        val space = LocalSpacing.current
        FintrackScreen(title = stringResource(Res.string.news_reader), onBack = onBackClick) {
            Column(Modifier.fillMaxSize().padding(horizontal = space.pageInset, vertical = space.medium)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(space.large)
                ) {
                    FintrackHeadlineMediumText(
                        stringResource(NewsStringMapper.getTitle(articleId)),
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
                    )
                    FintrackLabelMediumText(stringResource(Res.string.news_cat_edu),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FintrackBodyLargeText(stringResource(NewsStringMapper.getSummary(articleId)))
                    FintrackCard(Modifier.fillMaxWidth(), tone = CardTone.Strong) {
                        FintrackBodyLargeText(stringResource(NewsStringMapper.getContent(articleId)))
                    }
                    Spacer(Modifier.height(space.medium))
                }
                FintrackButton(stringResource(Res.string.title_savings_goals), Modifier.fillMaxWidth(), onClick = onOpenGoals)
            }
        }
        return
    }
    val reader = koinViewModel<NewsViewModel>()
    val state by reader.state.collectAsStateWithLifecycle()
    LaunchedEffect(articleId) {
        reader.onIntent(NewsIntent.SelectArticle(articleId))
    }

    ArticleReaderContent(state.selectedArticle?.takeIf { it.id == articleId }, onBackClick)
}

@Composable
fun ArticleReaderContent(article: NewsItem?, onBackClick: () -> Unit) {
    val space = LocalSpacing.current
    Box(Modifier.fillMaxSize()) {
        FintrackScreen(
            title = stringResource(Res.string.label_article),
            onBack = onBackClick
        ) {
            if (article == null) {
                EmptyList()
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = space.pageInset, vertical = space.large),
                    verticalArrangement = Arrangement.spacedBy(space.large)
                ) {
                    FintrackHeadlineMediumText(
                        text = article.title,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FintrackLabelMediumText(
                        text = listOf(
                            stringResource(NewsStringMapper.getSource(article.source)),
                            formatCalendarDate(article.date.toEpochMilliseconds(), LocalCalendarSystem.current),
                            stringResource(Res.string.label_read_time, article.readTimeMinutes)
                        ).joinToString(" • "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FintrackBodyLargeText(article.content.ifBlank { article.summary })
                    Spacer(Modifier.height(space.extraLarge))
                }
            }
        }
    }
}
