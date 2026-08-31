package com.moreplex.moreplexplus.data.remote.dto.vtu

import com.google.gson.annotations.SerializedName

data class WalletPayRequest(
    @SerializedName("request_id") val requestId: String
)

data class WalletPayResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null
)
