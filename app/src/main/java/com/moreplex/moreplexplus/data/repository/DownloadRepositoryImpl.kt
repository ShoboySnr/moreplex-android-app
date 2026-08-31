package com.moreplex.moreplexplus.data.repository

import android.content.Context
import android.net.Uri
import com.moreplex.moreplexplus.core.offline.LocalMovieCrypto
import com.moreplex.moreplexplus.data.local.dao.DownloadDao
import com.moreplex.moreplexplus.data.local.entity.DownloadEntity
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.domain.model.DownloadStats
import com.moreplex.moreplexplus.domain.model.DownloadStatus
import com.moreplex.moreplexplus.domain.model.MovieDownload
import com.moreplex.moreplexplus.data.worker.DownloadWorker
import com.moreplex.moreplexplus.domain.repository.DownloadRepository
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject

class DownloadRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: MoreplexApiService,
    private val downloadDao: DownloadDao,
    private val preferencesManager: PreferencesManager
) : DownloadRepository {

    private val fileClient = OkHttpClient()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    override fun getLocalDownloads(): Flow<List<MovieDownload>> =
        downloadDao.getAllDownloads().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getDownloadsFromServer(): Result<List<MovieDownload>> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getDownloads(locale)
            if (response.isSuccessful && response.body() != null) {
                val downloads = response.body()!!.downloads?.map { it.toDomain() } ?: emptyList()
                Result.success(downloads)
            } else {
                Result.failure(Exception(response.message() ?: "Failed to fetch downloads"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDownloadStats(): Result<DownloadStats> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getDownloadStats(locale)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.stats
                Result.success(DownloadStats(
                    totalDownloads = dto?.totalDownloads ?: 0,
                    activeDownloads = dto?.activeDownloads ?: 0,
                    maxAllowed = dto?.maxAllowed ?: 5,
                    remainingSlots = dto?.remainingSlots ?: 5,
                    totalStorageGb = dto?.totalStorageGb ?: 0f,
                    storageLimitGb = dto?.storageLimitGb ?: 10f
                ))
            } else {
                Result.failure(Exception("Failed to fetch stats"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun initiateDownload(movieId: Int, quality: String): Result<MovieDownload> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.initiateDownload(locale, mapOf("movie_id" to movieId, "quality" to quality))
            val downloadId = response.body()?.download?.downloadId
            if (response.isSuccessful && downloadId != null) {
                Result.success(downloadDao.getDownload(downloadId)?.toDomain() ?: placeholder(downloadId, movieId, quality))
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to initiate download"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun startDownload(movieId: Int, slug: String, title: String, poster: String?, quality: String) {
        val data = Data.Builder()
            .putInt(DownloadWorker.KEY_MOVIE_ID, movieId)
            .putString(DownloadWorker.KEY_SLUG, slug)
            .putString(DownloadWorker.KEY_TITLE, title)
            .putString(DownloadWorker.KEY_POSTER, poster)
            .putString(DownloadWorker.KEY_QUALITY, quality)
            .build()

        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(data)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork("download_movie_$movieId", ExistingWorkPolicy.KEEP, request)
    }

    override suspend fun performDownload(movieId: Int, slug: String, title: String, poster: String?, quality: String): Boolean {
        val locale = preferencesManager.locale.first()
        var downloadId: String? = null
        return try {
            val init = api.initiateDownload(locale, mapOf("movie_id" to movieId, "quality" to quality))
            downloadId = init.body()?.download?.downloadId
            if (!init.isSuccessful || downloadId == null) return false

            downloadDao.insertOrUpdate(newEntity(downloadId, movieId, slug, title, poster, quality))

            if (!waitUntilReady(downloadId, locale)) {
                downloadDao.updateStatus(downloadId, "failed", 0, null, null, null)
                return false
            }

            val manifest = api.getDownloadManifest(downloadId, locale).body()?.manifest
            val url = manifest?.url
            if (url == null) {
                downloadDao.updateStatus(downloadId, "failed", 0, null, null, null)
                return false
            }

            val encFile = File(downloadsDir, "$downloadId.enc")
            downloadEncrypted(url, encFile, manifest.totalBytes ?: 0L) { percent ->
                downloadDao.updateStatus(downloadId!!, "downloading", percent, null, null, null)
            }

            downloadDao.updateStatus(
                downloadId, "completed", 100, null, encFile.absolutePath,
                System.currentTimeMillis().toString()
            )
            val id = downloadId
            runCatching {
                api.updateDownloadStatus(id, locale, mapOf("status" to "completed", "progress" to 100))
                val key = api.validateDownloadLicense(locale, mapOf("download_id" to id)).body()?.license?.key
                if (key != null) downloadDao.updateLicenseKey(id, key)
            }
            true
        } catch (e: Exception) {
            downloadId?.let { downloadDao.updateStatus(it, "failed", 0, null, null, null) }
            false
        }
    }

    private suspend fun waitUntilReady(downloadId: String, locale: String): Boolean {
        repeat(600) {
            val status = try {
                api.getDownloadStatus(downloadId, locale).body()?.download?.status
            } catch (e: Exception) { null }
            when (status) {
                "ready", "completed" -> return true
                "failed" -> return false
                else -> delay(3000)
            }
        }
        return false
    }

    private suspend fun downloadEncrypted(
        url: String, dest: File, totalBytes: Long, onProgress: suspend (Int) -> Unit
    ) = withContext(Dispatchers.IO) {
        fileClient.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw Exception("Download failed: ${resp.code}")
            val body = resp.body ?: throw Exception("Empty response")
            val total = if (totalBytes > 0) totalBytes else body.contentLength()
            dest.parentFile?.mkdirs()
            body.byteStream().use { input ->
                dest.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var readTotal = 0L
                    var lastPercent = -1
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        readTotal += n
                        if (total > 0) {
                            val percent = ((readTotal * 100) / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
            }
        }
    }

    override suspend fun getPlaybackFilePath(downloadId: String): Result<String> {
        return try {
            var key = downloadDao.getDownload(downloadId)?.licenseKey
            if (key == null) {
                val locale = preferencesManager.locale.first()
                runCatching { api.updateDownloadStatus(downloadId, locale, mapOf("status" to "completed", "progress" to 100)) }
                key = api.validateDownloadLicense(locale, mapOf("download_id" to downloadId)).body()?.license?.key
                if (key != null) downloadDao.updateLicenseKey(downloadId, key)
            }
            if (key == null) return Result.failure(Exception("Playback key unavailable"))

            val encFile = File(downloadsDir, "$downloadId.enc")
            if (!encFile.exists()) return Result.failure(Exception("Saved movie not found on this device"))

            val outFile = File(context.cacheDir, "offline_$downloadId.mp4")
            withContext(Dispatchers.IO) { LocalMovieCrypto.decryptFile(encFile, outFile, key) }
            Result.success(Uri.fromFile(outFile).toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDownloadStatus(downloadId: String): Result<MovieDownload> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getDownloadStatus(downloadId, locale)
            val data = response.body()?.download
            val existing = downloadDao.getDownload(downloadId)
            if (response.isSuccessful && data != null && existing != null) {
                downloadDao.updateStatus(
                    downloadId = downloadId,
                    status = data.status ?: existing.status,
                    progress = data.progress ?: existing.progress,
                    url = existing.downloadUrl,
                    localPath = existing.localFilePath,
                    completedAt = existing.completedAt
                )
                Result.success(downloadDao.getDownload(downloadId)!!.toDomain())
            } else {
                Result.failure(Exception(response.message() ?: "Failed to get status"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteDownload(downloadId: String): Result<Unit> {
        return try {
            File(downloadsDir, "$downloadId.enc").delete()
            File(context.cacheDir, "offline_$downloadId.mp4").delete()
            downloadDao.delete(downloadId)
            val locale = preferencesManager.locale.first()
            try { api.deleteDownload(downloadId, locale) } catch (e: Exception) {}
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun checkMovieDownload(slug: String): Result<MovieDownload?> {
        return Result.success(downloadDao.getDownloadBySlug(slug)?.toDomain())
    }

    override suspend fun validateLicense(downloadId: String): Result<String?> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.validateDownloadLicense(locale, mapOf("download_id" to downloadId))
            Result.success(response.body()?.license?.key)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveLocalDownload(download: MovieDownload) {
        downloadDao.insertOrUpdate(download.toEntity())
    }

    override suspend fun getLocalDownloadBySlug(slug: String): MovieDownload? =
        downloadDao.getDownloadBySlug(slug)?.toDomain()

    private fun newEntity(downloadId: String, movieId: Int, slug: String, title: String, poster: String?, quality: String) =
        DownloadEntity(
            downloadId = downloadId, movieId = movieId, movieTitle = title, movieSlug = slug,
            moviePoster = poster, movieDuration = null, status = "downloading", quality = quality,
            fileSize = 0L, progress = 0, downloadUrl = null, localFilePath = null,
            startedAt = System.currentTimeMillis().toString(), completedAt = null, expiresAt = null, isExpired = false
        )

    private fun placeholder(downloadId: String, movieId: Int, quality: String) = MovieDownload(
        id = 0, downloadId = downloadId, movieId = movieId, movieTitle = "", movieSlug = "",
        moviePoster = null, movieDuration = null, status = DownloadStatus.PENDING, quality = quality,
        fileSize = 0L, progress = 0, downloadUrl = null, localFilePath = null,
        startedAt = null, completedAt = null, expiresAt = null, isExpired = false
    )
}

private fun MovieDownload.toEntity(): DownloadEntity = DownloadEntity(
    downloadId = downloadId, movieId = movieId, movieTitle = movieTitle, movieSlug = movieSlug,
    moviePoster = moviePoster, movieDuration = movieDuration, status = status.name.lowercase(),
    quality = quality, fileSize = fileSize, progress = progress, downloadUrl = downloadUrl,
    localFilePath = localFilePath, startedAt = startedAt, completedAt = completedAt,
    expiresAt = expiresAt, isExpired = isExpired
)

private fun DownloadEntity.toDomain(): MovieDownload = MovieDownload(
    id = 0, downloadId = downloadId, movieId = movieId, movieTitle = movieTitle, movieSlug = movieSlug,
    moviePoster = moviePoster, movieDuration = movieDuration, status = DownloadStatus.from(status),
    quality = quality, fileSize = fileSize, progress = progress, downloadUrl = downloadUrl,
    localFilePath = localFilePath, startedAt = startedAt, completedAt = completedAt,
    expiresAt = expiresAt, isExpired = isExpired
)

private fun com.moreplex.moreplexplus.data.remote.dto.download.MovieDownloadDto.toDomain(): MovieDownload = MovieDownload(
    id = id ?: 0, downloadId = downloadId ?: "", movieId = movie?.id ?: 0, movieTitle = movie?.title ?: "",
    movieSlug = movie?.slug ?: "", moviePoster = movie?.poster, movieDuration = movie?.duration,
    status = DownloadStatus.from(status), quality = quality, fileSize = fileSize ?: 0L,
    progress = downloadProgress ?: 0, downloadUrl = downloadUrl, localFilePath = null,
    startedAt = startedAt, completedAt = completedAt, expiresAt = expiresAt, isExpired = isExpired ?: false
)
