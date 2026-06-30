package com.moreplex.moreplexplus.data.remote.dto.vtu

import com.google.gson.annotations.SerializedName

data class WalletFundRequest(
    @SerializedName("amount") val amount: Int,
    @SerializedName("payment_provider") val paymentProvider: String? = null
)

data class WalletFundData(
    @SerializedName("request_id") val requestId: String? = null,
    @SerializedName("payment_ref") val paymentRef: String? = null,
    @SerializedName("amount") val amount: Double? = null
)

data class WalletFundResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: WalletFundData? = null,
    @SerializedName("payment_provider") val paymentProvider: String? = null
)

data class VtuPayPalRequest(
    @SerializedName("reference") val reference: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("description") val description: String,
    @SerializedName("return_url") val returnUrl: String,
    @SerializedName("cancel_url") val cancelUrl: String
)

data class VtuPawaPayRequest(
    @SerializedName("reference") val reference: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("phone_number") val phoneNumber: String,
    @SerializedName("provider") val provider: String,
    @SerializedName("country") val country: String,
    @SerializedName("description") val description: String
)
