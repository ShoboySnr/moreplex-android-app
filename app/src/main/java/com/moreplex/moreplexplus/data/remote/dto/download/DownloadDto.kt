package com.moreplex.moreplexplus.data.remote.dto.download

import com.google.gson.annotations.SerializedName

data class DownloadMovieDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("title") val title: String?,
    @SerializedName("slug") val slug: String?,
    @SerializedName("poster") val poster: String?,
    @SerializedName("duration") val duration: String?,
    @SerializedName("description") val description: String?
)

data class MovieDownloadDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("download_id") val downloadId: String?,
    @SerializedName("movie") val movie: DownloadMovieDto?,
    @SerializedName("status") val status: String?,
    @SerializedName("quality") val quality: String?,
    @SerializedName("file_size") val fileSize: Long?,
    @SerializedName("download_progress") val downloadProgress: Int?,
    @SerializedName("download_url") val downloadUrl: String?,
    @SerializedName("started_at") val startedAt: String?,
    @SerializedName("completed_at") val completedAt: String?,
    @SerializedName("expires_at") val expiresAt: String?,
    @SerializedName("last_accessed_at") val lastAccessedAt: String?,
    @SerializedName("is_expired") val isExpired: Boolean?
)

data class DownloadStatsDto(
    @SerializedName("total_downloads") val totalDownloads: Int?,
    @SerializedName("active_downloads") val activeDownloads: Int?,
    @SerializedName("max_allowed") val maxAllowed: Int?,
    @SerializedName("remaining_slots") val remainingSlots: Int?,
    @SerializedName("total_storage_bytes") val totalStorageBytes: Long?,
    @SerializedName("total_storage_gb") val totalStorageGb: Float?,
    @SerializedName("storage_limit_gb") val storageLimitGb: Float?
)

data class DownloadsListResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("downloads") val downloads: List<MovieDownloadDto>?
)

data class DownloadStatsResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("stats") val stats: DownloadStatsDto?
)

data class InitiateDownloadResponse(
    @SerializedName("success") val success: Boolean?,
    @SerializedName("message") val message: String?,
    @SerializedName("download") val download: InitiateDownloadData?
)

data class InitiateDownloadData(
    @SerializedName("download_id") val downloadId: String?,
    @SerializedName("status") val status: String?,
    @SerializedName("quality") val quality: String?,
    @SerializedName("movie") val movie: DownloadMovieDto?
)

data class DownloadStatusResponse(
    @SerializedName("success") val success: Boolean?,
    @SerializedName("download") val download: DownloadStatusData?
)

data class DownloadStatusData(
    @SerializedName("status") val status: String?,
    @SerializedName("progress") val progress: Int?
)

data class DownloadManifestResponse(
    @SerializedName("success") val success: Boolean?,
    @SerializedName("manifest") val manifest: DownloadManifestDto?
)

data class DownloadManifestDto(
    @SerializedName("url") val url: String?,
    @SerializedName("total_bytes") val totalBytes: Long?,
    @SerializedName("chunk_size") val chunkSize: Int?,
    @SerializedName("total_chunks") val totalChunks: Int?,
    @SerializedName("iv_size") val ivSize: Int?,
    @SerializedName("encryption_chunk_size") val encryptionChunkSize: Int?
)

data class MovieDownloadCheckResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("data") val data: MovieDownloadCheckData?
)

data class MovieDownloadCheckData(
    @SerializedName("has_download") val hasDownload: Boolean?,
    @SerializedName("download_url") val downloadUrl: String?,
    @SerializedName("expires_at") val expiresAt: String?,
    @SerializedName("file_size") val fileSize: String?,
    @SerializedName("download_id") val downloadId: String?
)

data class ValidateLicenseResponse(
    @SerializedName("success") val success: Boolean?,
    @SerializedName("message") val message: String?,
    @SerializedName("license") val license: LicenseData?
)

data class LicenseData(
    @SerializedName("key") val key: String?,
    @SerializedName("expires_at") val expiresAt: String?
)
