package com.kazemieh.designsystem.component

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ButtonDefaults
import com.kazemieh.designsystem.LocalFintrackColors
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.kazemieh.designsystem.LocalSpacing


@Composable
fun FintrackButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = LocalFintrackColors.current.action),
        shape = MaterialTheme.shapes.medium
    ) {
        FintrackBodyLargeText(
            text = text,
            color = if (enabled) LocalFintrackColors.current.onAction else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun FilterButton(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
    onClick: () -> Unit
) {
    val space = LocalSpacing.current
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(space.mediumLarge)
    ) {
        FintrackBodyLargeText(
            text = text,
            textAlign = textAlign,
            color = MaterialTheme.colorScheme.primary
        )
    }
}