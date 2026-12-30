package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kazemieh.common.withLRM
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.money.MoneyFormatter
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.recent_balance_trend
import org.jetbrains.compose.resources.stringResource

@Composable
fun BalanceTrend(changes: List<Long>) {
    if (changes.size < 2) return
    val color = LocalFintrackColors.current.highlight
    val summary = stringResource(
        Res.string.recent_balance_trend,
        MoneyFormatter.format(changes.last(), currency = LocalCurrency.current, showPositiveSign = true).withLRM()
    )
    Canvas(Modifier.fillMaxWidth().height(80.dp).padding(vertical = 6.dp)
        .semantics { contentDescription = summary }) {
        val min = changes.min().toDouble()
        val range = changes.max().toDouble() - min
        val line = Path()
        val radius = 4.dp.toPx()
        val width = size.width - 2 * radius
        var end = Offset.Zero
        changes.forEachIndexed { index, value ->
            val x = radius + width * index / changes.lastIndex
            val y = if (range == 0.0) size.height / 2 else size.height * (1 - ((value - min) / range).toFloat())
            if (index == 0) line.moveTo(x, y) else line.lineTo(x, y)
            end = Offset(x, y)
        }
        drawPath(line, color, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color, radius, end)
    }
}
