package com.moreplex.moreplexplus.di

import android.content.Context
import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.interceptor.AuthInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    
    @Provides
    @Singleton
    fun provideAuthInterceptor(
        preferencesManager: PreferencesManager
    ): AuthInterceptor {
        return AuthInterceptor(preferencesManager)
    }
    
    @Provides
    @Singleton
    fun provideUnauthorizedInterceptor(
        preferencesManager: PreferencesManager
    ): com.moreplex.moreplexplus.data.remote.interceptor.UnauthorizedInterceptor {
        return com.moreplex.moreplexplus.data.remote.interceptor.UnauthorizedInterceptor(preferencesManager)
    }
    
    @Provides
    @Singleton
    fun provideCache(@ApplicationContext context: Context): Cache {
        // 50 MB cache for HTTP responses
        // Cache is used for static/semi-static data (categories, movie details)
        // User-specific data (profile, subscriptions) is NOT cached
        // To clear cache: Settings → Apps → MoreplexPlus → Storage → Clear Cache
        // Or programmatically: File(context.cacheDir, "http_cache").deleteRecursively()
        val cacheSize = 50L * 1024 * 1024 // 50 MB
        val cacheDir = File(context.cacheDir, "http_cache")
        return Cache(cacheDir, cacheSize)
    }
    
    @Provides
    @Singleton
    fun provideConnectionPool(): ConnectionPool {
        // Reuse connections for better performance
        return ConnectionPool(
            maxIdleConnections = 5,
            keepAliveDuration = 5,
            timeUnit = TimeUnit.MINUTES
        )
    }
    
    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            // Use BASIC level for better performance (less overhead than BODY)
            // Can be changed to NONE in production builds
            level = HttpLoggingInterceptor.Level.BASIC
        }
    }
    
    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        unauthorizedInterceptor: com.moreplex.moreplexplus.data.remote.interceptor.UnauthorizedInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
        cache: Cache,
        connectionPool: ConnectionPool
    ): OkHttpClient {
        return OkHttpClient.Builder()
            // Interceptors
            .addInterceptor(authInterceptor)
            .addInterceptor(unauthorizedInterceptor)
            .addNetworkInterceptor(loggingInterceptor) // Network interceptor for better performance
            // Make opted-in GET responses cacheable: the API declares its desired freshness via a
            // request Cache-Control header (@Headers on the endpoint), but the server responses
            // don't carry caching headers — so rewrite the response to honor that max-age. Only
            // endpoints that opt in (featured/recent/coming-soon/categories) are cached; per-profile
            // endpoints have no such header and stay uncached.
            .addNetworkInterceptor { chain ->
                val request = chain.request()
                val response = chain.proceed(request)
                val reqCacheControl = request.header("Cache-Control")
                if (request.method == "GET" && reqCacheControl != null && reqCacheControl.contains("max-age")) {
                    response.newBuilder()
                        .removeHeader("Pragma")
                        .removeHeader("Cache-Control")
                        .header("Cache-Control", reqCacheControl)
                        .build()
                } else {
                    response
                }
            }

            // Caching
            .cache(cache)
            
            // Connection pooling for reusing connections
            .connectionPool(connectionPool)
            
            // Optimized timeouts
            .connectTimeout(15L, TimeUnit.SECONDS) // Reduced from 30s
            .readTimeout(20L, TimeUnit.SECONDS)    // Reduced from 30s
            .writeTimeout(20L, TimeUnit.SECONDS)   // Reduced from 30s
            .callTimeout(30L, TimeUnit.SECONDS)    // Overall timeout
            
            // Enable response compression (GZIP)
            // OkHttp handles this automatically
            
            // Retry on connection failure
            .retryOnConnectionFailure(true)
            
            .build()
    }
    
    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    
    @Provides
    @Singleton
    fun provideMoreplexApiService(
        retrofit: Retrofit
    ): MoreplexApiService {
        return retrofit.create(MoreplexApiService::class.java)
    }
}
