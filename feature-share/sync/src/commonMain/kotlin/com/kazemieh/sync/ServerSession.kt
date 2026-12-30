package com.kazemieh.sync

import com.kazemieh.domain.repository.PreferenceRepository
import com.kazemieh.domain.repository.SyncSessionRepository
import com.kazemieh.network.SyncConfig

internal class ServerSession(private val preferences: PreferenceRepository) : SyncSessionRepository {
    override fun hasCredential() = preferences.getString(SyncConfig.PREF_TOKEN, "").isNotBlank()

    override fun signOut() {
        SyncConfig.apply("", "", false)
        preferences.putBoolean(SyncConfig.PREF_ENABLED, false)
        preferences.remove(SyncConfig.PREF_TOKEN)
    }
}
