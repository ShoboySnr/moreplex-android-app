package com.moreplex.moreplexplus.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Category
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.usecase.movie.GetCategoryMoviesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ParentCategory(
    val name: String,
    val subcategories: List<Category> = emptyList()
)

data class CategoriesUiState(
    val parentCategories: List<ParentCategory> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val getCategoryMoviesUseCase: GetCategoryMoviesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    // Hierarchical category structure matching frontend
    private val categoryStructure = mapOf(
        "Afro" to listOf(
            "afrocentric-showcase",
            "afrocentric-epic",
            "afrocentric-urban",
            "afrocentric-series",
            "afrocentric-hausa",
            "afrocentric-igbo",
            "afrocentric-yoruba",
            "afrocentric-swahili"
        ),
        "Wood" to listOf(
            "bollywood",
            "ghollywood",
            "k-drama",
            "nollywood"
        ),
        "Type" to listOf(
            "documentaries",
            "feature-films",
            "short-films",
            "skits"
        )
    )

    init {
        loadCategories()
    }

    suspend fun refresh() {
        _uiState.update { it.copy(isLoading = true) }
        loadCategories()
        uiState.first { !it.isLoading }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            // Fetch every subcategory concurrently (was sequential = ~16 serialized round-trips).
            // Results are kept by slug and re-assembled in the defined parent/subcategory order,
            // emitting progressively as each call lands.
            val moviesBySlug = HashMap<String, List<Movie>>()

            categoryStructure.values.flatten().map { slug ->
                launch {
                    try {
                        val result = getCategoryMoviesUseCase(slug, page = 1)
                            .first { it !is Resource.Loading }
                        if (result is Resource.Success) {
                            val movies = result.data?.movies ?: emptyList()
                            if (movies.isNotEmpty()) {
                                moviesBySlug[slug] = movies
                                _uiState.update { it.copy(parentCategories = buildParents(moviesBySlug)) }
                            }
                        }
                    } catch (e: Exception) {
                    }
                }
            }.joinAll()

            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun buildParents(moviesBySlug: Map<String, List<Movie>>): List<ParentCategory> =
        categoryStructure.map { (parentName, slugs) ->
            ParentCategory(
                name = parentName,
                subcategories = slugs.mapIndexedNotNull { index, slug ->
                    moviesBySlug[slug]?.let { movies ->
                        Category(
                            id = index,
                            slug = slug,
                            name = slug.split("-").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } },
                            movies = movies
                        )
                    }
                }
            )
        }.filter { it.subcategories.isNotEmpty() }

    fun retry() {
        _uiState.update { it.copy(parentCategories = emptyList()) }
        loadCategories()
    }
}
