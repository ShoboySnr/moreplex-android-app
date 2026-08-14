package com.moreplex.moreplexplus.presentation.categories

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moreplex.moreplexplus.core.i18n.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.presentation.components.MovieDetailBottomSheet
import com.moreplex.moreplexplus.presentation.home.components.CategoryGridSection
import com.moreplex.moreplexplus.presentation.home.components.MovieSectionSkeleton

@Composable
fun CategoriesScreen(
    onNavigateToCategory: (String, String) -> Unit = { _, _ -> },
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieDetailClick: (String) -> Unit = {},
    viewModel: CategoriesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    var showBottomSheet by remember { mutableStateOf(false) }

    com.moreplex.moreplexplus.presentation.components.PullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        onRefresh = { viewModel.refresh() }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(rememberScrollState())
    ) {
        when {
            uiState.isLoading && uiState.parentCategories.isEmpty() -> {
                // Initial loading state
                repeat(3) {
                    MovieSectionSkeleton()
                }
            }
            uiState.error != null && uiState.parentCategories.isEmpty() -> {
                // Error state
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = uiState.error?.let { tr(it) } ?: tr("an_error_occurred"),
                        color = Color.Red,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.retry() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE50914),
                            contentColor = Color.White
                        )
                    ) {
                        Text(tr("retry"), color = androidx.compose.ui.graphics.Color.White)
                    }
                }
            }
            else -> {
                // Display all parent categories with their subcategories
                uiState.parentCategories.forEach { parentCategory ->
                    // Parent category header
                    Text(
                        text = parentCategory.name,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    
                    // Display subcategories under this parent
                    parentCategory.subcategories.forEach { category ->
                        if (category.movies.isNotEmpty()) {
                            CategoryGridSection(
                                title = category.name,
                                movies = category.movies,
                                onMovieClick = { movie ->
                                    selectedMovie = movie
                                    showBottomSheet = true
                                },
                                onSeeMoreClick = {
                                    onNavigateToCategory(category.slug, category.name)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    
                    // Add spacing between parent categories
                    Spacer(modifier = Modifier.height(4.dp))
                }
                
                // Show loading indicator if still loading more
                if (uiState.isLoading) {
                    MovieSectionSkeleton()
                }
                
                // Add bottom padding for navigation bar
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
    }

    // Movie Detail Bottom Sheet
    if (showBottomSheet && selectedMovie != null) {
        MovieDetailBottomSheet(
            movie = selectedMovie!!,
            onDismiss = {
                showBottomSheet = false
                selectedMovie = null
            },
            onWatchClick = {
                showBottomSheet = false
                onNavigateToPlayer(selectedMovie!!.slug)
            },
            onMoreDetailsClick = {
                showBottomSheet = false
                onMovieDetailClick(selectedMovie!!.slug)
            }
        )
    }
}
