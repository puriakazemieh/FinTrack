package com.kazemieh.data.repository

import com.kazemieh.domain.repository.BackupRepository
import com.kazemieh.domain.repository.PreferenceRepository
import com.kazemieh.domain.repository.SyncRepository
import com.kazemieh.network.SyncConfig
import com.kazemieh.network.service.SyncService

class SyncRepositoryImpl(
    private val preferences: PreferenceRepository,
    private val backupRepository: BackupRepository,
    private val syncService: SyncService
) : SyncRepository {

    override suspend fun uploadModifiedEntities() {
        // Push everything modified since the beginning; the server upserts by id.
        val delta = backupRepository.getDeltaBackupData(0L)
        if (delta.hasAnyData()) {
            syncService.uploadBackup(SyncConfig.userId, delta)
        }
    }

    override suspend fun downloadUpdates() {
        val remote = syncService.downloadBackup(SyncConfig.userId, since = null)
        backupRepository.restoreBackupData(remote)
    }

    override suspend fun syncAll() {
        SyncConfig.loadSaved(preferences)
        // Skip entirely unless a real server is configured, so the periodic background
        // worker never hits the dev URL (which fails with a cleartext-HTTP error).
        if (!SyncConfig.enabled) return
        uploadModifiedEntities()
        downloadUpdates()
    }
}
