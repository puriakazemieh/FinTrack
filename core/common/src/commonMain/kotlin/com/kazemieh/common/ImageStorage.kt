package com.kazemieh.common

interface ImageStorage {
    suspend fun saveImage(bytes: ByteArray): String
    suspend fun loadImage(path: String): ByteArray?
    suspend fun deleteImage(path: String)
}

// Distinguish MP4 receipts from JPEG, HEIC and AVIF before passing data to an image decoder.
fun ByteArray.isReceiptVideo(): Boolean =
    size >= 12 && decodeToString(4, 8) == "ftyp" &&
        decodeToString(8, 12) in setOf("isom", "iso2", "iso4", "iso5", "iso6", "mp41", "mp42", "avc1", "M4V ", "3gp4")
