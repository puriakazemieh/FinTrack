package com.kazemieh.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors

@Composable
fun CircularProgress(
    progress: Float,
    modifier: Modifier = Modifier.size(116.dp)
) {
    val surfaceColors = LocalFintrackColors.current
    Canvas(modifier = modifier) {
        drawCircle(
            color = surfaceColors.border,
            style = Stroke(width = 4.dp.toPx())
        )
        drawArc(
            color = surfaceColors.accent,
            startAngle = -90f,
            sweepAngle = progress * 360f,
            useCenter = false,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
