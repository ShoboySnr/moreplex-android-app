package com.moreplex.moreplexplus.data.remote.dto.movie

import com.google.gson.annotations.SerializedName

data class LikeStatusResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: LikeStatusData?
)

data class LikeStatusData(
    @SerializedName("liked")
    val liked: Boolean?,
    @SerializedName("likes_count")
    val likesCount: Int?
)

// Public like count (GET /movies/{slug}/likes).
data class LikesCountResponse(
    @SerializedName("data")
    val data: LikesCountData?
)

data class LikesCountData(
    @SerializedName("likes_count")
    val likesCount: Int?
)

data class GenreDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("slug")
    val slug: String
)

data class GenresResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: GenresData?
)

data class GenresData(
    @SerializedName("data")
    val data: List<GenreDto>?
)

data class GenreMoviesResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: GenreMoviesData?
)

data class GenreMoviesData(
    @SerializedName("genre")
    val genre: String?,
    @SerializedName("movies")
    val movies: PaginatedMoviesData?
)
