package com.kazemieh.utilities.ui.news

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.WidgetRecord
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NewsListScreen(
    viewModel: NewsViewModel = koinViewModel(),
    onArticleClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current

    val colors = LocalFintrackColors.current
    val guides = NewsStringMapper.guides
    val featured = state.news.firstOrNull()
    FintrackScreen(title = stringResource(Res.string.title_news), onBack = onBackClick) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = space.pageInset, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val title = featured?.title ?: stringResource(NewsStringMapper.getTitle(guides.first()))
                val caption = if (featured == null) stringResource(Res.string.news_cat_edu)
                    else listOf(stringResource(NewsStringMapper.getCategory(featured.category)),
                        stringResource(Res.string.label_read_time, featured.readTimeMinutes)).joinToString(" • ")
                Surface(
                    onClick = { onArticleClick(featured?.id ?: guides.first()) },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.balanceSurface,
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(DesignIcons.Newspaper, null, Modifier.align(Alignment.End).size(34.dp), tint = colors.highlight)
                        Text(title, color = colors.onBalance, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(caption, color = colors.onBalance, fontSize = 14.sp)
                    }
                }
            }
            if (state.news.size > 1) {
                item { FintrackTitleMediumText(stringResource(Res.string.news_latest)) }
                items(state.news.drop(1)) { article ->
                    ArticleRow(
                        title = article.title,
                        subtitle = stringResource(Res.string.label_read_time, article.readTimeMinutes),
                        onClick = { onArticleClick(article.id) }
                    )
                }
            }
            item { FintrackTitleMediumText(stringResource(Res.string.news_cat_edu)) }
            item {
                FintrackCard(Modifier.fillMaxWidth(), padding = 8.dp) {
                    Column {
                        guides.drop(if (featured == null) 1 else 0).forEach { id ->
                            ArticleRow(
                                title = stringResource(NewsStringMapper.getTitle(id)),
                                subtitle = stringResource(NewsStringMapper.getSummary(id)),
                                onClick = { onArticleClick(id) }
                            )
                        }
                    }
                }
            }
            if (featured == null) {
                item {
                    if (state.isLoading) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(Res.string.news_empty), Modifier.weight(1f), color = colors.text2)
                            TextButton(onClick = { viewModel.onIntent(NewsIntent.LoadNews) }) {
                                Text(stringResource(Res.string.btn_retry))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(LocalFintrackColors.current.cardSurface, RoundedCornerShape(18.dp))
        .clickable(onClick = onClick).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        WidgetRecord(title, subtitle, DesignIcons.FileText, Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp), tint = LocalFintrackColors.current.text2)
    }
}
