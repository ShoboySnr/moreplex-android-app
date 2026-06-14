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
    @SerializedName("status") val status: String?,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: MovieDownloadDto?
)

data class DownloadStatusResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("data") val data: DownloadStatusData?
)

data class DownloadStatusData(
    @SerializedName("status") val status: String?,
    @SerializedName("progress") val progress: Int?,
    @SerializedName("download_url") val downloadUrl: String?,
    @SerializedName("error") val error: String?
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
    @SerializedName("status") val status: String?,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: ValidateLicenseData?
)

data class ValidateLicenseData(
    @SerializedName("valid") val valid: Boolean?,
    @SerializedName("stream_url") val streamUrl: String?,
    @SerializedName("expires_at") val expiresAt: String?
)
