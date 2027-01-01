package com.kazemieh.settings

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.kazemieh.designsystem.component.surface.FintrackCard
import fintrack.core.designsystem.generated.resources.label_preview
import fintrack.core.designsystem.generated.resources.number_digits
import fintrack.core.designsystem.generated.resources.label_small
import fintrack.core.designsystem.generated.resources.label_medium
import fintrack.core.designsystem.generated.resources.label_large
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordSwitch
import fintrack.core.designsystem.generated.resources.settings_preview_title
import fintrack.core.designsystem.generated.resources.settings_preview_details
import fintrack.core.designsystem.generated.resources.settings_preview_amount
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.Tabs
import fintrack.core.designsystem.generated.resources.plan_apply
import fintrack.core.designsystem.generated.resources.plan_digits
import fintrack.core.designsystem.generated.resources.plan_standard
import fintrack.core.designsystem.generated.resources.settings_more
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.TextScale
import com.kazemieh.designsystem.TextFont
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.surface.SheetFrame
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.confirm
import fintrack.core.designsystem.generated.resources.label_font_app
import fintrack.core.designsystem.generated.resources.label_font_sahel
import fintrack.core.designsystem.generated.resources.label_font_shabnam
import fintrack.core.designsystem.generated.resources.label_font_vazirmatn
import fintrack.core.designsystem.generated.resources.label_text_size
import fintrack.core.designsystem.generated.resources.text_scale_extra_large
import fintrack.core.designsystem.generated.resources.text_scale_extra_small
import fintrack.core.designsystem.generated.resources.title_text_settings
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TextSettingsBottomSheet(
    currentScale: TextScale,
    currentFont: TextFont,
    onDigitsChanged: (Boolean) -> Unit,
    onScaleChanged: (TextScale) -> Unit,
    onFontChanged: (TextFont) -> Unit,
    onDismiss: () -> Unit
) {
    var advanced by remember { mutableStateOf(false) }
    SheetFrame(
        title = stringResource(Res.string.title_text_settings),
        onDismiss = onDismiss,
        closeAtEnd = true,
        primaryButtonText = stringResource(Res.string.plan_apply),
        onPrimaryClick = onDismiss,
        isFullScreen = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            val colors = LocalFintrackColors.current
            FintrackCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FintrackBodyMediumText(stringResource(Res.string.label_preview), color = colors.text2)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(38.dp).background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(DesignIcons.ShoppingCart, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Column(Modifier.weight(1f)) {
                            FintrackBodyMediumText(stringResource(Res.string.settings_preview_title), fontWeight = FontWeight.SemiBold)
                            FintrackBodyMediumText(localizedDigits(stringResource(Res.string.settings_preview_details)), color = colors.text2)
                        }
                        FintrackBodyMediumText(localizedDigits(stringResource(Res.string.settings_preview_amount)),
                            color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
            val scales = listOf(TextScale.SMALL, TextScale.MEDIUM, TextScale.LARGE)
            Tabs(listOf(stringResource(Res.string.label_small), stringResource(Res.string.plan_standard),
                stringResource(Res.string.label_large)), scales.indexOf(currentScale),
                { onScaleChanged(scales[it]) })
            RecordGroup(inset = false) {
                RecordSwitch(stringResource(Res.string.plan_digits), localizedDigits("1") == "۱", onDigitsChanged)
            }
            TextButton(onClick = { advanced = !advanced }) { Text(stringResource(Res.string.settings_more)) }
            if (advanced) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(TextScale.EXTRA_SMALL, TextScale.EXTRA_LARGE).forEach { scale ->
                    val isSelected = scale == currentScale
                    val label = scale.settingsLabel()
                    FilterChip(
                        selected = isSelected,
                        onClick = { onScaleChanged(scale) },
                        label = { FintrackBodyMediumText(label) }
                    )
                }
            }
            
            HorizontalDivider()
            
            FintrackBodyMediumText(text = stringResource(Res.string.label_font_app))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextFont.entries.forEach { font ->
                    val isSelected = font == currentFont
                    val label = when (font) {
                        TextFont.VAZIRMATN -> stringResource(Res.string.label_font_vazirmatn)
                        TextFont.SHABNAM -> stringResource(Res.string.label_font_shabnam)
                        TextFont.SAHEL -> stringResource(Res.string.label_font_sahel)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                            .heightIn(min = 54.dp)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onFontChanged(font) }
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FintrackBodyMediumText(text = label)
                    }
                }
            }
            }
        }
    }
}

@Composable
internal fun TextScale.settingsLabel(): String = when (this) {
    TextScale.EXTRA_SMALL -> stringResource(Res.string.text_scale_extra_small)
    TextScale.SMALL -> stringResource(Res.string.label_small)
    TextScale.MEDIUM -> stringResource(Res.string.label_medium)
    TextScale.LARGE -> stringResource(Res.string.label_large)
    TextScale.EXTRA_LARGE -> stringResource(Res.string.text_scale_extra_large)
}
