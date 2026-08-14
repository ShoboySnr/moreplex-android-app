package com.moreplex.moreplexplus.presentation.genre

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GenreDetailUiState(
    val genreName: String = "",
    val movies: List<Movie> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val currentPage: Int = 1,
    val hasMorePages: Boolean = true
)

@HiltViewModel
class GenreDetailViewModel @Inject constructor(
    private val movieRepository: MovieRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GenreDetailUiState())
    val uiState: StateFlow<GenreDetailUiState> = _uiState.asStateFlow()

    private var genreId: String = ""

    fun init(id: String, name: String) {
        if (genreId == id) return
        genreId = id
        _uiState.update { it.copy(genreName = name) }
        loadMovies(page = 1, isInitial = true)
    }

    fun loadMoreMovies() {
        if (_uiState.value.isLoadingMore || !_uiState.value.hasMorePages) return
        loadMovies(page = _uiState.value.currentPage + 1, isInitial = false)
    }

    suspend fun refresh() {
        _uiState.update { it.copy(isLoading = true) }
        loadMovies(page = 1, isInitial = true)
        uiState.first { !it.isLoading }
    }

    private fun loadMovies(page: Int, isInitial: Boolean) {
        viewModelScope.launch {
            if (isInitial) {
                _uiState.update { it.copy(isLoading = true, error = null) }
            } else {
                _uiState.update { it.copy(isLoadingMore = true) }
            }

            movieRepository.getGenreMovies(genreId, page).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val paginated = result.data
                        val newMovies = paginated?.movies ?: emptyList()
                        val updatedMovies = if (isInitial) {
                            newMovies
                        } else {
                            val existingIds = _uiState.value.movies.map { it.id }.toSet()
                            _uiState.value.movies + newMovies.filter { it.id !in existingIds }
                        }
                        _uiState.update {
                            it.copy(
                                movies = updatedMovies,
                                isLoading = false,
                                isLoadingMore = false,
                                currentPage = paginated?.currentPage ?: page,
                                hasMorePages = paginated?.hasMore ?: false,
                                error = null
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update {
                            it.copy(isLoading = false, isLoadingMore = false, error = result.message)
                        }
                    }
                    is Resource.Loading -> {}
                }
            }
        }
    }

    fun retry() = loadMovies(page = 1, isInitial = true)
}
