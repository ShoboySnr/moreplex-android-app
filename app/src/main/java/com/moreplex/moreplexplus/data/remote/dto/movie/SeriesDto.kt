package com.moreplex.moreplexplus.data.remote.dto.movie

import com.google.gson.annotations.SerializedName

data class SeasonDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("movie_id")
    val movieId: Int,
    @SerializedName("number")
    val number: Int,
    @SerializedName("title")
    val title: String?,
    @SerializedName("description")
    val description: String?,
    @SerializedName("release_date")
    val releaseDate: String?,
    @SerializedName("featured_image_path")
    val featuredImagePath: String?,
    @SerializedName("censor")
    val censor: String?
)

data class SeasonsResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: SeasonsData?
)

data class SeasonsData(
    @SerializedName("series")
    val series: List<SeasonDto>?
)

data class EpisodeDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("season_id")
    val seasonId: Int,
    @SerializedName("number")
    val number: Int,
    @SerializedName("title")
    val title: String?,
    @SerializedName("description")
    val description: String?,
    @SerializedName("release_date")
    val releaseDate: String?,
    @SerializedName("duration")
    val duration: String?,
    @SerializedName("movie_url")
    val movieUrl: MovieUrlDto?,
    @SerializedName("featured_image_path")
    val featuredImagePath: String?,
    @SerializedName("subtitles")
    val subtitles: List<SubtitleDto>?
)

data class EpisodesResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: EpisodesData?
)

data class EpisodesData(
    @SerializedName("episodes")
    val episodes: List<EpisodeDto>?
)
