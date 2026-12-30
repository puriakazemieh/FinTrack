package com.kazemieh.sync

import com.kazemieh.domain.repository.PreferenceRepository
import com.kazemieh.network.SyncConfig
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServerSessionTest {
    @Test
    fun signOutRemovesOnlyTheCredentialAndStopsSyncEvenIfAlreadyDisabled() {
        val oldUrl = SyncConfig.baseUrl
        val oldKey = SyncConfig.apiKey
        val oldEnabled = SyncConfig.enabled
        try {
            for (enabled in listOf(true, false)) {
                val prefs = MemoryPreferences()
                val preserved = mapOf(
                    "pref_is_first_run" to false,
                    "pref_lock_enabled" to true,
                    "pref_theme" to "PLAIN_DARK",
                    SyncConfig.PREF_SERVER_URL to "https://example.invalid"
                )
                prefs.values.putAll(preserved)
                val session = ServerSession(prefs)
                assertFalse(session.hasCredential())
                prefs.putBoolean(SyncConfig.PREF_ENABLED, enabled)
                prefs.putString(SyncConfig.PREF_TOKEN, "test-token")
                SyncConfig.apply("https://example.invalid", "test-token", enabled)
                assertTrue(session.hasCredential())
                session.signOut()
                assertFalse(session.hasCredential())
                assertFalse(SyncConfig.enabled)
                assertEquals("", SyncConfig.apiKey)
                assertEquals(preserved + (SyncConfig.PREF_ENABLED to false), prefs.values.toMap())
            }
        } finally {
            SyncConfig.apply(oldUrl, oldKey, oldEnabled)
        }
    }
}

private class MemoryPreferences : PreferenceRepository {
    val values = mutableMapOf<String, Any>()
    override fun getString(key: String, defaultValue: String) = values[key] as? String ?: defaultValue
    override fun putString(key: String, value: String) { values[key] = value }
    override fun getBoolean(key: String, defaultValue: Boolean) = values[key] as? Boolean ?: defaultValue
    override fun putBoolean(key: String, value: Boolean) { values[key] = value }
    override fun getInt(key: String, defaultValue: Int) = values[key] as? Int ?: defaultValue
    override fun putInt(key: String, value: Int) { values[key] = value }
    override fun getLong(key: String, defaultValue: Long) = values[key] as? Long ?: defaultValue
    override fun putLong(key: String, value: Long) { values[key] = value }
    override fun getStringFlow(key: String, defaultValue: String) = flowOf(getString(key, defaultValue))
    override fun remove(key: String) { values.remove(key) }
    override fun clear() = error("Signing out must not erase all preferences")
}
