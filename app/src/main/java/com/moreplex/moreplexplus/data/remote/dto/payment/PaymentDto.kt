package com.moreplex.moreplexplus.data.remote.dto.payment

import com.google.gson.annotations.SerializedName

data class PaymentRequest(
    @SerializedName("invoice") val invoice: String,
    @SerializedName("amount") val amount: String,
    @SerializedName("description") val description: String,
    @SerializedName("email") val email: String,
    @SerializedName("package_id") val packageId: Int,
    @SerializedName("return_url") val returnUrl: String,
    @SerializedName("cancel_url") val cancelUrl: String?,
    // Additional required fields from package
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("name") val name: String,
    @SerializedName("period") val period: String,
    @SerializedName("code") val code: String,
    @SerializedName("type") val type: String,
    @SerializedName("duration") val duration: Int,
    @SerializedName("price") val price: Double,
    // PawaPay (mobile money) fields — only sent for the PawaPay flow
    @SerializedName("phone_number") val phoneNumber: String? = null,
    @SerializedName("provider") val provider: String? = null,
    @SerializedName("country") val country: String? = null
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

data class CryptoInvoiceRequest(
    @SerializedName("reference") val reference: String,
    @SerializedName("amount") val amount: Double,
    @SerializedName("currency") val currency: String = "ngn",
    @SerializedName("description") val description: String,
    @SerializedName("return_url") val returnUrl: String
)

data class CryptoInvoiceResponse(
    @SerializedName("status") val status: Boolean,
    @SerializedName("data") val data: CryptoInvoiceDataDto
)

data class CryptoInvoiceDataDto(
    @SerializedName("reference") val reference: String?,
    @SerializedName("redirect_url") val redirectUrl: String?,
    @SerializedName("invoice_id") val invoiceId: String?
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
