package com.moreplex.moreplexplus.data.remote.dto.movie

import com.google.gson.annotations.SerializedName

data class MovieDetailResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: MovieDto?
)
