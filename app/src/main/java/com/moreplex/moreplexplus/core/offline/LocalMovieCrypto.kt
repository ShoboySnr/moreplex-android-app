package com.moreplex.moreplexplus.core.offline

import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Exact Android port of the web frontend's `localMovieCrypto.ts` (which mirrors the backend
 * MovieEncryptionService.php). Used to decrypt locally-stored encrypted movies and to compute
 * obfuscated filenames so the player can locate the right files inside the selected folder.
 *
 * File format on disk: [IV 16 bytes][chunk1 enc][chunk2 enc]...
 *  - AES-256-CBC, PKCS7 padding, 10MB plaintext chunks.
 *  - IV evolves per chunk:  iv = sha256(ivBytes + asciiBytes(String(chunkNumber)))[:16]
 *
 * Obfuscated filename:  sha256Hex(originalName + base64Key).substring(0,16) + extension
 */
object LocalMovieCrypto {

    private const val CHUNK_SIZE = 10 * 1024 * 1024            // 10MB plaintext (must match PHP)
    private const val ENCRYPTED_CHUNK_SIZE = CHUNK_SIZE + 16   // + PKCS7 padding block

    /** Decrypt a whole encrypted file buffer using the per-movie base64 AES key. */
    fun decrypt(encrypted: ByteArray, keyBase64: String): ByteArray {
        require(encrypted.size >= 16) { "Encrypted data too short (missing IV)" }
        val keyBytes = Base64.decode(keyBase64.trim(), Base64.DEFAULT)
        val keySpec = SecretKeySpec(keyBytes, "AES")

        var iv = encrypted.copyOfRange(0, 16)
        var offset = 16
        var chunkNumber = 0
        val out = ByteArrayOutputStream(encrypted.size)

        while (offset < encrypted.size) {
            val end = minOf(offset + ENCRYPTED_CHUNK_SIZE, encrypted.size)
            val chunk = encrypted.copyOfRange(offset, end)
            offset = end
            chunkNumber++

            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, keySpec, IvParameterSpec(iv))
            out.write(cipher.doFinal(chunk))

            iv = evolveIv(iv, chunkNumber)
        }
        return out.toByteArray()
    }

    /** Stream-decrypt an encrypted download file to [output] without loading it fully into memory. */
    fun decryptFile(input: File, output: File, keyBase64: String) {
        val keyBytes = Base64.decode(keyBase64.trim(), Base64.DEFAULT)
        val keySpec = SecretKeySpec(keyBytes, "AES")

        input.inputStream().buffered().use { ins ->
            output.outputStream().buffered().use { outs ->
                val iv0 = ByteArray(16)
                var got = 0
                while (got < 16) {
                    val r = ins.read(iv0, got, 16 - got)
                    if (r < 0) break
                    got += r
                }
                require(got == 16) { "Encrypted file too short (missing IV)" }

                var iv = iv0
                var chunkNumber = 0
                val buf = ByteArray(ENCRYPTED_CHUNK_SIZE)

                while (true) {
                    var filled = 0
                    while (filled < buf.size) {
                        val r = ins.read(buf, filled, buf.size - filled)
                        if (r < 0) break
                        filled += r
                    }
                    if (filled == 0) break

                    val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                    cipher.init(Cipher.DECRYPT_MODE, keySpec, IvParameterSpec(iv))
                    outs.write(cipher.doFinal(buf, 0, filled))

                    chunkNumber++
                    iv = evolveIv(iv, chunkNumber)
                    if (filled < buf.size) break
                }
            }
        }
    }

    /** iv = sha256(ivBytes + asciiBytes(String(chunkNumber)))[:16] */
    private fun evolveIv(iv: ByteArray, chunkNumber: Int): ByteArray {
        val numStr = chunkNumber.toString().toByteArray(Charsets.US_ASCII)
        val combined = ByteArray(iv.size + numStr.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(numStr, 0, combined, iv.size, numStr.size)
        val hash = MessageDigest.getInstance("SHA-256").digest(combined)
        return hash.copyOfRange(0, 16)
    }

    /** sha256Hex(originalName + base64Key)[:16] + extension */
    fun obfuscateFileName(originalName: String, keyBase64: String): String {
        val ext = if (originalName.contains(".")) "." + originalName.substringAfterLast(".") else ""
        val input = (originalName + keyBase64).toByteArray(Charsets.UTF_8)
        val hash = MessageDigest.getInstance("SHA-256").digest(input)
        val hex = hash.joinToString("") { "%02x".format(it) }
        return hex.substring(0, 16) + ext
    }
}
