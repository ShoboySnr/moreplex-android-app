package com.moreplex.moreplexplus.domain.model

data class DeviceKey(
    val id: Int,
    val keyCode: String,
    val deviceName: String?,
    val status: String,
    val createdAt: String,
    val expiresAt: String?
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
