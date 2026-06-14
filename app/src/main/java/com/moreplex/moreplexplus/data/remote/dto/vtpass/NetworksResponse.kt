package com.moreplex.moreplexplus.data.remote.dto.vtpass

import com.google.gson.annotations.SerializedName

/**
 * Networks advertised by the backend (sourced live from VTUGate's fetchservices).
 * The app maps each `id` (network name) to its local logo image.
 */
data class NetworkInfo(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("service_id") val serviceId: Int? = null,
    @SerializedName("color") val color: String? = null,
    @SerializedName("logo") val logo: String? = null
)

data class NetworksResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: List<NetworkInfo> = emptyList()
)
