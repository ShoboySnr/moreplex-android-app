package com.moreplex.moreplexplus.data.remote.dto.channel

import com.google.gson.annotations.SerializedName

data class LiveChannelsResponse(
    @SerializedName("status")
    val status: Any?,
    @SerializedName("data")
    val data: LiveChannelsData?
)

data class LiveChannelsData(
    @SerializedName("current_page")
    val currentPage: Int?,
    @SerializedName("data")
    val channels: List<LiveChannelDto>?,
    @SerializedName("last_page")
    val lastPage: Int?,
    @SerializedName("per_page")
    val perPage: Int?,
    @SerializedName("total")
    val total: Int?
)

data class LiveChannelDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("title")
    val title: String,
    @SerializedName("slug")
    val slug: String,
    @SerializedName("description")
    val description: String?,
    @SerializedName("feed")
    val feed: String?,
    @SerializedName("banner")
    val banner: String?,
    @SerializedName("banner_full_path")
    val bannerFullPath: String?,
    @SerializedName("top_banner_website_path")
    val topBannerWebsitePath: String?,
    @SerializedName("audio")
    val audio: String?,
    @SerializedName("censor_grading")
    val censorGrading: String?,
    @SerializedName("released_date")
    val releasedDate: String?,
    @SerializedName("restrict_device")
    val restrictDevice: String?,
    @SerializedName("category_id")
    val categoryId: Int?,
    @SerializedName("category")
    val category: ChannelCategoryDto?,
    @SerializedName("channel_program")
    val channelProgram: List<EpgProgramDto>?
)

data class EpgProgramDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("channel_id")
    val channelId: Int?,
    @SerializedName("title")
    val title: String?,
    @SerializedName("description")
    val description: String?,
    @SerializedName("start_time")
    val startTime: String?,
    @SerializedName("end_time")
    val endTime: String?
)

data class ChannelCategoryDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("slug")
    val slug: String
)

data class ChannelCategoriesResponse(
    @SerializedName("status")
    val status: Any?,
    @SerializedName("data")
    val data: List<ChannelCategoryDto>?
)
