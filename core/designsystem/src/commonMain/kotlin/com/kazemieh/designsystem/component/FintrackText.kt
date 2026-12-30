package com.kazemieh.designsystem.component


import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.kazemieh.designsystem.currentFontFamily

import com.kazemieh.designsystem.LocalFintrackColors

@Composable
fun FintrackBodyMediumText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.bodyMedium.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.bodyMedium.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.bodyMedium.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackDisplayLargeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.displayLarge.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.displayLarge.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.displayLarge.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackDisplayMediumText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.displayMedium.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.displayMedium.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.displayMedium.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackDisplaySmallText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.displaySmall.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.displaySmall.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.displaySmall.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackHeadlineLargeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.headlineLarge.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.headlineLarge.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.headlineLarge.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackHeadlineMediumText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.headlineMedium.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.headlineMedium.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.headlineMedium.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackHeadlineSmallText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.headlineSmall.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.headlineSmall.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.headlineSmall.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackTitleLargeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.titleLarge.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.titleLarge.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.titleLarge.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackTitleMediumText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.titleMedium.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.titleMedium.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.titleMedium.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackTitleSmallText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.titleSmall.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.titleSmall.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.titleSmall.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackBodyLargeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.bodyLarge.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.bodyLarge.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.bodyLarge.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackBodyMediumText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.bodyMedium.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.bodyMedium.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.bodyMedium.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackBodySmallText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text2,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.bodySmall.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.bodySmall.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.bodySmall.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackLabelLargeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.labelLarge.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.labelLarge.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.labelLarge.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackLabelMediumText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text2,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.labelMedium.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.labelMedium.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.labelMedium.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun FintrackLabelSmallText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFintrackColors.current.text3,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    style: TextStyle = MaterialTheme.typography.labelSmall.copy(
        color = color,
        fontSize = fontSize.takeUnless { it == TextUnit.Unspecified } ?: MaterialTheme.typography.labelSmall.fontSize,
        fontWeight = fontWeight ?: MaterialTheme.typography.labelSmall.fontWeight,
        fontFamily = currentFontFamily()
    ),
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}
