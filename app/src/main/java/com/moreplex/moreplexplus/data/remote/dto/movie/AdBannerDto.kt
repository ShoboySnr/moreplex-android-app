package com.moreplex.moreplexplus.data.remote.dto.movie

import com.google.gson.annotations.SerializedName

data class AdBannerDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String?,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("full_image_url") val fullImageUrl: String?,
    @SerializedName("target_url") val targetUrl: String?,
    @SerializedName("is_active") val isActive: Boolean?,
    @SerializedName("banner_type") val bannerType: String?,
    @SerializedName("target_content_id") val targetContentId: Int?,
    @SerializedName("target_content_name") val targetContentName: String?
)

data class AdBannersResponse(
    @SerializedName("success") val success: Boolean?,
    @SerializedName("data") val data: List<AdBannerDto>?
)
