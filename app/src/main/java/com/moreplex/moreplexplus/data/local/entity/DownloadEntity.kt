package com.moreplex.moreplexplus.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey
    val downloadId: String,
    val movieId: Int,
    val movieTitle: String,
    val movieSlug: String,
    val moviePoster: String?,
    val movieDuration: String?,
    val status: String,
    val quality: String?,
    val fileSize: Long,
    val progress: Int,
    val downloadUrl: String?,
    val localFilePath: String?,
    val startedAt: String?,
    val completedAt: String?,
    val expiresAt: String?,
    val isExpired: Boolean,
    val licenseKey: String? = null,
    val cachedAt: Long = System.currentTimeMillis()
)
