package com.moreplex.moreplexplus.domain.repository

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Category
import com.moreplex.moreplexplus.domain.model.ContinueWatching
import com.moreplex.moreplexplus.domain.model.Movie
import kotlinx.coroutines.flow.Flow

interface MovieRepository {
    suspend fun getFeaturedMovies(): Flow<Resource<List<Movie>>>
    suspend fun getRecentMovies(): Flow<Resource<List<Movie>>>
    suspend fun getComingSoonMovies(): Flow<Resource<List<Movie>>>
    suspend fun getMostWatchedMovies(profileId: String): Flow<Resource<List<Movie>>>
    suspend fun getContinueWatching(profileId: String): Flow<Resource<List<ContinueWatching>>>
    suspend fun getCategories(): Flow<Resource<List<Category>>>
    suspend fun getCategoryMovies(slug: String, page: Int = 1): Flow<Resource<List<Movie>>>
    suspend fun searchMovies(query: String): Flow<Resource<List<Movie>>>
    suspend fun getMovieDetails(movieId: Int): Result<Movie>
    suspend fun getMovieBySlug(slug: String): Result<Movie>
}
