package com.moreplex.moreplexplus.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.Category
import com.moreplex.moreplexplus.domain.model.ContinueWatching
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.usecase.movie.GetCategoriesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetCategoryMoviesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetComingSoonMoviesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetContinueWatchingUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetFeaturedMoviesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetMostWatchedMoviesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetRecentMoviesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// Category slugs from frontend
private val CATEGORY_SLUGS = listOf(
    "trending",
    "afrocentric-showcase",
    "afrocentric-epic",
    "afrocentric-urban",
    "afrocentric-series",
    "short-films",
    "afrocentric-hausa",
    "afrocentric-igbo",
    "afrocentric-yoruba",
    "skits"
)

data class HomeUiState(
    val featuredMovies: List<Movie> = emptyList(),
    val continueWatching: List<ContinueWatching> = emptyList(),
    val comingSoonMovies: List<Movie> = emptyList(),
    val mostWatchedMovies: List<Movie> = emptyList(),
    val recentMovies: List<Movie> = emptyList(),
    val categories: List<Category> = emptyList(),
    val isLoadingFeatured: Boolean = true,
    val isLoadingContinueWatching: Boolean = false,
    val isLoadingComingSoon: Boolean = false,
    val isLoadingMostWatched: Boolean = false,
    val isLoadingRecent: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getFeaturedMoviesUseCase: GetFeaturedMoviesUseCase,
    private val getContinueWatchingUseCase: GetContinueWatchingUseCase,
    private val getComingSoonMoviesUseCase: GetComingSoonMoviesUseCase,
    private val getMostWatchedMoviesUseCase: GetMostWatchedMoviesUseCase,
    private val getRecentMoviesUseCase: GetRecentMoviesUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val getCategoryMoviesUseCase: GetCategoryMoviesUseCase,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var continueWatchingLoaded = false
    private var comingSoonLoaded = false
    private var mostWatchedLoaded = false
    private var categoriesLoaded = false

    init {
        // Load only essential sections initially
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first() ?: ""
            android.util.Log.d("HomeViewModel", "=== LOADING INITIAL DATA === ProfileId: $profileId")
            
            // Load featured movies and continue watching immediately
            launch {
                android.util.Log.d("HomeViewModel", "Starting Featured Movies load...")
                _uiState.update { it.copy(isLoadingFeatured = true) }
                loadFeaturedMovies()
                _uiState.update { it.copy(isLoadingFeatured = false) }
                android.util.Log.d("HomeViewModel", "Featured Movies load complete")
            }
            
            // Load continue watching immediately after featured
            launch {
                android.util.Log.d("HomeViewModel", "Starting Continue Watching load...")
                _uiState.update { it.copy(isLoadingContinueWatching = true) }
                loadContinueWatching(profileId)
                _uiState.update { it.copy(isLoadingContinueWatching = false) }
                continueWatchingLoaded = true
                android.util.Log.d("HomeViewModel", "Continue Watching load complete")
            }
        }
    }
    
    fun loadComingSoonSection() {
        if (comingSoonLoaded) return
        viewModelScope.launch {
            android.util.Log.d("HomeViewModel", "Starting Coming Soon load...")
            _uiState.update { it.copy(isLoadingComingSoon = true) }
            loadComingSoonMovies()
            _uiState.update { it.copy(isLoadingComingSoon = false) }
            comingSoonLoaded = true
            android.util.Log.d("HomeViewModel", "Coming Soon load complete")
        }
    }
    
    fun loadMostWatchedSection() {
        if (mostWatchedLoaded) return
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first() ?: ""
            android.util.Log.d("HomeViewModel", "Starting Most Watched load...")
            _uiState.update { it.copy(isLoadingMostWatched = true) }
            loadMostWatchedMovies(profileId)
            _uiState.update { it.copy(isLoadingMostWatched = false) }
            mostWatchedLoaded = true
            android.util.Log.d("HomeViewModel", "Most Watched load complete")
        }
    }
    
    fun loadCategoriesSection() {
        if (categoriesLoaded) return
        viewModelScope.launch {
            android.util.Log.d("HomeViewModel", "Starting Categories load...")
            _uiState.update { it.copy(isLoadingCategories = true) }
            loadCategories()
            _uiState.update { it.copy(isLoadingCategories = false) }
            categoriesLoaded = true
            android.util.Log.d("HomeViewModel", "Categories load complete")
        }
    }
    
    fun retry() {
        android.util.Log.d("HomeViewModel", "Retrying all sections...")
        continueWatchingLoaded = false
        comingSoonLoaded = false
        mostWatchedLoaded = false
        categoriesLoaded = false
        _uiState.update { it.copy(error = null) }
        loadInitialData()
    }

    private suspend fun loadFeaturedMovies() {
        getFeaturedMoviesUseCase().collect { result ->
            when (result) {
                is Resource.Success -> {
                    val movies = result.data ?: emptyList()
                    android.util.Log.d("HomeViewModel", "Featured movies loaded: ${movies.size}")
                    _uiState.update { it.copy(featuredMovies = movies) }
                }
                is Resource.Error -> {
                    android.util.Log.e("HomeViewModel", "Featured movies error: ${result.message}")
                    _uiState.update { it.copy(error = result.message) }
                }
                is Resource.Loading -> {
                    android.util.Log.d("HomeViewModel", "Loading featured movies...")
                }
            }
        }
    }

    private suspend fun loadContinueWatching(profileId: String) {
        android.util.Log.d("HomeViewModel", "Loading continue watching for profileId: $profileId")
        getContinueWatchingUseCase(profileId).collect { result ->
            when (result) {
                is Resource.Success -> {
                    val items = result.data ?: emptyList()
                    android.util.Log.d("HomeViewModel", "Continue watching loaded: ${items.size}")
                    _uiState.update { it.copy(continueWatching = items) }
                }
                is Resource.Error -> {
                    android.util.Log.e("HomeViewModel", "Continue watching error: ${result.message}")
                }
                is Resource.Loading -> {
                    android.util.Log.d("HomeViewModel", "Loading continue watching...")
                }
            }
        }
    }

    private suspend fun loadComingSoonMovies() {
        getComingSoonMoviesUseCase().collect { result ->
            when (result) {
                is Resource.Success -> {
                    val movies = result.data ?: emptyList()
                    android.util.Log.d("HomeViewModel", "Coming soon movies loaded: ${movies.size}")
                    _uiState.update { it.copy(comingSoonMovies = movies) }
                }
                is Resource.Error -> {
                    android.util.Log.e("HomeViewModel", "Coming soon error: ${result.message}")
                }
                is Resource.Loading -> {
                    android.util.Log.d("HomeViewModel", "Loading coming soon...")
                }
            }
        }
    }

    private suspend fun loadMostWatchedMovies(profileId: String) {
        try {
            android.util.Log.d("HomeViewModel", "Loading most watched movies for profileId: $profileId")
            getMostWatchedMoviesUseCase(profileId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val movies = result.data ?: emptyList()
                        android.util.Log.d("HomeViewModel", "Most watched movies loaded: ${movies.size}")
                        _uiState.update { it.copy(mostWatchedMovies = movies) }
                    }
                    is Resource.Error -> {
                        android.util.Log.e("HomeViewModel", "Most watched error: ${result.message}")
                    }
                    is Resource.Loading -> {
                        android.util.Log.d("HomeViewModel", "Loading most watched...")
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("HomeViewModel", "Most watched exception: ${e.message}", e)
        }
    }

    private suspend fun loadRecentMovies() {
        getRecentMoviesUseCase().collect { result ->
            when (result) {
                is Resource.Success -> {
                    val movies = result.data ?: emptyList()
                    android.util.Log.d("HomeViewModel", "Recent movies loaded: ${movies.size}")
                    _uiState.update { it.copy(recentMovies = movies) }
                }
                is Resource.Error -> {
                    android.util.Log.e("HomeViewModel", "Recent movies error: ${result.message}")
                }
                is Resource.Loading -> {
                    android.util.Log.d("HomeViewModel", "Loading recent movies...")
                }
            }
        }
    }

    private suspend fun loadCategories() {
        android.util.Log.d("HomeViewModel", "Loading categories for ${CATEGORY_SLUGS.size} slugs")
        _uiState.update { it.copy(isLoadingCategories = true) }
        
        val categoriesWithMovies = mutableListOf<Category>()
        
        CATEGORY_SLUGS.forEachIndexed { index, slug ->
            try {
                android.util.Log.d("HomeViewModel", "Fetching movies for category: $slug")
                getCategoryMoviesUseCase(slug, 1).collect { result ->
                    when (result) {
                        is Resource.Success -> {
                            val movies = result.data ?: emptyList()
                            android.util.Log.d("HomeViewModel", "Category '$slug' loaded: ${movies.size} movies")
                            
                            if (movies.isNotEmpty()) {
                                // Create category with movies
                                val category = Category(
                                    id = index,
                                    name = slug.replace("-", " ").split(" ").joinToString(" ") { 
                                        it.replaceFirstChar { char -> char.uppercase() } 
                                    },
                                    slug = slug,
                                    movies = movies
                                )
                                categoriesWithMovies.add(category)
                                _uiState.update { it.copy(categories = categoriesWithMovies.toList()) }
                            }
                        }
                        is Resource.Error -> {
                            android.util.Log.e("HomeViewModel", "Category '$slug' error: ${result.message}")
                        }
                        is Resource.Loading -> {
                            android.util.Log.d("HomeViewModel", "Loading category: $slug")
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("HomeViewModel", "Exception loading category '$slug': ${e.message}", e)
            }
        }
        
        _uiState.update { it.copy(isLoadingCategories = false) }
        android.util.Log.d("HomeViewModel", "Categories loading complete: ${categoriesWithMovies.size} categories with movies")
    }
    
    fun checkProfileSelected(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            val hasProfile = !profileId.isNullOrEmpty()
            android.util.Log.d("HomeViewModel", "Profile check - ID: $profileId, hasProfile: $hasProfile")
            onResult(hasProfile)
        }
    }
}
