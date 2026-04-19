package com.moreplex.moreplexplus.domain.model

data class Package(
    val id: Int,
    val locationId: Int,
    val code: String,
    val type: String,
    val categoryId: Int,
    val categoryName: String,
    val name: String,
    val price: Double,
    val duration: Int,
    val period: String,
    val priceText: String,
    val caption: String?,
    val details: String?
)
