package com.moreplex.moreplexplus.data.remote.dto.vtpass

import com.google.gson.annotations.SerializedName

// ==================== Electricity ====================

data class ElectricityDisco(
    @SerializedName("service_id") val serviceId: Int = 0,
    @SerializedName("disco") val disco: String = "",
    @SerializedName("label") val label: String = ""
)

data class DiscosResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: List<ElectricityDisco> = emptyList()
)

data class ElectricityVerifyRequest(
    @SerializedName("service_id") val serviceId: Int,
    @SerializedName("meter_no") val meterNo: String,
    @SerializedName("disco") val disco: String
)

data class ElectricityVerifyResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("meter_name") val meterName: String? = null,
    @SerializedName("message") val message: String? = null
)

data class ElectricityPurchaseRequest(
    @SerializedName("service_id") val serviceId: Int,
    @SerializedName("disco") val disco: String,
    @SerializedName("meter_no") val meterNo: String,
    @SerializedName("amount") val amount: Int,
    @SerializedName("phone_number") val phoneNumber: String,
    @SerializedName("customer_name") val customerName: String? = null
)

// ==================== Cable TV ====================

data class TvService(
    @SerializedName("service_id") val serviceId: Int = 0,
    @SerializedName("tv_name") val tvName: String = "",
    @SerializedName("label") val label: String = ""
)

data class TvServicesResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: List<TvService> = emptyList()
)

data class CablePlan(
    @SerializedName("code") val code: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("price") val price: Int? = null
)

data class TvVerifyRequest(
    @SerializedName("service_id") val serviceId: Int,
    @SerializedName("phone") val phone: String,
    @SerializedName("smartcard_number") val smartcardNumber: String
)

data class TvVerifyResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("smartcard_name") val smartcardName: String? = null,
    @SerializedName("cable_plans") val cablePlans: List<CablePlan> = emptyList(),
    @SerializedName("message") val message: String? = null
)

data class TvPurchaseRequest(
    @SerializedName("service_id") val serviceId: Int,
    @SerializedName("smartcard_number") val smartcardNumber: String,
    @SerializedName("phone_number") val phoneNumber: String,
    @SerializedName("plan_code") val planCode: String,
    @SerializedName("plan_name") val planName: String,
    @SerializedName("amount") val amount: Int,
    @SerializedName("customer_name") val customerName: String? = null
)

// ==================== Shared bill purchase / verify ====================

data class BillPurchaseData(
    @SerializedName("request_id") val requestId: String? = null,
    @SerializedName("payment_ref") val paymentRef: String? = null,
    @SerializedName("payment_url") val paymentUrl: String? = null,
    @SerializedName("amount") val amount: Double? = null
)

data class BillPurchaseResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: BillPurchaseData? = null
)

data class BillVerifyData(
    @SerializedName("request_id") val requestId: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("amount") val amount: Int? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null,
    @SerializedName("network") val network: String? = null
)

data class BillVerifyResponse(
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: BillVerifyData? = null
)
