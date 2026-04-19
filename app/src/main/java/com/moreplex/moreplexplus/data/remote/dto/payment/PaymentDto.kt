package com.moreplex.moreplexplus.data.remote.dto.payment

import com.google.gson.annotations.SerializedName

data class PaymentRequest(
    @SerializedName("invoice") val invoice: String,
    @SerializedName("amount") val amount: String,
    @SerializedName("description") val description: String,
    @SerializedName("email") val email: String,
    @SerializedName("package_id") val packageId: Int,
    @SerializedName("return_url") val returnUrl: String,
    @SerializedName("cancel_url") val cancelUrl: String
)

data class PaymentResponse(
    @SerializedName("status") val status: Boolean,
    @SerializedName("data") val data: PaymentDataDto
)

data class PaymentDataDto(
    @SerializedName("payment_ref") val paymentRef: String,
    @SerializedName("redirect_url") val redirectUrl: String?,
    @SerializedName("approval_url") val approvalUrl: String?,
    @SerializedName("deposit_id") val depositId: String?
)

data class PaymentVerificationResponse(
    @SerializedName("status") val status: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("subscription") val subscription: SubscriptionDto?
)

data class SubscriptionDto(
    @SerializedName("id") val id: Int,
    @SerializedName("user_id") val userId: Int,
    @SerializedName("package_id") val packageId: Int,
    @SerializedName("status") val status: Int,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("payment_provider") val paymentProvider: String,
    @SerializedName("amount") val amount: String
)
