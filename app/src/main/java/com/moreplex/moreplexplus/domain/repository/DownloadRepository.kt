package com.moreplex.moreplexplus.domain.repository

import com.moreplex.moreplexplus.domain.model.DownloadStats
import com.moreplex.moreplexplus.domain.model.MovieDownload
import kotlinx.coroutines.flow.Flow

interface DownloadRepository {
    fun getLocalDownloads(): Flow<List<MovieDownload>>
    suspend fun getDownloadsFromServer(): Result<List<MovieDownload>>
    suspend fun getDownloadStats(): Result<DownloadStats>
    suspend fun initiateDownload(movieId: Int, quality: String = "720p"): Result<MovieDownload>
    fun startDownload(movieId: Int, slug: String, title: String, poster: String?, quality: String)
    suspend fun performDownload(movieId: Int, slug: String, title: String, poster: String?, quality: String): Boolean
    suspend fun getPlaybackFilePath(downloadId: String): Result<String>
    suspend fun getDownloadStatus(downloadId: String): Result<MovieDownload>
    suspend fun deleteDownload(downloadId: String): Result<Unit>
    suspend fun checkMovieDownload(slug: String): Result<MovieDownload?>
    suspend fun validateLicense(downloadId: String): Result<String?>
    suspend fun saveLocalDownload(download: MovieDownload)
    suspend fun getLocalDownloadBySlug(slug: String): MovieDownload?
}
