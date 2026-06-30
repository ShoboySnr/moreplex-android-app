package com.moreplex.moreplexplus.domain.model

data class PaginatedMovies(
    val movies: List<Movie>,
    val currentPage: Int,
    val lastPage: Int,
    val total: Int,
    val hasMore: Boolean
)

data class Movie(
    val id: Int,
    val title: String,
    val slug: String,
    val subtitle: String? = null,
    val description: String? = null,
    val overview: String? = null,
    val releaseDate: String? = null,
    val duration: String? = null,
    val type: String? = null,
    
    // Images
    val coverImageUrl: String? = null,
    val banner: String? = null,
    val bannerFullPath: String? = null,
    val topBannerWebsitePath: String? = null,
    val thumbnailPath: String? = null,
    val featuredImagePath: String? = null,
    
    // Video URLs
    val trailerUrl: String? = null,
    val movieUrl: String? = null,
    val feed: String? = null,
    val moviePath: String? = null,
    
    // Metadata
    val rating: String? = null,
    val genre: String? = null,
    val language: String? = null,
    val audio: String? = null,
    val ageRating: String? = null,
    val censor: String? = null,
    
    // Flags
    val recentlyAdded: Boolean = false,
    val isComingSoon: Boolean = false,
    val isTrending: Boolean = false,
    val canLike: Boolean = false,
    val canAutoplay: Boolean = false,
    
    // Additional data
    val totalWatchTime: Int = 0,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    
    // Subtitles
    val subtitles: List<Subtitle>? = null,

    // Admin-configured related movies (returned with the movie detail response)
    val relatedMovies: List<Movie>? = null
) {
    // Computed property for video player
    val videoUrl: String?
        get() = movieUrl ?: feed
}

data class Subtitle(
    val language: String,
    val languageCode: String,
    val subtitlePath: String
)

data class ContinueWatching(
    val id: Int,
    val movie: Movie,
    val progress: Int,
    val duration: Int
) {
    val progressPercentage: Float
        get() = if (duration > 0) (progress.toFloat() / duration.toFloat()) * 100 else 0f
}

data class Category(
    val id: Int,
    val name: String,
    val slug: String,
    val movies: List<Movie> = emptyList(),
    val hasMore: Boolean = false
)

data class AdBanner(
    val id: Int,
    val title: String?,
    val imageUrl: String?,
    val targetUrl: String?,
    val bannerType: String?,
    val targetContentId: Int?
)

data class Season(
    val id: Int,
    val movieId: Int,
    val number: Int,
    val title: String?,
    val description: String?,
    val releaseDate: String?,
    val featuredImagePath: String?,
    val censor: String?
) {
    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() } ?: "Season $number"
}

data class Episode(
    val id: Int,
    val seasonId: Int,
    val number: Int,
    val title: String?,
    val description: String?,
    val releaseDate: String?,
    val duration: String?,
    val videoUrl: String?,
    val featuredImagePath: String?,
    val subtitles: List<Subtitle>? = null
) {
    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() } ?: "Episode $number"
}
