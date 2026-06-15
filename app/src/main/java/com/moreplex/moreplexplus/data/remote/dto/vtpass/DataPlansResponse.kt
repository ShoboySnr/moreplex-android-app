package com.moreplex.moreplexplus.data.remote.dto.vtpass

import com.google.gson.annotations.SerializedName

data class DataPlansResponse(
    @SerializedName("status") val status: Boolean = false,
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: List<DataPlanDto> = emptyList()
)

data class DataPlanDto(
    @SerializedName("variation_code") val variationCode: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("amount") val amount: Int? = null,
    @SerializedName("data_size") val dataSize: String? = null,
    @SerializedName("validity") val validity: String? = null,
    @SerializedName("service_id") val serviceId: String? = null,
    @SerializedName("category") val category: String? = null
)
