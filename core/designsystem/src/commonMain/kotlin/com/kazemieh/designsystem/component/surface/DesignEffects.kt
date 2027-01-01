package com.kazemieh.designsystem.component.surface

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/** FinTrack.pen OUQwc. Pen uses RGBA, Compose uses ARGB. */
object DesignEffects {
    val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

    @Composable
    fun SheetHandle(filter: Boolean = false) {
        Box(
            Modifier.padding(top = 12.dp, bottom = 4.dp)
                .size(if (filter) 44.dp else 46.dp, 5.dp)
                .background(if (filter) Color(0xFF96ABA5) else Color(0xFFB8C6C1), RoundedCornerShape(4.dp))
        )
    }

    val sheetScrim = Color(0x8009201F)
    val filterScrim = Color(0x77001A17)
    // Match the Pen composite on the dark status inset, where Compose rounds differently.
    val darkFilterScrim = Color(0x80001817)
    val trendFill = Brush.verticalGradient(listOf(Color(0x00C4FA82), Color(0x55C4FA82)))
}

/** Close a copy so the stroke never includes the bottom and side edges. */
fun DrawScope.fillTrend(line: Path, startX: Float, endX: Float) {
    val area = Path().apply {
        addPath(line)
        lineTo(endX, size.height)
        lineTo(startX, size.height)
        close()
    }
    drawPath(area, DesignEffects.trendFill)
}
