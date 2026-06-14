package com.moreplex.moreplexplus.data.remote.dto.vtpass

import com.google.gson.annotations.SerializedName

data class DataPurchaseRequest(
    @SerializedName("network") val network: String,
    @SerializedName("phone_number") val phoneNumber: String,
    @SerializedName("service_id") val serviceId: String,
    @SerializedName("variation_code") val variationCode: String,
    @SerializedName("amount") val amount: Int,
    @SerializedName("plan_name") val planName: String? = null,
    @SerializedName("data_size") val dataSize: String? = null,
    @SerializedName("validity") val validity: String? = null
)

data class DataCategoriesResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: List<DataCategoryDto> = emptyList()
)

data class DataCategoryDto(
    @SerializedName("service_id") val serviceId: Int = 0,
    @SerializedName("data_type") val dataType: String? = null,
    @SerializedName("label") val label: String? = null
)

data class DataPurchaseData(
    @SerializedName("request_id") val requestId: String? = null,
    @SerializedName("payment_ref") val paymentRef: String? = null,
    @SerializedName("payment_url") val paymentUrl: String? = null,
    @SerializedName("amount") val amount: Double? = null,
    @SerializedName("network") val network: String? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null
)

data class DataPurchaseResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: DataPurchaseData? = null,
    @SerializedName("payment_provider") val paymentProvider: String? = null
)
