package com.kazemieh.storage

import com.kazemieh.common.ImageStorage
import kotlinx.coroutines.suspendCancellableCoroutine
import org.khronos.webgl.Int8Array
import org.khronos.webgl.Uint8Array
import web.events.EventHandler
import web.idb.IDBDatabase
import web.idb.IDBTransactionMode
import web.idb.IDBValidKey
import web.idb.indexedDB
import web.idb.readonly
import web.idb.readwrite
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.js.Date

actual class ImageStorageImpl : ImageStorage {
    private val dbName = "fintrack_db"
    private val storeName = "images"
    private val version = 1.0

    private suspend fun getDatabase(): IDBDatabase = suspendCancellableCoroutine { continuation ->
        val request = indexedDB.open(dbName, version)
        request.onupgradeneeded = EventHandler {
            val db = request.result
            if (!db.objectStoreNames.contains(storeName)) {
                db.createObjectStore(storeName)
            }
        }
        request.onsuccess = EventHandler {
            continuation.resume(request.result)
        }
        request.onerror = EventHandler {
            continuation.resumeWithException(Exception("Failed to open IndexedDB"))
        }
    }

    actual override suspend fun saveImage(bytes: ByteArray): String {
        val id = "photo_${Date.now()}_${(0..1000).random()}.jpg"
        val db = getDatabase()
        return suspendCancellableCoroutine { continuation ->
            val transaction = db.transaction(storeName, IDBTransactionMode.readwrite)
            val store = transaction.objectStore(storeName)
            val request = store.put(bytes.toUint8Array().asDynamic(), IDBValidKey(id))
            request.onsuccess = EventHandler { continuation.resume(id) }
            request.onerror = EventHandler { continuation.resumeWithException(Exception("Failed to save image")) }
        }
    }

    actual override suspend fun loadImage(path: String): ByteArray? {
        val db = getDatabase()
        return suspendCancellableCoroutine { continuation ->
            val transaction = db.transaction(storeName, IDBTransactionMode.readonly)
            val store = transaction.objectStore(storeName)
            val request = store.get(IDBValidKey(path))
            request.onsuccess = EventHandler {
                val result = request.result
                if (result != null && result is Uint8Array) {
                    continuation.resume(result.toByteArray())
                } else {
                    continuation.resume(null)
                }
            }
            request.onerror = EventHandler {
                continuation.resume(null)
            }
        }
    }

    actual override suspend fun deleteImage(path: String) {
        val db = getDatabase()
        suspendCancellableCoroutine { continuation ->
            val transaction = db.transaction(storeName, IDBTransactionMode.readwrite)
            val store = transaction.objectStore(storeName)
            val request = store.delete(IDBValidKey(path))
            request.onsuccess = EventHandler { continuation.resume(Unit) }
            request.onerror = EventHandler { continuation.resume(Unit) }
        }
    }

    private fun ByteArray.toUint8Array(): Uint8Array {
        val uint8Array = Uint8Array(this.size)
        for (i in indices) {
            uint8Array.asDynamic()[i] = this[i]
        }
        return uint8Array
    }

    private fun Uint8Array.toByteArray(): ByteArray {
        val byteArray = ByteArray(this.length)
        val int8Array = Int8Array(this.buffer)
        for (i in 0 until this.length) {
            byteArray[i] = int8Array.asDynamic()[i] as Byte
        }
        return byteArray
    }
}
