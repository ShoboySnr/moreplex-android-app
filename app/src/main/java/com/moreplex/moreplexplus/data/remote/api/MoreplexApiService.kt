package com.moreplex.moreplexplus.data.remote.api

import com.moreplex.moreplexplus.data.remote.dto.auth.AuthResponse
import com.moreplex.moreplexplus.data.remote.dto.auth.LoginRequest
import com.moreplex.moreplexplus.data.remote.dto.auth.RegisterRequest
import com.moreplex.moreplexplus.data.remote.dto.profile.ProfilesResponse
import retrofit2.Response
import retrofit2.http.*

interface MoreplexApiService {
    
    // ==================== Authentication ====================
    
    @POST("login")
    suspend fun login(
        @Query("locale") locale: String,
        @Body request: LoginRequest
    ): Response<AuthResponse>
    
    @POST("register")
    suspend fun register(
        @Query("locale") locale: String,
        @Body request: RegisterRequest
    ): Response<AuthResponse>
    
    @POST("logout")
    suspend fun logout(
        @Query("locale") locale: String
    ): Response<Unit>
    
    @POST("verify-email")
    suspend fun verifyEmail(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<AuthResponse>
    
    @POST("forgot-password")
    suspend fun forgotPassword(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<AuthResponse>
    
    @POST("reset-password")
    suspend fun resetPassword(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<AuthResponse>
    
    @GET("user")
    suspend fun getCurrentUser(
        @Query("locale") locale: String
    ): Response<AuthResponse>
    
    // ==================== Movies ====================
    
    @GET("movies/featured")
    suspend fun getFeaturedMovies(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.FeaturedMoviesResponse>
    
    @GET("movies/recent")
    suspend fun getRecentMovies(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.MoviesResponse>
    
    @GET("movies/coming-soon")
    suspend fun getComingSoonMovies(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.SimpleMoviesResponse>
    
    @GET("accounts/{profileId}/movies/most-watched")
    suspend fun getMostWatchedMovies(
        @Path("profileId") profileId: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.MostWatchedMoviesResponse>
    
    @GET("accounts/{profileId}/watch-all-progress")
    suspend fun getContinueWatching(
        @Path("profileId") profileId: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.ContinueWatchingResponse>
    
    @GET("movies/recommended")
    suspend fun getRecommendedMovies(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.SimpleMoviesResponse>
    
    // ==================== Categories ====================
    
    @GET("category")
    suspend fun getCategories(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.CategoriesResponse>
    
    @GET("category/{slug}/movies")
    suspend fun getCategoryMovies(
        @Path("slug") slug: String,
        @Query("locale") locale: String,
        @Query("page") page: Int
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.CategoryMoviesResponse>
    
    @GET("movies/search/{query}")
    suspend fun searchMovies(
        @Path("query") query: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.SimpleMoviesResponse>
    
    @GET("movies/{id}")
    suspend fun getMovieDetails(
        @Path("id") movieId: Int,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.MovieDetailResponse>
    
    @GET("movies/{slug}")
    suspend fun getMovieBySlug(
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.MovieDetailResponse>
    
    // ==================== Profiles ====================
    
    @GET("accounts")
    suspend fun getProfiles(
        @Query("locale") locale: String
    ): Response<ProfilesResponse>
    
    @Multipart
    @POST("accounts")
    suspend fun createProfile(
        @Query("locale") locale: String,
        @Part("name") name: okhttp3.RequestBody,
        @Part("language") language: okhttp3.RequestBody,
        @Part picture: okhttp3.MultipartBody.Part?
    ): Response<ProfilesResponse>
    
    @Multipart
    @POST("accounts/{id}")
    suspend fun updateProfile(
        @Path("id") id: Int,
        @Query("locale") locale: String,
        @Part("name") name: okhttp3.RequestBody,
        @Part("language") language: okhttp3.RequestBody,
        @Part picture: okhttp3.MultipartBody.Part?
    ): Response<ProfilesResponse>
    
    @DELETE("accounts/{id}")
    suspend fun deleteProfile(
        @Path("id") id: Int,
        @Query("locale") locale: String
    ): Response<Unit>
    
    @PUT("accounts/{id}/activate")
    suspend fun activateProfile(
        @Path("id") id: Int,
        @Query("locale") locale: String
    ): Response<Unit>
    
    // ==================== Live TV ====================
    
    @GET("readEpg")
    suspend fun getLiveChannels(
        @Query("language_code") languageCode: String,
        @Query("category") category: String? = null,
        @Query("page") page: Int = 1,
        @Query("slug") slug: String? = null,
        @Query("country_code") countryCode: String? = null,
        @Query("start_date") startDate: String? = null,
        @Query("end_date") endDate: String? = null
    ): Response<com.moreplex.moreplexplus.data.remote.dto.channel.LiveChannelsResponse>
    
    @GET("live-tv/channel-categories")
    suspend fun getChannelCategories(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.channel.ChannelCategoriesResponse>
    
    // ==================== My List ====================
    
    @GET("accounts/{profileId}/movies/my-list")
    suspend fun getMyList(
        @Path("profileId") profileId: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.MyListResponse>
    
    @POST("accounts/{profileId}/movies/{slug}/save")
    suspend fun addToMyList(
        @Path("profileId") profileId: String,
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<Unit>
    
    @DELETE("accounts/{profileId}/movies/{slug}/unsave")
    suspend fun removeFromMyList(
        @Path("profileId") profileId: String,
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<Unit>
    
    // ==================== Subscriptions ====================
    
    @GET("subscriptions")
    suspend fun getSubscriptions(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.subscription.SubscriptionsResponse>
    
    @POST("subscriptions/{id}/cancel")
    suspend fun cancelSubscription(
        @Path("id") id: Int,
        @Query("locale") locale: String
    ): Response<Unit>
    
    // ==================== Packages ====================
    
    @GET("packages")
    suspend fun getPackages(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.PackagesResponse>
    
    // ==================== Payment ====================
    
    @POST("create-payment")
    suspend fun createPayment(
        @Query("locale") locale: String,
        @Body request: com.moreplex.moreplexplus.data.remote.dto.payment.PaymentRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.PaymentResponse>
    
    @POST("create-paypal-payment")
    suspend fun createPayPalPayment(
        @Query("locale") locale: String,
        @Body request: com.moreplex.moreplexplus.data.remote.dto.payment.PaymentRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.PaymentResponse>
    
    @GET("verify-payment/{reference}")
    suspend fun verifyPayment(
        @Path("reference") reference: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.PaymentVerificationResponse>
    
    // ==================== Notifications ====================
    
    @GET("notifications/settings")
    suspend fun getNotificationSettings(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.notification.NotificationSettingsResponse>
    
    @PUT("notifications/settings")
    suspend fun updateNotificationSettings(
        @Query("locale") locale: String,
        @Body settings: Map<String, Boolean>
    ): Response<Unit>
    
    @GET("notifications")
    suspend fun getNotifications(
        @Query("locale") locale: String,
        @Query("page") page: Int = 1
    ): Response<com.moreplex.moreplexplus.data.remote.dto.notification.NotificationsResponse>
    
    // ==================== Device Keys ====================
    
    @GET("device-keys")
    suspend fun getDeviceKeys(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.DeviceKeysResponse>
    
    @POST("device-keys")
    suspend fun generateDeviceKey(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.DeviceKeyResponse>
    
    @DELETE("device-keys/{id}")
    suspend fun revokeDeviceKey(
        @Path("id") id: Int,
        @Query("locale") locale: String
    ): Response<Unit>
    
    // ==================== Decoders ====================
    
    @GET("decoders")
    suspend fun getDecoders(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.DecodersResponse>
    
    @POST("decoders")
    suspend fun addDecoder(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.DecoderResponse>
    
    @DELETE("decoders/{id}")
    suspend fun removeDecoder(
        @Path("id") id: Int,
        @Query("locale") locale: String
    ): Response<Unit>
    
    @PUT("decoders/{id}/refresh")
    suspend fun refreshDecoder(
        @Path("id") id: Int,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.DecoderResponse>
    
    // ==================== Security ====================
    
    @POST("change-password")
    suspend fun changePassword(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<Unit>
    
    @GET("sessions")
    suspend fun getActiveSessions(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.security.SessionsResponse>
    
    @DELETE("sessions/{id}")
    suspend fun signOutSession(
        @Path("id") id: Int,
        @Query("locale") locale: String
    ): Response<Unit>
    
    @POST("sessions/sign-out-all")
    suspend fun signOutAllSessions(
        @Query("locale") locale: String
    ): Response<Unit>
    
    // ==================== Contact ====================
    
    @POST("contact")
    suspend fun sendContactMessage(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<Unit>
    
    // ==================== Watch Progress ====================
    
    @GET("accounts/{profileId}/watch-progress")
    suspend fun getWatchProgress(
        @Path("profileId") profileId: String,
        @Query("watchable_id") watchableId: Int
    ): Response<com.moreplex.moreplexplus.data.remote.dto.progress.WatchProgressResponse>
    
    @POST("accounts/{profileId}/watch-progress")
    suspend fun saveWatchProgress(
        @Path("profileId") profileId: String,
        @Body request: Map<String, Any>
    ): Response<Unit>
    
    @DELETE("accounts/{profileId}/watch-progress")
    suspend fun deleteWatchProgress(
        @Path("profileId") profileId: String,
        @Query("watchable_id") watchableId: Int
    ): Response<Unit>
}
