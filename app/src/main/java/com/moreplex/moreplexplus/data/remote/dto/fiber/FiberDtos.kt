package com.moreplex.moreplexplus.data.remote.dto.fiber

import com.google.gson.annotations.SerializedName

data class FiberPackage(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("price") val price: Int,
    @SerializedName("billing_cycle") val billingCycle: String? = null,
    @SerializedName("speed_down_mbps") val speedDown: Int = 0,
    @SerializedName("speed_up_mbps") val speedUp: Int = 0,
    @SerializedName("install_fee") val installFee: Int = 0,
    @SerializedName("activation_fee") val activationFee: Int = 0,
    @SerializedName("fair_usage_gb") val fairUsageGb: Int? = null
)

data class FiberPackagesResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: List<FiberPackage> = emptyList()
)

data class FiberEntitlement(
    @SerializedName("id") val id: Int,
    @SerializedName("status") val status: String,
    @SerializedName("package_id") val packageId: Int? = null,
    @SerializedName("bandwidth_profile") val bandwidthProfile: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null,
    @SerializedName("package") val pkg: FiberPackage? = null
)

data class FiberStatusData(
    @SerializedName("entitlement") val entitlement: FiberEntitlement? = null
)

data class FiberStatusResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: FiberStatusData? = null
)

data class FiberInvoice(
    @SerializedName("id") val id: Int,
    @SerializedName("invoice_no") val invoiceNo: String? = null,
    @SerializedName("amount") val amount: Int = 0
)

data class FiberSubscribeData(
    @SerializedName("invoice") val invoice: FiberInvoice
)

data class FiberSubscribeResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: FiberSubscribeData? = null,
    @SerializedName("message") val message: String? = null
)

data class FiberInvoiceResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: FiberInvoice? = null,
    @SerializedName("message") val message: String? = null
)

data class FiberPayData(
    @SerializedName("provider") val provider: String? = null,
    @SerializedName("reference") val reference: String? = null,
    @SerializedName("redirect_url") val redirectUrl: String? = null
)

data class FiberPayResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: FiberPayData? = null,
    @SerializedName("message") val message: String? = null
)

data class FiberVerifyResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null
)

data class FiberSubscribeRequest(
    @SerializedName("package_id") val packageId: Int,
    @SerializedName("service_address") val serviceAddress: String,
    @SerializedName("city") val city: String? = null,
    @SerializedName("zip") val zip: String? = null,
    @SerializedName("state") val state: String? = null,
    @SerializedName("country") val country: String? = null
)

data class FiberPayRequest(
    @SerializedName("provider") val provider: String,
    @SerializedName("phone_number") val phoneNumber: String? = null,
    @SerializedName("return_url") val returnUrl: String
)

data class FiberUpgradeRequest(
    @SerializedName("package_id") val packageId: Int
)
