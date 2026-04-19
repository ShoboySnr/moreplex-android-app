package com.moreplex.moreplexplus.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Category
import com.moreplex.moreplexplus.domain.usecase.movie.GetCategoryMoviesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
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

    private fun loadCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            val loadedParentCategories = mutableListOf<ParentCategory>()

            categoryStructure.forEach { (parentName, subcategorySlugs) ->
                val subcategories = mutableListOf<Category>()
                
                // Load each subcategory sequentially
                subcategorySlugs.forEachIndexed { index, slug ->
                    try {
                        // Use .first() to get the final result and wait for it
                        getCategoryMoviesUseCase(slug, page = 1).collect { result ->
                            when (result) {
                                is Resource.Success -> {
                                    val movies = result.data ?: emptyList()
                                    if (movies.isNotEmpty()) {
                                        val categoryName = slug.split("-")
                                            .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
                                        
                                        val category = Category(
                                            id = index,
                                            slug = slug,
                                            name = categoryName,
                                            movies = movies
                                        )
                                        subcategories.add(category)
                                        
                                        // Update UI immediately after each subcategory loads
                                        val currentParent = ParentCategory(
                                            name = parentName,
                                            subcategories = subcategories.toList()
                                        )
                                        
                                        // Find and update existing parent or add new one
                                        val existingIndex = loadedParentCategories.indexOfFirst { it.name == parentName }
                                        if (existingIndex >= 0) {
                                            loadedParentCategories[existingIndex] = currentParent
                                        } else {
                                            loadedParentCategories.add(currentParent)
                                        }
                                        
                                        // Update UI progressively after each subcategory
                                        _uiState.update { it.copy(parentCategories = loadedParentCategories.toList()) }
                                    }
                                }
                                is Resource.Error -> {
                                    android.util.Log.e("CategoriesVM", "Error loading $slug: ${result.message}")
                                }
                                is Resource.Loading -> {}
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("CategoriesVM", "Exception loading $slug: ${e.message}")
                    }
                }
            }
            
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun retry() {
        _uiState.update { it.copy(parentCategories = emptyList()) }
        loadCategories()
    }
}
