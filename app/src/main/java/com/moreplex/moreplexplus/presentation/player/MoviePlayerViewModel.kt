package com.moreplex.moreplexplus.presentation.player

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.EpisodeCache
import com.moreplex.moreplexplus.domain.model.Episode
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MoviePlayerUiState(
    val isLoading: Boolean = false,
    val movie: Movie? = null,
    val episode: Episode? = null,
    val watchProgress: Long = 0L,
    val error: String? = null,
    val isPlaying: Boolean = false,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val selectedQuality: String = "Auto",
    val selectedSubtitle: String = "Off",
    val selectedAudio: String = "Default",
    val playbackSpeed: Float = 1.0f,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val showControls: Boolean = true,
    // Up Next
    val showUpNext: Boolean = false,
    val nextMovie: Movie? = null
) {
    // Unified video URL: episode takes priority over movie
    val videoUrl: String? get() = episode?.videoUrl ?: movie?.videoUrl
    // Display title for the player overlay
    val displayTitle: String get() = episode?.let {
        "${it.displayTitle}"
    } ?: movie?.title ?: ""
}

@HiltViewModel
class MoviePlayerViewModel @Inject constructor(
    private val movieRepository: MovieRepository,
    private val userRepository: UserRepository,
    private val episodeCache: EpisodeCache,
    private val preferencesManager: com.moreplex.moreplexplus.data.local.preferences.PreferencesManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MoviePlayerUiState())
    val uiState: StateFlow<MoviePlayerUiState> = _uiState.asStateFlow()

    // User email for the anti-piracy watermark (matches the frontend).
    private val _userEmail = MutableStateFlow<String?>(null)
    val userEmail: StateFlow<String?> = _userEmail.asStateFlow()

    init {
        viewModelScope.launch {
            _userEmail.value = preferencesManager.userEmail.first()
        }
    }
    
    private var progressTrackingJob: Job? = null
    private var lastSavedProgress: Long = 0L
    private var loadedKey: String? = null

    fun loadMovie(slug: String) {
        // Guard against duplicate loads of the same movie (avoids repeat API calls)
        if (loadedKey == "movie:$slug" && _uiState.value.movie != null) return
        loadedKey = "movie:$slug"
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            movieRepository.getMovieBySlug(slug).fold(
                onSuccess = { movie ->
                    if (movie.videoUrl.isNullOrBlank()) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = localizationManager.tr("video_not_available_movie")
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(isLoading = false, movie = movie)
                        loadWatchProgress(movie.id)
                        loadRelatedMovies(movie.slug)
                    }
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_load_movie")
                    )
                }
            )
        }
    }

    private fun loadRelatedMovies(slug: String) {
        viewModelScope.launch {
            movieRepository.getRelatedMovies(slug).fold(
                onSuccess = { movies ->
                    val next = movies.firstOrNull()
                    if (next != null) {
                        _uiState.value = _uiState.value.copy(nextMovie = next)
                    }
                },
                onFailure = { }
            )
        }
    }

    fun onVideoEnded() {
        val next = _uiState.value.nextMovie ?: return
        _uiState.value = _uiState.value.copy(showUpNext = true, nextMovie = next)
    }

    fun dismissUpNext() {
        _uiState.value = _uiState.value.copy(showUpNext = false)
    }

    fun loadEpisode(episodeId: Int) {
        if (loadedKey == "episode:$episodeId" && _uiState.value.episode != null) return
        loadedKey = "episode:$episodeId"
        val episode = episodeCache.get(episodeId)
        if (episode == null) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = localizationManager.tr("episode_not_found")
            )
            return
        }
        if (episode.videoUrl.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = localizationManager.tr("video_not_available_episode")
            )
            return
        }
        _uiState.value = _uiState.value.copy(isLoading = false, episode = episode)
        loadWatchProgress(episode.id)
    }
    
    private fun loadWatchProgress(movieId: Int) {
        viewModelScope.launch {
            userRepository.getWatchProgress(movieId).fold(
                onSuccess = { progress ->
                    _uiState.value = _uiState.value.copy(watchProgress = progress)
                },
                onFailure = {
                    // No progress saved, start from beginning
                    _uiState.value = _uiState.value.copy(watchProgress = 0L)
                }
            )
        }
    }
    
    fun startProgressTracking() {
        progressTrackingJob?.cancel()
        progressTrackingJob = viewModelScope.launch {
            while (true) {
                delay(10000) // Save every 10 seconds
                val currentState = _uiState.value
                
                if (currentState.isPlaying && currentState.movie != null) {
                    val currentPosition = currentState.currentPosition
                    
                    // Only save if position changed by at least 5 seconds
                    if (kotlin.math.abs(currentPosition - lastSavedProgress) >= 5) {
                        saveWatchProgress(currentState.movie.id, currentPosition)
                        lastSavedProgress = currentPosition
                    }
                }
            }
        }
    }
    
    fun stopProgressTracking() {
        progressTrackingJob?.cancel()
    }
    
    private fun saveWatchProgress(movieId: Int, position: Long) {
        viewModelScope.launch {
            userRepository.saveWatchProgress(
                movieId = movieId,
                position = position
            )
        }
    }
    
    fun deleteWatchProgress(movieId: Int) {
        viewModelScope.launch {
            userRepository.deleteWatchProgress(movieId)
        }
    }
    
    fun updatePlaybackState(
        isPlaying: Boolean? = null,
        currentPosition: Long? = null,
        duration: Long? = null
    ) {
        _uiState.value = _uiState.value.copy(
            isPlaying = isPlaying ?: _uiState.value.isPlaying,
            currentPosition = currentPosition ?: _uiState.value.currentPosition,
            duration = duration ?: _uiState.value.duration
        )
    }
    
    fun updateQuality(quality: String) {
        _uiState.value = _uiState.value.copy(selectedQuality = quality)
    }
    
    fun updateSubtitle(subtitle: String) {
        _uiState.value = _uiState.value.copy(selectedSubtitle = subtitle)
    }
    
    fun updateAudio(audio: String) {
        _uiState.value = _uiState.value.copy(selectedAudio = audio)
    }
    
    fun updatePlaybackSpeed(speed: Float) {
        _uiState.value = _uiState.value.copy(playbackSpeed = speed)
    }
    
    fun updateVolume(volume: Float, isMuted: Boolean) {
        _uiState.value = _uiState.value.copy(
            volume = volume,
            isMuted = isMuted
        )
    }
    
    fun setShowControls(show: Boolean) {
        _uiState.value = _uiState.value.copy(showControls = show)
    }
    
    override fun onCleared() {
        super.onCleared()
        stopProgressTracking()
    }
}
