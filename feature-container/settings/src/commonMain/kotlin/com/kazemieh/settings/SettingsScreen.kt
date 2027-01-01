package com.kazemieh.settings

import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalAppTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.kazemieh.designsystem.component.surface.HeaderIcon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.DesignEffects
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackBodyLargeText
import com.kazemieh.designsystem.component.FintrackBodyMediumText
import com.kazemieh.designsystem.component.FintrackBodySmallText
import com.kazemieh.designsystem.component.FintrackLabelSmallText
import com.kazemieh.designsystem.component.FintrackTitleLargeText
import com.kazemieh.designsystem.component.FintrackTitleMediumText
import com.kazemieh.designsystem.component.localizedInteger
import com.kazemieh.designsystem.component.model.UiText
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.SheetFrame
import com.kazemieh.designsystem.component.surface.Switch
import com.kazemieh.designsystem.component.surface.WidgetCard
import com.kazemieh.lock.LockEffect
import com.kazemieh.lock.LockIntent
import com.kazemieh.lock.LockMode
import com.kazemieh.lock.LockViewModel
import com.kazemieh.lock.PINScreen
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.a11y_close
import fintrack.core.designsystem.generated.resources.label_rate_app
import fintrack.core.designsystem.generated.resources.settings_footer_version
import fintrack.core.designsystem.generated.resources.settings_nav_sections
import fintrack.core.designsystem.generated.resources.settings_layout_custom
import fintrack.core.designsystem.generated.resources.label_default
import fintrack.core.designsystem.generated.resources.app_name
import fintrack.core.designsystem.generated.resources.action_logout
import fintrack.core.designsystem.generated.resources.backup_last_time
import fintrack.core.designsystem.generated.resources.backup_restore_subtitle
import fintrack.core.designsystem.generated.resources.backup_restore_title
import fintrack.core.designsystem.generated.resources.bottombar_customize_title
import fintrack.core.designsystem.generated.resources.dp_cancel
import fintrack.core.designsystem.generated.resources.footer_made_with_love
import fintrack.core.designsystem.generated.resources.label_app_lock
import fintrack.core.designsystem.generated.resources.label_calendar_fa
import fintrack.core.designsystem.generated.resources.label_contact_us
import fintrack.core.designsystem.generated.resources.label_currency
import fintrack.core.designsystem.generated.resources.label_english
import fintrack.core.designsystem.generated.resources.label_faq
import fintrack.core.designsystem.generated.resources.label_german
import fintrack.core.designsystem.generated.resources.label_gregorian
import fintrack.core.designsystem.generated.resources.label_jalali
import fintrack.core.designsystem.generated.resources.label_language
import fintrack.core.designsystem.generated.resources.label_persian
import fintrack.core.designsystem.generated.resources.label_privacy
import fintrack.core.designsystem.generated.resources.label_terms
import fintrack.core.designsystem.generated.resources.label_theme
import fintrack.core.designsystem.generated.resources.label_version_history
import fintrack.core.designsystem.generated.resources.label_whats_new
import fintrack.core.designsystem.generated.resources.lock_biometric_backup_pin
import fintrack.core.designsystem.generated.resources.manage_tools_title
import fintrack.core.designsystem.generated.resources.navigation_home
import fintrack.core.designsystem.generated.resources.navigation_setting
import fintrack.core.designsystem.generated.resources.premium_all_features_free
import fintrack.core.designsystem.generated.resources.profile_premium_title
import fintrack.core.designsystem.generated.resources.profile_stats_active_days
import fintrack.core.designsystem.generated.resources.profile_stats_tools
import fintrack.core.designsystem.generated.resources.profile_stats_transactions
import fintrack.core.designsystem.generated.resources.save_
import fintrack.core.designsystem.generated.resources.section_about
import fintrack.core.designsystem.generated.resources.section_display
import fintrack.core.designsystem.generated.resources.section_notifications
import fintrack.core.designsystem.generated.resources.section_support
import fintrack.core.designsystem.generated.resources.server_local_description
import fintrack.core.designsystem.generated.resources.server_local_title
import fintrack.core.designsystem.generated.resources.server_logout_description
import fintrack.core.designsystem.generated.resources.setting_analytics
import fintrack.core.designsystem.generated.resources.setting_fingerprint
import fintrack.core.designsystem.generated.resources.setting_hide_balance
import fintrack.core.designsystem.generated.resources.settings_backup_destinations
import fintrack.core.designsystem.generated.resources.settings_backup_overview
import fintrack.core.designsystem.generated.resources.settings_display_group
import fintrack.core.designsystem.generated.resources.settings_features_description
import fintrack.core.designsystem.generated.resources.settings_locked
import fintrack.core.designsystem.generated.resources.settings_change_pin
import fintrack.core.designsystem.generated.resources.lock_security_setup_title
import fintrack.core.designsystem.generated.resources.settings_more
import fintrack.core.designsystem.generated.resources.settings_notification_summary
import fintrack.core.designsystem.generated.resources.settings_privacy_description
import fintrack.core.designsystem.generated.resources.settings_security_group
import fintrack.core.designsystem.generated.resources.settings_tools_active
import fintrack.core.designsystem.generated.resources.settings_unlocked
import fintrack.core.designsystem.generated.resources.settings_usage_description
import fintrack.core.designsystem.generated.resources.theme_plain_dark
import fintrack.core.designsystem.generated.resources.theme_plain_light
import fintrack.core.designsystem.generated.resources.title_edit_profile
import fintrack.core.designsystem.generated.resources.title_notification_settings
import fintrack.core.designsystem.generated.resources.title_text_settings
import fintrack.core.designsystem.generated.resources.user_name_default
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.compose.viewmodel.koinViewModel as lockKoinViewModel

val LocalAppVersion = androidx.compose.runtime.staticCompositionLocalOf<String?> { null }

enum class SettingsPage { MAIN, MORE, PRIVACY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToThemeSettings: () -> Unit,
    onNavigateToCurrencySettings: () -> Unit,
    onNavigateToProfileEdit: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToFAQ: () -> Unit = {},
    onNavigateToSupport: () -> Unit = {},
    onNavigateToBackupRestore: () -> Unit = {},
    onNavigateToManageTools: () -> Unit = {},
    onCustomizeBar: () -> Unit = {},
    onCustomizeHome: () -> Unit,
    page: SettingsPage = SettingsPage.MAIN,
    onBack: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenPrivacy: () -> Unit,
    bottomTabCount: Int,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val space = LocalSpacing.current
    val uriHandler = LocalUriHandler.current

    var showLockSheet by remember { mutableStateOf(false) }
    var lockDialogMode by remember { mutableStateOf(LockMode.CREATE) }
    var shouldTriggerFingerprintAfterSetup by remember { mutableStateOf(false) }

    val lockViewModel: LockViewModel = lockKoinViewModel()
    val lockState by lockViewModel.state.collectAsStateWithLifecycle()


    LaunchedEffect(Unit) {
        viewModel.onIntent(SettingsIntent.Refresh)
        viewModel.effect.collect { effect ->
            when (effect) {
                is SettingsEffect.ShowLockPIN -> {
                    lockDialogMode = effect.mode
                    shouldTriggerFingerprintAfterSetup = effect.triggerFingerprint
                    val subtitle = if (effect.triggerFingerprint) {
                        UiText.StringResourceText(Res.string.lock_biometric_backup_pin)
                    } else null
                    lockViewModel.onIntent(LockIntent.Init(effect.mode, subtitle))
                    showLockSheet = true
                }

            }
        }
    }

    LaunchedEffect(Unit) {
        lockViewModel.effect.collect { effect ->
            when (effect) {
                is LockEffect.SuccessWithToast -> {
                    com.kazemieh.designsystem.component.SnackbarController.showMessage(effect.message)
                }
                else -> {}
            }
        }
    }

    LaunchedEffect(lockState.isLocked) {
        if (!lockState.isLocked && showLockSheet) {
            if (lockDialogMode == LockMode.CREATE || lockDialogMode == LockMode.CONFIRM) {
                viewModel.onIntent(SettingsIntent.SetLockState(true))
                if (shouldTriggerFingerprintAfterSetup) {
                    viewModel.onIntent(SettingsIntent.ToggleFingerprint)
                }
            } else if (lockDialogMode == LockMode.VERIFY_BEFORE_DISABLE) {
                viewModel.onIntent(SettingsIntent.SetLockState(false))
            }
            showLockSheet = false
        }
    }

    if (showLockSheet) {
        ModalBottomSheet(
            scrimColor = DesignEffects.sheetScrim,
            shape = DesignEffects.sheetShape,
            dragHandle = { DesignEffects.SheetHandle() },
            onDismissRequest = { showLockSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.8f)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    PINScreen(
                        state = lockState,
                        onIntent = lockViewModel::onIntent
                    )
                }
            }
        )
    }

    if (state.showTextSettingsSheet) {
        TextSettingsBottomSheet(
            currentScale = state.textScale,
            currentFont = state.textFont,
            onDigitsChanged = { viewModel.onIntent(SettingsIntent.SetDigits(it)) },
            onScaleChanged = { viewModel.onIntent(SettingsIntent.SetTextScale(it)) },
            onFontChanged = { viewModel.onIntent(SettingsIntent.SetTextFont(it)) },
            onDismiss = { viewModel.onIntent(SettingsIntent.HideTextSettingsSheet) }
        )
    }

    if (state.showLanguageSettingsSheet) {
        LanguageSettingsBottomSheet(
            selectedLanguage = state.selectedLanguage,
            onLanguageSelected = { viewModel.onIntent(SettingsIntent.SetLanguage(it)) },
            onDismiss = { viewModel.onIntent(SettingsIntent.HideLanguageSettingsSheet) }
        )
    }

    if (state.showCalendarSettingsSheet) {
        CalendarSettingsBottomSheet(
            selectedCalendarSystem = state.selectedCalendarSystem,
            onCalendarSelected = { viewModel.onIntent(SettingsIntent.SetCalendarSystem(it)) },
            onDismiss = { viewModel.onIntent(SettingsIntent.HideCalendarSettingsSheet) },
        )
    }

    state.panel?.let { panel ->
        val dismiss = { viewModel.onIntent(SettingsIntent.DismissPanel) }
        val (heading, description) = when (panel) {
            SettingsPanel.FEATURES -> Res.string.profile_premium_title to Res.string.settings_features_description
            SettingsPanel.TERMS -> Res.string.label_terms to Res.string.settings_usage_description
            SettingsPanel.PRIVACY -> Res.string.label_privacy to Res.string.settings_privacy_description
            SettingsPanel.LOGOUT -> Res.string.action_logout to Res.string.server_logout_description
            SettingsPanel.LOCAL -> Res.string.server_local_title to Res.string.server_local_description
        }
        val action = when (panel) {
            SettingsPanel.LOGOUT -> Res.string.action_logout
            SettingsPanel.LOCAL -> Res.string.backup_restore_title
            SettingsPanel.PRIVACY -> Res.string.label_privacy
            else -> Res.string.a11y_close
        }
        SheetFrame(
            title = stringResource(heading),
            closeAtEnd = true,
            onDismiss = dismiss,
            primaryButtonText = stringResource(action),
            onPrimaryClick = {
                when (panel) {
                    SettingsPanel.LOGOUT -> viewModel.onIntent(SettingsIntent.ConfirmLogout)
                    SettingsPanel.LOCAL -> { dismiss(); onNavigateToBackupRestore() }
                    SettingsPanel.PRIVACY -> { dismiss(); onOpenPrivacy() }
                    else -> dismiss()
                }
            },
            secondaryButtonText = if (panel == SettingsPanel.LOGOUT) stringResource(Res.string.dp_cancel) else null,
            onSecondaryClick = dismiss
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FintrackCard(Modifier.fillMaxWidth()) {
                    FintrackBodyMediumText(stringResource(description), color = LocalFintrackColors.current.text)
                }
            }
        }
    }

    if (page == SettingsPage.PRIVACY) {
        FintrackScreen(title = stringResource(Res.string.label_privacy), onBack = onBack) {
            Column(Modifier.fillMaxSize().padding(horizontal = space.pageInset)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val colors = LocalFintrackColors.current
                    Column(
                        Modifier.fillMaxWidth().background(colors.balanceSurface, RoundedCornerShape(22.dp))
                            .padding(22.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(DesignIcons.ShieldCheck, null, Modifier.size(45.dp), tint = colors.highlight)
                        FintrackTitleMediumText(
                            text = stringResource(
                                if (state.isLockEnabled) Res.string.settings_locked else Res.string.settings_unlocked
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onBalance
                        )
                    }
                    RecordGroup { PrivacyControls(state, viewModel::onIntent) }
                    RecordGroup {
                        SettingItem(
                            stringResource(Res.string.settings_change_pin), DesignIcons.Lock,
                            onClick = {
                                if (state.isLockEnabled) {
                                    lockDialogMode = LockMode.VERIFY_BEFORE_CHANGE
                                    lockViewModel.onIntent(LockIntent.Init(lockDialogMode))
                                    showLockSheet = true
                                } else viewModel.onIntent(SettingsIntent.ToggleLock)
                            }
                        )
                        SettingItem(
                            stringResource(Res.string.lock_security_setup_title), DesignIcons.ShieldCheck,
                            onClick = {
                                if (state.isLockEnabled) {
                                    lockDialogMode = LockMode.VERIFY_BEFORE_SECURITY_SETUP
                                    lockViewModel.onIntent(LockIntent.Init(lockDialogMode))
                                    showLockSheet = true
                                } else viewModel.onIntent(SettingsIntent.ToggleLock)
                            }
                        )
                    }
                }
                FintrackButton(stringResource(Res.string.save_),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 54.dp),
                    onClick = onBack)
            }
        }
        return
    }

    if (page == SettingsPage.MORE) {
        FintrackScreen(title = stringResource(Res.string.settings_more), onBack = onBack) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = space.pageInset, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsGroup(stringResource(Res.string.section_display)) {
                    DisplayControls(state, viewModel::onIntent, compact = true)
                    RecordRow(stringResource(Res.string.navigation_home), onClick = onCustomizeHome) {
                        FintrackBodyMediumText(stringResource(
                            if (state.homeCustomized) Res.string.settings_layout_custom else Res.string.label_default
                        ), fontWeight = FontWeight.SemiBold)
                    }
                    RecordRow(stringResource(Res.string.bottombar_customize_title), onClick = onCustomizeBar) {
                        FintrackBodyMediumText(stringResource(Res.string.settings_nav_sections, localizedInteger(bottomTabCount)),
                            fontWeight = FontWeight.SemiBold)
                    }
                }
                SettingsGroup(stringResource(Res.string.section_support)) {
                    SettingItem(
                        title = stringResource(Res.string.label_faq),
                        icon = DesignIcons.CircleHelp,
                        onClick = onNavigateToFAQ
                    )
                    SettingItem(
                        title = stringResource(Res.string.label_contact_us),
                        icon = DesignIcons.Headphones,
                        onClick = onNavigateToSupport
                    )
                }
            }
        }
        return
    }

    FintrackScreen(
        title = stringResource(Res.string.navigation_setting),
        trailingContent = {
            HeaderIcon(DesignIcons.ShieldCheck, stringResource(Res.string.label_privacy), onOpenPrivacy)
            HeaderIcon(DesignIcons.Ellipsis, stringResource(Res.string.settings_more), onOpenMore)
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = space.pageInset),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 100.dp)
        ) {
            item { ProfileHero(state, onNavigateToProfileEdit) }
            item { BackupSummary(state.lastSyncTime, onNavigateToBackupRestore) }
            item {
                SettingsGroup(stringResource(Res.string.settings_display_group)) {
                    SettingItem(
                        title = stringResource(Res.string.label_theme),
                        icon = DesignIcons.Palette,
                        value = stringResource(
                            if (LocalAppTheme.current.isDark) Res.string.theme_plain_dark else Res.string.theme_plain_light
                        ),
                        onClick = onNavigateToThemeSettings
                    )
                    SettingItem(
                        title = stringResource(Res.string.label_currency),
                        icon = DesignIcons.Coins,
                        value = getCurrencyDisplayName(state.selectedCurrency),
                        onClick = onNavigateToCurrencySettings
                    )
                    SettingItem(
                        title = stringResource(Res.string.manage_tools_title),
                        icon = DesignIcons.LayoutGrid,
                        value = stringResource(Res.string.settings_tools_active, localizedInteger(state.toolCount)),
                        onClick = onNavigateToManageTools
                    )
                    DisplayControls(state, viewModel::onIntent)
                }
            }
            item {
                SettingsGroup(stringResource(Res.string.settings_security_group)) {
                    PrivacyControls(state, viewModel::onIntent)
                }
            }

            item {
                SettingsGroup(stringResource(Res.string.section_notifications)) {
                    SettingItem(
                        title = stringResource(Res.string.title_notification_settings),
                        icon = DesignIcons.Bell,
                        value = stringResource(Res.string.settings_notification_summary),
                        onClick = onNavigateToNotifications
                    )

                }
            }

            item {
                SettingsGroup(stringResource(Res.string.section_support)) {
                    SettingItem(
                        title = stringResource(Res.string.label_faq),
                        icon = DesignIcons.CircleHelp,
                        onClick = onNavigateToFAQ
                    )
                    SettingItem(
                        title = stringResource(Res.string.label_contact_us),
                        icon = DesignIcons.Headphones,
                        onClick = onNavigateToSupport
                    )
                    SettingItem(
                        title = stringResource(Res.string.label_whats_new),
                        icon = DesignIcons.Sparkles,
                        onClick = {
                            runCatching { uriHandler.openUri(ProfileLinks.RELEASES + "/latest") }
                                .onFailure { viewModel.onIntent(SettingsIntent.LinkFailed) }
                        }
                    )
                    SettingItem(
                        title = stringResource(Res.string.label_rate_app),
                        icon = DesignIcons.Star,
                        onClick = {
                            runCatching { uriHandler.openUri(ProfileLinks.RATE) }
                                .onFailure { viewModel.onIntent(SettingsIntent.LinkFailed) }
                        }
                    )
                }
            }
            item {
                PremiumStatusCard(onInfoClick = { viewModel.onIntent(SettingsIntent.ShowPremiumInfo) })
            }

            item {
                SettingsGroup(stringResource(Res.string.section_about)) {
                    SettingItem(
                        title = stringResource(Res.string.label_terms),
                        icon = DesignIcons.FileText,
                        onClick = { viewModel.onIntent(SettingsIntent.ShowTerms) }
                    )
                    SettingItem(
                        title = stringResource(Res.string.label_privacy),
                        icon = DesignIcons.ShieldCheck,
                        onClick = { viewModel.onIntent(SettingsIntent.ShowPrivacyInfo) }
                    )
                    SettingItem(
                        title = stringResource(Res.string.label_version_history),
                        value = LocalAppVersion.current,
                        icon = DesignIcons.CalendarDays,
                        onClick = {
                            runCatching { uriHandler.openUri(ProfileLinks.RELEASES) }
                                .onFailure { viewModel.onIntent(SettingsIntent.LinkFailed) }
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(space.medium))
                LogoutButton(onClick = { viewModel.onIntent(SettingsIntent.Logout) })
                Spacer(modifier = Modifier.height(space.medium))
                val version = LocalAppVersion.current
                Text(
                    text = if (version != null) stringResource(Res.string.settings_footer_version,
                        stringResource(Res.string.app_name), com.kazemieh.designsystem.component.localizedDigits(version))
                    else stringResource(Res.string.app_name),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(space.extraLarge))
            }
        }
    }
}

@Composable
fun ProfileHero(
    state: SettingsState,
    onEditClick: () -> Unit
) {
    val fullName = if (state.firstName.isNotEmpty() || state.lastName.isNotEmpty()) {
        "${state.firstName} ${state.lastName}".trim()
    } else {
        stringResource(Res.string.user_name_default)
    }
    val contactInfo = state.email.ifEmpty { state.phone }

    val colors = LocalFintrackColors.current
    Column(
        Modifier.fillMaxWidth().background(colors.balanceSurface, RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(21.dp)).background(colors.highlight),
                contentAlignment = Alignment.Center
            ) {
                val bitmap = remember(state.avatar) {
                    state.avatar?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
                }
                if (bitmap != null) {
                    Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(DesignIcons.User, null, Modifier.size(30.dp), tint = colors.balanceSurface)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                FintrackTitleMediumText(
                    fullName, color = colors.onBalance, fontSize = 20.sp,
                    fontWeight = FontWeight(750), maxLines = 2
                )
                if (contactInfo.isNotBlank()) FintrackBodySmallText(
                    contactInfo, color = colors.onBalanceSecondary, fontSize = 13.sp,
                    fontWeight = FontWeight.Medium, maxLines = 1
                )
            }
            IconButton(onClick = onEditClick, modifier = Modifier.offset(x = 12.dp).size(44.dp)) {
                Icon(DesignIcons.Pencil, stringResource(Res.string.title_edit_profile),
                    Modifier.size(19.dp), tint = colors.onBalance)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                state.transactionCount to Res.string.profile_stats_transactions,
                state.activeDays to Res.string.profile_stats_active_days,
                state.toolCount to Res.string.profile_stats_tools
            ).forEach { (value, label) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    FintrackTitleMediumText(
                        localizedInteger(value), color = colors.onBalance, fontSize = 20.sp,
                        fontWeight = FontWeight(750)
                    )
                    FintrackLabelSmallText(
                        stringResource(label), color = colors.onBalanceSecondary, fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyControls(state: SettingsState, onIntent: (SettingsIntent) -> Unit) {
    SettingItem(
        title = stringResource(Res.string.label_app_lock),
        icon = DesignIcons.Lock,
        on = state.isLockEnabled,
        onToggle = {
            onIntent(SettingsIntent.ToggleLock)
        }
    )
    SettingItem(
        title = stringResource(Res.string.setting_fingerprint),
        icon = DesignIcons.Fingerprint,
        on = state.isFingerprintEnabled,
        onToggle = {
            onIntent(SettingsIntent.ToggleFingerprint)
        }
    )
    SettingItem(
        title = stringResource(Res.string.setting_hide_balance),
        icon = DesignIcons.EyeOff,
        on = state.isBalanceHidden,
        onToggle = { onIntent(SettingsIntent.ToggleHideBalance) }
    )
    SettingItem(
        title = stringResource(Res.string.setting_analytics),
        icon = DesignIcons.Globe,
        on = state.isAnalyticsEnabled,
        onToggle = { onIntent(SettingsIntent.ToggleAnalytics) }
    )
}

@Composable
private fun DisplayControls(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    compact: Boolean = false
) {
    val language = when (state.selectedLanguage) {
        com.kazemieh.designsystem.AppLanguage.PERSIAN -> stringResource(Res.string.label_persian)
        com.kazemieh.designsystem.AppLanguage.ENGLISH -> stringResource(Res.string.label_english)
        com.kazemieh.designsystem.AppLanguage.GERMAN -> stringResource(Res.string.label_german)
    }
    val calendar = when (state.selectedCalendarSystem) {
        com.kazemieh.designsystem.CalendarSystem.JALALI -> stringResource(Res.string.label_jalali)
        com.kazemieh.designsystem.CalendarSystem.GREGORIAN -> stringResource(Res.string.label_gregorian)
    }
    val openLanguage = { onIntent(SettingsIntent.ShowLanguageSettingsSheet) }
    val openCalendar = { onIntent(SettingsIntent.ShowCalendarSettingsSheet) }
    if (compact) {
        RecordRow(stringResource(Res.string.label_language), onClick = openLanguage) {
            FintrackBodyMediumText(language, fontWeight = FontWeight.SemiBold)
        }
        RecordRow(stringResource(Res.string.label_calendar_fa), onClick = openCalendar) {
            FintrackBodyMediumText(calendar, fontWeight = FontWeight.SemiBold)
        }
        RecordRow(stringResource(Res.string.title_text_settings), onClick = {
            onIntent(SettingsIntent.ShowTextSettingsSheet)
        }) {
            FintrackBodyMediumText(state.textScale.settingsLabel(), fontWeight = FontWeight.SemiBold)
        }
    } else {
        TextControl(state, onIntent)
        SettingItem(stringResource(Res.string.label_language), DesignIcons.Languages, language, onClick = openLanguage)
        SettingItem(stringResource(Res.string.label_calendar_fa), DesignIcons.CalendarDays, calendar, onClick = openCalendar)
    }
}

@Composable
private fun TextControl(state: SettingsState, onIntent: (SettingsIntent) -> Unit) {
    SettingItem(
        title = stringResource(Res.string.title_text_settings),
        icon = DesignIcons.Type,
        value = state.textScale.settingsLabel(),
        onClick = { onIntent(SettingsIntent.ShowTextSettingsSheet) }
    )
}

@Composable
private fun BackupSummary(lastSyncTime: String?, onOpen: () -> Unit) {
    FintrackCard(Modifier.fillMaxWidth(), padding = 16.dp, onClick = onOpen) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 54.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(DesignIcons.CloudCheck, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FintrackBodyLargeText(stringResource(Res.string.backup_restore_title), fontWeight = FontWeight.Bold)
                    FintrackBodySmallText(
                        if (lastSyncTime != null) stringResource(Res.string.backup_last_time, lastSyncTime)
                        else stringResource(Res.string.backup_restore_subtitle)
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 62.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(DesignIcons.Database, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FintrackBodyLargeText(stringResource(Res.string.settings_backup_destinations), fontWeight = FontWeight.Bold)
                    FintrackBodySmallText(stringResource(Res.string.settings_backup_overview))
                }
                Icon(DesignIcons.ArrowRight, null, Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun PremiumStatusCard(onInfoClick: () -> Unit) {
    val colors = LocalFintrackColors.current
    FintrackCard(Modifier.fillMaxWidth(), padding = 16.dp, onClick = onInfoClick) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer,
                RoundedCornerShape(17.dp)), contentAlignment = Alignment.Center) {
                Icon(DesignIcons.Star, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FintrackBodyLargeText(stringResource(Res.string.profile_premium_title), fontWeight = FontWeight.Bold)
                FintrackBodyMediumText(stringResource(Res.string.premium_all_features_free), color = colors.text2)
            }
            Icon(DesignIcons.ArrowRight, null, Modifier.size(18.dp), tint = colors.text2)
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FintrackTitleMediumText(text = title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        RecordGroup(content = content)
    }
}

@Composable
private fun SettingItem(
    title: String,
    icon: ImageVector,
    value: String? = null,
    on: Boolean? = null,
    onToggle: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val rowModifier = when {
        on != null && onToggle != null -> Modifier.toggleable(
            value = on,
            role = Role.Switch,
            onValueChange = { onToggle(!on) }
        )
        onClick != null -> Modifier.clickable(role = Role.Button, onClick = onClick)
        else -> Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(rowModifier)
            .heightIn(min = if (on == null) 62.dp else 51.dp)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (on == null) {
            Box(
                Modifier.size(38.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            FintrackBodyLargeText(text = title, fontWeight = FontWeight.SemiBold)
            if (value != null) FintrackBodySmallText(text = value)
        }
        if (on != null && onToggle != null) {
            Switch(on = on, onToggle = onToggle, interactive = false)
        } else if (onClick != null) {
            Icon(
                imageVector = DesignIcons.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LogoutButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(18.dp))
            .background(scheme.errorContainer).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(20.dp), tint = scheme.onErrorContainer)
        FintrackBodyLargeText(
            text = stringResource(Res.string.action_logout),
            color = scheme.onErrorContainer,
            fontWeight = FontWeight.Bold
        )
    }
}

private object ProfileLinks {
    const val RELEASES = "https://github.com/puriakazemieh/FinTrack/releases"
    const val RATE = "https://play.google.com/store/apps/details?id=com.kazemieh.fintrack"
}
