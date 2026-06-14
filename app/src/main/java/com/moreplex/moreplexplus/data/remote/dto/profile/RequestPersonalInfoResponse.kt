package com.moreplex.moreplexplus.data.remote.dto.profile

import com.google.gson.annotations.SerializedName

data class RequestPersonalInfoResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: RequestPersonalInfoData?
)

data class RequestPersonalInfoData(
    @SerializedName("request_id") val requestId: String?,
    @SerializedName("estimated_time") val estimatedTime: String?
)

data class DeviceLimitResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: DeviceLimitData?
)

data class DeviceLimitData(
    @SerializedName("device_count") val deviceCount: Int?,
    @SerializedName("max_devices") val maxDevices: Int?,
    @SerializedName("can_add_device") val canAddDevice: Boolean?
)
