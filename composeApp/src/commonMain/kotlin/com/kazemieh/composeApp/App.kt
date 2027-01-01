package com.kazemieh.composeApp

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.kazemieh.asset.di.assetModule
import com.kazemieh.budget.di.budgetModule
import com.kazemieh.category.di.transactionAddCategoryModule
import com.kazemieh.category.di.transactionCategoryModule
import com.kazemieh.category.di.transactionDeleteCategoryModule
import com.kazemieh.check.di.checkModule
import com.kazemieh.common.di.commonModule
import com.kazemieh.common.MoneyPrivacy
import com.kazemieh.common.analytics.AnalyticsConsent
import com.kazemieh.dashboard.di.dashboardModule
import com.kazemieh.onboarding.di.onboardingModule
import com.kazemieh.notifications.di.notificationModule
import com.kazemieh.installment.di.installmentModule
import com.kazemieh.fixed_expense.di.fixedExpenseModule
import com.kazemieh.goals.di.goalModule
import com.kazemieh.ai_insights.di.aiInsightsModule
import com.kazemieh.notes.di.notesModule
import com.kazemieh.data.di.dataModule
import com.kazemieh.database.DatabaseInitializer
import com.kazemieh.database.di.databaseModule
import com.kazemieh.designsystem.AccentPalette
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.AppLanguage
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.designsystem.FintrackTheme
import com.kazemieh.designsystem.LocalCalendarSystem
import com.kazemieh.designsystem.LocalCurrency
import com.kazemieh.designsystem.LocalHideBalance
import com.kazemieh.designsystem.TextScale
import com.kazemieh.designsystem.TextFont
import com.kazemieh.designsystem.LocalTextFont
import com.kazemieh.designsystem.ThemeMode
import com.kazemieh.domain.di.domainModule
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.debt.di.debtModule
import com.kazemieh.financialsource.di.deleteSourceModule
import com.kazemieh.financialsource.di.transactionAddFinancialSourceModule
import com.kazemieh.financialsource.di.transactionFinancialSourceModule
import com.kazemieh.lock.LockGate
import com.kazemieh.lock.di.lockModule
import com.kazemieh.money.Currency
import com.kazemieh.network.di.networkModule
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.person.di.transactionAddPersonModule
import com.kazemieh.person.di.transactionDeletePersonModule
import com.kazemieh.person.di.transactionPersonModule
import com.kazemieh.preferences.FinTrackPreferences
import com.kazemieh.preferences.preferencesModule
import com.kazemieh.settings.di.settingsModule
import com.kazemieh.search.di.searchModule
import com.kazemieh.storage.storageModule
import com.kazemieh.tag.di.transactionAddTagModule
import com.kazemieh.tag.di.transactionDeleteTagModule
import com.kazemieh.tag.di.transactionTagModule
import com.kazemieh.tools.di.toolsModule
import com.kazemieh.transaction.di.addTransactionPresentationModule
import com.kazemieh.transaction.di.transactionDeleteViewModelModule
import com.kazemieh.transaction.di.transactionPresentationModule
import com.kazemieh.transaction.di.transactionReportViewModelModule
import com.kazemieh.transactions.di.transactionsViewModelModule
import com.kazemieh.backup_export.di.backupExportModule
import com.kazemieh.sms_reader.di.smsReaderModule
import com.kazemieh.sync.di.syncModule
import com.kazemieh.gamification.di.gamificationModule
import com.kazemieh.utilities.di.utilitiesModule
import com.kazemieh.composeApp.navigation.Screen
import fintrack.core.designsystem.generated.resources.notif_quick_add_action
import fintrack.core.designsystem.generated.resources.notif_quick_add_message
import fintrack.core.designsystem.generated.resources.notif_quick_add_title
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import shoppingModule
import kotlin.time.Clock

@Composable
fun App(versionName: String? = null) {
    val initializer = koinInject<DatabaseInitializer>()
    val preferenceUseCases = koinInject<PreferenceUseCases>()
    val notificationManager = koinInject<NotificationManager>()
    val analytics = koinInject<com.kazemieh.common.analytics.AnalyticsService>()

    var isReady by remember { mutableStateOf(false) }

    val themeFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_THEME, AppTheme.PLAIN_LIGHT.name)
    }
    val currentTheme by themeFlow.collectAsState(AppTheme.PLAIN_LIGHT.name)

    val themeModeFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_THEME_MODE, ThemeMode.MANUAL.name)
    }
    val themeMode by themeModeFlow.collectAsState(ThemeMode.MANUAL.name)

    val themeStartTimeFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_THEME_START_TIME, "20:00")
    }
    val themeStartTime by themeStartTimeFlow.collectAsState("20:00")

    val themeEndTimeFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_THEME_END_TIME, "07:00")
    }
    val themeEndTime by themeEndTimeFlow.collectAsState("07:00")

    val accentFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_ACCENT, AccentPalette.Default.name)
    }
    val accentName by accentFlow.collectAsState(AccentPalette.Default.name)

    val currencyFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_CURRENCY, "")
    }
    val currentCurrency by currencyFlow.collectAsState("")
    val customCurrencyFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_CUSTOM_CURRENCIES, "")
    }
    val customCurrencies by customCurrencyFlow.collectAsState(
        preferenceUseCases.getStringPreference(FinTrackPreferences.PREF_CUSTOM_CURRENCIES, "")
    )
    LaunchedEffect(customCurrencies) {
        val saved = runCatching {
            kotlinx.serialization.json.Json.decodeFromString<List<Currency>>(customCurrencies)
        }.getOrDefault(emptyList())
        com.kazemieh.money.CurrencyProvider.setCustomCurrencies(saved)
    }

    val hideBalanceFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_HIDE_BALANCE, "false")
    }
    val hideBalance by hideBalanceFlow.collectAsState("false")

    val analyticsConsentFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_ANALYTICS_CONSENT, AnalyticsConsent.GRANTED.name)
    }
    val analyticsConsentName by analyticsConsentFlow.collectAsState(AnalyticsConsent.GRANTED.name)

    // Older UI elements format amounts outside the shared MoneyText component.
    // Keep those paths subject to the same persisted privacy preference.
    SideEffect { MoneyPrivacy.maskAmounts = hideBalance.toBoolean() }

    LaunchedEffect(analyticsConsentName) {
        analytics.setConsent(analyticsConsentName.toAnalyticsConsent())
    }

    val textScaleFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_TEXT_SCALE, TextScale.MEDIUM.name)
    }
    val textScaleName by textScaleFlow.collectAsState(TextScale.MEDIUM.name)

    val digitPreference by remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_PERSIAN_DIGITS, "")
    }.collectAsState("")

    val textFontFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_TEXT_FONT, TextFont.VAZIRMATN.name)
    }
    val textFontName by textFontFlow.collectAsState(TextFont.VAZIRMATN.name)

    val languageFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_LANGUAGE, AppLanguage.PERSIAN.languageTag)
    }
    val languageTag by languageFlow.collectAsState(AppLanguage.PERSIAN.languageTag)

    val calendarSystemFlow = remember(preferenceUseCases) {
        preferenceUseCases.getStringFlow(FinTrackPreferences.PREF_CALENDAR_SYSTEM, CalendarSystem.JALALI.name)
    }
    val calendarSystemName by calendarSystemFlow.collectAsState(CalendarSystem.JALALI.name)

    val isSystemDark = isSystemInDarkTheme()

    LaunchedEffect(currentTheme) {
        val normalized = AppTheme.fromPreference(currentTheme).name
        if (normalized != currentTheme) {
            preferenceUseCases.setStringPreference(FinTrackPreferences.PREF_THEME, normalized)
        }
    }

    val calculatedTheme = remember(currentTheme, themeMode, isSystemDark, themeStartTime, themeEndTime) {
        val theme = AppTheme.fromPreference(currentTheme)
        val mode = try {
            ThemeMode.valueOf(themeMode)
        } catch (e: Exception) {
            ThemeMode.MANUAL
        }

        if (mode == ThemeMode.MANUAL) {
            theme
        } else {
            val shouldBeDark = when (mode) {
                ThemeMode.SYSTEM -> isSystemDark
                ThemeMode.SUNRISE_SUNSET -> isTimeInRange("18:00", "06:00")
                ThemeMode.CUSTOM_TIME -> isTimeInRange(themeStartTime, themeEndTime)
                else -> theme.isDark
            }
            if (shouldBeDark) theme.toDark() else theme.toLight()
        }
    }

    LaunchedEffect(Unit) {
        initializer.initialize()
        // Set the persisted choice before any lifecycle event is logged. Analytics is enabled by
        // default, while the Settings toggle can disable it at any time.
        analytics.setConsent(
            preferenceUseCases.getStringPreference(
                FinTrackPreferences.PREF_ANALYTICS_CONSENT,
                AnalyticsConsent.GRANTED.name
            ).toAnalyticsConsent()
        )
        notificationManager.createChannels()
        val quickAddEnabled = preferenceUseCases.getBooleanPreference(
            FinTrackPreferences.PREF_QUICK_ADD_NOTIF_ENABLED,
            false
        )
        if (quickAddEnabled && notificationManager.hasPermission()) {
            notificationManager.showQuickAddNotification(
                title = org.jetbrains.compose.resources.getString(fintrack.core.designsystem.generated.resources.Res.string.notif_quick_add_title),
                message = org.jetbrains.compose.resources.getString(fintrack.core.designsystem.generated.resources.Res.string.notif_quick_add_message),
                actionLabel = org.jetbrains.compose.resources.getString(fintrack.core.designsystem.generated.resources.Res.string.notif_quick_add_action)
            )
        }

        val lastVersion = preferenceUseCases.getStringPreference("pref_last_app_version", "")
        val currentVersion = versionName ?: "1.0.0"
        if (lastVersion.isEmpty()) {
            analytics.track(com.kazemieh.common.analytics.ProductEvent.AppInstalled)
            preferenceUseCases.setStringPreference("pref_last_app_version", currentVersion)
        } else if (lastVersion != currentVersion) {
            analytics.track(com.kazemieh.common.analytics.ProductEvent.AppUpdated)
            preferenceUseCases.setStringPreference("pref_last_app_version", currentVersion)
        }

        analytics.track(com.kazemieh.common.analytics.ProductEvent.AppOpened)

        isReady = true
    }

    LaunchedEffect(languageTag) {
        applyAppLanguage(AppLanguage.fromLanguageTag(languageTag))
    }

    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = androidx.compose.ui.unit.Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * TextScale.fromName(textScaleName).scale
    )

    CompositionLocalProvider(
        com.kazemieh.settings.LocalAppVersion provides versionName,
        LocalCurrency provides Currency.valueOf(currentCurrency.ifEmpty { "IRT" }),
        LocalHideBalance provides hideBalance.toBoolean(),
        com.kazemieh.designsystem.component.LocalPersianDigits provides digitPreference.toBooleanStrictOrNull(),
        LocalTextFont provides TextFont.fromName(textFontName),
        LocalLayoutDirection provides if (AppLanguage.fromLanguageTag(languageTag) == AppLanguage.PERSIAN)
            LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalCalendarSystem provides CalendarSystem.fromName(calendarSystemName),
        androidx.compose.ui.platform.LocalDensity provides scaledDensity
    ) {
        FintrackTheme(
            theme = calculatedTheme,
            accent = AccentPalette.fromName(accentName)
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = androidx.compose.ui.Modifier
                    .fillMaxSize()
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
            ) {
                if (isReady) {
                    val isFirstRun = preferenceUseCases.getBooleanPreference(
                        com.kazemieh.domain.usecase.SeedDataUseCase.PREF_IS_FIRST_RUN,
                        true
                    )
                    val startDestination = if (isFirstRun) Screen.Onboarding else Screen.BottomBarGraph

                    LockGate {
                        FinTrackHost(startDestination = startDestination)
                    }
                }
            }
        }
    }
}

private fun String.toAnalyticsConsent(): AnalyticsConsent =
    runCatching { AnalyticsConsent.valueOf(this) }.getOrDefault(AnalyticsConsent.GRANTED)

private fun isTimeInRange(start: String, end: String): Boolean {
    return try {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time
        val startParts = start.split(":").map { it.toInt() }
        val endParts = end.split(":").map { it.toInt() }

        val startTime = LocalTime(startParts[0], startParts[1])
        val endTime = LocalTime(endParts[0], endParts[1])
        val currentTime = LocalTime(now.hour, now.minute)

        if (startTime <= endTime) {
            currentTime in startTime..endTime
        } else {
            currentTime >= startTime || currentTime <= endTime
        }
    } catch (e: Exception) {
        false
    }
}

fun initKoin(config: KoinAppDeclaration? = null) {
    val appModule = listOf(
        commonModule,
        storageModule,
        dataModule,
        domainModule,
        databaseModule,
        transactionPresentationModule,
        addTransactionPresentationModule,
        transactionReportViewModelModule,
        transactionDeleteViewModelModule,
        transactionCategoryModule,
        transactionDeleteCategoryModule,
        transactionAddCategoryModule,
        transactionFinancialSourceModule,
        deleteSourceModule,
        transactionAddFinancialSourceModule,
        transactionAddTagModule,
        transactionDeleteTagModule,
        transactionTagModule,
        settingsModule,
        transactionPersonModule,
        debtModule,
        transactionDeletePersonModule,
        transactionAddPersonModule,
        toolsModule,
        dashboardModule,
        onboardingModule,
        transactionsViewModelModule,
        searchModule,
        preferencesModule,
        lockModule,
        notificationModule,
        budgetModule,
        installmentModule,
        aiInsightsModule,
        checkModule,
        fixedExpenseModule,
        goalModule,
        shoppingModule,
        notesModule,
        smsReaderModule,
        networkModule,
        assetModule,
        gamificationModule,
        backupExportModule,
        syncModule,
        utilitiesModule
    )
    startKoin {
        config?.invoke(this)
        modules(appModule)
    }

}
