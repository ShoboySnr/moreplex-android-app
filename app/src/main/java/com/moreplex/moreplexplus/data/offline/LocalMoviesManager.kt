package com.moreplex.moreplexplus.data.offline

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.moreplex.moreplexplus.core.offline.LocalMovieCrypto
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.localmovie.ScanMetasRequest
import com.moreplex.moreplexplus.domain.model.LocalMovie
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Discovers and decrypts encrypted offline movies from a user-selected folder (Storage Access
 * Framework), mirroring the web frontend's local-movies flow:
 *  1. Walk the tree to find every `movie.meta`.
 *  2. POST the (encrypted) meta contents to /local-movies/scan-from-metas.
 *  3. Map each returned movie back to its on-disk folder, decrypt its thumbnail.
 */
@Singleton
class LocalMoviesManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: MoreplexApiService
) {
    private val prefs by lazy { context.getSharedPreferences("offline_movies", Context.MODE_PRIVATE) }

    /** Persist the selected folder so it survives restarts. */
    fun persistFolder(treeUri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) { /* permission may already be held */ }
        prefs.edit().putString(KEY_TREE_URI, treeUri.toString()).apply()
    }

    fun savedFolderUri(): Uri? = prefs.getString(KEY_TREE_URI, null)?.let { Uri.parse(it) }

    /** Reads the cached folder name — never queries the storage provider (avoids main-thread IPC/ANR). */
    fun savedFolderName(): String? = prefs.getString(KEY_FOLDER_NAME, null)

    fun clear() = prefs.edit().remove(KEY_TREE_URI).remove(KEY_FOLDER_NAME).apply()

    /** Scan the folder and return the encrypted movies found inside. */
    suspend fun scanFolder(treeUri: Uri): Result<List<LocalMovie>> = withContext(Dispatchers.IO) {
        try {
            val root = DocumentFile.fromTreeUri(context, treeUri)
                ?: return@withContext Result.failure(Exception("Folder not accessible"))

            // Cache the folder name now (off the main thread) so the UI never needs a
            // provider query later — that synchronous IPC on the main thread causes ANRs.
            prefs.edit().putString(KEY_FOLDER_NAME, root.name ?: "").apply()

            val folderByName = HashMap<String, DocumentFile>()
            val metaContents = ArrayList<String>()

            fun collectFrom(dir: DocumentFile) {
                for (child in dir.listFiles()) {
                    if (!child.isDirectory) continue
                    val meta = child.findFile("movie.meta")
                    if (meta != null && meta.isFile) {
                        val text = readText(meta.uri)
                        if (!text.isNullOrBlank()) {
                            metaContents.add(text)
                            folderByName[child.name ?: ""] = child
                        }
                    }
                }
            }

            // Depth 1: movies directly under the selected folder.
            collectFrom(root)
            // Depth 2: selected folder contains collection folders that contain the movies.
            if (metaContents.isEmpty()) {
                for (child in root.listFiles()) if (child.isDirectory) collectFrom(child)
            }

            if (metaContents.isEmpty()) {
                return@withContext Result.failure(
                    Exception("No movies found. Select the folder that contains your downloaded movie folders.")
                )
            }

            val response = api.scanFromMetas(ScanMetasRequest(metas = metaContents))
            if (!response.isSuccessful || response.body()?.success != true) {
                return@withContext Result.failure(Exception("Could not read movies from this folder."))
            }

            val movies = (response.body()?.movies ?: emptyList()).mapNotNull { dto ->
                val folderName = dto.obfuscatedFolder ?: return@mapNotNull null
                val movieDir = folderByName[folderName] ?: return@mapNotNull null
                val key = dto.encryptionKey ?: return@mapNotNull null
                val hls = dto.hls

                val thumbnail = decryptThumbnail(movieDir, hls?.thumbnails, hls?.thumbnailFile, key)

                LocalMovie(
                    slug = dto.slug ?: folderName,
                    title = dto.title ?: "Untitled",
                    description = dto.description ?: dto.synopsis,
                    duration = dto.duration?.toIntOrNull(),
                    genre = dto.genre,
                    rating = dto.rating,
                    type = dto.type,
                    obfuscatedFolder = folderName,
                    metaContent = "",
                    encryptionKey = key,
                    hlsFolder = hls?.folder,
                    masterPlaylist = hls?.masterPlaylist,
                    thumbnailsFolder = hls?.thumbnails,
                    thumbnailFile = hls?.thumbnailFile,
                    thumbnailBitmap = thumbnail,
                    folderUri = treeUri,
                    movieFolderUri = movieDir.uri
                )
            }

            persistFolder(treeUri)
            Result.success(movies)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** List the (decryptable) files inside a movie's HLS folder as name → content URI. */
    suspend fun resolveHlsFiles(movie: LocalMovie): Map<String, Uri> = withContext(Dispatchers.IO) {
        try {
            val movieUri = movie.movieFolderUri ?: return@withContext emptyMap()
            val movieDir = DocumentFile.fromTreeUri(context, movieUri) ?: return@withContext emptyMap()
            val hlsDir = movie.hlsFolder?.let { movieDir.findFile(it) } ?: movieDir
            hlsDir.listFiles().mapNotNull { f -> f.name?.let { it to f.uri } }.toMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun decryptThumbnail(
        movieDir: DocumentFile,
        thumbsFolder: String?,
        thumbFile: String?,
        key: String
    ): android.graphics.Bitmap? {
        return try {
            if (thumbsFolder.isNullOrBlank()) return null
            val dir = movieDir.findFile(thumbsFolder) ?: return null
            val file = (if (!thumbFile.isNullOrBlank()) dir.findFile(thumbFile) else null)
                ?: dir.listFiles().firstOrNull { it.isFile }
                ?: return null
            val enc = readBytes(file.uri) ?: return null
            val decrypted = LocalMovieCrypto.decrypt(enc, key)
            // Downsample so a large poster doesn't blow up memory (grid thumbnails are small).
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(decrypted, 0, decrypted.size, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, 640)
            }
            BitmapFactory.decodeByteArray(decrypted, 0, decrypted.size, opts)
        } catch (_: Exception) {
            null
        }
    }

    private fun computeSampleSize(width: Int, height: Int, target: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        var w = width
        var h = height
        while (w / 2 >= target && h / 2 >= target) {
            w /= 2; h /= 2; sample *= 2
        }
        return sample
    }

    private fun readText(uri: Uri): String? = try {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    } catch (_: Exception) { null }

    private fun readBytes(uri: Uri): ByteArray? = try {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    } catch (_: Exception) { null }

    companion object {
        private const val KEY_TREE_URI = "tree_uri"
        private const val KEY_FOLDER_NAME = "folder_name"
    }
}
