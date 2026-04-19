package com.moreplex.moreplexplus.presentation.moviedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MovieDetailUiState(
    val isLoading: Boolean = false,
    val movie: Movie? = null,
    val relatedMovies: List<Movie> = emptyList(),
    val genreMovies: List<Movie> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val movieRepository: MovieRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(MovieDetailUiState())
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()
    
    fun loadMovieDetails(slug: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                movieRepository.getMovieBySlug(slug).fold(
                    onSuccess = { movie ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            movie = movie,
                            error = null
                        )
                        loadGenreMovies(movie.id)
                    },
                    onFailure = { exception ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = exception.message ?: "Failed to load movie details"
                        )
                    }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "An error occurred"
                )
            }
        }
    }
    
    private fun loadGenreMovies(movieId: Int) {
        viewModelScope.launch {
            try {
                // TODO: Implement genre-related movies API call
                // For now, we'll use an empty list
                _uiState.value = _uiState.value.copy(
                    genreMovies = emptyList()
                )
            } catch (e: Exception) {
                // Silently fail for genre movies
            }
        }
    }
}
