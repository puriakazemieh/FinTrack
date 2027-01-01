@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kazemieh.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.AppLanguage
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.SheetFrame
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun LanguageSettingsBottomSheet(
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetFrame(
        title = stringResource(Res.string.title_language_settings),
        onDismiss = onDismiss,
        closeAtEnd = true,
    ) {
        RecordGroup {
            Column(Modifier.selectableGroup()) {
                AppLanguage.entries.forEach { language ->
                    val label = when (language) {
                        AppLanguage.PERSIAN -> Res.string.label_persian
                        AppLanguage.ENGLISH -> Res.string.label_english
                        AppLanguage.GERMAN -> Res.string.label_german
                    }
                    val selected = language == selectedLanguage
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 54.dp)
                            .selectable(selected, role = Role.RadioButton) { onLanguageSelected(language) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FintrackBodyLargeText(stringResource(label), Modifier.weight(1f))
                        if (selected) Icon(DesignIcons.Check, null, tint = LocalFintrackColors.current.accent)
                    }
                }
            }
        }
    }
}
