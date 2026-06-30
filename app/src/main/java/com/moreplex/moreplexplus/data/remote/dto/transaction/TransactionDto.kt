package com.moreplex.moreplexplus.data.remote.dto.transaction

import com.google.gson.annotations.SerializedName

data class TransactionDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("request_id") val requestId: String? = null,
    @SerializedName("transaction_id") val transactionId: String? = null,
    @SerializedName("transaction_type") val transactionType: String? = null,
    @SerializedName("formatted_type") val formattedType: String? = null,
    @SerializedName("service_name") val serviceName: String? = null,
    @SerializedName("amount") val amount: Double? = null,
    @SerializedName("total_amount") val totalAmount: Double? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("status_color") val statusColor: String? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null,
    @SerializedName("meter_number") val meterNumber: String? = null,
    @SerializedName("smartcard_number") val smartcardNumber: String? = null,
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("plan_name") val planName: String? = null,
    @SerializedName("disco") val disco: String? = null,
    @SerializedName("bouquet") val bouquet: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("payment_method") val paymentMethod: String? = null,
    @SerializedName("response_description") val responseDescription: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class TransactionListResponse(
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("data") val data: List<TransactionDto>? = null,
    @SerializedName("pagination") val pagination: PaginationDto? = null
)

data class PaginationDto(
    @SerializedName("current_page") val currentPage: Int? = null,
    @SerializedName("last_page") val lastPage: Int? = null,
    @SerializedName("per_page") val perPage: Int? = null,
    @SerializedName("total") val total: Int? = null
)

data class TransactionDetailResponse(
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("data") val data: TransactionDto? = null
)
