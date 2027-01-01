package com.kazemieh.network.service

import com.kazemieh.domain.repository.BackupData
import com.kazemieh.network.SyncConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess

class SyncService(private val client: HttpClient) {

    /** Authenticate a read-only, empty delta request without touching the saved configuration. */
    suspend fun testConnection(url: String, token: String): Boolean {
        val base = url.trim().trimEnd('/')
        if (!base.startsWith("https://", ignoreCase = true) || token.isBlank()) return false
        val response = client.get("$base/download") {
            parameter("userId", SyncConfig.userId)
            parameter("since", Long.MAX_VALUE)
            header("X-API-Key", token.trim())
        }
        if (response.status.value !in 200..299) return false
        response.body<BackupData>()
        return true
    }

    suspend fun uploadBackup(userId: String, data: BackupData) {
        val response = client.post("${SyncConfig.baseUrl}/upload") {
            parameter("userId", userId)
            header("X-API-Key", SyncConfig.apiKey)
            contentType(ContentType.Application.Json)
            setBody(data)
        }
        check(response.status.isSuccess()) { "HTTP ${response.status.value}" }
    }

    suspend fun downloadBackup(userId: String, since: Long? = null): BackupData {
        val response = client.get("${SyncConfig.baseUrl}/download") {
            parameter("userId", userId)
            if (since != null) parameter("since", since)
            header("X-API-Key", SyncConfig.apiKey)
        }
        check(response.status.isSuccess()) { "HTTP ${response.status.value}" }
        return response.body()
    }
}
