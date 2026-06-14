package com.moreplex.moreplexplus.data.repository

import com.moreplex.moreplexplus.data.local.dao.DownloadDao
import com.moreplex.moreplexplus.data.local.entity.DownloadEntity
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.download.MovieDownloadDto
import com.moreplex.moreplexplus.domain.model.DownloadStats
import com.moreplex.moreplexplus.domain.model.DownloadStatus
import com.moreplex.moreplexplus.domain.model.MovieDownload
import com.moreplex.moreplexplus.domain.repository.DownloadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class DownloadRepositoryImpl @Inject constructor(
    private val api: MoreplexApiService,
    private val downloadDao: DownloadDao,
    private val preferencesManager: PreferencesManager
) : DownloadRepository {

    override fun getLocalDownloads(): Flow<List<MovieDownload>> =
        downloadDao.getAllDownloads().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getDownloadsFromServer(): Result<List<MovieDownload>> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getDownloads(locale)
            if (response.isSuccessful && response.body() != null) {
                val downloads = response.body()!!.downloads?.map { it.toDomain() } ?: emptyList()
                // Sync to local DB
                downloads.forEach { downloadDao.insertOrUpdate(it.toEntity()) }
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
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.status?.contains("success", ignoreCase = true) == true && body.data != null) {
                    val download = body.data.toDomain()
                    downloadDao.insertOrUpdate(download.toEntity())
                    Result.success(download)
                } else {
                    Result.failure(Exception(body.message ?: "Failed to initiate download"))
                }
            } else {
                Result.failure(Exception(response.message() ?: "Failed to initiate download"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDownloadStatus(downloadId: String): Result<MovieDownload> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getDownloadStatus(downloadId, locale)
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!.data
                val existing = downloadDao.getDownload(downloadId)
                if (existing != null) {
                    downloadDao.updateStatus(
                        downloadId = downloadId,
                        status = data?.status ?: existing.status,
                        progress = data?.progress ?: existing.progress,
                        url = data?.downloadUrl ?: existing.downloadUrl,
                        localPath = existing.localFilePath,
                        completedAt = if (data?.status == "completed") System.currentTimeMillis().toString() else existing.completedAt
                    )
                    Result.success(downloadDao.getDownload(downloadId)!!.toDomain())
                } else {
                    Result.failure(Exception("Download not found locally"))
                }
            } else {
                Result.failure(Exception(response.message() ?: "Failed to get status"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteDownload(downloadId: String): Result<Unit> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.deleteDownload(downloadId, locale)
            if (response.isSuccessful) {
                downloadDao.delete(downloadId)
                Result.success(Unit)
            } else {
                Result.failure(Exception(response.message() ?: "Failed to delete download"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun checkMovieDownload(slug: String): Result<MovieDownload?> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getMovieDownloadStatus(slug, locale)
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!.data
                if (data?.hasDownload == true) {
                    val local = downloadDao.getDownloadBySlug(slug)
                    Result.success(local?.toDomain())
                } else {
                    Result.success(null)
                }
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.success(null)
        }
    }

    override suspend fun validateLicense(downloadId: String): Result<String?> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.validateDownloadLicense(locale, mapOf("download_id" to downloadId))
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.data?.valid == true) {
                    Result.success(body.data.streamUrl)
                } else {
                    Result.failure(Exception(body.message ?: "License validation failed"))
                }
            } else {
                Result.failure(Exception(response.message() ?: "License validation failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveLocalDownload(download: MovieDownload) {
        downloadDao.insertOrUpdate(download.toEntity())
    }

    override suspend fun getLocalDownloadBySlug(slug: String): MovieDownload? =
        downloadDao.getDownloadBySlug(slug)?.toDomain()
}

// ─── Mappers ─────────────────────────────────────────────────────────────────

private fun MovieDownloadDto.toDomain(): MovieDownload = MovieDownload(
    id = id ?: 0,
    downloadId = downloadId ?: "",
    movieId = movie?.id ?: 0,
    movieTitle = movie?.title ?: "",
    movieSlug = movie?.slug ?: "",
    moviePoster = movie?.poster,
    movieDuration = movie?.duration,
    status = DownloadStatus.from(status),
    quality = quality,
    fileSize = fileSize ?: 0L,
    progress = downloadProgress ?: 0,
    downloadUrl = downloadUrl,
    localFilePath = null,
    startedAt = startedAt,
    completedAt = completedAt,
    expiresAt = expiresAt,
    isExpired = isExpired ?: false
)

private fun MovieDownload.toEntity(): DownloadEntity = DownloadEntity(
    downloadId = downloadId,
    movieId = movieId,
    movieTitle = movieTitle,
    movieSlug = movieSlug,
    moviePoster = moviePoster,
    movieDuration = movieDuration,
    status = status.name.lowercase(),
    quality = quality,
    fileSize = fileSize,
    progress = progress,
    downloadUrl = downloadUrl,
    localFilePath = localFilePath,
    startedAt = startedAt,
    completedAt = completedAt,
    expiresAt = expiresAt,
    isExpired = isExpired
)

private fun DownloadEntity.toDomain(): MovieDownload = MovieDownload(
    id = 0,
    downloadId = downloadId,
    movieId = movieId,
    movieTitle = movieTitle,
    movieSlug = movieSlug,
    moviePoster = moviePoster,
    movieDuration = movieDuration,
    status = DownloadStatus.from(status),
    quality = quality,
    fileSize = fileSize,
    progress = progress,
    downloadUrl = downloadUrl,
    localFilePath = localFilePath,
    startedAt = startedAt,
    completedAt = completedAt,
    expiresAt = expiresAt,
    isExpired = isExpired
)
