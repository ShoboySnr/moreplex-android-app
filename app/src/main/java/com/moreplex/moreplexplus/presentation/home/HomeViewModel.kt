package com.moreplex.moreplexplus.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.Category
import com.moreplex.moreplexplus.domain.model.ContinueWatching
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.usecase.movie.GetAdBannersUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetCategoriesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetCategoryMoviesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetComingSoonMoviesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetContinueWatchingUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetFeaturedMoviesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetMostWatchedMoviesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetRecentMoviesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.joinAll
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
    val adBanners: List<com.moreplex.moreplexplus.domain.model.AdBanner> = emptyList(),
    val categories: List<Category> = emptyList(),
    val isLoadingFeatured: Boolean = true,
    val isLoadingContinueWatching: Boolean = false,
    val isLoadingComingSoon: Boolean = false,
    val isLoadingMostWatched: Boolean = false,
    val isLoadingRecent: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val error: String? = null,
    val listActionMessage: String? = null,
    // Like state for the hero slider
    val likedMovies: List<Int> = emptyList(),
    val likeCounts: Map<Int, Int> = emptyMap()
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
    private val getAdBannersUseCase: GetAdBannersUseCase,
    private val userRepository: com.moreplex.moreplexplus.domain.repository.UserRepository,
    private val movieRepository: com.moreplex.moreplexplus.domain.repository.MovieRepository,
    private val interactionStore: com.moreplex.moreplexplus.core.interaction.MovieInteractionStore,
    private val preferencesManager: PreferencesManager,
    private val localizationManager: com.moreplex.moreplexplus.core.i18n.LocalizationManager
) : ViewModel() {

    fun addToMyList(movie: Movie) {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            if (profileId.isNullOrBlank()) {
                _uiState.update { it.copy(listActionMessage = localizationManager.tr("select_profile_first")) }
                return@launch
            }
            interactionStore.addToMyList(profileId, movie.slug).fold(
                onSuccess = { _uiState.update { it.copy(listActionMessage = localizationManager.tr("added_to_my_list")) } },
                onFailure = { e -> _uiState.update { it.copy(listActionMessage = e.message ?: localizationManager.tr("could_not_add_to_list")) } }
            )
        }
    }

    /// Loads the like status of the featured/hero movies so the heart reflects server state.
    fun loadFeaturedLikeStatus() {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            if (profileId.isNullOrBlank()) return@launch
            val featured = _uiState.value.featuredMovies.filter { it.canLike }
            if (featured.isEmpty()) return@launch
            featured.forEach { movie ->
                val liked = movieRepository.getLikeStatus(profileId, movie.slug).getOrNull() ?: false
                interactionStore.seedLiked(movie.slug, liked)
            }
            syncLikesFromStore()
        }
    }

    fun loadFeaturedLikeCounts() {
        viewModelScope.launch {
            val featured = _uiState.value.featuredMovies.filter { it.canLike }
            if (featured.isEmpty()) return@launch
            featured.forEach { movie ->
                interactionStore.seedLikeCount(movie.slug, movieRepository.getLikesCount(movie.slug).getOrNull() ?: 0)
            }
            syncLikesFromStore()
        }
    }

    fun toggleLike(movie: Movie) {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            if (profileId.isNullOrBlank()) {
                _uiState.update { it.copy(listActionMessage = localizationManager.tr("select_profile_first")) }
                return@launch
            }
            interactionStore.toggleLike(profileId, movie.slug)
        }
    }

    fun clearListActionMessage() = _uiState.update { it.copy(listActionMessage = null) }

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var continueWatchingLoaded = false
    private var comingSoonLoaded = false
    private var mostWatchedLoaded = false
    private var recentLoaded = false
    private var categoriesLoaded = false
    
    // Cache timestamps
    private var comingSoonCacheTime: Long? = null
    private var continueWatchingCacheTime: Long? = null
    private val cacheValidityDuration = 300_000L // 5 minutes in milliseconds

    init {
        loadInitialData()
        viewModelScope.launch { interactionStore.likedSlugs.collect { syncLikesFromStore() } }
        viewModelScope.launch { interactionStore.likeCounts.collect { syncLikesFromStore() } }
    }

    private fun syncLikesFromStore() {
        val featured = _uiState.value.featuredMovies
        if (featured.isEmpty()) return
        val likedSet = interactionStore.likedSlugs.value
        val counts = interactionStore.likeCounts.value
        _uiState.update { state ->
            state.copy(
                likedMovies = featured.filter { likedSet.contains(it.slug) }.map { it.id },
                likeCounts = featured.associate { m ->
                    m.id to (counts[m.slug] ?: state.likeCounts[m.id] ?: 0)
                }
            )
        }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first() ?: ""
            
            // Load featured movies and continue watching immediately
            launch {
                _uiState.update { it.copy(isLoadingFeatured = true) }
                loadFeaturedMovies()
                _uiState.update { it.copy(isLoadingFeatured = false) }
            }
            
            // Load continue watching with cache check
            launch {
                if (shouldReloadContinueWatching()) {
                    _uiState.update { it.copy(isLoadingContinueWatching = true) }
                    loadContinueWatching(profileId)
                    _uiState.update { it.copy(isLoadingContinueWatching = false) }
                    continueWatchingLoaded = true
                    continueWatchingCacheTime = System.currentTimeMillis()
                }
            }

            // Load promotional ad banners
            launch {
                getAdBannersUseCase().fold(
                    onSuccess = { banners -> _uiState.update { it.copy(adBanners = banners) } },
                    onFailure = { }
                )
            }
        }

        loadComingSoonSection()
        loadMostWatchedSection()
        loadRecentSection()
        loadCategoriesSection()
    }

    suspend fun refresh() {
        comingSoonCacheTime = null
        continueWatchingCacheTime = null
        comingSoonLoaded = false
        mostWatchedLoaded = false
        recentLoaded = false
        categoriesLoaded = false
        val profileId = preferencesManager.profileId.first() ?: ""
        _uiState.update { it.copy(isLoadingFeatured = true) }
        loadFeaturedMovies()
        _uiState.update { it.copy(isLoadingFeatured = false) }
        loadContinueWatching(profileId)
        loadComingSoonSection()
        loadMostWatchedSection()
        loadRecentSection()
        loadCategoriesSection()
    }

    fun loadComingSoonSection() {
        if (!shouldReloadComingSoon()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingComingSoon = true) }
            loadComingSoonMovies()
            _uiState.update { it.copy(isLoadingComingSoon = false) }
            comingSoonLoaded = true
            comingSoonCacheTime = System.currentTimeMillis()
        }
    }
    
    private fun shouldReloadComingSoon(): Boolean {
        // Reload if never loaded or data is empty
        if (_uiState.value.comingSoonMovies.isEmpty()) return true
        // Reload if cache expired
        val cacheTime = comingSoonCacheTime ?: return true
        return System.currentTimeMillis() - cacheTime > cacheValidityDuration
    }
    
    private fun shouldReloadContinueWatching(): Boolean {
        // Always check for new continue watching items
        val cacheTime = continueWatchingCacheTime ?: return true
        // Shorter cache for continue watching (1 minute) to catch new progress
        return System.currentTimeMillis() - cacheTime > 60_000L
    }
    
    fun loadMostWatchedSection() {
        if (mostWatchedLoaded) return
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first() ?: ""
            _uiState.update { it.copy(isLoadingMostWatched = true) }
            loadMostWatchedMovies(profileId)
            _uiState.update { it.copy(isLoadingMostWatched = false) }
            mostWatchedLoaded = true
        }
    }
    
    fun loadRecentSection() {
        if (recentLoaded) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRecent = true) }
            loadRecentMovies()
            _uiState.update { it.copy(isLoadingRecent = false) }
            recentLoaded = true
        }
    }

    fun loadCategoriesSection() {
        if (categoriesLoaded) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCategories = true) }
            loadCategories()
            _uiState.update { it.copy(isLoadingCategories = false) }
            categoriesLoaded = true
        }
    }
    
    fun retry() {
        continueWatchingLoaded = false
        comingSoonLoaded = false
        mostWatchedLoaded = false
        recentLoaded = false
        categoriesLoaded = false
        comingSoonCacheTime = null
        continueWatchingCacheTime = null
        _uiState.update { it.copy(error = null) }
        loadInitialData()
    }

    private suspend fun loadFeaturedMovies() {
        getFeaturedMoviesUseCase().collect { result ->
            when (result) {
                is Resource.Success -> {
                    val movies = result.data ?: emptyList()
                    _uiState.update { it.copy(featuredMovies = movies) }
                    loadFeaturedLikeStatus()
                    loadFeaturedLikeCounts()
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(error = result.message) }
                }
                is Resource.Loading -> {
                }
            }
        }
    }

    private suspend fun loadContinueWatching(profileId: String) {
        getContinueWatchingUseCase(profileId).collect { result ->
            when (result) {
                is Resource.Success -> {
                    val items = result.data ?: emptyList()
                    _uiState.update { it.copy(continueWatching = items) }
                }
                is Resource.Error -> {
                }
                is Resource.Loading -> {
                }
            }
        }
    }

    private suspend fun loadComingSoonMovies() {
        getComingSoonMoviesUseCase().collect { result ->
            when (result) {
                is Resource.Success -> {
                    val movies = result.data ?: emptyList()
                    _uiState.update { it.copy(comingSoonMovies = movies) }
                }
                is Resource.Error -> {
                }
                is Resource.Loading -> {
                }
            }
        }
    }

    private suspend fun loadMostWatchedMovies(profileId: String) {
        try {
            getMostWatchedMoviesUseCase(profileId).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val movies = result.data ?: emptyList()
                        _uiState.update { it.copy(mostWatchedMovies = movies) }
                    }
                    is Resource.Error -> {
                    }
                    is Resource.Loading -> {
                    }
                }
            }
        } catch (e: Exception) {
        }
    }

    private suspend fun loadRecentMovies() {
        getRecentMoviesUseCase().collect { result ->
            when (result) {
                is Resource.Success -> {
                    val movies = result.data ?: emptyList()
                    _uiState.update { it.copy(recentMovies = movies) }
                }
                is Resource.Error -> {
                }
                is Resource.Loading -> {
                }
            }
        }
    }

    private suspend fun loadCategories() = coroutineScope {
        _uiState.update { it.copy(isLoadingCategories = true) }

        // Fetch all category slugs concurrently. Results are kept in a fixed-size,
        // index-positioned array so the displayed order always matches CATEGORY_SLUGS,
        // regardless of which network call finishes first.
        val results = arrayOfNulls<Category>(CATEGORY_SLUGS.size)

        CATEGORY_SLUGS.mapIndexed { index, slug ->
            launch {
                try {
                    getCategoryMoviesUseCase(slug, 1, perPage = 10).collect { result ->
                        if (result is Resource.Success) {
                            val movies = result.data?.movies ?: emptyList()
                            if (movies.isNotEmpty()) {
                                results[index] = Category(
                                    id = index,
                                    name = slug.replace("-", " ").split(" ").joinToString(" ") {
                                        it.replaceFirstChar { c -> c.uppercase() }
                                    },
                                    slug = slug,
                                    movies = movies,
                                    hasMore = result.data?.hasMore ?: false
                                )
                                // Emit progressively in fixed order as each call lands
                                _uiState.update { it.copy(categories = results.filterNotNull()) }
                            }
                        }
                    }
                } catch (e: Exception) {
                }
            }
        }.joinAll()

        _uiState.update { it.copy(isLoadingCategories = false) }
    }
    
    fun checkProfileSelected(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            val hasProfile = !profileId.isNullOrEmpty()
            onResult(hasProfile)
        }
    }
}
