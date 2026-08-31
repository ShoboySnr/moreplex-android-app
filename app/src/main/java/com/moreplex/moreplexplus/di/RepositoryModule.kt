package com.moreplex.moreplexplus.di

import com.moreplex.moreplexplus.data.local.dao.DownloadDao
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.repository.AuthRepositoryImpl
import com.moreplex.moreplexplus.data.repository.DownloadRepositoryImpl
import com.moreplex.moreplexplus.data.repository.LiveTVRepositoryImpl
import com.moreplex.moreplexplus.data.repository.MovieRepositoryImpl
import com.moreplex.moreplexplus.data.repository.ProfileRepositoryImpl
import com.moreplex.moreplexplus.data.repository.UserRepositoryImpl
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import com.moreplex.moreplexplus.domain.repository.DownloadRepository
import com.moreplex.moreplexplus.domain.repository.LiveTVRepository
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import com.moreplex.moreplexplus.domain.repository.ProfileRepository
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    
    @Provides
    @Singleton
    fun provideAuthRepository(
        api: MoreplexApiService,
        preferencesManager: PreferencesManager
    ): AuthRepository {
        return AuthRepositoryImpl(api, preferencesManager)
    }
    
    @Provides
    @Singleton
    fun provideProfileRepository(
        @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context,
        api: MoreplexApiService,
        preferencesManager: PreferencesManager
    ): ProfileRepository {
        return ProfileRepositoryImpl(context, api, preferencesManager)
    }
    
    @Provides
    @Singleton
    fun provideMovieRepository(
        api: MoreplexApiService,
        preferencesManager: PreferencesManager
    ): MovieRepository {
        return MovieRepositoryImpl(api, preferencesManager)
    }
    
    @Provides
    @Singleton
    fun provideLiveTVRepository(
        api: MoreplexApiService,
        preferencesManager: PreferencesManager
    ): LiveTVRepository {
        return LiveTVRepositoryImpl(api, preferencesManager)
    }
    
    @Provides
    @Singleton
    fun provideUserRepository(
        api: MoreplexApiService,
        preferencesManager: PreferencesManager
    ): UserRepository {
        return UserRepositoryImpl(api, preferencesManager)
    }

    @Provides
    @Singleton
    fun provideDownloadRepository(
        @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context,
        api: MoreplexApiService,
        downloadDao: DownloadDao,
        preferencesManager: PreferencesManager
    ): DownloadRepository {
        return DownloadRepositoryImpl(context, api, downloadDao, preferencesManager)
    }
}
