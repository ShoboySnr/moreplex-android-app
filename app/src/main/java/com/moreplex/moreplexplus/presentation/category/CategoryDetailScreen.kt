package com.moreplex.moreplexplus.presentation.category

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.components.MovieDetailBottomSheet
import com.moreplex.moreplexplus.presentation.home.components.MovieCard
import com.moreplex.moreplexplus.presentation.home.components.MovieCardSkeleton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    categorySlug: String,
    categoryName: String,
    onBackClick: () -> Unit,
    onNavigateToPlayer: (String) -> Unit = {},
    viewModel: CategoryDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    var showBottomSheet by remember { mutableStateOf(false) }

    LaunchedEffect(categorySlug) {
        viewModel.init(categorySlug, categoryName)
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val count = uiState.movies.size
            count > 0 && lastVisible >= count - 4
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMoreMovies()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = categoryName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = tr("back"),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Black
                ),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        com.moreplex.moreplexplus.presentation.components.PullToRefreshBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color.Black),
            onRefresh = { viewModel.refresh() }
        ) {
        
        when {
            uiState.isLoading -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(8) { // Show 8 skeleton placeholders
                        MovieCardSkeleton(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
                uiState.error != null && uiState.movies.isEmpty() -> {
                    com.moreplex.moreplexplus.presentation.components.RefreshableEmptyState {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = uiState.error ?: tr("an_error_occurred"),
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
                }
                uiState.movies.isEmpty() -> {
                    com.moreplex.moreplexplus.presentation.components.RefreshableEmptyState {
                        Text(
                            text = tr("movies_not_found"),
                            color = Color.White,
                            fontSize = 16.sp
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        state = gridState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.movies, key = { it.id }) { movie ->
                            MovieCard(
                                movie = movie,
                                onClick = {
                                    selectedMovie = movie
                                    showBottomSheet = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (uiState.isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ThreeDotsLoader(
                                        dotSize = 10.dp,
                                        dotColor = Color(0xFFE50914)
                                    )
                                }
                            }
                        }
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
            }
        )
    }
}
