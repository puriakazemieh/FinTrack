package com.kazemieh.backup_export

import com.kazemieh.common.model.*
import com.kazemieh.common.util.SecurityUtils
import com.kazemieh.domain.repository.BackupData
import com.kazemieh.domain.repository.BackupRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class BackupFileInfo(val timestamp: Long, val transactionCount: Int)

class BackupManager(
    private val backupRepository: BackupRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportToJson(encrypt: Boolean = true): String {
        val data = backupRepository.getBackupData()
        val jsonString = json.encodeToString(data)
        return if (encrypt) SecurityUtils.encrypt(jsonString) else jsonString
    }

    fun preview(jsonString: String, encrypted: Boolean = true): BackupFileInfo {
        val data = decodeBackup(jsonString, encrypted)
        return BackupFileInfo(data.backupTimestamp, data.transactions.size)
    }

    suspend fun importFromJson(jsonString: String, encrypted: Boolean = true) {
        backupRepository.restoreBackupData(decodeBackup(jsonString, encrypted))
    }

    private fun decodeBackup(jsonString: String, encrypted: Boolean): BackupData {
        val decrypted = try {
            if (encrypted) SecurityUtils.decrypt(jsonString) else jsonString
        } catch (e: Exception) {
            jsonString // Fallback to plain if decryption fails
        }
        return json.decodeFromString<BackupData>(decrypted)
    }

    fun exportToCsv(rows: List<TransactionWithRelations>, includePeople: Boolean): String = buildString {
        fun cell(raw: String): String {
            val safe = if (raw.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$raw" else raw
            return "\"" + safe.replace("\"", "\"\"") + "\""
        }
        append("ID,Amount,Description,Date,Type,Currency")
        if (includePeople) append(",People")
        appendLine()
        for (row in rows) {
            val tx = row.transaction
            append("${tx.id},${tx.amount},${cell(tx.description.orEmpty())},${tx.timeStamp},${tx.type},${cell(tx.currencyCode)}")
            if (includePeople) append(",${cell(row.persons.joinToString { it.name })}")
            appendLine()
        }
    }
}
