package com.moreplex.moreplexplus.data.repository

import com.moreplex.moreplexplus.core.util.MovieImageHelper
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.domain.model.*
import com.moreplex.moreplexplus.domain.repository.UserRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : UserRepository {
    
    private suspend fun getLocale(): String {
        return preferencesManager.getLanguage().first()
    }
    
    // My List
    override suspend fun getMyList(profileId: String): Result<List<Movie>> {
        return try {
            val locale = getLocale()
            val response = api.getMyList(profileId, locale)
            
            if (response.isSuccessful && response.body() != null) {
                val movies = response.body()!!.data?.movies?.map { dto ->
                    Movie(
                        id = dto.id,
                        title = MovieImageHelper.extractMovieTitle(dto, locale),
                        slug = dto.slug,
                        subtitle = dto.subtitle,
                        description = MovieImageHelper.extractMovieDescription(dto, locale),
                        overview = dto.overview,
                        releaseDate = dto.releaseDate,
                        duration = dto.duration,
                        type = dto.type,
                        coverImageUrl = MovieImageHelper.extractCoverImage(dto, locale),
                        banner = dto.banner,
                        bannerFullPath = dto.bannerFullPath,
                        topBannerWebsitePath = dto.topBannerWebsitePath,
                        thumbnailPath = dto.thumbnailPath,
                        featuredImagePath = MovieImageHelper.extractFeaturedImage(dto, locale),
                        trailerUrl = dto.trailerUrl?.hls?.firstOrNull(),
                        movieUrl = dto.movieUrl?.hls?.firstOrNull(),
                        feed = dto.feed,
                        moviePath = dto.moviePath,
                        rating = dto.rating,
                        language = dto.language,
                        genre = dto.genre,
                        canLike = dto.canLike ?: false,
                        isComingSoon = dto.isComingSoon ?: false,
                        recentlyAdded = dto.recentlyAdded ?: false
                    )
                } ?: emptyList()
                Result.success(movies)
            } else {
                Result.failure(Exception("Failed to fetch my list"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun addToMyList(profileId: String, movieSlug: String): Result<Unit> {
        return try {
            val locale = getLocale()
            val response = api.addToMyList(profileId, movieSlug, locale)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to add to list"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun removeFromMyList(profileId: String, movieSlug: String): Result<Unit> {
        return try {
            val locale = getLocale()
            val response = api.removeFromMyList(profileId, movieSlug, locale)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to remove from list"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Subscriptions
    override suspend fun getSubscriptions(): Result<List<Subscription>> {
        return try {
            val locale = getLocale()
            val response = api.getSubscriptions(locale)
            
            if (response.isSuccessful && response.body() != null) {
                val subscriptions = response.body()!!.data.map { dto ->
                    Subscription(
                        id = dto.id,
                        packageName = dto.packageName?.takeIf { it.isNotBlank() } ?: "Subscription",
                        period = dto.period ?: "Monthly",
                        amount = dto.amount ?: "0.00",
                        status = dto.status,
                        startDate = dto.startDate,
                        endDate = dto.endDate,
                        paymentProvider = dto.paymentProvider,
                        createdAt = dto.createdAt ?: "",
                        packageId = dto.packageId,
                        code = dto.code,
                        type = dto.type
                    )
                }
                Result.success(subscriptions)
            } else {
                Result.failure(Exception("Failed to fetch subscriptions"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun cancelSubscription(subscriptionId: Int): Result<Unit> {
        return try {
            val locale = getLocale()
            val response = api.cancelSubscription(subscriptionId, locale)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to cancel subscription"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Notifications
    override suspend fun getNotificationSettings(): Result<NotificationSettings> {
        return try {
            val locale = getLocale()
            val response = api.getNotificationSettings(locale)
            
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.data
                val settings = NotificationSettings(
                    emailNotifications = dto.emailNotifications,
                    pushNotifications = dto.pushNotifications,
                    newReleases = dto.newReleases,
                    recommendations = dto.recommendations,
                    promotions = dto.promotions
                )
                Result.success(settings)
            } else {
                Result.failure(Exception("Failed to fetch notification settings"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun updateNotificationSettings(settings: Map<String, Boolean>): Result<Unit> {
        return try {
            val locale = getLocale()
            val response = api.updateNotificationSettings(locale, settings)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to update notification settings"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Device Keys
    override suspend fun getDevices(): Result<List<Device>> {
        return try {
            val locale = getLocale()
            val profileId = preferencesManager.profileId.first()
                ?: return Result.failure(Exception("No profile selected"))
            val response = api.getAccountDevices(profileId.toString(), locale)
            if (response.isSuccessful && response.body() != null) {
                val devices = (response.body()!!.data ?: emptyList()).map { dto ->
                    Device(
                        id = dto.id,
                        name = dto.name ?: "Unknown Device",
                        platform = dto.platform,
                        browser = dto.browser,
                        lastWatched = dto.lastWatched,
                        isCurrent = dto.isCurrent == 1
                    )
                }
                Result.success(devices)
            } else {
                Result.failure(Exception("Failed to fetch devices"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signOutAllDevices(): Result<Unit> {
        return try {
            val locale = getLocale()
            val profileId = preferencesManager.profileId.first()
                ?: return Result.failure(Exception("No profile selected"))
            val response = api.signOutAllDevices(profileId.toString(), locale)
            if (response.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("Failed to sign out devices"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun removeDevice(deviceId: Int): Result<Unit> {
        return try {
            val locale = getLocale()
            val profileId = preferencesManager.profileId.first()
                ?: return Result.failure(Exception("No profile selected"))
            val response = api.removeDevice(profileId.toString(), deviceId, locale)
            if (response.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("Failed to remove device"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDeviceSlotPrice(): Result<com.moreplex.moreplexplus.data.remote.dto.device.DeviceSlotPriceDto> {
        return try {
            val response = api.getDeviceSlotPrice(getLocale())
            val data = response.body()?.data
            if (response.isSuccessful && data != null) Result.success(data)
            else Result.failure(Exception("Failed to fetch device price"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun purchaseDeviceSlot(provider: String?, returnUrl: String?): Result<com.moreplex.moreplexplus.data.remote.dto.device.PurchaseSlotDataDto> {
        return try {
            val body = buildMap {
                provider?.let { put("provider", it) }
                returnUrl?.let { put("return_url", it) }
            }
            val response = api.purchaseDeviceSlot(body)
            val data = response.body()?.data
            if (response.isSuccessful && data != null) Result.success(data)
            else Result.failure(Exception(response.body()?.message ?: "Could not start device purchase"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun purchaseDeviceChange(provider: String?, returnUrl: String?): Result<com.moreplex.moreplexplus.data.remote.dto.device.PurchaseSlotDataDto> {
        return try {
            val body = buildMap {
                provider?.let { put("provider", it) }
                returnUrl?.let { put("return_url", it) }
            }
            val response = api.purchaseDeviceChange(body)
            val data = response.body()?.data
            if (response.isSuccessful && data != null) Result.success(data)
            else Result.failure(Exception(response.body()?.message ?: "Could not start device-change payment"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDeviceKeys(): Result<List<DeviceKey>> {
        return try {
            val locale = getLocale()
            val response = api.getDeviceKeys(locale)
            
            if (response.isSuccessful && response.body() != null) {
                val keys = (response.body()!!.keys ?: emptyList()).map { it.toDeviceKey() }
                Result.success(keys)
            } else {
                Result.failure(Exception("Failed to fetch device keys"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun generateDeviceKey(deviceName: String): Result<DeviceKey> {
        return try {
            val locale = getLocale()
            val request = mapOf("device_name" to deviceName)
            val response = api.generateDeviceKey(locale, request)

            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.key ?: response.body()!!.data
                    ?: return Result.failure(Exception("Failed to generate device key"))
                Result.success(dto.toDeviceKey())
            } else {
                Result.failure(Exception("Failed to generate device key"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun revokeDeviceKey(keyId: Int): Result<Unit> {
        return try {
            val locale = getLocale()
            val response = api.revokeDeviceKey(keyId, locale)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to revoke device key"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Decoders
    override suspend fun getDecoders(): Result<List<Decoder>> {
        return try {
            val locale = getLocale()
            val response = api.getDecoders(locale)
            
            if (response.isSuccessful && response.body() != null) {
                val decoders = response.body()!!.data.map { dto ->
                    Decoder(
                        id = dto.id,
                        name = dto.name,
                        serialNumber = dto.serialNumber,
                        status = dto.status,
                        location = dto.location,
                        lastSeen = dto.lastSeen,
                        createdAt = dto.createdAt
                    )
                }
                Result.success(decoders)
            } else {
                Result.failure(Exception("Failed to fetch decoders"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun addDecoder(name: String, serialNumber: String, location: String): Result<Decoder> {
        return try {
            val locale = getLocale()
            val request = mapOf(
                "name" to name,
                "serial_number" to serialNumber,
                "location" to location
            )
            val response = api.addDecoder(locale, request)
            
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.data
                val decoder = Decoder(
                    id = dto.id,
                    name = dto.name,
                    serialNumber = dto.serialNumber,
                    status = dto.status,
                    location = dto.location,
                    lastSeen = dto.lastSeen,
                    createdAt = dto.createdAt
                )
                Result.success(decoder)
            } else {
                Result.failure(Exception("Failed to add decoder"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun removeDecoder(decoderId: Int): Result<Unit> {
        return try {
            val locale = getLocale()
            val response = api.removeDecoder(decoderId, locale)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to remove decoder"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun refreshDecoder(decoderId: Int): Result<Decoder> {
        return try {
            val locale = getLocale()
            val response = api.refreshDecoder(decoderId, locale)
            
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.data
                val decoder = Decoder(
                    id = dto.id,
                    name = dto.name,
                    serialNumber = dto.serialNumber,
                    status = dto.status,
                    location = dto.location,
                    lastSeen = dto.lastSeen,
                    createdAt = dto.createdAt
                )
                Result.success(decoder)
            } else {
                Result.failure(Exception("Failed to refresh decoder"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Security
    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        return try {
            val locale = getLocale()
            val request = mapOf(
                "current_password" to currentPassword,
                "new_password" to newPassword,
                "new_password_confirmation" to newPassword
            )
            val response = api.changePassword(locale, request)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to change password"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getActiveSessions(): Result<List<ActiveSession>> {
        return try {
            val locale = getLocale()
            val response = api.getActiveSessions(locale)
            
            if (response.isSuccessful && response.body() != null) {
                val sessions = response.body()!!.data.map { dto ->
                    ActiveSession(
                        id = dto.id,
                        deviceName = dto.deviceName,
                        deviceType = dto.deviceType,
                        ipAddress = dto.ipAddress,
                        location = dto.location,
                        lastActive = dto.lastActive,
                        isCurrent = dto.isCurrent,
                        createdAt = dto.createdAt
                    )
                }
                Result.success(sessions)
            } else {
                Result.failure(Exception("Failed to fetch active sessions"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun signOutSession(sessionId: Int): Result<Unit> {
        return try {
            val locale = getLocale()
            val response = api.signOutSession(sessionId, locale)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to sign out session"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun signOutAllSessions(): Result<Unit> {
        return try {
            val locale = getLocale()
            val response = api.signOutAllSessions(locale)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to sign out all sessions"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Contact
    override suspend fun sendContactMessage(name: String, email: String, subject: String, message: String): Result<Unit> {
        return try {
            val locale = getLocale()
            val request = mapOf(
                "name" to name,
                "email" to email,
                "subject" to subject,
                "message" to message
            )
            val response = api.sendContactMessage(locale, request)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to send message"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun requestPersonalInfo(): Result<String?> {
        return try {
            val locale = getLocale()
            val profileId = preferencesManager.profileId.first()
                ?: return Result.failure(Exception("Profile ID not found"))
            val response = api.requestPersonalInfo(profileId.toString(), locale)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.status?.contains("success", ignoreCase = true) == true) {
                    Result.success(body.data?.estimatedTime)
                } else {
                    Result.failure(Exception(body.message ?: "Failed to request personal information"))
                }
            } else {
                Result.failure(Exception(response.message() ?: "Failed to request personal information"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Watch Progress
    override suspend fun getWatchProgress(movieId: Int): Result<Long> {
        return try {
            val profileId = preferencesManager.profileId.first()
            val response = api.getWatchProgress(profileId.toString(), movieId)
            
            if (response.isSuccessful && response.body() != null) {
                val progress = response.body()!!.data?.durationWatched ?: 0L
                Result.success(progress)
            } else {
                Result.success(0L) // No progress saved
            }
        } catch (e: Exception) {
            Result.success(0L) // Default to start if error
        }
    }
    
    override suspend fun saveWatchProgress(movieId: Int, position: Long): Result<Unit> {
        return try {
            val profileId = preferencesManager.profileId.first()
            val request = mapOf(
                "watchable_type" to "movie",
                "watchable_id" to movieId,
                "duration_watched" to position
            )
            val response = api.saveWatchProgress(profileId.toString(), request)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to save progress"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun deleteWatchProgress(movieId: Int): Result<Unit> {
        return try {
            val profileId = preferencesManager.profileId.first()
            val response = api.deleteWatchProgress(profileId.toString(), movieId)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to delete progress"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

private fun com.moreplex.moreplexplus.data.remote.dto.device.DeviceKeyDto.toDeviceKey(): DeviceKey =
    DeviceKey(
        id = id,
        apiKey = apiKey ?: "",
        deviceName = deviceName,
        deviceType = deviceType,
        isActive = isActive ?: true,
        requestCount = requestCount ?: 0,
        lastUsedAt = lastUsedAt,
        createdAt = createdAt,
        expiresAt = expiresAt
    )
