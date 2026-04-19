package com.moreplex.moreplexplus.presentation.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.presentation.components.MovieDetailBottomSheet
import com.moreplex.moreplexplus.presentation.home.components.MovieCard
import com.moreplex.moreplexplus.presentation.home.components.MovieCardSkeleton

@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieDetailClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    var showBottomSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Search Bar
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = { viewModel.onSearchQueryChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            placeholder = {
                Text(
                    text = "Search movies...",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.clearSearch() }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear",
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF384357),
                unfocusedBorderColor = Color(0xFF1F2C42),
                cursorColor = Color.White,
                focusedContainerColor = Color(0xFF384357),
                unfocusedContainerColor = Color(0xFF384357)
            ),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboardController?.hide()
                }
            )
        )

        // Scrollable content with both search results and recommended
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Search Results Section
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "Search Results",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            
            when {
                uiState.isSearching -> {
                    items(6, span = { GridItemSpan(1) }) {
                        MovieCardSkeleton(modifier = Modifier.fillMaxWidth())
                    }
                }
                !uiState.hasSearched && uiState.searchQuery.isEmpty() -> {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "Enter your search query above",
                            color = Color.Gray,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                uiState.error != null -> {
                    item(span = { GridItemSpan(2) }) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        ) {
                            Text(
                                text = uiState.error ?: "An error occurred",
                                color = Color.Red,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.onSearchQueryChange(uiState.searchQuery) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE50914)
                                )
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
                uiState.searchResults.isEmpty() && uiState.hasSearched -> {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "No movies found for \"${uiState.searchQuery}\"",
                            color = Color.Gray,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                else -> {
                    items(uiState.searchResults, span = { GridItemSpan(1) }) { movie ->
                        MovieCard(
                            movie = movie,
                            onClick = {
                                selectedMovie = movie
                                showBottomSheet = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            
            // Recommended Section - Always visible
            item(span = { GridItemSpan(2) }) {
                Spacer(modifier = Modifier.height(24.dp))
            }
            
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "Recommended",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            
            when {
                uiState.isLoadingRecommended -> {
                    items(6, span = { GridItemSpan(1) }) {
                        MovieCardSkeleton(modifier = Modifier.fillMaxWidth())
                    }
                }
                uiState.recommendedMovies.isEmpty() -> {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "No recommended movies available",
                            color = Color.Gray,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                else -> {
                    items(uiState.recommendedMovies, span = { GridItemSpan(1) }) { movie ->
                        MovieCard(
                            movie = movie,
                            onClick = {
                                selectedMovie = movie
                                showBottomSheet = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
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
