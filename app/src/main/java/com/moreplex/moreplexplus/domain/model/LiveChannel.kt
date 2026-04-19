package com.moreplex.moreplexplus.domain.model

data class LiveChannel(
    val id: Int,
    val title: String,
    val slug: String,
    val description: String?,
    val feed: String?, // Stream URL
    val banner: String?,
    val bannerFullPath: String?,
    val topBannerWebsitePath: String?,
    val audio: String?,
    val censorGrading: String?,
    val releasedDate: String?,
    val restrictDevice: String?, // JSON array of allowed countries
    val categoryId: Int?,
    val categoryName: String?,
    val isLive: Boolean = true
)

data class LiveChannelCategory(
    val id: Int,
    val name: String,
    val slug: String
)

data class ChannelPagination(
    val currentPage: Int,
    val lastPage: Int,
    val perPage: Int,
    val total: Int
)
