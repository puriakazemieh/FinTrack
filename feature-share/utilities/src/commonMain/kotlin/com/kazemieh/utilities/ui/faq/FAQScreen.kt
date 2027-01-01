package com.kazemieh.utilities.ui.faq

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodySmallText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.FintrackCard
import androidx.compose.ui.unit.em
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.SearchBar
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FAQScreen(
    viewModel: FAQViewModel = koinViewModel(),
    onSupportClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current

    FintrackScreen(
        title = stringResource(Res.string.title_faq),
        onBack = onBackClick
    ) {
        val query = state.query.trim()
        val results = state.faqs.map { faq ->
            FAQContent(
                faq.id,
                stringResource(FAQStringMapper.getQuestion(faq.id)),
                stringResource(FAQStringMapper.getAnswer(faq.id))
            )
        }.filter { it.question.contains(query, ignoreCase = true) || it.answer.contains(query, ignoreCase = true) }

        Column(
            Modifier.fillMaxSize().padding(horizontal = space.pageInset, vertical = space.medium),
            verticalArrangement = Arrangement.spacedBy(space.medium)
        ) {
            SearchBar(
                query = state.query,
                onQueryChange = { viewModel.onIntent(FAQIntent.Search(it)) },
                placeholder = stringResource(Res.string.faq_query)
            )
            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {
                if (results.isEmpty() && !state.isLoading) {
                    item { FintrackBodySmallText(text = stringResource(Res.string.msg_empty_list)) }
                }
                itemsIndexed(results, key = { _, faq -> faq.id }) { index, faq ->
                    FAQCard(
                        id = faq.id,
                        question = faq.question,
                        answer = faq.answer,
                        isExpanded = faq.id in state.expandedIds,
                        startsGroup = index == 0 || results[index - 1].id in state.expandedIds,
                        endsGroup = index == results.lastIndex || results[index + 1].id in state.expandedIds,
                        onToggle = { viewModel.onIntent(FAQIntent.ToggleExpand(faq.id)) }
                    )
                }
            }
            FintrackButton(
                text = stringResource(Res.string.faq_contact),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                onClick = onSupportClick
            )
        }
    }
}

private data class FAQContent(val id: String, val question: String, val answer: String)

@Composable
private fun FAQCard(
    id: String,
    question: String,
    answer: String,
    isExpanded: Boolean,
    startsGroup: Boolean,
    endsGroup: Boolean,
    onToggle: () -> Unit
) {
    val space = LocalSpacing.current


    FintrackCard(
        modifier = Modifier.fillMaxWidth().padding(
            top = if (startsGroup && !isExpanded) 16.dp else 0.dp,
            bottom = if (isExpanded && !endsGroup) 4.dp else 0.dp
        ),
        shape = if (isExpanded) RoundedCornerShape(22.dp) else RoundedCornerShape(
            if (startsGroup) 22.dp else 0.dp, if (startsGroup) 22.dp else 0.dp,
            if (endsGroup) 22.dp else 0.dp, if (endsGroup) 22.dp else 0.dp
        ),
        padding = if (isExpanded) 16.dp else 10.dp,
        tone = if (isExpanded) CardTone.Strong else CardTone.Default,
        onClick = onToggle
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isExpanded) {
                    Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(17.dp)),
                        contentAlignment = Alignment.Center) {
                        val icon = when (id) {
                            "faq_1", "faq_backup" -> DesignIcons.Database
                            "faq_pin" -> DesignIcons.Lock
                            "faq_source" -> DesignIcons.Wallet
                            "faq_2" -> DesignIcons.Lock
                            "faq_3" -> DesignIcons.Target
                            else -> DesignIcons.CircleHelp
                        }
                        Icon(icon, null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.width(10.dp))
                }
                FintrackTitleMediumText(
                    text = question,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    if (isExpanded) DesignIcons.ChevronUp else DesignIcons.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column {
                    FintrackBodySmallText(
                        text = answer,
                        modifier = Modifier.padding(top = space.medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 1.4.em
                        )
                    )
                }
            }
        }
    }
}
