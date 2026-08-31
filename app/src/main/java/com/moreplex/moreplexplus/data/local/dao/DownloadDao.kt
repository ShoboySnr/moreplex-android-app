package com.moreplex.moreplexplus.data.local.dao

import androidx.room.*
import com.moreplex.moreplexplus.data.local.entity.DownloadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY cachedAt DESC")
    fun getAllDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE downloadId = :downloadId")
    suspend fun getDownload(downloadId: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE movieSlug = :slug LIMIT 1")
    suspend fun getDownloadBySlug(slug: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(download: DownloadEntity)

    @Query("UPDATE downloads SET status = :status, progress = :progress, downloadUrl = :url, localFilePath = :localPath, completedAt = :completedAt WHERE downloadId = :downloadId")
    suspend fun updateStatus(downloadId: String, status: String, progress: Int, url: String?, localPath: String?, completedAt: String?)

    @Query("UPDATE downloads SET licenseKey = :key WHERE downloadId = :downloadId")
    suspend fun updateLicenseKey(downloadId: String, key: String?)

    @Query("DELETE FROM downloads WHERE downloadId = :downloadId")
    suspend fun delete(downloadId: String)

    @Query("DELETE FROM downloads WHERE movieSlug = :slug")
    suspend fun deleteBySlug(slug: String)
}
