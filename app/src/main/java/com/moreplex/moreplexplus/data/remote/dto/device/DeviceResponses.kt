package com.moreplex.moreplexplus.data.remote.dto.device

import com.google.gson.annotations.SerializedName

// Device Keys
data class DeviceKeysResponse(
    @SerializedName("data")
    val data: List<DeviceKeyDto>
)

data class DeviceKeyResponse(
    @SerializedName("data")
    val data: DeviceKeyDto
)

data class DeviceKeyDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("key_code")
    val keyCode: String,
    @SerializedName("device_name")
    val deviceName: String?,
    @SerializedName("status")
    val status: String,
    @SerializedName("created_at")
    val createdAt: String,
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
