package com.kazemieh.financialsource.ui.list

import com.kazemieh.designsystem.component.localizedDigits
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import com.kazemieh.designsystem.picker.FinTrackIcons
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.Source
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
    Row(
        modifier = modifier.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(space.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (sources.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(space.medium)
            ) {
                items(sources) { source ->
                    SourceTile(source, onClick = { onSourceClick(source) })
                }
            }
        }
        NewSourceTile(onClick = onAddSourceClick)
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
        else source.name + " • " + localizedDigits(digits.takeLast(4))
    Column(
        modifier = Modifier.widthIn(min = 104.dp, max = 210.dp).heightIn(min = 72.dp)
            .sourceBorder(onClick),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                painterResource(FinTrackIcons.findIcon(source.iconId).resource),
                null, Modifier.size(18.dp), tint = colors.highlight
            )
            FintrackLabelSmallText(text = title, fontSize = 12.sp, color = colors.onBalance, maxLines = 1)
        }
        FintrackTitleSmallText(
            text = if (hidden) "••••••" else localizedDigits(
                MoneyFormatter.format(source.balance, includeSymbol = false)
            ).withLRM(),
            fontSize = 17.sp,
            fontWeight = FontWeight.W700,
            color = colors.onBalance
        )
    }
}

@Composable
private fun NewSourceTile(onClick: () -> Unit) {
    val colors = LocalFintrackColors.current
    Column(
        Modifier.heightIn(min = 72.dp).sourceBorder(onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Add, null, Modifier.size(22.dp), tint = colors.highlight)
        FintrackLabelSmallText(stringResource(Res.string.label_new_source), color = colors.onBalance)
    }
}

@Composable
private fun Modifier.sourceBorder(onClick: () -> Unit): Modifier {
    val shape = MaterialTheme.shapes.medium
    return clip(shape)
        .border(1.dp, LocalFintrackColors.current.onBalance, shape)
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 8.dp)
}
