package com.moreplex.moreplexplus.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE downloads ADD COLUMN licenseKey TEXT")
        }
    }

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
            .addMigrations(MIGRATION_2_3)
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
