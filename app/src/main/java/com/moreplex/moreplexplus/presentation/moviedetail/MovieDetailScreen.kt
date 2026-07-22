package com.moreplex.moreplexplus.presentation.moviedetail

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.moreplex.moreplexplus.domain.model.DownloadStatus
import com.moreplex.moreplexplus.domain.model.Episode
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.model.MovieDownload
import com.moreplex.moreplexplus.domain.model.Season
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.components.AppHeader
import com.moreplex.moreplexplus.presentation.home.components.MovieCard

@Composable
fun MovieDetailScreen(
    movieSlug: String,
    onBackClick: () -> Unit,
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieClick: (Movie) -> Unit = {},
    onNavigateToBrowseProfiles: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    navController: NavController = rememberNavController(),
    viewModel: MovieDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    LaunchedEffect(movieSlug) {
        viewModel.loadMovieDetails(movieSlug)
    }
    
    Scaffold(
        topBar = {
            AppHeader(
                onProfileClick = onNavigateToBrowseProfiles,
                onNotificationClick = onNavigateToNotifications,
                onLogoClick = onBackClick
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    ThreeDotsLoader(
                        dotSize = 12.dp,
                        dotColor = Color(0xFFE50914)
                    )
                }
            } else if (uiState.movie != null) {
                MovieDetailContent(
                    movie = uiState.movie!!,
                    relatedMovies = uiState.relatedMovies,
                    genreMovies = uiState.genreMovies,
                    seasons = uiState.seasons,
                    selectedSeasonIndex = uiState.selectedSeasonIndex,
                    episodes = uiState.episodes,
                    isLoadingSeasons = uiState.isLoadingSeasons,
                    isLoadingEpisodes = uiState.isLoadingEpisodes,
                    isInMyList = uiState.isInMyList,
                    isTogglingList = uiState.isTogglingList,
                    isLiked = uiState.isLiked,
                    likesCount = uiState.likesCount,
                    isTogglingLike = uiState.isTogglingLike,
                    onSeasonSelected = { index -> viewModel.selectSeason(index) },
                    onBackClick = onBackClick,
                    onNavigateToPlayer = onNavigateToPlayer,
                    onNavigateToEpisode = { episode ->
                        viewModel.cacheEpisode(episode)
                        onNavigateToPlayer("episode_${episode.id}")
                    },
                    onMovieClick = onMovieClick,
                    onToggleMyList = { viewModel.toggleMyList() },
                    onToggleLike = { viewModel.toggleLike() }
                )
            } else if (uiState.error != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = uiState.error ?: tr("failed_load_movie"),
                    color = Color.White,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onBackClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE50914)
                    )
                ) {
                    Text(tr("go_back"))
                }
            }
        }
    }
    }
}

@Composable
private fun MovieDetailContent(
    movie: Movie,
    relatedMovies: List<Movie>,
    genreMovies: List<Movie>,
    seasons: List<Season>,
    selectedSeasonIndex: Int,
    episodes: List<Episode>,
    isLoadingSeasons: Boolean,
    isLoadingEpisodes: Boolean,
    isInMyList: Boolean,
    isTogglingList: Boolean,
    isLiked: Boolean,
    likesCount: Int,
    isTogglingLike: Boolean,
    onSeasonSelected: (Int) -> Unit,
    onBackClick: () -> Unit,
    onNavigateToPlayer: (String) -> Unit,
    onNavigateToEpisode: (Episode) -> Unit,
    onMovieClick: (Movie) -> Unit,
    onToggleMyList: () -> Unit,
    onToggleLike: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            TrailerPlayer(
                trailerUrl = movie.trailerUrl,
                posterUrl = movie.featuredImagePath ?: movie.bannerFullPath
            )
            
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 2.dp)
                    .align(Alignment.TopStart)
                    .background(
                        color = Color.Black.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = tr("back"),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black)
        ) {
            item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .padding(16.dp)
            ) {
                // Title with Like Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = movie.title,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    
                    if (movie.canLike) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (!isTogglingLike) onToggleLike() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                if (isTogglingLike) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFFE50914)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = if (isLiked) "Unlike" else "Like",
                                        tint = if (isLiked) Color(0xFFE50914) else Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            if (likesCount > 0) {
                                Text(
                                    text = if (likesCount > 100) "100+" else likesCount.toString(),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Year, Duration, Rating
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (movie.releaseDate != null) {
                        Text(
                            text = movie.releaseDate.take(4),
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    if (movie.duration != null) {
                        Text(
                            text = "•",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Text(
                            text = movie.duration,
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    if (movie.rating != null) {
                        Text(
                            text = "•",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Text(
                            text = movie.rating,
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!movie.isComingSoon) {
                            Button(
                                onClick = { onNavigateToPlayer(movie.slug) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = tr("watch"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                            }
                        } else {
                            Button(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier.weight(1f).height(44.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF6B7280),
                                    disabledContainerColor = Color(0xFF6B7280)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = tr("coming_soon"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                            }
                        }
                        // Add-to-List: compact icon-only "+" toggle (✓ when already in list).
                        OutlinedButton(
                            onClick = { if (!isTogglingList) onToggleMyList() },
                            modifier = Modifier.height(44.dp).width(52.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isInMyList) Color(0xFFE50914).copy(alpha = 0.15f) else Color.Transparent,
                                contentColor = if (isInMyList) Color(0xFFE50914) else Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(0.dp),
                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                width = 2.dp,
                                brush = androidx.compose.ui.graphics.SolidColor(
                                    if (isInMyList) Color(0xFFE50914) else Color.White
                                )
                            )
                        ) {
                            if (isTogglingList) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = if (isInMyList) Color(0xFFE50914) else Color.White)
                            } else {
                                Icon(imageVector = if (isInMyList) Icons.Default.Check else Icons.Default.Add, contentDescription = if (isInMyList) tr("remove_from_list") else tr("add_to_list"), modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (movie.genre != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("genre") + ":",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = movie.genre,
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                if (movie.language != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("available_audios") + ":",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = movie.language,
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                if (movie.subtitle != null) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("available_subtitles") + ":",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = movie.subtitle,
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                if (movie.description != null) {
                    Text(
                        text = tr("Overview"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = movie.description,
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
                
                Spacer(modifier = Modifier.height(32.dp))
            }
            }

            // Episodes (series only) — season header + one lazy item per episode
            if (movie.type == "series") {
                item(key = "episodes_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = tr("episodes"),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        if (isLoadingSeasons) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ThreeDotsLoader(dotSize = 8.dp, dotColor = Color(0xFFE50914))
                            }
                        } else if (seasons.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(seasons) { index, season ->
                                    val isSelected = index == selectedSeasonIndex
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (isSelected) Color(0xFFE50914) else Color(0xFF1E1E1E),
                                        modifier = Modifier.clickable { onSeasonSelected(index) }
                                    ) {
                                        Text(
                                            text = season.displayTitle,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

                when {
                    isLoadingEpisodes -> {
                        item(key = "episodes_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ThreeDotsLoader(dotSize = 10.dp, dotColor = Color(0xFFE50914))
                            }
                        }
                    }
                    episodes.isEmpty() && !isLoadingSeasons -> {
                        item(key = "episodes_empty") {
                            Text(
                                text = tr("no_episodes"),
                                fontSize = 14.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                        }
                    }
                    else -> {
                        items(episodes, key = { it.id }) { episode ->
                            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                EpisodeItem(
                                    episode = episode,
                                    onClick = { onNavigateToEpisode(episode) }
                                )
                            }
                        }
                    }
                }

                item(key = "episodes_spacer") { Spacer(modifier = Modifier.height(32.dp)) }
            }

            if (relatedMovies.isNotEmpty()) {
                item(key = "related") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        MovieSection(
                            title = tr("more_on") + " ${movie.title}",
                            movies = relatedMovies,
                            onMovieClick = onMovieClick
                        )
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }

            if (genreMovies.isNotEmpty()) {
                item(key = "genre_movies") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        MovieSection(
                            title = tr("you_may_also_like"),
                            movies = genreMovies,
                            onMovieClick = onMovieClick
                        )
                    }
                }
            }

            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(100.dp)) }
        }
    }
}

@Composable
private fun TrailerPlayer(
    trailerUrl: String?,
    posterUrl: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPoster by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(false) }
    
    // Only build a player when there's actually a trailer to play.
    val exoPlayer = remember(trailerUrl) {
        trailerUrl?.let { url ->
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(url))
                prepare()
                playWhenReady = false
                repeatMode = Player.REPEAT_MODE_OFF
                volume = 1f
            }
        }
    }

    // Auto-play after 1 second
    LaunchedEffect(exoPlayer) {
        if (exoPlayer != null) {
            kotlinx.coroutines.delay(1000)
            showPoster = false
            exoPlayer.playWhenReady = true
            isPlaying = true
        }
    }

    // Auto-hide controls after 3 seconds
    LaunchedEffect(showControls) {
        if (showControls) {
            kotlinx.coroutines.delay(3000)
            showControls = false
        }
    }

    // Pause the trailer when the app goes to the background (avoids audio playing while away).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer?.pause()
                isPlaying = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer?.release()
        }
    }

    // Play the trailer twice, then stop. isPlaying mirrors the real player state, so once it
    // finishes the center play button reappears for the user to replay.
    var timesEnded by remember(exoPlayer) { mutableStateOf(0) }
    DisposableEffect(exoPlayer) {
        val player = exoPlayer ?: return@DisposableEffect onDispose { }
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    timesEnded++
                    if (timesEnded < 2) {
                        player.seekTo(0)
                        player.play()
                    }
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable {
                showControls = !showControls
            }
    ) {
        if (trailerUrl != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        
        if (showPoster && posterUrl != null) {
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        
        // Center play/pause button: visible on tap while playing, and always shown once the
        // trailer is paused or has finished (so the user can replay it).
        if ((showControls || !isPlaying) && !showPoster) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f))
            ) {
                // Play/Pause Button (Center)
                IconButton(
                    onClick = {
                        val player = exoPlayer ?: return@IconButton
                        if (player.isPlaying) {
                            player.pause()
                        } else {
                            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                            player.play()
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .background(Color.White.copy(alpha = 0.9f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        // Mute/Unmute Button — always visible while the trailer is playing so users
        // can unmute the autoplaying (muted) trailer without having to tap first.
        if (!showPoster) {
            IconButton(
                onClick = {
                    isMuted = !isMuted
                    exoPlayer?.volume = if (isMuted) 0f else 1f
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(40.dp)
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun TopCastSection(crew: List<Any>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = tr("top_cast"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(crew.take(10)) { castMember ->
                CastMemberCard()
            }
        }
    }
}

@Composable
private fun CastMemberCard() {
    Column(
        modifier = Modifier.width(100.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(100.dp),
            shape = CircleShape,
            color = Color(0xFF1E1E1E)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.padding(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = tr("cast_member"),
            fontSize = 12.sp,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun EpisodeItem(
    episode: Episode,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Thumbnail
        Box(
            modifier = Modifier
                .width(120.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1E1E1E)),
            contentAlignment = Alignment.Center
        ) {
            if (episode.featuredImagePath != null) {
                AsyncImage(
                    model = episode.featuredImagePath,
                    contentDescription = episode.displayTitle,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            // Play icon overlay
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = tr("play"),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "E${episode.number} • ${episode.displayTitle}",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (episode.duration != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = episode.duration,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            if (episode.description != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = episode.description,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }
        }
    }
    HorizontalDivider(color = Color(0xFF1A1A1A), thickness = 1.dp)
}

@Composable
private fun MovieSection(
    title: String,
    movies: List<Movie>,
    onMovieClick: (Movie) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(movies, key = { it.id }) { movie ->
                MovieCard(
                    movie = movie,
                    onClick = { onMovieClick(movie) },
                    modifier = Modifier.width(160.dp)
                )
            }
        }
    }
}
