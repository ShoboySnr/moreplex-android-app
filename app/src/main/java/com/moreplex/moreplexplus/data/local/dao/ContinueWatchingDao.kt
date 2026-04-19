package com.moreplex.moreplexplus.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.moreplex.moreplexplus.data.local.entity.ContinueWatchingEntity

@Dao
interface ContinueWatchingDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContinueWatching(items: List<ContinueWatchingEntity>)
    
    @Query("SELECT * FROM continue_watching WHERE profileId = :profileId ORDER BY cachedAt DESC")
    suspend fun getContinueWatchingByProfile(profileId: String): List<ContinueWatchingEntity>
    
    @Query("DELETE FROM continue_watching WHERE profileId = :profileId")
    suspend fun deleteContinueWatchingByProfile(profileId: String)
    
    @Query("DELETE FROM continue_watching WHERE cachedAt < :timestamp")
    suspend fun deleteOldContinueWatching(timestamp: Long)
}
