package com.moreplex.moreplexplus.data.remote.dto.progress

import com.google.gson.annotations.SerializedName

data class WatchProgressResponse(
    @SerializedName("data")
    val data: WatchProgressData?
)

data class WatchProgressData(
    @SerializedName("duration_watched")
    val durationWatched: Long
)
