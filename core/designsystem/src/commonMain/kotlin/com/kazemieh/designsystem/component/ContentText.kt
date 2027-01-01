package com.kazemieh.designsystem.component

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow

/** Align each paragraph with the first strong direction in its text. */
fun TextStyle.withContentAlignment(): TextStyle =
    copy(textAlign = TextAlign.Start, textDirection = TextDirection.Content)

@Composable
fun ContentText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style.withContentAlignment(),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}
