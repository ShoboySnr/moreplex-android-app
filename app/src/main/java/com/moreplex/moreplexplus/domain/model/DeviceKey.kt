package com.moreplex.moreplexplus.domain.model

data class DeviceKey(
    val id: Int,
    val apiKey: String,
    val deviceName: String?,
    val deviceType: String?,
    val isActive: Boolean,
    val requestCount: Int,
    val lastUsedAt: String?,
    val createdAt: String?,
    val expiresAt: String?
)

data class Device(
    val id: Int,
    val name: String,
    val platform: String?,
    val browser: String?,
    val lastWatched: Long?,
    val isCurrent: Boolean
)

data class Decoder(
    val id: Int,
    val name: String,
    val serialNumber: String,
    val status: String,
    val location: String?,
    val lastSeen: String?,
    val createdAt: String
)
