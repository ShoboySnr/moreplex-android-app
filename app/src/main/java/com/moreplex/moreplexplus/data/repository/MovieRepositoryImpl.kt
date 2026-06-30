package com.moreplex.moreplexplus.data.repository

import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.core.util.MovieImageHelper
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.domain.model.Category
import com.moreplex.moreplexplus.domain.model.ContinueWatching
import com.moreplex.moreplexplus.domain.model.Episode
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.model.PaginatedMovies
import com.moreplex.moreplexplus.domain.model.Season
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

class MovieRepositoryImpl @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : MovieRepository {
    
    private fun mapToMovie(
        dto: com.moreplex.moreplexplus.data.remote.dto.movie.MovieDto,
        locale: String,
        includeRelated: Boolean = true
    ): Movie {
        return Movie(
            id = dto.id,
            title = MovieImageHelper.extractMovieTitle(dto, locale),
            slug = dto.slug,
            subtitle = dto.subtitle,
            description = MovieImageHelper.extractMovieDescription(dto, locale),
            overview = dto.overview,
            releaseDate = dto.releaseDate,
            duration = dto.duration,
            type = dto.type,
            
            // Images
            coverImageUrl = MovieImageHelper.extractCoverImage(dto, locale),
            banner = dto.banner,
            bannerFullPath = dto.bannerFullPath,
            topBannerWebsitePath = dto.topBannerWebsitePath,
            thumbnailPath = dto.thumbnailPath,
            featuredImagePath = MovieImageHelper.extractFeaturedImage(dto, locale),
            
            // Video URLs
            trailerUrl = dto.trailerUrl?.hls?.firstOrNull(),
            movieUrl = dto.movieUrl?.hls?.firstOrNull(),
            feed = dto.feed,
            moviePath = dto.moviePath,
            
            // Metadata
            rating = dto.rating,
            genre = dto.genre,
            language = dto.language,
            audio = dto.audio,
            ageRating = dto.ageRating,
            censor = dto.censor,
            
            // Flags
            recentlyAdded = dto.recentlyAdded ?: false,
            isComingSoon = dto.isComingSoon ?: false,
            isTrending = (dto.isTrending ?: 0) > 0,
            canLike = dto.canLike ?: false,
            canAutoplay = dto.canAutoplay ?: false,
            
            // Additional data
            totalWatchTime = dto.totalWatchTime ?: 0,
            createdAt = dto.createdAt,
            updatedAt = dto.updatedAt,
            
            // Subtitles
            subtitles = dto.subtitles?.map { subtitleDto ->
                com.moreplex.moreplexplus.domain.model.Subtitle(
                    language = subtitleDto.language,
                    languageCode = subtitleDto.languageCode,
                    subtitlePath = subtitleDto.subtitlePath
                )
            },

            // Admin-configured related movies (mapped shallow to avoid recursion)
            relatedMovies = if (includeRelated) {
                dto.relatedMovies?.map { mapToMovie(it, locale, includeRelated = false) }
            } else null
        )
    }
    
    override suspend fun getFeaturedMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.getFeaturedMovies(locale)
            
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val movieDto = moviesResponse.data
                    
                    if (movieDto != null) {
                        val movie = mapToMovie(movieDto, locale)
                        emit(Resource.Success(listOf(movie)))
                    } else {
                        emit(Resource.Success(emptyList()))
                    }
                } else {
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getRecentMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.getRecentMovies(locale)
            
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val movieDtos = moviesResponse.data?.data ?: emptyList()
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    emit(Resource.Success(movies))
                } else {
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getComingSoonMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.getComingSoonMovies(locale)
            
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val movieDtos = moviesResponse.data ?: emptyList()
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    emit(Resource.Success(movies))
                } else {
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getMostWatchedMovies(profileId: String): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.getMostWatchedMovies(profileId, locale)
            
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                
                // Accept response if status is null or success (some endpoints don't return status)
                if (moviesResponse.status == null || moviesResponse.status.contains("success", ignoreCase = true)) {
                    val movieDtos = moviesResponse.data ?: emptyList()
                    
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    emit(Resource.Success(movies))
                } else {
                    emit(Resource.Error(moviesResponse.status))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getContinueWatching(profileId: String): Flow<Resource<List<ContinueWatching>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.getContinueWatching(profileId, locale)
            
            if (response.isSuccessful && response.body() != null) {
                val continueWatchingResponse = response.body()!!
                
                if (continueWatchingResponse.status?.contains("success", ignoreCase = true) == true) {
                    val continueWatchingDtos = continueWatchingResponse.data ?: emptyList()
                    
                    val continueWatching = continueWatchingDtos.map { dto ->
                        ContinueWatching(
                            id = dto.id,
                            movie = mapToMovie(dto.movie, locale),
                            progress = dto.durationWatched,
                            duration = dto.movie.totalWatchTime ?: 0
                        )
                    }
                    emit(Resource.Success(continueWatching))
                } else {
                    emit(Resource.Error(continueWatchingResponse.status ?: "Unknown error"))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getCategories(): Flow<Resource<List<Category>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.getCategories(locale)
            
            
            if (response.isSuccessful && response.body() != null) {
                val categoriesResponse = response.body()!!
                
                if (categoriesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val categoryDtos = categoriesResponse.data?.data ?: emptyList()
                    
                    val categories = categoryDtos.map { dto ->
                        Category(
                            id = dto.id,
                            name = dto.name,
                            slug = dto.slug,
                            movies = dto.movies?.take(10)?.map { movieDto -> mapToMovie(movieDto, locale) } ?: emptyList()
                        )
                    }
                    emit(Resource.Success(categories))
                } else {
                    emit(Resource.Error(categoriesResponse.status ?: "Unknown error"))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getCategoryMovies(slug: String, page: Int, perPage: Int?): Flow<Resource<PaginatedMovies>> = flow {
        emit(Resource.Loading())

        try {
            val locale = preferencesManager.locale.first()
            val response = api.getCategoryMovies(slug, locale, page, perPage)
            
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val paginatedData = moviesResponse.data?.movies
                    val movieDtos = paginatedData?.data ?: emptyList()
                    val currentPage = paginatedData?.currentPage ?: 1
                    val lastPage = paginatedData?.lastPage ?: 1
                    val total = paginatedData?.total ?: 0
                    
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    
                    val paginatedMovies = PaginatedMovies(
                        movies = movies,
                        currentPage = currentPage,
                        lastPage = lastPage,
                        total = total,
                        hasMore = currentPage < lastPage
                    )
                    emit(Resource.Success(paginatedMovies))
                } else {
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun searchMovies(query: String): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.searchMovies(query, locale)
            
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val movieDtos = moviesResponse.data ?: emptyList()
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    emit(Resource.Success(movies))
                } else {
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getMovieDetails(movieId: Int): Result<Movie> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getMovieDetails(movieId, locale)
            
            
            if (response.isSuccessful && response.body() != null) {
                val movieResponse = response.body()!!
                
                if (movieResponse.status?.contains("success", ignoreCase = true) == true && movieResponse.data != null) {
                    val movie = mapToMovie(movieResponse.data, locale)
                    Result.success(movie)
                } else {
                    Result.failure(Exception(movieResponse.status ?: "Failed to load movie"))
                }
            } else {
                Result.failure(Exception(response.message() ?: "Failed to load movie"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getMovieBySlug(slug: String): Result<Movie> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getMovieBySlug(slug, locale)
            
            if (response.isSuccessful && response.body() != null) {
                val movieResponse = response.body()!!
                
                if (movieResponse.status?.contains("success", ignoreCase = true) == true && movieResponse.data != null) {
                    val movie = mapToMovie(movieResponse.data, locale)
                    Result.success(movie)
                } else {
                    Result.failure(Exception(movieResponse.status ?: "Failed to load movie"))
                }
            } else {
                Result.failure(Exception(response.message() ?: "Failed to load movie"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAdBanners(): Result<List<com.moreplex.moreplexplus.domain.model.AdBanner>> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getAdBanners(locale)
            if (response.isSuccessful && response.body() != null) {
                val banners = response.body()!!.data
                    ?.filter { it.isActive != false }
                    ?.map {
                        com.moreplex.moreplexplus.domain.model.AdBanner(
                            id = it.id,
                            title = it.title,
                            imageUrl = it.fullImageUrl ?: it.imageUrl,
                            targetUrl = it.targetUrl,
                            bannerType = it.bannerType,
                            targetContentId = it.targetContentId
                        )
                    } ?: emptyList()
                Result.success(banners)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.success(emptyList())
        }
    }

    override suspend fun getRelatedMovies(slug: String): Result<List<Movie>> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getRelatedMovies(slug, locale)
            if (response.isSuccessful && response.body() != null) {
                val movies = response.body()!!.data?.map { mapToMovie(it, locale) } ?: emptyList()
                Result.success(movies)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.success(emptyList())
        }
    }

    override suspend fun getLikeStatus(profileId: String, slug: String): Result<Boolean> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getLikeStatus(profileId, slug, locale)
            if (response.isSuccessful) {
                Result.success(response.body()?.data?.liked ?: false)
            } else {
                Result.success(false)
            }
        } catch (e: Exception) {
            Result.success(false)
        }
    }

    override suspend fun toggleLike(profileId: String, slug: String): Result<Boolean> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.toggleLike(profileId, slug, locale)
            if (response.isSuccessful) {
                Result.success(response.body()?.data?.liked ?: false)
            } else {
                Result.failure(Exception(response.message() ?: "Failed to toggle like"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getLikesCount(slug: String): Result<Int> {
        return try {
            val response = api.getLikesCount(slug)
            Result.success(if (response.isSuccessful) (response.body()?.data?.likesCount ?: 0) else 0)
        } catch (e: Exception) {
            Result.success(0)
        }
    }

    override suspend fun getAllMovies(page: Int): Flow<Resource<PaginatedMovies>> = flow {
        emit(Resource.Loading())
        try {
            val locale = preferencesManager.locale.first()
            val response = api.getAllMovies(locale, page)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.status?.contains("success", ignoreCase = true) == true) {
                    val moviesData = body.data
                    val movies = moviesData?.data?.map { mapToMovie(it, locale) } ?: emptyList()
                    val currentPage = moviesData?.currentPage ?: page
                    val lastPage = moviesData?.lastPage ?: 1
                    emit(Resource.Success(PaginatedMovies(
                        movies = movies,
                        currentPage = currentPage,
                        lastPage = lastPage,
                        total = moviesData?.total ?: movies.size,
                        hasMore = currentPage < lastPage
                    )))
                } else {
                    emit(Resource.Error(body.status ?: "Failed to load movies"))
                }
            } else {
                emit(Resource.Error(response.message() ?: "Failed to load movies"))
            }
        } catch (e: IOException) {
            emit(Resource.Error("No internet connection"))
        } catch (e: HttpException) {
            emit(Resource.Error("Server error: ${e.code()}"))
        }
    }

    override suspend fun getGenreMovies(genreId: String, page: Int): Flow<Resource<PaginatedMovies>> = flow {
        emit(Resource.Loading())
        try {
            val locale = preferencesManager.locale.first()
            val response = api.getGenreMovies(genreId, locale, page)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.status?.contains("success", ignoreCase = true) == true) {
                    val moviesData = body.data?.movies
                    val movies = moviesData?.data?.map { mapToMovie(it, locale) } ?: emptyList()
                    val currentPage = moviesData?.currentPage ?: page
                    val lastPage = moviesData?.lastPage ?: 1
                    emit(Resource.Success(PaginatedMovies(
                        movies = movies,
                        currentPage = currentPage,
                        lastPage = lastPage,
                        total = moviesData?.total ?: movies.size,
                        hasMore = currentPage < lastPage
                    )))
                } else {
                    emit(Resource.Error(body.status ?: "Failed to load genre movies"))
                }
            } else {
                emit(Resource.Error(response.message() ?: "Failed to load genre movies"))
            }
        } catch (e: IOException) {
            emit(Resource.Error("No internet connection"))
        } catch (e: HttpException) {
            emit(Resource.Error("Server error: ${e.code()}"))
        }
    }

    override suspend fun getSeasons(slug: String): Result<List<Season>> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getSeasons(slug, locale)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.status?.contains("success", ignoreCase = true) == true) {
                    val seasons = body.data?.series?.map { dto ->
                        Season(
                            id = dto.id,
                            movieId = dto.movieId,
                            number = dto.number,
                            title = dto.title,
                            description = dto.description,
                            releaseDate = dto.releaseDate,
                            featuredImagePath = dto.featuredImagePath,
                            censor = dto.censor
                        )
                    } ?: emptyList()
                    Result.success(seasons)
                } else {
                    Result.failure(Exception(body.status ?: "Failed to load seasons"))
                }
            } else {
                Result.failure(Exception(response.message() ?: "Failed to load seasons"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getEpisodes(seasonId: Int): Result<List<Episode>> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getEpisodes(seasonId, locale)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.status?.contains("success", ignoreCase = true) == true) {
                    val episodes = body.data?.episodes?.map { dto ->
                        Episode(
                            id = dto.id,
                            seasonId = dto.seasonId,
                            number = dto.number,
                            title = dto.title,
                            description = dto.description,
                            releaseDate = dto.releaseDate,
                            duration = dto.duration,
                            videoUrl = dto.movieUrl?.hls?.firstOrNull(),
                            featuredImagePath = dto.featuredImagePath,
                            subtitles = dto.subtitles?.map { s ->
                                com.moreplex.moreplexplus.domain.model.Subtitle(
                                    language = s.language,
                                    languageCode = s.languageCode,
                                    subtitlePath = s.subtitlePath
                                )
                            }
                        )
                    } ?: emptyList()
                    Result.success(episodes)
                } else {
                    Result.failure(Exception(body.status ?: "Failed to load episodes"))
                }
            } else {
                Result.failure(Exception(response.message() ?: "Failed to load episodes"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
