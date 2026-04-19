package com.moreplex.moreplexplus.data.remote.dto.movie

import com.google.gson.annotations.SerializedName

data class MyListResponse(
    @SerializedName("data")
    val data: MyListData?
)

data class MyListData(
    @SerializedName("movies")
    val movies: List<MovieDto>
)
