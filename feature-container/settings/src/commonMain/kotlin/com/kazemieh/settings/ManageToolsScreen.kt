package com.kazemieh.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.common.model.ToolFeature
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.FintrackTitleSmallText
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.Switch
import com.kazemieh.designsystem.displayLabel
import com.kazemieh.notifications.ui.NotificationPermissionLauncher
import com.kazemieh.notifications.ui.SmsPermissionLauncher
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.capability_sms_title
import fintrack.core.designsystem.generated.resources.entity_save_changes
import fintrack.core.designsystem.generated.resources.manage_tools_title
import fintrack.core.designsystem.generated.resources.tools_group_assets
import fintrack.core.designsystem.generated.resources.tools_group_debt
import fintrack.core.designsystem.generated.resources.tools_group_insights
import fintrack.core.designsystem.generated.resources.tools_group_money
import fintrack.core.designsystem.generated.resources.tools_group_support
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ManageToolsScreen(
    onBack: () -> Unit,
    viewModel: ManageToolsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current

    // Turning SMS reading on first requests the RECEIVE_SMS permission; we only persist
    // the "enabled" flag when the user actually granted it. Because a detected SMS surfaces
    // as a notification, we also request POST_NOTIFICATIONS so that notification is not
    // silently dropped on Android 13+.
    var requestSmsPermission by remember { mutableStateOf(false) }
    var requestNotifPermission by remember { mutableStateOf(false) }
    NotificationPermissionLauncher(
        trigger = requestNotifPermission,
        onResult = { requestNotifPermission = false }
    )
    SmsPermissionLauncher(
        trigger = requestSmsPermission,
        onResult = { granted ->
            requestSmsPermission = false
            viewModel.onIntent(ManageToolsIntent.SetSmsReading(granted))
            if (granted) requestNotifPermission = true
        }
    )

    FintrackScreen(
        title = stringResource(Res.string.manage_tools_title),
        onBack = onBack
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = space.pageInset),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 22.dp)
        ) {
            item {
                FintrackCard(padding = 6.dp) {
                    ToolSwitch(
                        title = stringResource(Res.string.capability_sms_title),
                        height = 51.dp,
                        on = state.smsReadingEnabled,
                        onToggle = { enabled ->
                            if (enabled) {
                                requestSmsPermission = true
                            } else {
                                viewModel.onIntent(ManageToolsIntent.SetSmsReading(false))
                            }
                        }
                    )
                }
            }

            toolGroups.forEach { (title, tools) ->
                item {
                    FintrackTitleSmallText(text = stringResource(title))
                }
                item {
                    FintrackCard(padding = 6.dp) {
                        Column {
                            tools.forEach { feature ->
                                ToolSwitch(
                                    title = feature.displayLabel(),
                                    on = feature !in state.disabledTools,
                                    onToggle = { enabled ->
                                        if (enabled) requestNotifPermission = true
                                        viewModel.onIntent(ManageToolsIntent.ToggleTool(feature))
                                    }
                                )
                            }
                        }
                    }
                }
            }
            item {
                // Preferences are persisted by each intent, including on system back.
                FintrackButton(
                    stringResource(Res.string.entity_save_changes),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    onClick = onBack
                )
            }
        }
    }
}

private val toolGroups = ToolFeature.entries.groupBy { feature ->
    when (feature) {
        ToolFeature.SOURCES, ToolFeature.CATEGORIES, ToolFeature.TAGS, ToolFeature.PERSONS,
        ToolFeature.BUDGETS, ToolFeature.FIXED_EXPENSE, ToolFeature.SHOPPING, ToolFeature.NOTES,
        ToolFeature.GOALS, ToolFeature.FINANCIAL_CALENDAR, ToolFeature.NEWS -> Res.string.tools_group_money
        ToolFeature.GROUP_SPLIT, ToolFeature.LOAN_CALCULATOR, ToolFeature.INSTALLMENT, ToolFeature.DEBT, ToolFeature.CHECK -> Res.string.tools_group_debt
        ToolFeature.ASSETS, ToolFeature.FX_RATES, ToolFeature.CONVERTER -> Res.string.tools_group_assets
        ToolFeature.BALANCE_FORECAST, ToolFeature.AI_ADVISOR, ToolFeature.ACHIEVEMENTS, ToolFeature.EVENTS -> Res.string.tools_group_insights
        ToolFeature.FAQ, ToolFeature.SUPPORT -> Res.string.tools_group_support
    }
}

@Composable
private fun ToolSwitch(title: String, on: Boolean, height: Dp = 48.dp, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = height)
            .toggleable(value = on, role = Role.Switch, onValueChange = onToggle)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FintrackBodyLargeText(text = title, modifier = Modifier.weight(1f))
        Switch(on = on, onToggle = onToggle, interactive = false)
    }
}
