package com.kazemieh.designsystem.component.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.AccentPalette
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.ThemeMode
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.accent_amber
import fintrack.core.designsystem.generated.resources.accent_blue
import fintrack.core.designsystem.generated.resources.accent_emerald
import fintrack.core.designsystem.generated.resources.accent_gold
import fintrack.core.designsystem.generated.resources.accent_purple
import fintrack.core.designsystem.generated.resources.accent_rose
import fintrack.core.designsystem.generated.resources.theme_plain_dark
import fintrack.core.designsystem.generated.resources.theme_plain_light
import fintrack.core.designsystem.generated.resources.theme_system_short
import org.jetbrains.compose.resources.stringResource

@Composable
fun AccentPaletteSection(
    selectedAccent: AccentPalette,
    expanded: Boolean,
    onAccentSelected: (AccentPalette) -> Unit
) {
    val defaults = listOf(AccentPalette.EMERALD, AccentPalette.AMBER, AccentPalette.PURPLE, AccentPalette.BLUE)
    val visible = if (selectedAccent in defaults) defaults else defaults.take(3) + selectedAccent
    val choices = if (expanded) visible + (AccentPalette.entries - visible) else visible
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(12.dp).selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = 4
    ) {
        choices.forEach { palette ->
            val selected = selectedAccent == palette
            val label = stringResource(accentLabelRes(palette))
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(19.dp))
                    .background(palette.swatch)
                    .semantics { contentDescription = label }
                    .selectable(selected, role = Role.RadioButton) { onAccentSelected(palette) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) Icon(Icons.Default.Check, null, tint = Color.White)
            }
        }
    }
}

private fun accentLabelRes(palette: AccentPalette) = when (palette) {
    AccentPalette.EMERALD -> Res.string.accent_emerald
    AccentPalette.BLUE -> Res.string.accent_blue
    AccentPalette.PURPLE -> Res.string.accent_purple
    AccentPalette.AMBER -> Res.string.accent_amber
    AccentPalette.ROSE -> Res.string.accent_rose
    AccentPalette.GOLD -> Res.string.accent_gold
}

@Composable
fun ThemeGrid(
    selectedTheme: AppTheme,
    onThemeSelected: (AppTheme) -> Unit,
    mode: ThemeMode = ThemeMode.MANUAL,
    onSystem: (() -> Unit)? = null
) {
    val colors = LocalFintrackColors.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.outlineVariant).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        val options = if (onSystem != null) AppTheme.entries + null else AppTheme.entries
        options.forEach { theme ->
            val selected = if (mode == ThemeMode.SYSTEM) theme == null
                else theme == selectedTheme && mode == ThemeMode.MANUAL
            Box(
                modifier = Modifier.weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (selected) colors.action else MaterialTheme.colorScheme.outlineVariant)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { if (theme == null) onSystem?.invoke() else onThemeSelected(theme) }
                    ).heightIn(min = 40.dp).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                FintrackBodyMediumText(
                    text = stringResource(when (theme) {
                        AppTheme.PLAIN_LIGHT -> Res.string.theme_plain_light
                        AppTheme.PLAIN_DARK -> Res.string.theme_plain_dark
                        null -> Res.string.theme_system_short
                    }),
                    color = if (selected) colors.onAction else colors.text2,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
