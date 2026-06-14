package com.moreplex.moreplexplus.data.remote.dto.vtpass

import com.google.gson.annotations.SerializedName

data class DataPlansResponse(
    @SerializedName("status") val status: Boolean = false,
    @SerializedName("success") val success: Boolean = false,
    // The backend returns plans already grouped by validity (1 Day / 7 Days / 1 Month …).
    @SerializedName("data") val data: List<DataPlanGroupDto> = emptyList()
)

data class DataPlanGroupDto(
    @SerializedName("label") val label: String? = null,
    @SerializedName("order") val order: Int? = null,
    @SerializedName("plans") val plans: List<DataPlanDto> = emptyList()
)

data class DataPlanDto(
    @SerializedName("code") val variationCode: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("price") val amount: Int? = null,
    @SerializedName("data_size") val dataSize: String? = null,
    @SerializedName("validity") val validity: String? = null,
    @SerializedName("service_id") val serviceId: String? = null,
    @SerializedName("category") val category: String? = null
)
