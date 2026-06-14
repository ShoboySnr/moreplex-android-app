package com.moreplex.moreplexplus.data.remote.dto.subscription

import com.google.gson.annotations.SerializedName

data class SubscriptionsResponse(
    @SerializedName("data")
    val data: List<SubscriptionDto>
)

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
