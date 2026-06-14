package com.moreplex.moreplexplus.data.remote.dto.vtpass

import com.google.gson.annotations.SerializedName

/**
 * Response shape of the airtime/data verify endpoints
 * (vtpass/airtime/verify/{requestId}, vtpass/data/verify/{requestId}).
 * Returns success=true once payment is confirmed and the purchase delivered;
 * otherwise success=false with a pending payment_status (HTTP 202).
 */
data class VtpassVerifyResponse(
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("payment_status") val paymentStatus: String? = null
)
