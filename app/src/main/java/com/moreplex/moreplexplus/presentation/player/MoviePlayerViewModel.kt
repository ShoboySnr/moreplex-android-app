package com.moreplex.moreplexplus.presentation.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val watchProgress: Long = 0L, // in seconds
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
    val showControls: Boolean = true
)

@HiltViewModel
class MoviePlayerViewModel @Inject constructor(
    private val movieRepository: MovieRepository,
    private val userRepository: UserRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(MoviePlayerUiState())
    val uiState: StateFlow<MoviePlayerUiState> = _uiState.asStateFlow()
    
    private var progressTrackingJob: Job? = null
    private var lastSavedProgress: Long = 0L
    
    fun loadMovie(slug: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            movieRepository.getMovieBySlug(slug).fold(
                onSuccess = { movie ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        movie = movie
                    )
                    loadWatchProgress(movie.id)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to load movie"
                    )
                }
            )
        }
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
