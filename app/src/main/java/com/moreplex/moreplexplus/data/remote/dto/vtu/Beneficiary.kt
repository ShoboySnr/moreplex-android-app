package com.moreplex.moreplexplus.data.remote.dto.vtu

import com.google.gson.annotations.SerializedName

data class BeneficiaryDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("type") val type: String = "",
    @SerializedName("identifier") val identifier: String = "",
    @SerializedName("provider") val provider: String? = null,
    @SerializedName("service_id") val serviceId: String? = null,
    @SerializedName("name") val name: String? = null
)

data class BeneficiaryListResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: List<BeneficiaryDto> = emptyList()
)

data class BeneficiarySaveRequest(
    @SerializedName("type") val type: String,
    @SerializedName("identifier") val identifier: String,
    @SerializedName("provider") val provider: String? = null,
    @SerializedName("service_id") val serviceId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("profile_id") val profileId: String? = null
)

data class BeneficiaryDraft(
    val type: String,
    val identifier: String,
    val provider: String? = null,
    val serviceId: String? = null,
    val name: String? = null
)
