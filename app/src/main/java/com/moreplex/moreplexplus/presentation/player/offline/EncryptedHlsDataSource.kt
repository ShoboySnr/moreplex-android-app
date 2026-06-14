package com.moreplex.moreplexplus.presentation.player.offline

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.moreplex.moreplexplus.core.offline.LocalMovieCrypto
import java.io.IOException

/**
 * ExoPlayer DataSource that serves the encrypted offline HLS files from a user-selected folder,
 * decrypting each one on the fly (mirrors the web frontend's custom Hls.js loader).
 *
 * Playlists reference variants/segments by their ORIGINAL names; the corresponding file on disk
 * has an obfuscated name (sha256(name+key)[:16]+ext). For each requested file we try an exact
 * match first (the master playlist is stored by its obfuscated name) then the obfuscated name.
 */
@UnstableApi
class EncryptedHlsDataSource(
    private val context: Context,
    private val files: Map<String, Uri>,
    private val key: String
) : BaseDataSource(true) {

    private var data: ByteArray? = null
    private var readPosition = 0
    private var bytesRemaining = 0
    private var currentUri: Uri? = null
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        currentUri = dataSpec.uri
        val name = dataSpec.uri.lastPathSegment ?: throw IOException("No file name in $dataSpec")
        val fileUri = resolve(name) ?: throw IOException("Offline file not found: $name")

        val encrypted = try {
            context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
        } catch (e: Exception) {
            throw IOException("Cannot read $name", e)
        } ?: throw IOException("Cannot open $name")

        val decrypted = try {
            LocalMovieCrypto.decrypt(encrypted, key)
        } catch (e: Exception) {
            throw IOException("Decrypt failed for $name", e)
        }

        data = decrypted
        readPosition = dataSpec.position.toInt().coerceAtMost(decrypted.size)
        bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            dataSpec.length.toInt()
        } else {
            decrypted.size - readPosition
        }
        opened = true
        transferStarted(dataSpec)
        return bytesRemaining.toLong()
    }

    private fun resolve(name: String): Uri? {
        files[name]?.let { return it }
        return files[LocalMovieCrypto.obfuscateFileName(name, key)]
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0) return C.RESULT_END_OF_INPUT
        val d = data ?: return C.RESULT_END_OF_INPUT
        val toRead = minOf(length, bytesRemaining)
        System.arraycopy(d, readPosition, buffer, offset, toRead)
        readPosition += toRead
        bytesRemaining -= toRead
        bytesTransferred(toRead)
        return toRead
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        data = null
        currentUri = null
        if (opened) {
            opened = false
            transferEnded()
        }
    }

    @UnstableApi
    class Factory(
        private val context: Context,
        private val files: Map<String, Uri>,
        private val key: String
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource = EncryptedHlsDataSource(context, files, key)
    }
}
