package com.kazemieh.domain.repository

/** A saved server credential can exist even when automatic sync is switched off. */
interface SyncSessionRepository {
    fun hasCredential(): Boolean
    fun signOut()
}
