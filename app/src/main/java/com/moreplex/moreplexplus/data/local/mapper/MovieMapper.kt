package com.moreplex.moreplexplus.data.local.mapper

import com.moreplex.moreplexplus.data.local.entity.ContinueWatchingEntity
import com.moreplex.moreplexplus.data.local.entity.MovieEntity
import com.moreplex.moreplexplus.data.remote.dto.movie.MovieDto
import com.moreplex.moreplexplus.domain.model.ContinueWatching
import com.moreplex.moreplexplus.domain.model.Movie

object MovieMapper {
    
    fun MovieDto.toEntity(cacheType: String): MovieEntity {
        return MovieEntity(
            id = id,
            title = title,
            slug = slug,
            subtitle = subtitle,
            description = description,
            coverImageUrl = coverImageUrl?.firstOrNull(),
            trailerUrl = trailerUrl?.hls?.firstOrNull(),
            movieUrl = movieUrl?.hls?.firstOrNull(),
            duration = duration,
            releaseDate = releaseDate,
            rating = rating,
            recentlyAdded = recentlyAdded ?: false,
            totalWatchTime = totalWatchTime ?: 0,
            cacheType = cacheType,
            cachedAt = System.currentTimeMillis()
        )
    }
    
    fun MovieEntity.toDomain(): Movie {
        return Movie(
            id = id,
            title = title,
            slug = slug,
            subtitle = subtitle,
            description = description,
            overview = null,
            releaseDate = releaseDate,
            duration = duration,
            type = null,
            
            // Images
            coverImageUrl = coverImageUrl,
            banner = null,
            bannerFullPath = null,
            topBannerWebsitePath = null,
            thumbnailPath = null,
            featuredImagePath = null,
            
            // Video URLs
            trailerUrl = trailerUrl,
            movieUrl = movieUrl,
            feed = null,
            moviePath = null,
            
            // Metadata
            rating = rating,
            genre = null,
            language = null,
            audio = null,
            ageRating = null,
            censor = null,
            
            // Flags
            recentlyAdded = recentlyAdded,
            isComingSoon = false,
            isTrending = false,
            canLike = false,
            canAutoplay = false,
            
            // Additional data
            totalWatchTime = totalWatchTime,
            createdAt = null,
            updatedAt = null
        )
    }
    
    fun createContinueWatchingEntity(
        id: Int,
        movieId: Int,
        progress: Int,
        duration: Int,
        profileId: String
    ): ContinueWatchingEntity {
        return ContinueWatchingEntity(
            id = id,
            movieId = movieId,
            progress = progress,
            duration = duration,
            profileId = profileId,
            cachedAt = System.currentTimeMillis()
        )
    }
    
    fun mapToContinueWatching(
        continueWatchingEntity: ContinueWatchingEntity,
        movieEntity: MovieEntity
    ): ContinueWatching {
        return ContinueWatching(
            id = continueWatchingEntity.id,
            movie = movieEntity.toDomain(),
            progress = continueWatchingEntity.progress,
            duration = continueWatchingEntity.duration
        )
    }
}
