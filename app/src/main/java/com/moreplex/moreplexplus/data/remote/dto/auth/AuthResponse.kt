package com.moreplex.moreplexplus.data.remote.dto.auth

import com.google.gson.annotations.SerializedName

data class AuthResponse(
    @SerializedName("status")
    val status: String,

    @SerializedName("message")
    val message: AuthMessageDto
)

data class VerifyCodeResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("message") val message: String? = null
)

data class AuthMessageDto(
    @SerializedName("token")
    val token: String,
    
    @SerializedName("user")
    val user: UserDto,
    
    @SerializedName("expires_at")
    val expiresAt: String?,
    
    @SerializedName("voucher_redeemed")
    val voucherRedeemed: Boolean = false
)

data class UserDto(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("firstname")
    val firstname: String?,
    
    @SerializedName("surname")
    val surname: String?,
    
    @SerializedName("email")
    val email: String,
    
    @SerializedName("country")
    val country: String?,
    
    @SerializedName("email_verified_at")
    val emailVerifiedAt: String?,
    
    @SerializedName("subscription")
    val subscription: SubscriptionDto?
) {
    val name: String
        get() = listOfNotNull(firstname, surname).joinToString(" ").ifBlank { email }
}

data class SubscriptionDto(
    @SerializedName("id")
    val id: Int,

    // The API returns the plan name as "title"; keep "package_name" as a legacy alternate.
    @SerializedName(value = "title", alternate = ["package_name"])
    val packageName: String?,

    @SerializedName("period")
    val period: String?,

    // The API returns "price"; keep "amount" as a legacy alternate.
    @SerializedName(value = "price", alternate = ["amount"])
    val amount: String?,

    @SerializedName("status")
    val status: Int,

    @SerializedName("package_id")
    val packageId: Int? = null,

    @SerializedName("code")
    val code: String? = null,

    @SerializedName("type")
    val type: String? = null,

    @SerializedName("start_date")
    val startDate: String?,

    @SerializedName("end_date")
    val endDate: String?,

    @SerializedName("payment_provider")
    val paymentProvider: String?,

    @SerializedName("created_at")
    val createdAt: String?
)
