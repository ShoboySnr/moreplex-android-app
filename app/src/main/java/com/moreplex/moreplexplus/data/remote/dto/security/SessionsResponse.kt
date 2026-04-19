package com.moreplex.moreplexplus.data.remote.dto.security

import com.google.gson.annotations.SerializedName

data class SessionsResponse(
    @SerializedName("data")
    val data: List<SessionDto>
)

data class SessionDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("device_name")
    val deviceName: String,
    @SerializedName("device_type")
    val deviceType: String?,
    @SerializedName("ip_address")
    val ipAddress: String?,
    @SerializedName("location")
    val location: String?,
    @SerializedName("last_active")
    val lastActive: String,
    @SerializedName("is_current")
    val isCurrent: Boolean,
    @SerializedName("created_at")
    val createdAt: String
)
