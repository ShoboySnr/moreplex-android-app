package com.moreplex.moreplexplus.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.usecase.movie.SearchMoviesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val searchQuery: String = "",
    val searchResults: List<Movie> = emptyList(),
    val recommendedMovies: List<Movie> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingRecommended: Boolean = false,
    val error: String? = null,
    val hasSearched: Boolean = false
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchMoviesUseCase: SearchMoviesUseCase,
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    
    init {
        // Debounce search query
        viewModelScope.launch {
            _searchQuery
                .debounce(500) // Wait 500ms after user stops typing
                .distinctUntilChanged()
                .collect { query ->
                    if (query.isNotBlank()) {
                        searchMovies(query)
                    } else {
                        _uiState.update { 
                            it.copy(
                                searchResults = emptyList(),
                                hasSearched = false,
                                error = null
                            )
                        }
                    }
                }
        }
        
        loadRecommendedMovies()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        _searchQuery.value = query
    }

    private fun searchMovies(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, error = null, hasSearched = true) }
            
            android.util.Log.d("SearchVM", "Searching for: $query")
            
            searchMoviesUseCase(query).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val movies = result.data ?: emptyList()
                        android.util.Log.d("SearchVM", "Found ${movies.size} movies")
                        _uiState.update {
                            it.copy(
                                searchResults = movies,
                                isSearching = false,
                                error = null
                            )
                        }
                    }
                    is Resource.Error -> {
                        android.util.Log.e("SearchVM", "Search error: ${result.message}")
                        _uiState.update {
                            it.copy(
                                isSearching = false,
                                error = result.message
                            )
                        }
                    }
                    is Resource.Loading -> {
                        android.util.Log.d("SearchVM", "Searching...")
                    }
                }
            }
        }
    }

    private fun loadRecommendedMovies() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRecommended = true) }
            
            try {
                val locale = preferencesManager.locale.first()
                android.util.Log.d("SearchVM", "Loading recommended movies with locale: $locale")
                
                val response = api.getRecommendedMovies(locale)
                
                if (response.isSuccessful && response.body() != null) {
                    val moviesResponse = response.body()!!
                    val movieDtos = moviesResponse.data ?: emptyList()
                    
                    // Map DTOs to domain models using MovieImageHelper
                    val movies = movieDtos.map { dto ->
                        Movie(
                            id = dto.id,
                            title = com.moreplex.moreplexplus.core.util.MovieImageHelper.extractMovieTitle(dto, locale),
                            slug = dto.slug,
                            subtitle = dto.subtitle,
                            description = com.moreplex.moreplexplus.core.util.MovieImageHelper.extractMovieDescription(dto, locale),
                            overview = dto.overview,
                            releaseDate = dto.releaseDate,
                            duration = dto.duration,
                            type = dto.type,
                            
                            // Images
                            coverImageUrl = com.moreplex.moreplexplus.core.util.MovieImageHelper.extractCoverImage(dto, locale),
                            banner = dto.banner,
                            bannerFullPath = dto.bannerFullPath,
                            topBannerWebsitePath = dto.topBannerWebsitePath,
                            thumbnailPath = dto.thumbnailPath,
                            featuredImagePath = com.moreplex.moreplexplus.core.util.MovieImageHelper.extractFeaturedImage(dto, locale),
                            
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
                            updatedAt = dto.updatedAt
                        )
                    }
                    
                    android.util.Log.d("SearchVM", "Loaded ${movies.size} recommended movies")
                    _uiState.update {
                        it.copy(
                            recommendedMovies = movies,
                            isLoadingRecommended = false
                        )
                    }
                } else {
                    android.util.Log.e("SearchVM", "Failed to load recommended movies: ${response.code()}")
                    _uiState.update { it.copy(isLoadingRecommended = false) }
                }
            } catch (e: Exception) {
                android.util.Log.e("SearchVM", "Error loading recommended movies: ${e.message}", e)
                _uiState.update { it.copy(isLoadingRecommended = false) }
            }
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _uiState.update { 
            SearchUiState(
                recommendedMovies = it.recommendedMovies,
                isLoadingRecommended = it.isLoadingRecommended
            )
        }
    }
}
