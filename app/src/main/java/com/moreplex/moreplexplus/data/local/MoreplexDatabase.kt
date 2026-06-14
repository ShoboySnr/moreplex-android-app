package com.moreplex.moreplexplus.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.moreplex.moreplexplus.data.local.dao.ContinueWatchingDao
import com.moreplex.moreplexplus.data.local.dao.DownloadDao
import com.moreplex.moreplexplus.data.local.dao.MovieDao
import com.moreplex.moreplexplus.data.local.entity.ContinueWatchingEntity
import com.moreplex.moreplexplus.data.local.entity.DownloadEntity
import com.moreplex.moreplexplus.data.local.entity.MovieEntity

@Database(
    entities = [
        MovieEntity::class,
        ContinueWatchingEntity::class,
        DownloadEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MoreplexDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
    abstract fun continueWatchingDao(): ContinueWatchingDao
    abstract fun downloadDao(): DownloadDao
}
