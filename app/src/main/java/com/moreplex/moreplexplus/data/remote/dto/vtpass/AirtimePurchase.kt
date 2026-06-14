package com.moreplex.moreplexplus.data.remote.dto.vtpass

import com.google.gson.annotations.SerializedName

data class AirtimePurchaseRequest(
    @SerializedName("network") val network: String,
    @SerializedName("phone_number") val phoneNumber: String,
    @SerializedName("amount") val amount: Int
)

data class AirtimePurchaseData(
    @SerializedName("request_id") val requestId: String? = null,
    @SerializedName("payment_ref") val paymentRef: String? = null,
    @SerializedName("payment_url") val paymentUrl: String? = null,
    @SerializedName("amount") val amount: Double? = null,
    @SerializedName("network") val network: String? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null
)

data class AirtimePurchaseResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: AirtimePurchaseData? = null,
    @SerializedName("payment_provider") val paymentProvider: String? = null
)
