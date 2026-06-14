package com.moreplex.moreplexplus.di

import android.content.Context
import androidx.room.Room
import com.moreplex.moreplexplus.data.local.MoreplexDatabase
import com.moreplex.moreplexplus.data.local.dao.ContinueWatchingDao
import com.moreplex.moreplexplus.data.local.dao.DownloadDao
import com.moreplex.moreplexplus.data.local.dao.MovieDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideMoreplexDatabase(
        @ApplicationContext context: Context
    ): MoreplexDatabase {
        return Room.databaseBuilder(
            context,
            MoreplexDatabase::class.java,
            "moreplex_database"
        )
            .fallbackToDestructiveMigration()
            .build()
    }
    
    @Provides
    @Singleton
    fun provideMovieDao(database: MoreplexDatabase): MovieDao {
        return database.movieDao()
    }
    
    @Provides
    @Singleton
    fun provideContinueWatchingDao(database: MoreplexDatabase): ContinueWatchingDao {
        return database.continueWatchingDao()
    }

    @Provides
    @Singleton
    fun provideDownloadDao(database: MoreplexDatabase): DownloadDao {
        return database.downloadDao()
    }
}
