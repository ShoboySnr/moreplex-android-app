package com.moreplex.moreplexplus.presentation.player

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moreplex.moreplexplus.core.i18n.tr

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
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
    episodeId: Int? = null,
    onBackClick: () -> Unit,
    onNavigateToMovie: (String) -> Unit = {},
    viewModel: MoviePlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Lock to landscape, keep the screen on, and enter immersive full-screen (hide system bars)
    DisposableEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val window = activity?.window
        if (window != null) {
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
            controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, true)
                androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
                    .show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Load movie or episode data
    LaunchedEffect(movieSlug, episodeId) {
        if (episodeId != null) {
            viewModel.loadEpisode(episodeId)
        } else {
            viewModel.loadMovie(movieSlug)
        }
    }
    
    // ExoPlayer instance (retain the track selector so we can toggle subtitle tracks)
    val trackSelector = remember { DefaultTrackSelector(context) }
    val exoPlayer = remember {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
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
    
    // Setup player when video URL becomes available (movie or episode)
    val videoUrl = uiState.videoUrl
    LaunchedEffect(videoUrl) {
        if (!videoUrl.isNullOrBlank()) {
            // Side-load subtitle files from the movie/episode (matches the frontend, which
            // adds them as remote text tracks from movie.subtitles[]).
            val subs = (uiState.movie?.subtitles ?: uiState.episode?.subtitles).orEmpty()
            val subtitleConfigs = subs.mapNotNull { sub ->
                if (sub.subtitlePath.isBlank()) null
                else MediaItem.SubtitleConfiguration.Builder(android.net.Uri.parse(sub.subtitlePath))
                    .setMimeType(
                        if (sub.subtitlePath.endsWith(".vtt", ignoreCase = true))
                            androidx.media3.common.MimeTypes.TEXT_VTT
                        else androidx.media3.common.MimeTypes.APPLICATION_SUBRIP
                    )
                    .setLanguage(sub.languageCode)
                    .setLabel(sub.language)
                    .build()
            }
            val mediaItem = MediaItem.Builder()
                .setUri(videoUrl)
                .setSubtitleConfigurations(subtitleConfigs)
                .build()
            exoPlayer.apply {
                setMediaItem(mediaItem)
                prepare()
                // Auto-play when video is ready
                playWhenReady = true
                play()
            }
            viewModel.startProgressTracking()
        }
    }

    // Resume from the saved position. The watch progress is fetched asynchronously and can
    // arrive AFTER the player is set up, so seek in its own effect (guarded to run once) rather
    // than inline — otherwise the seek used watchProgress == 0 and playback started from the top.
    var hasResumed by remember(videoUrl) { mutableStateOf(false) }
    LaunchedEffect(videoUrl, uiState.watchProgress) {
        if (!hasResumed && !videoUrl.isNullOrBlank() && uiState.watchProgress > 0) {
            exoPlayer.seekTo(uiState.watchProgress * 1000)
            hasResumed = true
        }
    }

    // Apply subtitle selection: "Off" disables text tracks; otherwise pick the chosen language.
    LaunchedEffect(uiState.selectedSubtitle, videoUrl) {
        val selection = uiState.selectedSubtitle
        val params = trackSelector.buildUponParameters()
        if (selection == "Off") {
            params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            val code = (uiState.movie?.subtitles ?: uiState.episode?.subtitles).orEmpty()
                .firstOrNull { it.language == selection }?.languageCode
            params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            if (!code.isNullOrBlank()) params.setPreferredTextLanguage(code)
        }
        trackSelector.setParameters(params)
    }

    // Apply audio selection by overriding the chosen in-manifest audio track (matches the
    // frontend, which enables the selected audioTrack). "Default" clears the override.
    LaunchedEffect(uiState.selectedAudio, uiState.duration) {
        val selection = uiState.selectedAudio
        val params = trackSelector.buildUponParameters()
        params.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        if (selection != "Default") {
            for (group in exoPlayer.currentTracks.groups) {
                if (group.type == C.TRACK_TYPE_AUDIO) {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val language = format.language ?: "Track ${i + 1}"
                        val label = (format.label ?: language).replaceFirstChar { it.uppercase() }
                        if (label == selection) {
                            params.setOverrideForType(
                                androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup, i)
                            )
                        }
                    }
                }
            }
        }
        trackSelector.setParameters(params)
    }

    // Player event listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_ENDED -> {
                        uiState.movie?.let { viewModel.deleteWatchProgress(it.id) }
                        uiState.episode?.let { viewModel.deleteWatchProgress(it.id) }
                        viewModel.onVideoEnded()
                    }
                    Player.STATE_READY -> {
                        viewModel.updatePlaybackState(duration = exoPlayer.duration / 1000)
                    }
                    else -> {}
                }
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                viewModel.updatePlaybackState(isPlaying = isPlaying)
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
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
            uiState.isLoading -> LoadingPlayer()
            uiState.error != null -> ErrorPlayer(
                message = uiState.error!!,
                onRetry = {
                    if (episodeId != null) viewModel.loadEpisode(episodeId)
                    else viewModel.loadMovie(movieSlug)
                }
            )
            uiState.movie != null || uiState.episode != null -> {
                val ep = uiState.episode
                val displayMovie = uiState.movie ?: com.moreplex.moreplexplus.domain.model.Movie(
                    id = ep!!.id,
                    title = ep.displayTitle,
                    slug = movieSlug,
                    duration = ep.duration,
                    featuredImagePath = ep.featuredImagePath,
                    subtitles = ep.subtitles
                )
                MoviePlayerContent(
                    exoPlayer = exoPlayer,
                    movie = displayMovie,
                    uiState = uiState,
                    viewModel = viewModel,
                    onBackClick = {
                        exoPlayer.release()
                        onBackClick()
                    }
                )
                // Up Next overlay — shown when playback ends and a related movie is available
                if (uiState.showUpNext && uiState.nextMovie != null) {
                    com.moreplex.moreplexplus.presentation.player.components.UpNextOverlay(
                        nextMovie = uiState.nextMovie!!,
                        onPlayNow = {
                            exoPlayer.release()
                            onNavigateToMovie(uiState.nextMovie!!.slug)
                        },
                        onCancel = { viewModel.dismissUpNext() }
                    )
                }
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
    val scope = rememberCoroutineScope()

    // Show the controls and schedule them to auto-hide after 5s of inactivity (only while playing).
    fun resetControlsTimeout() {
        controlsTimeoutJob?.cancel()
        showControls = true
        viewModel.setShowControls(true)

        controlsTimeoutJob = scope.launch {
            delay(5000)
            // Read the live player state (not the captured uiState) so this stays correct.
            if (exoPlayer.isPlaying) {
                showControls = false
                viewModel.setShowControls(false)
            }
        }
    }

    // Tap anywhere on the video (outside the control buttons) behaves like:
    //  • controls hidden            → pause + show controls
    //  • controls showing & playing → hide controls
    //  • controls showing & paused  → resume + show controls (auto-hide after 5s)
    fun onScreenTapped() {
        if (!showControls) {
            exoPlayer.pause()
            controlsTimeoutJob?.cancel()
            showControls = true
            viewModel.setShowControls(true)
        } else if (exoPlayer.isPlaying) {
            controlsTimeoutJob?.cancel()
            showControls = false
            viewModel.setShowControls(false)
        } else {
            exoPlayer.play()
            resetControlsTimeout()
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
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Full-screen tap layer (sits above the video, below the control buttons so the
        // buttons still receive their own taps; empty areas fall through to here).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onScreenTapped() }
        )

        // Watermark Overlay (anti-piracy, shows the viewer's email like the frontend)
        val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
        WatermarkOverlay(
            modifier = Modifier.fillMaxSize(),
            userEmail = userEmail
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

        // Movie Title Overlay (at far right, opposite back button)
        if (showControls || !uiState.isPlaying) {
            MovieInfoOverlay(
                movie = movie,
                duration = uiState.duration,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
    }

    // Whenever playback starts/resumes, show controls then auto-hide after 5s.
    LaunchedEffect(uiState.isPlaying) {
        if (uiState.isPlaying) resetControlsTimeout()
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
        ThreeDotsLoader(
            dotSize = 14.dp,
            dotColor = Color(0xFFE50914)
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
                    containerColor = Color(0xFFE50914),
                    contentColor = Color.White
                )
            ) {
                Text(tr("retry"), color = androidx.compose.ui.graphics.Color.White)
            }
        }
    }
}
