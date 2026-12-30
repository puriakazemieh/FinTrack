package com.kazemieh.financialsource.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Source
import com.kazemieh.common.toPersianDigits
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.label_new_source
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SourceHorizontalList(
    viewModel: SourceViewModel = koinViewModel(),
    onAddSourceClick: () -> Unit,
    onSourceClick: (Source) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.onIntent(SourceIntent.LoadAllSource)
    }

    SourceTiles(state.sources, onAddSourceClick, onSourceClick, modifier)
}

@Composable
fun SourceTiles(
    sources: List<Source>,
    onAddSourceClick: () -> Unit,
    onSourceClick: (Source) -> Unit,
    modifier: Modifier = Modifier
) {
    val space = LocalSpacing.current
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(space.medium),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(sources) { source ->
            SourceTile(
                source = source,
                onClick = { onSourceClick(source) }
            )
        }
        item {
            NewSourceTile(onClick = onAddSourceClick)
        }
    }
}

@Composable
private fun SourceTile(
    source: Source,
    onClick: () -> Unit
) {
    val colors = LocalFintrackColors.current
    val hidden = LocalHideBalance.current
    val digits = source.cardNumber.orEmpty().filter(Char::isDigit)
    val title = if (hidden || digits.length < 4) source.name
        else source.name + " • " + digits.takeLast(4).toPersianDigits()
    Column(
        modifier = Modifier.widthIn(min = 108.dp, max = 210.dp).heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center
    ) {
        FintrackLabelSmallText(
            text = title,
            fontSize = 12.sp,
            color = colors.onBalance,
            maxLines = 1
        )
        FintrackTitleSmallText(
            text = if (hidden) "••••••" else MoneyFormatter.format(
                source.balance, includeSymbol = false
            ).withLRM(),
            fontSize = 17.sp,
            fontWeight = FontWeight.W700,
            color = colors.onBalance
        )
    }
}

@Composable
private fun NewSourceTile(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = stringResource(Res.string.label_new_source),
            tint = LocalFintrackColors.current.highlight,
            modifier = Modifier.size(22.dp)
        )
    }
}
