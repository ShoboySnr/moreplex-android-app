package com.moreplex.moreplexplus.presentation.search

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.presentation.components.MovieDetailBottomSheet
import com.moreplex.moreplexplus.presentation.home.components.MovieCard
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.home.components.MovieCardSkeleton

/** Built-in, searchable service modules (no backend catalog — these are app-level shortcuts). */
enum class ServiceTarget { AIRTIME, DATA }

data class ServiceShortcut(
    val titleKey: String,
    val subtitleKey: String,
    val icon: ImageVector,
    val color: Color,
    val target: ServiceTarget,
    val keywords: List<String>
) {
    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return false
        return keywords.any { it.contains(q) || q.contains(it) }
    }
}

private val SERVICE_SHORTCUTS = listOf(
    ServiceShortcut(
        titleKey = "airtime",
        subtitleKey = "buy_airtime_short",
        icon = Icons.Default.Phone,
        color = Color(0xFF4CAF50),
        target = ServiceTarget.AIRTIME,
        keywords = listOf("airtime", "recharge", "top up", "topup", "credit", "mtn", "airtel", "glo")
    ),
    ServiceShortcut(
        titleKey = "data",
        subtitleKey = "buy_data_bundles",
        icon = Icons.Default.SignalCellularAlt,
        color = Color(0xFF2196F3),
        target = ServiceTarget.DATA,
        keywords = listOf("data", "internet", "bundle", "gb", "mb", "mtn", "airtel", "glo")
    )
)

@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieDetailClick: (String) -> Unit = {},
    onNavigateToAirtime: () -> Unit = {},
    onNavigateToData: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val keyboardController = LocalSoftwareKeyboardController.current
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    var showBottomSheet by remember { mutableStateOf(false) }

    val onServiceClick: (ServiceTarget) -> Unit = { target ->
        when (target) {
            ServiceTarget.AIRTIME -> onNavigateToAirtime()
            ServiceTarget.DATA -> onNavigateToData()
        }
    }

    // Service shortcuts matching the current query (shown in Search Results).
    val matchingServices = remember(uiState.searchQuery) {
        SERVICE_SHORTCUTS.filter { it.matches(uiState.searchQuery) }
    }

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
                    text = tr("search_movies"),
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = tr("search"),
                    tint = Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.clearSearch() }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = tr("clear"),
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
        com.moreplex.moreplexplus.presentation.components.PullToRefreshBox(
            modifier = Modifier.fillMaxSize(),
            onRefresh = { viewModel.refresh() }
        ) {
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
                    text = tr("search_results"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            // Matching service shortcuts (Airtime / Data networks) appear alongside results.
            items(matchingServices, key = { it.titleKey }, span = { GridItemSpan(1) }) { service ->
                ServiceShortcutCard(
                    shortcut = service,
                    onClick = { onServiceClick(service.target) },
                    modifier = Modifier.fillMaxWidth()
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
                            text = tr("enter_your_search"),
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
                                Text(tr("retry"), color = androidx.compose.ui.graphics.Color.White)
                            }
                        }
                    }
                }
                // Only show "no results" when neither movies nor services matched.
                uiState.searchResults.isEmpty() && uiState.hasSearched && matchingServices.isEmpty() -> {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "${tr("no_movies_found")} \"${uiState.searchQuery}\"",
                            color = Color.Gray,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                else -> {
                    items(uiState.searchResults, key = { it.id }, span = { GridItemSpan(1) }) { movie ->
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
                    text = tr("recommended"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            // Airtime & Data shortcuts always appear in Recommended, alongside movies.
            items(SERVICE_SHORTCUTS, key = { it.titleKey }, span = { GridItemSpan(1) }) { service ->
                ServiceShortcutCard(
                    shortcut = service,
                    onClick = { onServiceClick(service.target) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            when {
                uiState.isLoadingRecommended -> {
                    items(6, span = { GridItemSpan(1) }) {
                        MovieCardSkeleton(modifier = Modifier.fillMaxWidth())
                    }
                }
                uiState.recommendedMovies.isEmpty() -> {
                    // Services still show above; no extra empty message needed.
                }
                else -> {
                    items(uiState.recommendedMovies, key = { it.id }, span = { GridItemSpan(1) }) { movie ->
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

/** A service shortcut rendered with the same footprint as a movie poster card. */
@Composable
private fun ServiceShortcutCard(
    shortcut: ServiceShortcut,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(12.dp))
            .background(shortcut.color.copy(alpha = 0.18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(shortcut.color),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = shortcut.icon,
                    contentDescription = tr(shortcut.titleKey),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tr(shortcut.titleKey),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = tr(shortcut.subtitleKey),
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}
