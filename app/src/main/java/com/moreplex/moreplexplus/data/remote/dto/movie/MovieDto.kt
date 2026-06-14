package com.moreplex.moreplexplus.data.remote.dto.movie

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.JsonAdapter
import com.google.gson.annotations.SerializedName
import java.lang.reflect.Type

data class MovieDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("title")
    val title: String,
    @SerializedName("slug")
    val slug: String,
    @SerializedName("subtitle")
    val subtitle: String?,
    @SerializedName("description")
    val description: String?,
    @SerializedName("overview")
    val overview: String?,
    @SerializedName("type")
    val type: String?,
    
    // Images
    @SerializedName("cover_image_url")
    val coverImageUrl: List<String>?,
    @SerializedName("cover_images")
    val coverImages: List<CoverImageDto>?,
    @SerializedName("banner")
    val banner: String?,
    @SerializedName("banner_full_path")
    val bannerFullPath: String?,
    @SerializedName("top_banner_website_path")
    val topBannerWebsitePath: String?,
    @SerializedName("featured_image_path")
    val featuredImagePath: String?,
    @SerializedName("featured_images")
    val featuredImages: List<FeaturedImageDto>?,
    @SerializedName("thumbnail_path")
    val thumbnailPath: String?,
    @SerializedName("cover_image_path")
    val coverImagePath: String?,
    
    // Video URLs
    @SerializedName("trailer_url")
    val trailerUrl: TrailerUrlDto?,
    @SerializedName("movie_url")
    val movieUrl: MovieUrlDto?,
    @SerializedName("feed")
    val feed: String?,
    @SerializedName("movie_path")
    val moviePath: String?,
    
    // Metadata
    @SerializedName("duration")
    val duration: String?,
    @SerializedName("release_date")
    val releaseDate: String?,
    @SerializedName("rating")
    val rating: String?,
    @SerializedName("genre")
    val genre: String?,
    @SerializedName("language")
    val language: String?,
    @SerializedName("audio")
    val audio: String?,
    @SerializedName("ageRating")
    val ageRating: String?,
    @SerializedName("censor")
    val censor: String?,
    
    // Flags
    @SerializedName("recently_added")
    val recentlyAdded: Boolean?,
    @SerializedName("is_coming_soon")
    val isComingSoon: Boolean?,
    @SerializedName("is_trending")
    val isTrending: Int?,
    @SerializedName("can_like")
    val canLike: Boolean?,
    @SerializedName("can_autoplay")
    val canAutoplay: Boolean?,
    
    // Additional
    @SerializedName("total_watch_time")
    val totalWatchTime: Int?,
    @SerializedName("created_at")
    val createdAt: String?,
    @SerializedName("updated_at")
    val updatedAt: String?,
    
    // Subtitles
    @SerializedName("subtitles")
    val subtitles: List<SubtitleDto>?,

    // Admin-configured related movies
    @SerializedName("related_movies")
    val relatedMovies: List<MovieDto>? = null
)

data class CoverImageDto(
    @SerializedName("language_code")
    val languageCode: String,
    @SerializedName("cover_path")
    val coverPath: String,
    @SerializedName("title")
    val title: String?,
    @SerializedName("description")
    val description: String?
)

data class FeaturedImageDto(
    @SerializedName("language_code")
    val languageCode: String,
    @SerializedName("image_path")
    val imagePath: String
)

data class TrailerUrlDto(
    @SerializedName("hls")
    val hls: List<String>?
)

data class MovieUrlDto(
    @SerializedName("hls")
    val hls: List<String>?
)

data class MoviesResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: PaginatedMoviesData?
)

data class SimpleMoviesResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: List<MovieDto>?
)

data class PaginatedMoviesData(
    @SerializedName("current_page")
    val currentPage: Int?,
    @SerializedName("last_page")
    val lastPage: Int?,
    @SerializedName("per_page")
    val perPage: Int?,
    @SerializedName("data")
    @JsonAdapter(MovieListDeserializer::class)
    val data: List<MovieDto>?,
    @SerializedName("total")
    val total: Int?
)

class MovieListDeserializer : JsonDeserializer<List<MovieDto>> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): List<MovieDto> {
        if (json == null || json.isJsonNull) {
            return emptyList()
        }
        
        return when {
            json.isJsonArray -> {
                val list = mutableListOf<MovieDto>()
                json.asJsonArray.forEach { element ->
                    try {
                        context?.deserialize<MovieDto>(element, MovieDto::class.java)?.let {
                            list.add(it)
                        }
                    } catch (e: Exception) {
                    }
                }
                list
            }
            json.isJsonObject -> {
                // Handle case where API returns empty object {} instead of empty array []
                emptyList()
            }
            else -> emptyList()
        }
    }
}

data class CategoryMoviesResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: CategoryMoviesData?
)

data class CategoryMoviesData(
    @SerializedName("category")
    val category: CategoryDto?,
    @SerializedName("movies")
    val movies: PaginatedMoviesData?
)

data class FeaturedMoviesResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: MovieDto?
)

data class MostWatchedMoviesResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: List<MovieDto>?
)

data class ContinueWatchingDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("movie")
    val movie: MovieDto,
    @SerializedName("duration_watched")
    val durationWatched: Int
)

data class ContinueWatchingResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: List<ContinueWatchingDto>?
)

data class PaginatedContinueWatchingData(
    @SerializedName("current_page")
    val currentPage: Int?,
    @SerializedName("data")
    val data: List<ContinueWatchingDto>?,
    @SerializedName("total")
    val total: Int?
)

data class SubtitleDto(
    @SerializedName("language")
    val language: String,
    @SerializedName("language_code")
    val languageCode: String,
    @SerializedName("subtitle_path")
    val subtitlePath: String
)

data class CategoryDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("slug")
    val slug: String,
    @SerializedName("movies")
    val movies: List<MovieDto>?
)

data class CategoriesResponse(
    @SerializedName("status")
    val status: String?,
    @SerializedName("data")
    val data: PaginatedCategoriesData?
)

data class PaginatedCategoriesData(
    @SerializedName("current_page")
    val currentPage: Int?,
    @SerializedName("data")
    val data: List<CategoryDto>?,
    @SerializedName("total")
    val total: Int?
)
