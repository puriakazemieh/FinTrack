package com.kazemieh.financialsource.ui.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import com.kazemieh.designsystem.DesignIcons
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.semantics.Role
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
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(space.mediumSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item { NewSourceTile(onClick = onAddSourceClick) }
        items(sources) { source ->
            SourceTile(source, onClick = { onSourceClick(source) })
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
        else source.name + " • " + localizedDigits(digits.takeLast(4))
    Column(
        modifier = Modifier.widthIn(min = 104.dp, max = 210.dp).heightIn(min = 56.dp)
            .sourceBorder(onClick),
        verticalArrangement = Arrangement.Center
    ) {
        FintrackLabelSmallText(text = title, fontSize = 12.sp, color = colors.highlight, maxLines = 1)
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
    val label = stringResource(Res.string.label_new_source)
    Box(
        Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(22.dp).border(1.5.dp, colors.highlight, CircleShape), contentAlignment = Alignment.Center) {
            Icon(DesignIcons.Plus, label, Modifier.size(16.dp), tint = colors.highlight)
        }
    }
}

@Composable
private fun Modifier.sourceBorder(onClick: () -> Unit): Modifier {
    val shape = MaterialTheme.shapes.medium
    return clip(shape)
        .border(1.dp, LocalFintrackColors.current.balanceTile, shape)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 4.dp)
}
