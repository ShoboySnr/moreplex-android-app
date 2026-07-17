package com.moreplex.moreplexplus.presentation.livetvplayer

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.moreplex.moreplexplus.presentation.livetvplayer.components.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun LiveTVPlayerScreen(
    channelSlug: String,
    onBackClick: () -> Unit,
    viewModel: LiveTVPlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(Unit) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
    
    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    
    LaunchedEffect(channelSlug) {
        viewModel.loadChannel(channelSlug)
    }
    
    val exoPlayer = remember {
        ExoPlayer.Builder(context)
            .setTrackSelector(DefaultTrackSelector(context))
            .build().apply {
                repeatMode = Player.REPEAT_MODE_OFF
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
            }
    }
    
    BackHandler {
        exoPlayer.release()
        onBackClick()
    }
    
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (uiState.isPlaying) {
                        exoPlayer.play()
                    }
                }
                Lifecycle.Event.ON_DESTROY -> {
                    exoPlayer.release()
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
    
    LaunchedEffect(uiState.channel) {
        uiState.channel?.let { channel ->
            channel.feed?.let { streamUrl ->
                val mediaItem = MediaItem.Builder()
                    .setUri(streamUrl)
                    .setLiveConfiguration(
                        MediaItem.LiveConfiguration.Builder()
                            .setMaxPlaybackSpeed(1.02f)
                            .setMinPlaybackSpeed(0.98f)
                            .setTargetOffsetMs(C.TIME_UNSET)
                            .build()
                    )
                    .build()
                
                exoPlayer.apply {
                    setMediaItem(mediaItem)
                    prepare()
                    playWhenReady = true
                }
                
                viewModel.updatePlaybackState(isPlaying = true)
            }
        }
    }
    
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        viewModel.updatePlaybackState(
                            duration = exoPlayer.duration / 1000
                        )
                    }
                    Player.STATE_BUFFERING -> {
                        viewModel.setBuffering(true)
                    }
                    Player.STATE_ENDED -> {
                        viewModel.updatePlaybackState(isPlaying = false)
                    }
                    else -> {}
                }
                if (playbackState != Player.STATE_BUFFERING) {
                    viewModel.setBuffering(false)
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
                    onRetry = { viewModel.loadChannel(channelSlug) }
                )
            }
            uiState.channel != null -> {
                LiveTVPlayerContent(
                    exoPlayer = exoPlayer,
                    channel = uiState.channel!!,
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
private fun LiveTVPlayerContent(
    exoPlayer: ExoPlayer,
    channel: com.moreplex.moreplexplus.domain.model.LiveChannel,
    uiState: LiveTVPlayerUiState,
    viewModel: LiveTVPlayerViewModel,
    onBackClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    
    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    player = exoPlayer
                    useController = true
                    controllerShowTimeoutMs = 5000
                    controllerHideOnTouch = true
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        
        LiveTVWatermark(
            userEmail = uiState.userEmail,
            userId = uiState.userId
        )
        
        BackButton(onClick = onBackClick)

        // Channel name + LIVE badge, plus EPG "now / next" from the loaded program guide.
        // Programs change on the scale of minutes, so refresh the "now playing" every 30s
        // (far cheaper than the old per-second position loop, which nothing displayed).
        var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
        LaunchedEffect(channel.slug) {
            while (true) {
                delay(30_000)
                nowMillis = System.currentTimeMillis()
            }
        }
        val nowPlaying = remember(channel, nowMillis) { channel.nowPlaying }
        val upNext = remember(channel, nowMillis) { channel.upNext }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(top = 14.dp, start = 64.dp, end = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = channel.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                LiveBadge()
            }

            nowPlaying?.title?.let { nowTitle ->
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFE50914), RoundedCornerShape(3.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(tr("now_badge"), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(
                        text = nowTitle,
                        fontSize = 13.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                upNext?.title?.let { nextTitle ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tr("next_label") + ": $nextTitle",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (uiState.isBuffering) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ThreeDotsLoader(
                    dotSize = 14.dp,
                    dotColor = Color(0xFFE50914)
                )
            }
        }
    }
}

@Composable
private fun LiveBadge() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .background(Color(0xFFE50914), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).background(Color.White, CircleShape))
        Text(tr("live"), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LoadingPlayer() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        ThreeDotsLoader(
            dotSize = 14.dp,
            dotColor = Color(0xFFE50914)
        )
    }
}

@Composable
private fun ErrorPlayer(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = message,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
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
