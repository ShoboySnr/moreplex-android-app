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
    val isLive: Boolean = true,
    val programs: List<EpgProgram> = emptyList()
) {
    // Program airing now (start <= now < end), based on epochMillis
    val nowPlaying: EpgProgram?
        get() = System.currentTimeMillis().let { now ->
            programs.firstOrNull { it.startMillis != null && it.endMillis != null && now >= it.startMillis && now < it.endMillis }
        }

    // Next program after now
    val upNext: EpgProgram?
        get() = System.currentTimeMillis().let { now ->
            programs.filter { it.startMillis != null && it.startMillis > now }
                .minByOrNull { it.startMillis!! }
        }
}

data class EpgProgram(
    val id: Int,
    val title: String?,
    val description: String?,
    val startTime: String?,
    val endTime: String?,
    val startMillis: Long?,
    val endMillis: Long?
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
