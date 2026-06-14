package com.moreplex.moreplexplus.core.util

import android.util.Base64
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.min

object LocalMovieCrypto {
    private const val ENCRYPTED_CHUNK_SIZE = 1048576 // 1MB chunks
    private const val AES_ALGORITHM = "AES/CBC/PKCS5Padding"
    
    /**
     * Import AES key from base64 string
     */
    private fun importAesKey(keyBase64: String): SecretKeySpec {
        val keyBytes = Base64.decode(keyBase64, Base64.NO_WRAP)
        return SecretKeySpec(keyBytes, "AES")
    }
    
    /**
     * Evolve the IV the same way PHP does:
     * $iv = substr(hash('sha256', $iv . $chunkNumber, true), 0, 16)
     */
    private fun evolveIv(ivBytes: ByteArray, chunkNumber: Int): ByteArray {
        val numStr = chunkNumber.toString()
        val combined = ivBytes + numStr.toByteArray(Charsets.UTF_8)
        val hash = MessageDigest.getInstance("SHA-256").digest(combined)
        return hash.copyOf(16)
    }
    
    /**
     * Decrypt an entire encrypted file buffer using the movie's per-movie AES key.
     * Format on disk: [IV 16 bytes] [chunk1 encrypted] [chunk2 encrypted] ...
     */
    fun decryptMovieBuffer(encryptedBuffer: ByteArray, movieKeyBase64: String): ByteArray {
        val cryptoKey = importAesKey(movieKeyBase64)
        
        if (encryptedBuffer.size < 16) {
            throw IllegalArgumentException("Encrypted data too short (missing IV)")
        }
        
        var ivBytes = encryptedBuffer.copyOfRange(0, 16)
        var offset = 16
        var chunkNumber = 0
        val parts = mutableListOf<ByteArray>()
        
        while (offset < encryptedBuffer.size) {
            val end = min(offset + ENCRYPTED_CHUNK_SIZE, encryptedBuffer.size)
            val chunk = encryptedBuffer.copyOfRange(offset, end)
            offset = end
            chunkNumber++
            
            // Decrypt chunk
            val cipher = Cipher.getInstance(AES_ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, cryptoKey, IvParameterSpec(ivBytes))
            val decrypted = cipher.doFinal(chunk)
            parts.add(decrypted)
            
            // Evolve IV for next chunk
            ivBytes = evolveIv(ivBytes, chunkNumber)
        }
        
        // Combine all decrypted parts
        val totalLength = parts.sumOf { it.size }
        val result = ByteArray(totalLength)
        var writeOffset = 0
        for (part in parts) {
            part.copyInto(result, writeOffset)
            writeOffset += part.size
        }
        
        return result
    }
    
    /**
     * Compute the obfuscated filename for an HLS segment, matching PHP's obfuscateFileName:
     * hash('sha256', $originalName . $movieKey) → hex → first 16 chars + extension
     */
    fun obfuscateFileName(originalName: String, movieKeyBase64: String): String {
        val extension = if (originalName.contains('.')) {
            '.' + originalName.substringAfterLast('.')
        } else {
            ""
        }
        
        val input = (originalName + movieKeyBase64).toByteArray(Charsets.UTF_8)
        val hashBuffer = MessageDigest.getInstance("SHA-256").digest(input)
        val hexHash = hashBuffer.joinToString("") { "%02x".format(it) }
        
        return hexHash.substring(0, 16) + extension
    }
    
    /**
     * Decrypt a string (like metadata or playlist content)
     */
    fun decryptString(encryptedBuffer: ByteArray, movieKeyBase64: String): String {
        val decrypted = decryptMovieBuffer(encryptedBuffer, movieKeyBase64)
        return String(decrypted, Charsets.UTF_8)
    }
}
