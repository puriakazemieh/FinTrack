package com.kazemieh.fintrack


import android.app.Application
import android.content.res.Configuration
import android.os.LocaleList
import com.kazemieh.designsystem.AppLanguage
import com.kazemieh.domain.usecase.PreferenceUseCases
import com.kazemieh.preferences.FinTrackPreferences
import java.util.Locale
import com.kazemieh.composeApp.initKoin
import com.kazemieh.common.analytics.CrashReporter
import com.kazemieh.domain.notification.NotificationManager
import com.kazemieh.fixed_expense.FixedExpenseWorker
import com.kazemieh.sync.SyncWorker
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.setResourceReaderAndroidContext

class FinTrackApplication : Application() {

    private val notificationManager: NotificationManager by inject()
    private val crashReporter: CrashReporter by inject()
    private val preferenceUseCases: PreferenceUseCases by inject()

    @OptIn(ExperimentalResourceApi::class)
    override fun onCreate() {
        super.onCreate()

        // Channels read Compose strings before UI exists, including when provider initialization is unavailable.
        setResourceReaderAndroidContext(applicationContext)

        initKoin {
            androidContext(this@FinTrackApplication)
            modules(com.kazemieh.fintrack.di.appModule)
        }

        // Workers and channel creation may run before Compose applies the saved app language.
        restoreSavedAppLocale()

        crashReporter.setCustomKey("app_version", BuildConfig.VERSION_NAME)
        crashReporter.setCustomKey("distribution", BuildConfig.FLAVOR)
        crashReporter.setCustomKey("is_debug", BuildConfig.DEBUG.toString())
        crashReporter.log("application_initialized")

        notificationManager.createChannels()
        com.kazemieh.notifications.BalanceAlertWorker.bind(this, preferenceUseCases)
        SyncWorker.enqueuePeriodicWork(this)
        FixedExpenseWorker.enqueuePeriodicWork(this)
        com.kazemieh.sms_reader.IgnoredSmsCleanupWorker.enqueuePeriodicWork(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        restoreSavedAppLocale()
    }

    private fun restoreSavedAppLocale() {
        // Display configuration updates can replace LocaleList without restarting Application.
        // Compose resources and background workers must keep using the saved app language.
        val language = AppLanguage.fromLanguageTag(preferenceUseCases.getStringPreference(
            FinTrackPreferences.PREF_LANGUAGE, AppLanguage.PERSIAN.languageTag
        ))
        val locale = Locale.forLanguageTag(language.languageTag)
        Locale.setDefault(locale)
        LocaleList.setDefault(LocaleList(locale))
    }
}
