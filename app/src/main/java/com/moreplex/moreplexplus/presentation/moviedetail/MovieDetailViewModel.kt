package com.moreplex.moreplexplus.presentation.moviedetail

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.EpisodeCache
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.DownloadStatus
import com.moreplex.moreplexplus.domain.model.Episode
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.model.MovieDownload
import com.moreplex.moreplexplus.domain.model.Season
import com.moreplex.moreplexplus.domain.repository.DownloadRepository
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MovieDetailUiState(
    val isLoading: Boolean = false,
    val movie: Movie? = null,
    val relatedMovies: List<Movie> = emptyList(),
    val genreMovies: List<Movie> = emptyList(),
    val error: String? = null,
    // My List
    val isInMyList: Boolean = false,
    val isTogglingList: Boolean = false,
    // Like
    val isLiked: Boolean = false,
    val likesCount: Int = 0,
    val isTogglingLike: Boolean = false,
    // Download
    val download: MovieDownload? = null,
    val isInitiatingDownload: Boolean = false,
    // Series
    val seasons: List<Season> = emptyList(),
    val selectedSeasonIndex: Int = 0,
    val episodes: List<Episode> = emptyList(),
    val isLoadingSeasons: Boolean = false,
    val isLoadingEpisodes: Boolean = false
)

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val movieRepository: MovieRepository,
    private val userRepository: UserRepository,
    private val downloadRepository: DownloadRepository,
    private val preferencesManager: PreferencesManager,
    private val episodeCache: EpisodeCache,
    private val localizationManager: LocalizationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MovieDetailUiState())
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()

    fun loadMovieDetails(slug: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            movieRepository.getMovieBySlug(slug).fold(
                onSuccess = { movie ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            movie = movie,
                            relatedMovies = movie.relatedMovies ?: emptyList()
                        )
                    }
                    checkIsInMyList(movie.slug)
                    if (movie.canLike) {
                        checkLikeStatus(movie.slug)
                        loadLikesCount(movie.slug)
                    }
                    checkDownloadStatus(movie.slug)
                    loadGenreRelatedMovies(movie.slug)
                    if (movie.type == "series") loadSeasons(slug)
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message ?: localizationManager.tr("failed_load_movie")) }
                }
            )
        }
    }

    private fun loadGenreRelatedMovies(slug: String) {
        viewModelScope.launch {
            movieRepository.getRelatedMovies(slug).fold(
                onSuccess = { movies -> _uiState.update { it.copy(genreMovies = movies) } },
                onFailure = { }
            )
        }
    }

    private fun checkIsInMyList(slug: String) {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first() ?: return@launch
            userRepository.getMyList(profileId).fold(
                onSuccess = { movies ->
                    _uiState.update { it.copy(isInMyList = movies.any { m -> m.slug == slug }) }
                },
                onFailure = { /* silently ignore — list state stays false */ }
            )
        }
    }

    private fun checkLikeStatus(slug: String) {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first() ?: return@launch
            movieRepository.getLikeStatus(profileId, slug).fold(
                onSuccess = { liked -> _uiState.update { it.copy(isLiked = liked) } },
                onFailure = { }
            )
        }
    }

    private fun loadLikesCount(slug: String) {
        viewModelScope.launch {
            movieRepository.getLikesCount(slug).fold(
                onSuccess = { count -> _uiState.update { it.copy(likesCount = count) } },
                onFailure = { }
            )
        }
    }

    fun toggleLike() {
        val movie = _uiState.value.movie ?: return
        if (_uiState.value.isTogglingLike) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingLike = true) }
            val profileId = preferencesManager.profileId.first() ?: run {
                _uiState.update { it.copy(isTogglingLike = false) }
                return@launch
            }
            val wasLiked = _uiState.value.isLiked
            movieRepository.toggleLike(profileId, movie.slug).fold(
                onSuccess = { liked ->
                    _uiState.update {
                        val delta = if (liked && !wasLiked) 1 else if (!liked && wasLiked) -1 else 0
                        it.copy(isLiked = liked, isTogglingLike = false,
                                likesCount = (it.likesCount + delta).coerceAtLeast(0))
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isTogglingLike = false) }
                }
            )
        }
    }

    fun toggleMyList() {
        val movie = _uiState.value.movie ?: return
        if (_uiState.value.isTogglingList) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingList = true) }
            val profileId = preferencesManager.profileId.first() ?: run {
                _uiState.update { it.copy(isTogglingList = false) }
                return@launch
            }
            val isCurrentlyInList = _uiState.value.isInMyList
            val result = if (isCurrentlyInList) {
                userRepository.removeFromMyList(profileId, movie.slug)
            } else {
                userRepository.addToMyList(profileId, movie.slug)
            }
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isInMyList = !isCurrentlyInList, isTogglingList = false) }
                },
                onFailure = {
                    _uiState.update { it.copy(isTogglingList = false) }
                }
            )
        }
    }

    private fun loadSeasons(slug: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSeasons = true) }
            movieRepository.getSeasons(slug).fold(
                onSuccess = { seasons ->
                    _uiState.update { it.copy(isLoadingSeasons = false, seasons = seasons, selectedSeasonIndex = 0) }
                    if (seasons.isNotEmpty()) {
                        loadEpisodes(seasons[0].id)
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingSeasons = false) }
                }
            )
        }
    }

    fun selectSeason(index: Int) {
        val seasons = _uiState.value.seasons
        if (index < 0 || index >= seasons.size) return
        _uiState.update { it.copy(selectedSeasonIndex = index, episodes = emptyList()) }
        loadEpisodes(seasons[index].id)
    }

    private fun checkDownloadStatus(slug: String) {
        viewModelScope.launch {
            val local = downloadRepository.getLocalDownloadBySlug(slug)
            if (local != null) {
                _uiState.update { it.copy(download = local) }
                return@launch
            }
            downloadRepository.checkMovieDownload(slug).fold(
                onSuccess = { dl -> _uiState.update { it.copy(download = dl) } },
                onFailure = { }
            )
        }
    }

    fun initiateDownload(quality: String = "720p") {
        val movie = _uiState.value.movie ?: return
        if (_uiState.value.isInitiatingDownload) return
        viewModelScope.launch {
            _uiState.update { it.copy(isInitiatingDownload = true) }
            downloadRepository.initiateDownload(movie.id, quality).fold(
                onSuccess = { dl ->
                    _uiState.update { it.copy(isInitiatingDownload = false, download = dl) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isInitiatingDownload = false, error = e.message) }
                }
            )
        }
    }

    // Cache the episode before navigating so the player can look it up by ID
    fun cacheEpisode(episode: Episode) {
        episodeCache.put(episode)
    }

    private fun loadEpisodes(seasonId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEpisodes = true) }
            movieRepository.getEpisodes(seasonId).fold(
                onSuccess = { episodes ->
                    _uiState.update { it.copy(isLoadingEpisodes = false, episodes = episodes) }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingEpisodes = false) }
                }
            )
        }
    }
}
