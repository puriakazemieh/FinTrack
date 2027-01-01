package com.kazemieh.designsystem.component.surface

import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.runtime.remember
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
    Canvas(Modifier.fillMaxWidth().height(80.dp).padding(top = 1.dp, bottom = 6.dp)
        .semantics { contentDescription = summary }) {
        val min = changes.min().toDouble()
        val range = changes.max().toDouble() - min
        val line = Path()
        val radius = 4.dp.toPx()
        val width = size.width - 2 * radius
        val plotHeight = (size.height - 12.dp.toPx()).coerceAtLeast(0f)
        var end = Offset.Zero
        changes.forEachIndexed { index, value ->
            val x = radius + width * index / changes.lastIndex
            val y = if (range == 0.0) plotHeight / 2 else plotHeight * (1 - ((value - min) / range).toFloat())
            if (index == 0) line.moveTo(x, y) else line.lineTo(x, y)
            end = Offset(x, y)
        }
        fillTrend(line, radius, end.x)
        drawPath(line, color, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
        drawCircle(color, radius, end)
    }
}

/** Decorative path from onboarding frames 049 and 051. No invented account values. */
@Composable
fun OnboardingTrend() {
    val color = LocalFintrackColors.current.highlight
    val line = remember {
        PathParser().parsePathString(
            "M0 66l14-8 14 3 14-14 14-1 14 5 14-20 14 4 14-7 14 13 14 4 14-3 14 8 14-13 14-3 14-16 14 4 14-7 14 11 14 2 14-8 14-13 14 4"
        ).toPath()
    }
    Canvas(Modifier.fillMaxWidth().height(80.dp)) {
        val scaleX = size.width / 308f
        val scaleY = size.height / 80f
        val scaled = Path().apply {
            addPath(line)
            transform(androidx.compose.ui.graphics.Matrix().apply { scale(scaleX, scaleY) })
        }
        fillTrend(scaled, 0f, size.width)
        drawPath(scaled, color, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
    }
}
