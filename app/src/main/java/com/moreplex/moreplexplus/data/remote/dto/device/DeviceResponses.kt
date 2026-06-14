package com.moreplex.moreplexplus.data.remote.dto.device

import com.google.gson.annotations.SerializedName

// Account devices (concurrent viewing devices) — matches frontend /accounts/{id}/devices
data class AccountDevicesResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: List<AccountDeviceDto>?
)

data class AccountDeviceDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String?,
    @SerializedName("platform")
    val platform: String?,
    @SerializedName("browser")
    val browser: String?,
    @SerializedName("last_watched")
    val lastWatched: Long?,
    @SerializedName("is_current")
    val isCurrent: Int?
)

// Device Keys — response shape matches the web frontend: { success, keys: [...] }
data class DeviceKeysResponse(
    @SerializedName("success")
    val success: Boolean?,
    @SerializedName("keys")
    val keys: List<DeviceKeyDto>?
)

data class DeviceKeyResponse(
    @SerializedName("success")
    val success: Boolean?,
    @SerializedName("key")
    val key: DeviceKeyDto?,
    @SerializedName("data")
    val data: DeviceKeyDto?
)

data class DeviceKeyDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("api_key")
    val apiKey: String?,
    @SerializedName("device_name")
    val deviceName: String?,
    @SerializedName("device_type")
    val deviceType: String?,
    @SerializedName("is_active")
    val isActive: Boolean?,
    @SerializedName("request_count")
    val requestCount: Int?,
    @SerializedName("last_used_at")
    val lastUsedAt: String?,
    @SerializedName("created_at")
    val createdAt: String?,
    @SerializedName("expires_at")
    val expiresAt: String?
)

// Decoders
data class DecodersResponse(
    @SerializedName("data")
    val data: List<DecoderDto>
)

data class DecoderResponse(
    @SerializedName("data")
    val data: DecoderDto
)

data class DecoderDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("serial_number")
    val serialNumber: String,
    @SerializedName("status")
    val status: String,
    @SerializedName("location")
    val location: String?,
    @SerializedName("last_seen")
    val lastSeen: String?,
    @SerializedName("created_at")
    val createdAt: String
)
