package com.moreplex.moreplexplus.domain.repository

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Category
import com.moreplex.moreplexplus.domain.model.ContinueWatching
import com.moreplex.moreplexplus.domain.model.Episode
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.model.PaginatedMovies
import com.moreplex.moreplexplus.domain.model.Season
import kotlinx.coroutines.flow.Flow

interface MovieRepository {
    suspend fun getFeaturedMovies(): Flow<Resource<List<Movie>>>
    suspend fun getRecentMovies(): Flow<Resource<List<Movie>>>
    suspend fun getComingSoonMovies(): Flow<Resource<List<Movie>>>
    suspend fun getMostWatchedMovies(profileId: String): Flow<Resource<List<Movie>>>
    suspend fun getContinueWatching(profileId: String): Flow<Resource<List<ContinueWatching>>>
    suspend fun getCategories(): Flow<Resource<List<Category>>>
    suspend fun getCategoryMovies(slug: String, page: Int = 1, perPage: Int? = null): Flow<Resource<PaginatedMovies>>
    suspend fun searchMovies(query: String): Flow<Resource<List<Movie>>>
    suspend fun getMovieDetails(movieId: Int): Result<Movie>
    suspend fun getMovieBySlug(slug: String): Result<Movie>
    suspend fun getSeasons(slug: String): Result<List<Season>>
    suspend fun getEpisodes(seasonId: Int): Result<List<Episode>>
    suspend fun getGenreMovies(genreId: String, page: Int = 1): Flow<Resource<PaginatedMovies>>
    suspend fun getAllMovies(page: Int = 1): Flow<Resource<PaginatedMovies>>
    suspend fun getRelatedMovies(slug: String): Result<List<Movie>>
    suspend fun getAdBanners(): Result<List<com.moreplex.moreplexplus.domain.model.AdBanner>>
    suspend fun getLikeStatus(profileId: String, slug: String): Result<Boolean>
    suspend fun toggleLike(profileId: String, slug: String): Result<Boolean>
    suspend fun getLikesCount(slug: String): Result<Int>
}
