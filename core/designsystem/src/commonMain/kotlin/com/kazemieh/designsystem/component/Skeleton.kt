package com.kazemieh.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
) {
    val surfaceColors = LocalFintrackColors.current
    Spacer(
        modifier = modifier
            .clip(shape)
            .background(surfaceColors.raisedSurface)
    )
}

/** A single skeleton row shaped like a transaction/entity list item. */
@Composable
fun SkeletonListRow(modifier: Modifier = Modifier) {
    val space = LocalSpacing.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = space.small),
        horizontalArrangement = Arrangement.spacedBy(space.small)
    ) {
        SkeletonBox(
            modifier = Modifier.size(44.dp),
            shape = androidx.compose.foundation.shape.CircleShape
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.5f).height(14.dp))
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.3f).height(12.dp))
        }
        SkeletonBox(modifier = Modifier.width(60.dp).height(20.dp))
    }
}

/** A vertical stack of [count] [SkeletonListRow]s, for list loading states. */
@Composable
fun SkeletonList(modifier: Modifier = Modifier, count: Int = 6) {
    Column(modifier = modifier.fillMaxWidth()) {
        repeat(count) {
            SkeletonListRow()
        }
    }
}
