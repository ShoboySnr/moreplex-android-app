package com.moreplex.moreplexplus.data.remote.api

import com.moreplex.moreplexplus.data.remote.dto.auth.AuthResponse
import com.moreplex.moreplexplus.data.remote.dto.auth.LoginRequest
import com.moreplex.moreplexplus.data.remote.dto.auth.RegisterRequest
import com.moreplex.moreplexplus.data.remote.dto.profile.ProfileResponse
import com.moreplex.moreplexplus.data.remote.dto.profile.ProfilesResponse
import retrofit2.Response
import retrofit2.http.*

interface MoreplexApiService {

    // ==================== Offline / Local movies ====================
    @POST("local-movies/scan-from-metas")
    suspend fun scanFromMetas(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.localmovie.ScanMetasRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.localmovie.ScanMetasResponse>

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
    
    // Emails a verification link to the account (backend builds the signed verify-email URL).
    @POST("verify-email")
    suspend fun sendVerificationLink(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<Unit>

    // Marks the email verified server-side when the signed link is opened (id + sha1 key).
    @GET("verify-email")
    suspend fun checkEmailVerification(
        @Query("id") id: Int,
        @Query("key") key: String,
        @Query("locale") locale: String
    ): Response<Unit>
    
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
    ): Response<com.moreplex.moreplexplus.data.remote.dto.auth.UserResponse>

    // ==================== Airtime & Data (Transaction API) ====================

    @GET("transaction/data/categories/{network}")
    suspend fun getDataCategories(
        @Path("network") network: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.DataCategoriesResponse>

    @GET("transaction/data/plans-by-service/{serviceId}")
    suspend fun getDataPlansByService(
        @Path("serviceId") serviceId: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.DataPlansResponse>

    @GET("transaction/data/plans/{network}")
    suspend fun getDataPlans(
        @Path("network") network: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.DataPlansResponse>

    @POST("transaction/data/purchase")
    suspend fun purchaseData(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.vtu.DataPurchaseRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.DataPurchaseResponse>

    @POST("transaction/airtime/purchase")
    suspend fun purchaseAirtime(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.vtu.AirtimePurchaseRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.AirtimePurchaseResponse>

    @GET("beneficiaries")
    suspend fun getBeneficiaries(
        @Query("type") type: String,
        @Query("profile_id") profileId: String?
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiaryListResponse>

    @POST("beneficiaries")
    suspend fun saveBeneficiary(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiarySaveRequest
    ): Response<Unit>

    // Networks shown in the airtime/data screens (fetched live from VTUGate).
    @GET("transaction/networks")
    suspend fun getNetworks(): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.NetworksResponse>

    // Poll targets for the airtime/data payment (no dependency on the browser redirect).
    @GET("transaction/airtime/verify/{requestId}")
    suspend fun verifyAirtime(
        @Path("requestId") requestId: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.VtuVerifyResponse>

    @GET("transaction/data/verify/{requestId}")
    suspend fun verifyData(
        @Path("requestId") requestId: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.VtuVerifyResponse>

    @POST("transaction/wallet/fund")
    suspend fun fundWallet(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.vtu.WalletFundRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.WalletFundResponse>

    @GET("transaction/wallet/verify/{requestId}")
    suspend fun verifyWalletFunding(
        @Path("requestId") requestId: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.VtuVerifyResponse>

    @POST("transaction/wallet/pay")
    suspend fun payWithWallet(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.vtu.WalletPayRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.WalletPayResponse>

    @GET("transaction/wallet/balance")
    suspend fun getWalletBalance(
        @Query("profile_id") profileId: String? = null
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.WalletBalanceResponse>

    @POST("vtu/create-paypal-payment")
    suspend fun createPayPalVtuPayment(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPayPalRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.PaymentResponse>

    @POST("vtu/create-pawapay-payment")
    suspend fun createPawaPayVtuDeposit(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPawaPayRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.PaymentResponse>

    // ==================== Electricity ====================
    @GET("transaction/electricity/discos")
    suspend fun getElectricityDiscos(): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.DiscosResponse>

    @POST("transaction/electricity/verify")
    suspend fun verifyElectricity(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.vtu.ElectricityVerifyRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.ElectricityVerifyResponse>

    @POST("transaction/electricity/purchase")
    suspend fun purchaseElectricity(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.vtu.ElectricityPurchaseRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.BillPurchaseResponse>

    // Poll target for bills (electricity).
    @GET("transaction/bill/verify/{requestId}")
    suspend fun verifyBill(
        @Path("requestId") requestId: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.vtu.BillVerifyResponse>

    // ==================== Movies ====================
    
    @Headers("Cache-Control: public, max-age=300") // Cache for 5 minutes
    @GET("movies/featured")
    suspend fun getFeaturedMovies(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.FeaturedMoviesResponse>
    
    @Headers("Cache-Control: public, max-age=300") // Cache for 5 minutes
    @GET("movies/recent")
    suspend fun getRecentMovies(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.MoviesResponse>
    
    @Headers("Cache-Control: public, max-age=1800") // Cache for 30 minutes
    @GET("movies/coming-soon")
    suspend fun getComingSoonMovies(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.SimpleMoviesResponse>
    
    @Headers("Cache-Control: public, max-age=300") // Cache for 5 minutes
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
    
    @Headers("Cache-Control: public, max-age=600") // Cache for 10 minutes
    @GET("movies/recommended")
    suspend fun getRecommendedMovies(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.SimpleMoviesResponse>
    
    // ==================== Categories ====================
    
    @Headers("Cache-Control: public, max-age=3600") // Cache for 1 hour
    @GET("category")
    suspend fun getCategories(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.CategoriesResponse>
    
    @Headers("Cache-Control: public, max-age=600") // Cache for 10 minutes
    @GET("category/{slug}/movies")
    suspend fun getCategoryMovies(
        @Path("slug") slug: String,
        @Query("locale") locale: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int? = null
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
    
    @Headers("Cache-Control: public, max-age=1800") // Cache for 30 minutes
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
    ): Response<ProfileResponse>
    
    @Multipart
    @POST("accounts/{id}")
    suspend fun updateProfile(
        @Path("id") id: Int,
        @Query("locale") locale: String,
        @Part("name") name: okhttp3.RequestBody,
        @Part("language") language: okhttp3.RequestBody,
        @Part picture: okhttp3.MultipartBody.Part?
    ): Response<ProfileResponse>
    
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

    @GET("accounts/{profileId}/device-limit")
    suspend fun checkDeviceLimit(
        @Path("profileId") profileId: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.profile.DeviceLimitResponse>

    @GET("accounts/{profileId}/devices")
    suspend fun getAccountDevices(
        @Path("profileId") profileId: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.AccountDevicesResponse>

    @POST("accounts/{profileId}/devices/sign-out")
    suspend fun signOutAllDevices(
        @Path("profileId") profileId: String,
        @Query("locale") locale: String
    ): Response<Unit>

    @DELETE("accounts/{profileId}/devices/{deviceId}")
    suspend fun removeDevice(
        @Path("profileId") profileId: String,
        @Path("deviceId") deviceId: Int,
        @Query("locale") locale: String
    ): Response<Unit>

    @GET("devices/slot-price")
    suspend fun getDeviceSlotPrice(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.DeviceSlotPriceResponse>

    @POST("devices/purchase-slot")
    suspend fun purchaseDeviceSlot(
        @Body body: Map<String, String>
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.PurchaseSlotResponse>

    @GET("devices/verify-slot/{reference}")
    suspend fun verifyDeviceSlot(
        @Path("reference") reference: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.DeviceSlotVerifyResponse>

    @GET("devices/change-status")
    suspend fun deviceChangeStatus(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.DeviceChangeStatusResponse>

    @POST("devices/purchase-change")
    suspend fun purchaseDeviceChange(
        @Body body: Map<String, String>
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.PurchaseSlotResponse>

    @GET("devices/verify-change/{reference}")
    suspend fun verifyDeviceChange(
        @Path("reference") reference: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.device.DeviceSlotVerifyResponse>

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

    // ==================== Fiber ====================

    @GET("fiber/packages")
    suspend fun getFiberPackages(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.fiber.FiberPackagesResponse>

    @GET("fiber/status")
    suspend fun getFiberStatus(): Response<com.moreplex.moreplexplus.data.remote.dto.fiber.FiberStatusResponse>

    @POST("fiber/subscribe")
    suspend fun subscribeFiber(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.fiber.FiberSubscribeRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.fiber.FiberSubscribeResponse>

    @POST("fiber/invoices/{id}/pay")
    suspend fun payFiberInvoice(
        @Path("id") id: Int,
        @Body request: com.moreplex.moreplexplus.data.remote.dto.fiber.FiberPayRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.fiber.FiberPayResponse>

    @GET("fiber/verify-payment/{reference}")
    suspend fun verifyFiberPayment(
        @Path("reference") reference: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.fiber.FiberVerifyResponse>

    @POST("fiber/renew")
    suspend fun renewFiber(): Response<com.moreplex.moreplexplus.data.remote.dto.fiber.FiberInvoiceResponse>

    @POST("fiber/upgrade")
    suspend fun upgradeFiber(
        @Body request: com.moreplex.moreplexplus.data.remote.dto.fiber.FiberUpgradeRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.fiber.FiberInvoiceResponse>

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

    @POST("create-pawapay-payment")
    suspend fun createPawaPayPayment(
        @Query("locale") locale: String,
        @Body request: com.moreplex.moreplexplus.data.remote.dto.payment.PaymentRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.PaymentResponse>

    @POST("create-nowpayments-payment")
    suspend fun createNowPaymentsPayment(
        @Query("locale") locale: String,
        @Body request: com.moreplex.moreplexplus.data.remote.dto.payment.PaymentRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.PaymentResponse>

    @POST("crypto/invoice")
    suspend fun createCryptoInvoice(
        @Query("locale") locale: String,
        @Body request: com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceRequest
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceResponse>

    @GET("verify-payment/{reference}")
    suspend fun verifyPayment(
        @Path("reference") reference: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.payment.VerifyPaymentResponse>
    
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
    
    // ==================== Personal Info (GDPR) ====================

    @GET("accounts/{profileId}/request-personal-info")
    suspend fun requestPersonalInfo(
        @Path("profileId") profileId: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.profile.RequestPersonalInfoResponse>

    // ==================== Contact ====================
    
    @POST("contact")
    suspend fun sendContactMessage(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<Unit>
    
    // ==================== Downloads ====================

    @GET("downloads")
    suspend fun getDownloads(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.download.DownloadsListResponse>

    @GET("downloads/stats")
    suspend fun getDownloadStats(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.download.DownloadStatsResponse>

    @POST("downloads")
    suspend fun initiateDownload(
        @Query("locale") locale: String,
        @Body request: Map<String, Any>
    ): Response<com.moreplex.moreplexplus.data.remote.dto.download.InitiateDownloadResponse>

    @GET("downloads/{downloadId}/status")
    suspend fun getDownloadStatus(
        @Path("downloadId") downloadId: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.download.DownloadStatusResponse>

    @POST("downloads/{downloadId}/status")
    suspend fun updateDownloadStatus(
        @Path("downloadId") downloadId: String,
        @Query("locale") locale: String,
        @Body request: Map<String, Any>
    ): Response<okhttp3.ResponseBody>

    @GET("downloads/{downloadId}/manifest")
    suspend fun getDownloadManifest(
        @Path("downloadId") downloadId: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.download.DownloadManifestResponse>

    @DELETE("downloads/{downloadId}")
    suspend fun deleteDownload(
        @Path("downloadId") downloadId: String,
        @Query("locale") locale: String
    ): Response<Unit>

    @POST("downloads/validate-license")
    suspend fun validateDownloadLicense(
        @Query("locale") locale: String,
        @Body request: Map<String, String>
    ): Response<com.moreplex.moreplexplus.data.remote.dto.download.ValidateLicenseResponse>

    @GET("movies/{slug}/download")
    suspend fun getMovieDownloadStatus(
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.download.MovieDownloadCheckResponse>

    // ==================== Related Movies ====================

    @Headers("Cache-Control: public, max-age=600")
    @GET("movies/{slug}/related")
    suspend fun getRelatedMovies(
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.SimpleMoviesResponse>

    // ==================== Likes ====================

    @GET("accounts/{profileId}/movies/{slug}/like")
    suspend fun getLikeStatus(
        @Path("profileId") profileId: String,
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.LikeStatusResponse>

    @POST("accounts/{profileId}/movies/{slug}/like")
    suspend fun toggleLike(
        @Path("profileId") profileId: String,
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.LikeStatusResponse>

    // Public like count for a movie.
    @GET("movies/{slug}/likes")
    suspend fun getLikesCount(
        @Path("slug") slug: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.LikesCountResponse>

    // ==================== Ad Banners ====================

    @Headers("Cache-Control: public, max-age=600")
    @GET("ad-banners")
    suspend fun getAdBanners(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.AdBannersResponse>

    // ==================== All Movies ====================

    @Headers("Cache-Control: public, max-age=300") // 5 minutes
    @GET("movies/all")
    suspend fun getAllMovies(
        @Query("locale") locale: String,
        @Query("page") page: Int = 1
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.MoviesResponse>

    // ==================== Genres ====================

    @Headers("Cache-Control: public, max-age=3600") // 1 hour
    @GET("genre")
    suspend fun getGenres(
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.GenresResponse>

    @Headers("Cache-Control: public, max-age=600") // 10 minutes
    @GET("genre/{genreId}/movies")
    suspend fun getGenreMovies(
        @Path("genreId") genreId: String,
        @Query("locale") locale: String,
        @Query("page") page: Int = 1
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.GenreMoviesResponse>

    // ==================== Series / Seasons / Episodes ====================

    @GET("movies/{slug}/series")
    suspend fun getSeasons(
        @Path("slug") slug: String,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.SeasonsResponse>

    @GET("series/{seasonId}/episodes")
    suspend fun getEpisodes(
        @Path("seasonId") seasonId: Int,
        @Query("locale") locale: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.movie.EpisodesResponse>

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

    // ==================== Transaction History ====================

    @GET("transaction/history")
    suspend fun getTransactions(
        @Query("type") type: String? = null,
        @Query("month") month: Int? = null,
        @Query("year") year: Int? = null,
        @Query("profile_id") profileId: String? = null,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 20
    ): Response<com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionListResponse>

    @GET("transaction/history/{id}")
    suspend fun getTransaction(
        @Path("id") id: String
    ): Response<com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionDetailResponse>
}
