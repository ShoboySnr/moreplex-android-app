package com.moreplex.moreplexplus.data.remote.dto.vtu

import com.google.gson.annotations.SerializedName

data class WalletBalanceData(
    @SerializedName("balance") val balance: Double? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("symbol") val symbol: String? = null,
    @SerializedName("formatted") val formatted: String? = null
)

data class WalletBalanceResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: WalletBalanceData? = null
)
