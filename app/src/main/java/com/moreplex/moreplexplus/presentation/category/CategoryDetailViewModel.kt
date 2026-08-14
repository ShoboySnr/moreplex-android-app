package com.moreplex.moreplexplus.presentation.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.usecase.movie.GetCategoryMoviesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoryDetailUiState(
    val movies: List<Movie> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val currentPage: Int = 1,
    val hasMorePages: Boolean = true
)

@HiltViewModel
class CategoryDetailViewModel @Inject constructor(
    private val getCategoryMoviesUseCase: GetCategoryMoviesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoryDetailUiState())
    val uiState: StateFlow<CategoryDetailUiState> = _uiState.asStateFlow()

    private var categorySlug: String = ""
    private var categoryName: String = ""

    fun init(slug: String, name: String) {
        if (categorySlug == slug && _uiState.value.movies.isNotEmpty()) return
        categorySlug = slug
        categoryName = name
        loadMovies(page = 1, isInitial = true)
    }

    fun loadMoreMovies() {
        if (_uiState.value.isLoadingMore || !_uiState.value.hasMorePages) return
        
        val nextPage = _uiState.value.currentPage + 1
        loadMovies(page = nextPage, isInitial = false)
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


            getCategoryMoviesUseCase(categorySlug, page).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val paginatedMovies = result.data
                        val newMovies = paginatedMovies?.movies ?: emptyList()
                        
                        val updatedMovies = if (isInitial) {
                            newMovies
                        } else {
                            // Avoid duplicates
                            val existingIds = _uiState.value.movies.map { it.id }.toSet()
                            val uniqueNewMovies = newMovies.filter { it.id !in existingIds }
                            _uiState.value.movies + uniqueNewMovies
                        }
                        
                        _uiState.update {
                            it.copy(
                                movies = updatedMovies,
                                isLoading = false,
                                isLoadingMore = false,
                                currentPage = paginatedMovies?.currentPage ?: page,
                                hasMorePages = paginatedMovies?.hasMore ?: false,
                                error = null
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLoadingMore = false,
                                error = result.message
                            )
                        }
                    }
                    is Resource.Loading -> {
                    }
                }
            }
        }
    }

    fun retry() {
        loadMovies(page = 1, isInitial = true)
    }
}
