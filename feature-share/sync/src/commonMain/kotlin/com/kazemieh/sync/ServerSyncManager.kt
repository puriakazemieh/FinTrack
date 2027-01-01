package com.kazemieh.sync

import com.kazemieh.domain.repository.BackupRepository
import com.kazemieh.domain.repository.PreferenceRepository
import com.kazemieh.network.SyncConfig
import com.kazemieh.network.service.SyncService

class ServerSyncManager(
    private val backupRepository: BackupRepository,
    private val syncService: SyncService,
    private val preferences: PreferenceRepository
) {
    private val userId: String get() = SyncConfig.userId

    suspend fun testConnection(url: String, token: String) = syncService.testConnection(url, token)

    suspend fun syncWithServer(lastSyncTimestamp: Long): Pair<Int, Int> {
        SyncConfig.loadSaved(preferences)
        check(SyncConfig.enabled)
        // 1. Send local changes (Delta) to server
        val localChanges = backupRepository.getDeltaBackupData(lastSyncTimestamp)
        if (localChanges.hasAnyData()) {
            syncService.uploadBackup(userId, localChanges)
        }

        // 2. Download updates from server since last sync
        val remoteUpdates = syncService.downloadBackup(userId, lastSyncTimestamp)
        return backupRepository.restoreBackupData(remoteUpdates)
    }

    /** Downloads the full backup from the server and restores it locally. */
    suspend fun restoreFromServer(): Pair<Int, Int> {
        SyncConfig.loadSaved(preferences)
        check(SyncConfig.baseUrl.isNotBlank() && SyncConfig.apiKey.isNotBlank())
        val remote = syncService.downloadBackup(userId, since = null)
        return backupRepository.restoreBackupData(remote)
    }
}
