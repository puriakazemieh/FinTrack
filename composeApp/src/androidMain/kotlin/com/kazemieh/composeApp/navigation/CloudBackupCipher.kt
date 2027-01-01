package com.kazemieh.composeApp.navigation

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

internal object CloudBackupCipher {
    const val maxDocumentChars = 64 * 1024 * 1024
    private const val saltSize = 16
    private const val nonceSize = 12
    private const val tagSize = 16
    private val random = SecureRandom()

    fun encrypt(content: String, password: String): String {
        require(password.length in 12..256)
        val plain = content.encodeToByteArray()
        try {
            val maxBytes = ((maxDocumentChars - CLOUD_BACKUP_HEADER.length) / 4) * 3
            require(plain.size <= maxBytes - saltSize - nonceSize - tagSize)
            val salt = ByteArray(saltSize).also(random::nextBytes)
            val nonce = ByteArray(nonceSize).also(random::nextBytes)
            val payload = cipher(Cipher.ENCRYPT_MODE, password, salt, nonce).doFinal(plain)
            return CLOUD_BACKUP_HEADER + Base64.encodeToString(salt + nonce + payload, Base64.NO_WRAP)
        } finally {
            plain.fill(0)
        }
    }

    fun decrypt(document: String, password: String): String {
        require(password.length in 12..256)
        require(document.startsWith(CLOUD_BACKUP_HEADER) && document.length <= maxDocumentChars)
        val payload = Base64.decode(document.substring(CLOUD_BACKUP_HEADER.length), Base64.NO_WRAP)
        require(payload.size >= saltSize + nonceSize + tagSize)
        val salt = payload.copyOfRange(0, saltSize)
        val nonce = payload.copyOfRange(saltSize, saltSize + nonceSize)
        val plain = cipher(Cipher.DECRYPT_MODE, password, salt, nonce)
            .doFinal(payload, saltSize + nonceSize, payload.size - saltSize - nonceSize)
        return try {
            plain.decodeToString(throwOnInvalidSequence = true)
        } finally {
            plain.fill(0)
        }
    }

    private fun cipher(mode: Int, password: String, salt: ByteArray, nonce: ByteArray): Cipher {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, salt, 600_000, 256)
        chars.fill('\u0000')
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(tagSize * 8, nonce))
                updateAAD(CLOUD_BACKUP_HEADER.encodeToByteArray())
            }
        } finally {
            key.fill(0)
        }
    }
}
