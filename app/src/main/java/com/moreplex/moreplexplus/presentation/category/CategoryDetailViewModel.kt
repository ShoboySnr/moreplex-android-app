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
        categorySlug = slug
        categoryName = name
        loadMovies(page = 1, isInitial = true)
    }

    fun loadMoreMovies() {
        if (_uiState.value.isLoadingMore || !_uiState.value.hasMorePages) return
        
        val nextPage = _uiState.value.currentPage + 1
        loadMovies(page = nextPage, isInitial = false)
    }

    private fun loadMovies(page: Int, isInitial: Boolean) {
        viewModelScope.launch {
            if (isInitial) {
                _uiState.update { it.copy(isLoading = true, error = null) }
            } else {
                _uiState.update { it.copy(isLoadingMore = true) }
            }

            android.util.Log.d("CategoryDetailVM", "Loading movies for '$categorySlug', page: $page")

            getCategoryMoviesUseCase(categorySlug, page).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val newMovies = result.data ?: emptyList()
                        android.util.Log.d("CategoryDetailVM", "Loaded ${newMovies.size} movies for page $page")
                        
                        val updatedMovies = if (isInitial) {
                            newMovies
                        } else {
                            _uiState.value.movies + newMovies
                        }
                        
                        _uiState.update {
                            it.copy(
                                movies = updatedMovies,
                                isLoading = false,
                                isLoadingMore = false,
                                currentPage = page,
                                hasMorePages = newMovies.isNotEmpty(),
                                error = null
                            )
                        }
                    }
                    is Resource.Error -> {
                        android.util.Log.e("CategoryDetailVM", "Error loading movies: ${result.message}")
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLoadingMore = false,
                                error = result.message
                            )
                        }
                    }
                    is Resource.Loading -> {
                        android.util.Log.d("CategoryDetailVM", "Loading movies...")
                    }
                }
            }
        }
    }

    fun retry() {
        loadMovies(page = 1, isInitial = true)
    }
}
