package com.moreplex.moreplexplus.data.repository

import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.core.util.MovieImageHelper
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.domain.model.Category
import com.moreplex.moreplexplus.domain.model.ContinueWatching
import com.moreplex.moreplexplus.domain.model.Movie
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
    
    private fun mapToMovie(dto: com.moreplex.moreplexplus.data.remote.dto.movie.MovieDto, locale: String): Movie {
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
            }
        )
    }
    
    override suspend fun getFeaturedMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            android.util.Log.d("MovieRepository", "getFeaturedMovies - Calling API with locale: $locale")
            val response = api.getFeaturedMovies(locale)
            
            android.util.Log.d("MovieRepository", "getFeaturedMovies - Response code: ${response.code()}, successful: ${response.isSuccessful}")
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                android.util.Log.d("MovieRepository", "getFeaturedMovies - Status: ${moviesResponse.status}")
                
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val movieDto = moviesResponse.data
                    
                    if (movieDto != null) {
                        val movie = mapToMovie(movieDto, locale)
                        android.util.Log.d("MovieRepository", "getFeaturedMovies - Movie mapped: ${movie.title}")
                        emit(Resource.Success(listOf(movie)))
                    } else {
                        android.util.Log.w("MovieRepository", "getFeaturedMovies - No movie data in response")
                        emit(Resource.Success(emptyList()))
                    }
                } else {
                    android.util.Log.e("MovieRepository", "getFeaturedMovies - Status not success: ${moviesResponse.status}")
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                android.util.Log.e("MovieRepository", "getFeaturedMovies - Response not successful: ${response.code()} - ${response.message()}")
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            android.util.Log.e("MovieRepository", "getFeaturedMovies - HTTP Exception: ${e.code()} - ${e.message()}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            android.util.Log.e("MovieRepository", "getFeaturedMovies - IO Exception (Network): ${e.message}", e)
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            android.util.Log.e("MovieRepository", "getFeaturedMovies - Unknown Exception: ${e.message}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getRecentMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            android.util.Log.d("MovieRepository", "getRecentMovies - Calling API with locale: $locale")
            val response = api.getRecentMovies(locale)
            
            android.util.Log.d("MovieRepository", "getRecentMovies - Response code: ${response.code()}, successful: ${response.isSuccessful}")
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                android.util.Log.d("MovieRepository", "getRecentMovies - Status: ${moviesResponse.status}")
                
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val movieDtos = moviesResponse.data?.data ?: emptyList()
                    android.util.Log.d("MovieRepository", "getRecentMovies - Found ${movieDtos.size} movies")
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    emit(Resource.Success(movies))
                } else {
                    android.util.Log.e("MovieRepository", "getRecentMovies - Status not success: ${moviesResponse.status}")
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                android.util.Log.e("MovieRepository", "getRecentMovies - Response not successful: ${response.code()}")
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            android.util.Log.e("MovieRepository", "getRecentMovies - HTTP Exception: ${e.code()}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            android.util.Log.e("MovieRepository", "getRecentMovies - IO Exception: ${e.message}", e)
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            android.util.Log.e("MovieRepository", "getRecentMovies - Exception: ${e.message}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getComingSoonMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            android.util.Log.d("MovieRepository", "getComingSoonMovies - Calling API with locale: $locale")
            val response = api.getComingSoonMovies(locale)
            
            android.util.Log.d("MovieRepository", "getComingSoonMovies - Response code: ${response.code()}, successful: ${response.isSuccessful}")
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                android.util.Log.d("MovieRepository", "getComingSoonMovies - Status: ${moviesResponse.status}")
                
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val movieDtos = moviesResponse.data ?: emptyList()
                    android.util.Log.d("MovieRepository", "getComingSoonMovies - Found ${movieDtos.size} movies")
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    emit(Resource.Success(movies))
                } else {
                    android.util.Log.e("MovieRepository", "getComingSoonMovies - Status not success: ${moviesResponse.status}")
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                android.util.Log.e("MovieRepository", "getComingSoonMovies - Response not successful: ${response.code()}")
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
            android.util.Log.d("MovieRepository", "getMostWatchedMovies - Calling API with profileId: $profileId, locale: $locale")
            val response = api.getMostWatchedMovies(profileId, locale)
            
            android.util.Log.d("MovieRepository", "getMostWatchedMovies - Response code: ${response.code()}, successful: ${response.isSuccessful}")
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                android.util.Log.d("MovieRepository", "getMostWatchedMovies - Status: ${moviesResponse.status}")
                
                // Accept response if status is null or success (some endpoints don't return status)
                if (moviesResponse.status == null || moviesResponse.status.contains("success", ignoreCase = true)) {
                    val movieDtos = moviesResponse.data ?: emptyList()
                    android.util.Log.d("MovieRepository", "getMostWatchedMovies - Found ${movieDtos.size} movies")
                    
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    emit(Resource.Success(movies))
                } else {
                    android.util.Log.e("MovieRepository", "getMostWatchedMovies - Status not success: ${moviesResponse.status}")
                    emit(Resource.Error(moviesResponse.status))
                }
            } else {
                android.util.Log.e("MovieRepository", "getMostWatchedMovies - Response not successful: ${response.code()}")
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            android.util.Log.e("MovieRepository", "Most watched exception: ${e.message}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getContinueWatching(profileId: String): Flow<Resource<List<ContinueWatching>>> = flow {
        emit(Resource.Loading())
        
        try {
            android.util.Log.d("MovieRepository", "Loading continue watching for profileId: $profileId")
            val locale = preferencesManager.locale.first()
            val response = api.getContinueWatching(profileId, locale)
            
            if (response.isSuccessful && response.body() != null) {
                val continueWatchingResponse = response.body()!!
                
                if (continueWatchingResponse.status?.contains("success", ignoreCase = true) == true) {
                    val continueWatchingDtos = continueWatchingResponse.data ?: emptyList()
                    android.util.Log.d("MovieRepository", "Continue watching loaded: ${continueWatchingDtos.size}")
                    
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
                    android.util.Log.e("MovieRepository", "Continue watching error: ${continueWatchingResponse.status}")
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
            android.util.Log.d("MovieRepository", "getCategories - Calling API with locale: $locale")
            val response = api.getCategories(locale)
            
            android.util.Log.d("MovieRepository", "getCategories - Response code: ${response.code()}, successful: ${response.isSuccessful}")
            
            if (response.isSuccessful && response.body() != null) {
                val categoriesResponse = response.body()!!
                android.util.Log.d("MovieRepository", "getCategories - Status: ${categoriesResponse.status}")
                
                if (categoriesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val categoryDtos = categoriesResponse.data?.data ?: emptyList()
                    android.util.Log.d("MovieRepository", "getCategories - Found ${categoryDtos.size} categories")
                    
                    val categories = categoryDtos.map { dto ->
                        Category(
                            id = dto.id,
                            name = dto.name,
                            slug = dto.slug,
                            movies = dto.movies?.map { movieDto -> mapToMovie(movieDto, locale) } ?: emptyList()
                        )
                    }
                    emit(Resource.Success(categories))
                } else {
                    android.util.Log.e("MovieRepository", "getCategories - Status not success: ${categoriesResponse.status}")
                    emit(Resource.Error(categoriesResponse.status ?: "Unknown error"))
                }
            } else {
                android.util.Log.e("MovieRepository", "getCategories - Response not successful: ${response.code()}")
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            android.util.Log.e("MovieRepository", "getCategories - HTTP Exception: ${e.code()}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            android.util.Log.e("MovieRepository", "getCategories - IO Exception: ${e.message}", e)
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            android.util.Log.e("MovieRepository", "getCategories - Exception: ${e.message}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getCategoryMovies(slug: String, page: Int): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            android.util.Log.d("MovieRepository", "getCategoryMovies - Calling API with slug: $slug, page: $page, locale: $locale")
            val response = api.getCategoryMovies(slug, locale, page)
            
            android.util.Log.d("MovieRepository", "getCategoryMovies - Response code: ${response.code()}, successful: ${response.isSuccessful}")
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                android.util.Log.d("MovieRepository", "getCategoryMovies - Status: ${moviesResponse.status}")
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val movieDtos = moviesResponse.data?.movies?.data ?: emptyList()
                    android.util.Log.d("MovieRepository", "getCategoryMovies - Found ${movieDtos.size} movies")
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    emit(Resource.Success(movies))
                } else {
                    android.util.Log.e("MovieRepository", "getCategoryMovies - Status not success: ${moviesResponse.status}")
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                android.util.Log.e("MovieRepository", "getCategoryMovies - Response not successful: ${response.code()}")
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            android.util.Log.e("MovieRepository", "getCategoryMovies - HTTP Exception: ${e.code()}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            android.util.Log.e("MovieRepository", "getCategoryMovies - IO Exception: ${e.message}", e)
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            android.util.Log.e("MovieRepository", "getCategoryMovies - Exception: ${e.message}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun searchMovies(query: String): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            android.util.Log.d("MovieRepository", "searchMovies - Searching for: $query, locale: $locale")
            val response = api.searchMovies(query, locale)
            
            android.util.Log.d("MovieRepository", "searchMovies - Response code: ${response.code()}, successful: ${response.isSuccessful}")
            
            if (response.isSuccessful && response.body() != null) {
                val moviesResponse = response.body()!!
                android.util.Log.d("MovieRepository", "searchMovies - Status: ${moviesResponse.status}")
                
                if (moviesResponse.status?.contains("success", ignoreCase = true) == true) {
                    val movieDtos = moviesResponse.data ?: emptyList()
                    android.util.Log.d("MovieRepository", "searchMovies - Found ${movieDtos.size} movies")
                    val movies = movieDtos.map { dto -> mapToMovie(dto, locale) }
                    emit(Resource.Success(movies))
                } else {
                    android.util.Log.e("MovieRepository", "searchMovies - Status not success: ${moviesResponse.status}")
                    emit(Resource.Error(moviesResponse.status ?: "Unknown error"))
                }
            } else {
                android.util.Log.e("MovieRepository", "searchMovies - Response not successful: ${response.code()}")
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            android.util.Log.e("MovieRepository", "searchMovies - HTTP Exception: ${e.code()}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            android.util.Log.e("MovieRepository", "searchMovies - IO Exception: ${e.message}", e)
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            android.util.Log.e("MovieRepository", "searchMovies - Exception: ${e.message}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getMovieDetails(movieId: Int): Result<Movie> {
        return try {
            val locale = preferencesManager.locale.first()
            android.util.Log.d("MovieRepository", "getMovieDetails - Fetching movie ID: $movieId, locale: $locale")
            val response = api.getMovieDetails(movieId, locale)
            
            android.util.Log.d("MovieRepository", "getMovieDetails - Response code: ${response.code()}, successful: ${response.isSuccessful}")
            
            if (response.isSuccessful && response.body() != null) {
                val movieResponse = response.body()!!
                android.util.Log.d("MovieRepository", "getMovieDetails - Status: ${movieResponse.status}")
                
                if (movieResponse.status?.contains("success", ignoreCase = true) == true && movieResponse.data != null) {
                    val movie = mapToMovie(movieResponse.data, locale)
                    android.util.Log.d("MovieRepository", "getMovieDetails - Successfully mapped movie: ${movie.title}")
                    Result.success(movie)
                } else {
                    android.util.Log.e("MovieRepository", "getMovieDetails - Status not success or data null")
                    Result.failure(Exception(movieResponse.status ?: "Failed to load movie"))
                }
            } else {
                android.util.Log.e("MovieRepository", "getMovieDetails - Response not successful: ${response.code()}")
                Result.failure(Exception(response.message() ?: "Failed to load movie"))
            }
        } catch (e: Exception) {
            android.util.Log.e("MovieRepository", "getMovieDetails - Exception: ${e.message}", e)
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
}
