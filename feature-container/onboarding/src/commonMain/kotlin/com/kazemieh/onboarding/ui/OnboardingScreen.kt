package com.kazemieh.onboarding.ui

import com.kazemieh.designsystem.component.surface.OnboardingTrend
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.imePadding
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.ThemeMode
import com.kazemieh.designsystem.AccentPalette
import com.kazemieh.designsystem.component.surface.ThemeGrid
import com.kazemieh.designsystem.component.surface.AccentPaletteSection
import com.kazemieh.designsystem.component.surface.FinancialSummaryCard
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import com.kazemieh.designsystem.component.surface.FintrackCard
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordInput
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.AppLanguage
import com.kazemieh.designsystem.FintrackAmber
import com.kazemieh.designsystem.FintrackBlue
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.*
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.Switch
import com.kazemieh.lock.rememberBiometricAuthenticator
import com.kazemieh.notifications.ui.NotificationPermissionLauncher
import com.kazemieh.notifications.ui.SmsPermissionLauncher
import com.kazemieh.notifications.ui.PermissionStatusObserver
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val ONBOARDING_TOTAL_STEPS = 5

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = koinViewModel(),
    onFinish: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PermissionStatusObserver { viewModel.onIntent(OnboardingIntent.PermissionsObserved(it)) }

    val snackbarHostState = remember { SnackbarHostState() }
    val saveFailedMessage = stringResource(Res.string.entity_save_failed)
    LaunchedEffect(saveFailedMessage) {
        viewModel.effect.collect { effect ->
            when (effect) {
                OnboardingEffect.NavigateToDashboard -> onFinish()
                OnboardingEffect.SaveFailed -> snackbarHostState.showSnackbar(saveFailedMessage)
            }
        }
    }

    FintrackScreen {
        Box(
            modifier = Modifier.fillMaxSize()
                .padding(horizontal = LocalSpacing.current.pageInset)
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            if (state.isLoading) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(16.dp))
                    FintrackBodyLargeText(text = stringResource(Res.string.onboarding_loading))
                }
            } else {
                val title = when (state.currentStep) {
                    1 -> Res.string.onboarding_welcome_title
                    2 -> Res.string.onboarding_language_title
                    3 -> Res.string.onboarding_theme_title
                    4 -> Res.string.onboarding_permissions_title
                    else -> Res.string.onboarding_setup_title
                }
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (state.currentStep > 1) {
                            IconButton(onClick = { viewModel.onIntent(OnboardingIntent.PreviousStep) }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.a11y_back))
                            }
                        }
                        FintrackHeadlineSmallText(stringResource(title), Modifier.weight(1f))
                        TextButton(onClick = { viewModel.onIntent(OnboardingIntent.Skip) }) {
                            FintrackLabelLargeText(stringResource(Res.string.onboarding_skip))
                        }
                    }
                    OnboardingProgress(
                        currentStep = state.currentStep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                    )

                    StepContent(
                        state = state,
                        onUpdateSource = { name, balance ->
                            viewModel.onIntent(OnboardingIntent.UpdateSourceDetails(name, balance))
                        },
                        onSelectCurrency = { code ->
                            viewModel.onIntent(OnboardingIntent.SelectCurrency(code))
                        },
                        onUpdateSecurity = { question, answer ->
                            viewModel.onIntent(OnboardingIntent.UpdateSecurityDetails(question, answer))
                        },
                        onSmsReadingResult = { granted ->
                            viewModel.onIntent(OnboardingIntent.SmsPermissionResult(granted))
                        },
                        onSmsReadingEnabledChange = { enabled ->
                            viewModel.onIntent(OnboardingIntent.SetSmsReading(enabled))
                        },
                        onNotificationPermissionResult = { granted ->
                            viewModel.onIntent(OnboardingIntent.NotificationPermissionResult(granted))
                        },
                        onNotificationPermissionRequest = {
                            viewModel.onIntent(OnboardingIntent.NotificationPermissionRequested)
                        },
                        onBiometricEnabledChange = { enabled ->
                            viewModel.onIntent(OnboardingIntent.SetBiometricEnabled(enabled))
                        },
                        onSelectLanguage = { tag ->
                            viewModel.onIntent(OnboardingIntent.SelectLanguage(tag))
                        },
                        onSystem = { viewModel.onIntent(OnboardingIntent.FollowSystem) },
                        onSelectTheme = { theme ->
                            viewModel.onIntent(OnboardingIntent.SelectTheme(theme))
                        },
                        onSelectAccent = { accent ->
                            viewModel.onIntent(OnboardingIntent.SelectAccent(accent))
                        },
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.currentStep == 4) {
                            SecondaryPillButton(
                                text = stringResource(Res.string.onboarding_not_now),
                                onClick = { viewModel.onIntent(OnboardingIntent.NextStep) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        PrimaryPillButton(
                            text = if (state.currentStep == ONBOARDING_TOTAL_STEPS) {
                                stringResource(Res.string.onboarding_start)
                            } else {
                                stringResource(Res.string.onboarding_next)
                            },
                            onClick = { viewModel.onIntent(OnboardingIntent.NextStep) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp)
            )
        }
    }
}

@Composable
private fun OnboardingProgress(
    currentStep: Int,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(ONBOARDING_TOTAL_STEPS) { index ->
            val active = index < currentStep
            val fraction by animateFloatAsState(
                targetValue = if (active) 1f else 0f,
                animationSpec = tween(250)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(surfaceColors.divider)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(99.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
private fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(LocalFintrackColors.current.action)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        FintrackBodyLargeText(
            text = text,
            color = LocalFintrackColors.current.onAction,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaceColors = LocalFintrackColors.current
    Box(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(surfaceColors.cardSurface)
            .border(1.dp, surfaceColors.border, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        FintrackBodyLargeText(
            text = text,
            color = surfaceColors.text,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StepContent(
    state: OnboardingState,
    onUpdateSource: (String, String) -> Unit,
    onSelectCurrency: (String) -> Unit = {},
    onUpdateSecurity: (String, String) -> Unit,
    onSmsReadingResult: (Boolean) -> Unit,
    onNotificationPermissionResult: (Boolean) -> Unit,
    onNotificationPermissionRequest: () -> Unit,
    onBiometricEnabledChange: (Boolean) -> Unit = {},
    onSelectLanguage: (String) -> Unit = {},
    onSelectTheme: (String) -> Unit,
    onSelectAccent: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSmsReadingEnabledChange: (Boolean) -> Unit = onSmsReadingResult,
    onSystem: () -> Unit = {}
) {
    AnimatedContent(targetState = state.currentStep, modifier = modifier) { currentStep ->
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(Modifier.height(16.dp))
            when (currentStep) {
                1 -> WelcomeStep()
                2 -> LanguageSelectionStep(
                    selectedLanguageTag = state.selectedLanguage,
                    onSelectLanguage = onSelectLanguage
                )
                3 -> ThemeSelectionStep(
                    selectedTheme = state.selectedTheme,
                    onSelectTheme = onSelectTheme,
                    mode = state.themeMode,
                    onSystem = onSystem,
                    selectedAccent = state.selectedAccent,
                    onSelectAccent = onSelectAccent,
                    balance = state.sourceBalance
                )
                4 -> PermissionsStep(
                    state = state,
                    onSmsReadingResult = onSmsReadingResult,
                    onSmsReadingEnabledChange = onSmsReadingEnabledChange,
                    onNotificationPermissionResult = onNotificationPermissionResult,
                    onNotificationPermissionRequest = onNotificationPermissionRequest,
                    onBiometricEnabledChange = onBiometricEnabledChange
                )
                5 -> SetupStep(
                    name = state.sourceName,
                    balance = state.sourceBalance,
                    selectedCurrency = state.selectedCurrency,
                    securityQuestion = state.securityQuestion,
                    securityAnswer = state.securityAnswer,
                    onUpdate = onUpdateSource,
                    onSelectCurrency = onSelectCurrency,
                    onUpdateSecurity = onUpdateSecurity
                )
            }
        }
    }
}

@Composable
fun WelcomeStep() {
    val surfaceColors = LocalFintrackColors.current
    Column(
        Modifier.fillMaxWidth().background(surfaceColors.balanceSurface, MaterialTheme.shapes.large)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Image(
            painter = painterResource(Res.drawable.fintrack_logo),
            contentDescription = stringResource(Res.string.app_name),
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(76.dp).clip(RoundedCornerShape(24.dp))
        )
        OnboardingTrend()
    }
    Spacer(Modifier.height(20.dp))
    FintrackHeadlineMediumText(
        text = stringResource(Res.string.onboarding_question),
        modifier = Modifier.fillMaxWidth(),
        color = surfaceColors.text
    )
    Spacer(Modifier.height(12.dp))
    FintrackBodyLargeText(
        text = stringResource(Res.string.onboarding_welcome_desc),
        textAlign = TextAlign.Start,
        color = surfaceColors.text2
    )

    Spacer(modifier = Modifier.height(32.dp))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FeatureItem(stringResource(Res.string.onboarding_feature_sms_title), Icons.Default.Sms)
        FeatureItem(stringResource(Res.string.onboarding_feature_budget_title), Icons.Default.Notifications)
        FeatureItem(stringResource(Res.string.onboarding_feature_sync_title), Icons.Default.Sync)
    }
}

@Composable
fun LanguageSelectionStep(
    selectedLanguageTag: String,
    onSelectLanguage: (String) -> Unit
) {
    val colors = LocalFintrackColors.current
    FintrackCard(Modifier.fillMaxWidth(), padding = 0.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 7.dp).selectableGroup()) {
            AppLanguage.entries.forEach { language ->
                val selected = selectedLanguageTag == language.languageTag
                val (label, region) = when (language) {
                    AppLanguage.PERSIAN -> Res.string.label_persian to Res.string.onboarding_iran
                    AppLanguage.ENGLISH -> Res.string.label_english to Res.string.onboarding_us
                    AppLanguage.GERMAN -> Res.string.label_german to Res.string.onboarding_germany
                }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 62.dp)
                        .selectable(selected, role = Role.RadioButton) { onSelectLanguage(language.languageTag) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Language, null,
                        Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(17.dp)).padding(10.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Column(Modifier.weight(1f)) {
                        FintrackBodyMediumText(stringResource(label), fontWeight = FontWeight.Medium)
                        FintrackLabelSmallText(stringResource(region), color = colors.text2)
                    }
                    if (selected) Icon(Icons.Default.Check, null, Modifier.size(18.dp), tint = colors.action)
                }
            }
        }
    }
    SetupHint(stringResource(Res.string.onboarding_language_desc))
}

@Composable
private fun SetupHint(text: String) {
    Spacer(Modifier.height(16.dp))
    FintrackBodyMediumText(
        text, modifier = Modifier.fillMaxWidth().background(
            MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large
        ).padding(14.dp),
        color = MaterialTheme.colorScheme.onPrimaryContainer
    )
}

@Composable
fun ThemeSelectionStep(
    selectedTheme: String,
    onSelectTheme: (String) -> Unit,
    mode: ThemeMode,
    onSystem: () -> Unit,
    selectedAccent: String,
    onSelectAccent: (String) -> Unit,
    balance: String
) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FinancialSummaryCard(
            title = stringResource(Res.string.theme_balance_preview),
            value = if (com.kazemieh.designsystem.LocalHideBalance.current) "••••••"
                else balance.takeIf { it.isNotBlank() } ?: "—",
            modifier = Modifier.heightIn(min = 204.dp)
        ) { OnboardingTrend() }
        ThemeGrid(AppTheme.fromPreference(selectedTheme), { onSelectTheme(it.name) }, mode, onSystem)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FintrackBodyLargeText(
                text = stringResource(Res.string.label_accent_color),
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { expanded = !expanded }) {
                Icon(Icons.Default.MoreHoriz, stringResource(Res.string.more_details))
            }
        }
        AccentPaletteSection(AccentPalette.fromName(selectedAccent), expanded) { onSelectAccent(it.name) }
    }
}

@Composable
fun FeatureItem(text: String, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        FintrackBodyLargeText(text = text, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PermissionsStep(
    onSmsReadingResult: (Boolean) -> Unit = {},
    onNotificationPermissionResult: (Boolean) -> Unit = {},
    onNotificationPermissionRequest: () -> Unit = {},
    onBiometricEnabledChange: (Boolean) -> Unit = {},
    state: OnboardingState = OnboardingState(),
    onSmsReadingEnabledChange: (Boolean) -> Unit = onSmsReadingResult
) {
    val surfaceColors = LocalFintrackColors.current
    val biometricAuthenticator = rememberBiometricAuthenticator()
    val biometricAvailable = remember(biometricAuthenticator) {
        biometricAuthenticator.isBiometricAvailable()
    }
    val biometricTitle = stringResource(Res.string.biometric_title)
    val biometricSubtitle = stringResource(Res.string.biometric_subtitle)
    val biometricFailedText = stringResource(Res.string.biometric_failed)
    var biometricError by remember { mutableStateOf<String?>(null) }
    var triggerPermission by remember { mutableStateOf(false) }
    var triggerSmsPermission by remember { mutableStateOf(false) }

    NotificationPermissionLauncher(
        trigger = triggerPermission,
        onResult = { granted ->
            triggerPermission = false
            onNotificationPermissionResult(granted)
        }
    )

    SmsPermissionLauncher(
        trigger = triggerSmsPermission,
        onResult = { granted ->
            triggerSmsPermission = false
            onSmsReadingResult(granted)
        }
    )

    FintrackTitleLargeText(
        text = stringResource(Res.string.onboarding_permission_question),
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(16.dp))
    Column(Modifier.fillMaxWidth().background(surfaceColors.cardSurface, MaterialTheme.shapes.large)
        .padding(horizontal = 6.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PermissionToggleItem(
            title = stringResource(Res.string.onboarding_perm_sms_title),
            desc = stringResource(Res.string.onboarding_perm_sms_desc),
            icon = Icons.Default.Sms,
            color = MaterialTheme.colorScheme.primary,
            checked = state.smsPermissionGranted && state.smsReadingEnabled,
            onToggle = { enabled ->
                if (enabled) triggerSmsPermission = true else {
                    onSmsReadingEnabledChange(false)
                }
            }
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PermissionToggleItem(
                title = stringResource(Res.string.onboarding_perm_notif_title),
                desc = stringResource(Res.string.onboarding_perm_notif_desc),
                icon = Icons.Default.Notifications,
                color = FintrackAmber,
                checked = state.notificationsGranted,
                enabled = !state.notificationsGranted,
                onToggle = { enabled ->
                    if (enabled) {
                        onNotificationPermissionRequest()
                        triggerPermission = true
                    }
                }
            )
            if (!state.notificationsGranted) {
                FintrackLabelSmallText(
                    text = stringResource(Res.string.notif_permission_rationale),
                    color = surfaceColors.text3,
                    modifier = Modifier.padding(start = 62.dp, end = 8.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PermissionToggleItem(
                title = stringResource(Res.string.onboarding_perm_biometric_title),
                desc = stringResource(Res.string.onboarding_perm_biometric_desc),
                icon = Icons.Default.Fingerprint,
                color = FintrackBlue,
                checked = state.biometricEnabled,
                enabled = biometricAvailable || state.biometricEnabled,
                onToggle = { enabled ->
                    biometricError = null
                    if (enabled) {
                        biometricAuthenticator.authenticate(
                            title = biometricTitle,
                            subtitle = biometricSubtitle,
                            onSuccess = { onBiometricEnabledChange(true) },
                            onError = { error ->
                                biometricError = error.ifBlank { biometricFailedText }
                            }
                        )
                    } else {
                        onBiometricEnabledChange(false)
                    }
                }
            )
            biometricError?.let { msg ->
                FintrackLabelSmallText(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 62.dp, end = 8.dp)
                )
            }
        }
    }
    SetupHint(stringResource(Res.string.onboarding_permissions_desc))
}

@Composable
fun PermissionToggleItem(
    title: String,
    desc: String,
    icon: ImageVector,
    color: androidx.compose.ui.graphics.Color,
    checked: Boolean = false,
    onToggle: (Boolean) -> Unit = {},
    enabled: Boolean = true
) {
    val surfaceColors = LocalFintrackColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            FintrackBodyLargeText(text = title, fontWeight = FontWeight.Bold)
            FintrackBodySmallText(text = desc, color = surfaceColors.text3)
        }

        Switch(
            on = checked,
            onToggle = onToggle,
            enabled = enabled,
            modifier = Modifier.semantics {
                contentDescription = title
                role = Role.Switch
                toggleableState = ToggleableState(checked)
            }
        )
    }
}

@Composable
fun SetupStep(
    name: String,
    balance: String,
    selectedCurrency: String = "IRT",
    securityQuestion: String,
    securityAnswer: String,
    onUpdate: (String, String) -> Unit,
    onSelectCurrency: (String) -> Unit = {},
    onUpdateSecurity: (String, String) -> Unit
) {
    val surfaceColors = LocalFintrackColors.current
    val currencyOptions = listOf(
        "IRT" to Res.string.currency_toman_full,
        "IRR" to Res.string.currency_rial_full,
        "USD" to Res.string.currency_name_usd,
        "EUR" to Res.string.currency_name_eur
    )
    val selectedCurrencyLabel = stringResource(
        currencyOptions.firstOrNull { it.first == selectedCurrency }?.second
            ?: Res.string.currency_toman_full
    )
    val effectiveSourceName = name.trim().ifBlank { stringResource(Res.string.seed_source_cash) }

    FintrackBodyLargeText(
        text = stringResource(Res.string.onboarding_setup_desc),
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(24.dp))

    FintrackOutlinedTextField(
        value = name,
        onValueChange = { onUpdate(it, balance) },
        label = { FintrackBodyMediumText(stringResource(Res.string.onboarding_setup_source_name)) },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(14.dp))

    FintrackLabelMediumText(
        text = stringResource(Res.string.onboarding_setup_currency),
        color = surfaceColors.text3,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        currencyOptions.forEach { (code, labelRes) ->
            val selected = code == selectedCurrency
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer else surfaceColors.cardSurface
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else surfaceColors.border,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectCurrency(code) },
                contentAlignment = Alignment.Center
            ) {
                FintrackLabelMediumText(
                    text = stringResource(labelRes),
                    color = if (selected) MaterialTheme.colorScheme.primary else surfaceColors.text,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    RecordGroup {
        RecordInput(
            label = stringResource(Res.string.onboarding_setup_balance),
            value = balance,
            placeholder = stringResource(Res.string.label_zero),
            keyboard = androidx.compose.ui.text.input.KeyboardType.Number,
            transformation = NumberCommaTransformation(),
            allowNegative = true,
            allowNumberCalculator = true,
            numberMaxLength = 18,
            onChange = { onUpdate(name, it) }
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    FintrackLabelSmallText(
        text = stringResource(
            Res.string.onboarding_setup_balance_for_source,
            effectiveSourceName,
            selectedCurrencyLabel
        ),
        color = surfaceColors.text3,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
    )
}
