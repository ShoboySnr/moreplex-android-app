package com.moreplex.moreplexplus.presentation.main.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.moreplex.moreplexplus.domain.model.AdBanner
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.components.MovieDetailBottomSheet
import com.moreplex.moreplexplus.presentation.home.HomeViewModel
import com.moreplex.moreplexplus.presentation.home.components.CategoryGridSection
import com.moreplex.moreplexplus.presentation.home.components.ContinueWatchingSection
import com.moreplex.moreplexplus.presentation.home.components.MostWatchedSection
import com.moreplex.moreplexplus.presentation.home.components.MovieSection
import com.moreplex.moreplexplus.presentation.home.components.MovieSectionSkeleton
import com.moreplex.moreplexplus.presentation.home.components.MovieSlider
import com.moreplex.moreplexplus.presentation.home.components.MovieSliderSkeleton

@Composable
fun HomeTab(
    onLogout: () -> Unit,
    onNavigateToBrowseProfiles: () -> Unit = {},
    onNavigateToCategory: (String, String) -> Unit = { _, _ -> },
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieDetailClick: (String) -> Unit = {},
    onBackToDashboard: (() -> Unit)? = null,
    onNavigateToAllMovies: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    var showBottomSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.checkProfileSelected { hasProfile ->
            if (!hasProfile) {
                onNavigateToBrowseProfiles()
            }
        }
    }

    LaunchedEffect(uiState.listActionMessage) {
        uiState.listActionMessage?.let { msg ->
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.clearListActionMessage()
        }
    }

    // Lazy load sections based on scroll position
    LaunchedEffect(scrollState.value) {
        // Load Coming Soon when user scrolls past hero section (~800px)
        if (scrollState.value > 800 && !uiState.isLoadingComingSoon && uiState.comingSoonMovies.isEmpty()) {
            viewModel.loadComingSoonSection()
        }
        // Load Most Watched when user scrolls further (~1500px)
        if (scrollState.value > 1500 && !uiState.isLoadingMostWatched && uiState.mostWatchedMovies.isEmpty()) {
            viewModel.loadMostWatchedSection()
        }
        // Load Categories when user scrolls even further (~2500px)
        if (scrollState.value > 2500 && !uiState.isLoadingCategories && uiState.categories.isEmpty()) {
            viewModel.loadCategoriesSection()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Title + back-arrow header (matches the Buy Airtime/Data screens).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackToDashboard != null) {
                androidx.compose.material3.IconButton(
                    onClick = { onBackToDashboard() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = tr("back"), tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(tr("movies"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.weight(1f))
            androidx.compose.material3.TextButton(onClick = onNavigateToAllMovies) {
                Text(tr("all_movies"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE50914))
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(scrollState)
    ) {
        // Movie Slider (Hero Banner) - Always show loading or content
        if (uiState.isLoadingFeatured) {
            MovieSliderSkeleton()
        } else if (uiState.featuredMovies.isNotEmpty()) {
            MovieSlider(
                movies = uiState.featuredMovies,
                continueWatchingMovies = uiState.continueWatching.map { it.movie.slug },
                likedMovies = uiState.likedMovies,
                likeCounts = uiState.likeCounts,
                modifier = Modifier.fillMaxWidth(),
                onMovieClick = { movie ->
                    selectedMovie = movie
                    showBottomSheet = true
                },
                onWatchClick = { movie ->
                    onNavigateToPlayer(movie.slug)
                },
                onMoreDetailsClick = { movie ->
                    onMovieDetailClick(movie.slug)
                },
                onAddToListClick = { movie ->
                    viewModel.addToMyList(movie)
                },
                onLikeClick = { movie, _ ->
                    viewModel.toggleLike(movie)
                }
            )
        }
        
        // Promotional Ad Banner (matches frontend placement after hero slider)
        if (uiState.adBanners.isNotEmpty()) {
            AdBannerSection(
                banner = uiState.adBanners.first(),
                onBannerClick = { targetUrl ->
                    val slug = extractMovieSlug(targetUrl)
                    if (slug != null) onMovieDetailClick(slug)
                }
            )
        }

        // Coming Soon Section - Show skeleton, loading, or content
        when {
            uiState.isLoadingComingSoon -> {
                MovieSectionSkeleton(title = tr("coming_soon"))
            }
            uiState.comingSoonMovies.isNotEmpty() -> {
                MovieSection(
                    title = tr("coming_soon"),
                    movies = uiState.comingSoonMovies,
                    onMovieClick = { movie ->
                        selectedMovie = movie
                        showBottomSheet = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    showComingSoonBadge = false
                )
            }
            // Loaded but empty → show nothing (no endless skeleton).
        }
        
        // Continue Watching Section - Always show if loading or has data
        if (uiState.isLoadingContinueWatching) {
            MovieSectionSkeleton(title = tr("continue_watching"))
        } else if (uiState.continueWatching.isNotEmpty()) {
            ContinueWatchingSection(
                continueWatching = uiState.continueWatching,
                onMovieClick = { continueWatching ->
                    selectedMovie = continueWatching.movie
                    showBottomSheet = true
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        
        // Most Watched Section - Show skeleton, loading, or content
        when {
            uiState.isLoadingMostWatched -> {
                MovieSectionSkeleton(title = tr("most_watched_movies"))
            }
            uiState.mostWatchedMovies.isNotEmpty() -> {
                MostWatchedSection(
                    movies = uiState.mostWatchedMovies,
                    onMovieClick = { movie ->
                        selectedMovie = movie
                        showBottomSheet = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            else -> {
                // Show placeholder skeleton to indicate content will load
                MovieSectionSkeleton(title = tr("most_watched_movies"))
            }
        }
        
        // Recent Movies Section - Always show if loading or has data
        if (uiState.isLoadingRecent) {
            MovieSectionSkeleton(title = tr("recent_movies"))
        } else if (uiState.recentMovies.isNotEmpty()) {
            MovieSection(
                title = tr("recent_movies"),
                movies = uiState.recentMovies,
                onMovieClick = { movie ->
                    selectedMovie = movie
                    showBottomSheet = true
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        
        // Categories Sections - Show skeleton, loading, or content
        when {
            uiState.isLoadingCategories -> {
                repeat(3) {
                    MovieSectionSkeleton()
                }
            }
            uiState.categories.isNotEmpty() -> {
                uiState.categories.forEach { category ->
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
                            showSeeMore = category.hasMore,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            else -> {
                // Show placeholder skeletons to indicate content will load
                repeat(3) {
                    MovieSectionSkeleton()
                }
            }
        }
        
        if (uiState.error != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = uiState.error ?: "An error occurred",
                    color = Color.Red,
                    fontSize = 14.sp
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
        
        Spacer(modifier = Modifier.height(100.dp))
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

@Composable
fun SearchTab(
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieDetailClick: (String) -> Unit = {},
    onNavigateToAirtime: () -> Unit = {},
    onNavigateToData: () -> Unit = {}
) {
    com.moreplex.moreplexplus.presentation.search.SearchScreen(
        onNavigateToPlayer = onNavigateToPlayer,
        onMovieDetailClick = onMovieDetailClick,
        onNavigateToAirtime = onNavigateToAirtime,
        onNavigateToData = onNavigateToData
    )
}

@Composable
fun CategoriesTab(
    onNavigateToCategory: (String, String) -> Unit = { _, _ -> },
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieDetailClick: (String) -> Unit = {}
) {
    com.moreplex.moreplexplus.presentation.categories.CategoriesScreen(
        onNavigateToCategory = onNavigateToCategory,
        onNavigateToPlayer = onNavigateToPlayer,
        onMovieDetailClick = onMovieDetailClick
    )
}

@Composable
fun LiveTVTab(
    onChannelClick: (com.moreplex.moreplexplus.domain.model.LiveChannel) -> Unit = {},
    onBack: () -> Unit = {}
) {
    com.moreplex.moreplexplus.presentation.livetv.LiveTVScreen(
        onChannelClick = onChannelClick,
        onBackClick = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreTab(
    onLogout: () -> Unit,
    onDismiss: () -> Unit = {},
    onNavigateToMenuItem: (String) -> Unit = {},
    viewModel: com.moreplex.moreplexplus.presentation.main.MainViewModel = hiltViewModel()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val userName by viewModel.userName.collectAsState()
    var showBottomSheet by remember { mutableStateOf(true) }
    
    // Auto-show bottom sheet when tab is selected
    LaunchedEffect(Unit) {
        showBottomSheet = true
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (showBottomSheet) {
            com.moreplex.moreplexplus.presentation.more.MoreMenuBottomSheet(
                currentProfileName = userName ?: "User",
                profileImageUrl = null,
                sheetState = sheetState,
                onMenuItemClick = { route ->
                    scope.launch {
                        showBottomSheet = false
                        sheetState.hide()
                        if (route == "logout") {
                            onLogout()
                        } else {
                            onNavigateToMenuItem(route)
                        }
                    }
                },
                onDismiss = {
                    showBottomSheet = false
                    onDismiss()  // Navigate back to Home
                }
            )
        }
    }
}

@Composable
private fun AdBannerSection(
    banner: AdBanner,
    onBannerClick: (String) -> Unit
) {
    if (banner.imageUrl.isNullOrBlank()) return
    AsyncImage(
        model = banner.imageUrl,
        contentDescription = banner.title ?: "Promotion",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable {
                if (!banner.targetUrl.isNullOrBlank()) onBannerClick(banner.targetUrl)
            }
    )
}

// Extract a movie slug from a banner target URL like "/movies/{slug}" or "/watch/{slug}"
private fun extractMovieSlug(targetUrl: String): String? {
    val patterns = listOf("/movies/", "/watch/")
    for (p in patterns) {
        val idx = targetUrl.indexOf(p)
        if (idx >= 0) {
            return targetUrl.substring(idx + p.length)
                .substringBefore('?')
                .substringBefore('/')
                .takeIf { it.isNotBlank() }
        }
    }
    return null
}
