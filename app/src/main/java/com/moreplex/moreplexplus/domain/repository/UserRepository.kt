package com.moreplex.moreplexplus.domain.repository

import com.moreplex.moreplexplus.domain.model.*

interface UserRepository {
    // My List
    suspend fun getMyList(profileId: String): Result<List<Movie>>
    suspend fun addToMyList(profileId: String, movieSlug: String): Result<Unit>
    suspend fun removeFromMyList(profileId: String, movieSlug: String): Result<Unit>
    
    // Subscriptions
    suspend fun getSubscriptions(): Result<List<Subscription>>
    suspend fun cancelSubscription(subscriptionId: Int): Result<Unit>
    
    // Notifications
    suspend fun getNotificationSettings(): Result<NotificationSettings>
    suspend fun updateNotificationSettings(settings: Map<String, Boolean>): Result<Unit>
    
    // Account devices (concurrent viewing)
    suspend fun getDevices(): Result<List<Device>>
    suspend fun signOutAllDevices(): Result<Unit>
    suspend fun removeDevice(deviceId: Int): Result<Unit>
    suspend fun getDeviceSlotPrice(): Result<com.moreplex.moreplexplus.data.remote.dto.device.DeviceSlotPriceDto>
    suspend fun purchaseDeviceSlot(provider: String?, returnUrl: String?): Result<com.moreplex.moreplexplus.data.remote.dto.device.PurchaseSlotDataDto>
    suspend fun purchaseDeviceChange(provider: String?, returnUrl: String?): Result<com.moreplex.moreplexplus.data.remote.dto.device.PurchaseSlotDataDto>

    // Device Keys
    suspend fun getDeviceKeys(): Result<List<DeviceKey>>
    suspend fun generateDeviceKey(deviceName: String): Result<DeviceKey>
    suspend fun revokeDeviceKey(keyId: Int): Result<Unit>
    
    // Decoders
    suspend fun getDecoders(): Result<List<Decoder>>
    suspend fun addDecoder(name: String, serialNumber: String, location: String): Result<Decoder>
    suspend fun removeDecoder(decoderId: Int): Result<Unit>
    suspend fun refreshDecoder(decoderId: Int): Result<Decoder>
    
    // Security
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit>
    suspend fun getActiveSessions(): Result<List<ActiveSession>>
    suspend fun signOutSession(sessionId: Int): Result<Unit>
    suspend fun signOutAllSessions(): Result<Unit>
    
    // Contact
    suspend fun sendContactMessage(name: String, email: String, subject: String, message: String): Result<Unit>

    // Personal Info (GDPR) — returns estimated processing time on success
    suspend fun requestPersonalInfo(): Result<String?>
    
    // Watch Progress
    suspend fun getWatchProgress(movieId: Int): Result<Long>
    suspend fun saveWatchProgress(movieId: Int, position: Long): Result<Unit>
    suspend fun deleteWatchProgress(movieId: Int): Result<Unit>
}
