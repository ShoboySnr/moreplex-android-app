package com.moreplex.moreplexplus.presentation.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.moreplex.moreplexplus.presentation.player.components.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun MoviePlayerScreen(
    movieSlug: String,
    onBackClick: () -> Unit,
    viewModel: MoviePlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    
    // Lock to landscape orientation
    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    
    // Load movie data
    LaunchedEffect(movieSlug) {
        viewModel.loadMovie(movieSlug)
    }
    
    // ExoPlayer instance
    val exoPlayer = remember {
        ExoPlayer.Builder(context)
            .setTrackSelector(DefaultTrackSelector(context))
            .build()
    }
    
    // Handle back press
    BackHandler {
        exoPlayer.release()
        onBackClick()
    }
    
    // Lifecycle management
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    exoPlayer.pause()
                    viewModel.stopProgressTracking()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (uiState.isPlaying) {
                        exoPlayer.play()
                    }
                    viewModel.startProgressTracking()
                }
                Lifecycle.Event.ON_DESTROY -> {
                    exoPlayer.release()
                    viewModel.stopProgressTracking()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }
    
    // Setup player when movie is loaded
    LaunchedEffect(uiState.movie) {
        uiState.movie?.let { movie ->
            val mediaItem = MediaItem.Builder()
                .setUri(movie.videoUrl)
                .build()
            
            exoPlayer.apply {
                setMediaItem(mediaItem)
                prepare()
                
                // Seek to saved progress
                if (uiState.watchProgress > 0) {
                    seekTo(uiState.watchProgress * 1000) // Convert to milliseconds
                }
                
                playWhenReady = true
            }
            
            viewModel.startProgressTracking()
        }
    }
    
    // Player event listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_ENDED -> {
                        // Video ended - delete progress
                        uiState.movie?.let { movie ->
                            viewModel.deleteWatchProgress(movie.id)
                        }
                    }
                    Player.STATE_READY -> {
                        viewModel.updatePlaybackState(
                            duration = exoPlayer.duration / 1000 // Convert to seconds
                        )
                    }
                    else -> {}
                }
            }
            
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                viewModel.updatePlaybackState(isPlaying = isPlaying)
            }
        }
        
        exoPlayer.addListener(listener)
        
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }
    
    // Update current position periodically
    LaunchedEffect(exoPlayer) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            if (exoPlayer.isPlaying) {
                viewModel.updatePlaybackState(
                    currentPosition = exoPlayer.currentPosition / 1000 // Convert to seconds
                )
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when {
            uiState.isLoading -> {
                LoadingPlayer()
            }
            uiState.error != null -> {
                ErrorPlayer(
                    message = uiState.error!!,
                    onRetry = { viewModel.loadMovie(movieSlug) }
                )
            }
            uiState.movie != null -> {
                MoviePlayerContent(
                    exoPlayer = exoPlayer,
                    movie = uiState.movie!!,
                    uiState = uiState,
                    viewModel = viewModel,
                    onBackClick = {
                        exoPlayer.release()
                        onBackClick()
                    }
                )
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun MoviePlayerContent(
    exoPlayer: ExoPlayer,
    movie: com.moreplex.moreplexplus.domain.model.Movie,
    uiState: MoviePlayerUiState,
    viewModel: MoviePlayerViewModel,
    onBackClick: () -> Unit
) {
    var showControls by remember { mutableStateOf(true) }
    var controlsTimeoutJob by remember { mutableStateOf<Job?>(null) }
    
    // Auto-hide controls and title after 3 seconds when playing
    fun resetControlsTimeout() {
        controlsTimeoutJob?.cancel()
        showControls = true
        viewModel.setShowControls(true)
        
        controlsTimeoutJob = CoroutineScope(Dispatchers.Main).launch {
            delay(3000)
            if (uiState.isPlaying) {
                showControls = false
                viewModel.setShowControls(false)
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video Player View
        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    player = exoPlayer
                    useController = false // We'll use custom controls
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    
                    // Click to show/hide controls
                    setOnClickListener {
                        resetControlsTimeout()
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        
        // Watermark Overlay
        WatermarkOverlay(
            modifier = Modifier.fillMaxSize()
        )
        
        // Custom Player Controls
        if (showControls || !uiState.isPlaying) {
            PlayerControlsOverlay(
                exoPlayer = exoPlayer,
                movie = movie,
                uiState = uiState,
                viewModel = viewModel,
                onBackClick = onBackClick,
                onInteraction = { resetControlsTimeout() }
            )
        }
        
        // Center Play Button (when paused)
        if (!uiState.isPlaying) {
            CenterPlayButton(
                onClick = {
                    exoPlayer.play()
                    resetControlsTimeout()
                }
            )
        }
        
        // Movie Title Overlay (when paused or controls visible)
        if (!uiState.isPlaying || showControls) {
            MovieInfoOverlay(
                movie = movie,
                duration = uiState.duration,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }
    }
    
    // Initialize controls timeout
    LaunchedEffect(Unit) {
        resetControlsTimeout()
    }
}

@Composable
fun LoadingPlayer() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = Color(0xFFE50914),
            modifier = Modifier.size(48.dp)
        )
    }
}

@Composable
fun ErrorPlayer(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = message,
                color = Color.White
            )
            androidx.compose.material3.Button(
                onClick = onRetry,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE50914)
                )
            ) {
                Text("Retry")
            }
        }
    }
}
