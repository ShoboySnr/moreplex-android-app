package com.moreplex.moreplexplus.domain.model

data class MovieDownload(
    val id: Int,
    val downloadId: String,
    val movieId: Int,
    val movieTitle: String,
    val movieSlug: String,
    val moviePoster: String?,
    val movieDuration: String?,
    val status: DownloadStatus,
    val quality: String?,
    val fileSize: Long,
    val progress: Int,
    val downloadUrl: String?,
    val localFilePath: String?,
    val startedAt: String?,
    val completedAt: String?,
    val expiresAt: String?,
    val isExpired: Boolean
) {
    val isDownloading: Boolean get() = status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PENDING
    val isReady: Boolean get() = status == DownloadStatus.COMPLETED && !isExpired
    val fileSizeMb: Float get() = fileSize / (1024f * 1024f)
}

enum class DownloadStatus {
    PENDING, DOWNLOADING, COMPLETED, FAILED, EXPIRED, DELETED;

    companion object {
        fun from(value: String?): DownloadStatus = when (value?.lowercase()) {
            "pending" -> PENDING
            "downloading" -> DOWNLOADING
            "completed" -> COMPLETED
            "failed" -> FAILED
            "expired" -> EXPIRED
            "deleted" -> DELETED
            else -> PENDING
        }
    }
}

data class DownloadStats(
    val totalDownloads: Int,
    val activeDownloads: Int,
    val maxAllowed: Int,
    val remainingSlots: Int,
    val totalStorageGb: Float,
    val storageLimitGb: Float
)
