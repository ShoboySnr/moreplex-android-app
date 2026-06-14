package com.moreplex.moreplexplus.domain.repository

import com.moreplex.moreplexplus.domain.model.DownloadStats
import com.moreplex.moreplexplus.domain.model.MovieDownload
import kotlinx.coroutines.flow.Flow

interface DownloadRepository {
    fun getLocalDownloads(): Flow<List<MovieDownload>>
    suspend fun getDownloadsFromServer(): Result<List<MovieDownload>>
    suspend fun getDownloadStats(): Result<DownloadStats>
    suspend fun initiateDownload(movieId: Int, quality: String = "720p"): Result<MovieDownload>
    suspend fun getDownloadStatus(downloadId: String): Result<MovieDownload>
    suspend fun deleteDownload(downloadId: String): Result<Unit>
    suspend fun checkMovieDownload(slug: String): Result<MovieDownload?>
    suspend fun validateLicense(downloadId: String): Result<String?>
    suspend fun saveLocalDownload(download: MovieDownload)
    suspend fun getLocalDownloadBySlug(slug: String): MovieDownload?
}
