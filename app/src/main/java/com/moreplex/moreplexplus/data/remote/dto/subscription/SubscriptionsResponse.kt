package com.moreplex.moreplexplus.data.remote.dto.subscription

import com.google.gson.annotations.SerializedName

data class SubscriptionsResponse(
    @SerializedName("data")
    val data: List<SubscriptionDto>
)

data class SubscriptionDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("package_name")
    val packageName: String,
    @SerializedName("period")
    val period: String,
    @SerializedName("amount")
    val amount: String,
    @SerializedName("status")
    val status: Int,
    @SerializedName("start_date")
    val startDate: String?,
    @SerializedName("end_date")
    val endDate: String?,
    @SerializedName("payment_provider")
    val paymentProvider: String?,
    @SerializedName("created_at")
    val createdAt: String
)
