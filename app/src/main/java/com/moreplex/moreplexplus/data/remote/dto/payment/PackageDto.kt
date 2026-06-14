package com.moreplex.moreplexplus.data.remote.dto.payment

import com.google.gson.annotations.SerializedName
import com.moreplex.moreplexplus.domain.model.Package

data class PackageDto(
    @SerializedName("id") val id: Int,
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("code") val code: String,
    @SerializedName("type") val type: String,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("category_name") val categoryName: String,
    @SerializedName("name") val name: String,
    @SerializedName("price") val price: Double,
    @SerializedName("duration") val duration: Int,
    @SerializedName("period") val period: String,
    @SerializedName("price_text") val priceText: String,
    @SerializedName("caption") val caption: String?,
    @SerializedName("details") val details: String?
) {
    fun toDomain(): Package {
        return Package(
            id = id,
            locationId = locationId,
            code = code,
            type = type,
            categoryId = categoryId,
            categoryName = categoryName,
            name = name,
            price = price,
            duration = duration,
            period = period,
            priceText = priceText,
            caption = caption,
            details = details
        )
    }
}

data class PackagesResponse(
    @SerializedName("status") val status: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: List<PackageDto>?
)
