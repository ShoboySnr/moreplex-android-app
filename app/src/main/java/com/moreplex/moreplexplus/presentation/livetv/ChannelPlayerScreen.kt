package com.moreplex.moreplexplus.presentation.livetv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.moreplex.moreplexplus.domain.model.LiveChannel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelPlayerScreen(
    channelSlug: String,
    onBackClick: () -> Unit,
    viewModel: LiveTVViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    
    // Load specific channel if not already loaded
    if (uiState.selectedChannel?.slug != channelSlug) {
        viewModel.loadChannels(slug = channelSlug)
    }
    
    val channel = uiState.selectedChannel
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Top bar
        TopAppBar(
            title = {
                Text(
                    text = channel?.title ?: "Live TV",
                    color = Color.White
                )
            },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color(0xFF1A1A1A)
            )
        )
        
        when {
            uiState.isLoadingChannels -> {
                LoadingPlayer()
            }
            channel == null -> {
                ErrorPlayer(
                    message = "Channel not found",
                    onRetry = { viewModel.loadChannels(slug = channelSlug) }
                )
            }
            channel.feed.isNullOrEmpty() -> {
                ErrorPlayer(
                    message = "Stream not available",
                    onRetry = { viewModel.loadChannels(slug = channelSlug) }
                )
            }
            else -> {
                ChannelPlayerContent(channel = channel)
            }
        }
    }
}

@Composable
fun ChannelPlayerContent(channel: LiveChannel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Video player
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
        ) {
            VideoPlayer(streamUrl = channel.feed ?: "")
        }
        
        // Channel info
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Channel title
            Text(
                text = channel.title,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            
            // Category and audio
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (channel.categoryName != null) {
                    Text(
                        text = channel.categoryName,
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
                
                if (channel.audio != null) {
                    Text(
                        text = "•",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "Audio: ${channel.audio}",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
                
                if (channel.censorGrading != null) {
                    Text(
                        text = "•",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = channel.censorGrading,
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            }
            
            // Description
            if (channel.description != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = channel.description,
                    fontSize = 14.sp,
                    color = Color.White,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun VideoPlayer(streamUrl: String) {
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                val exoPlayer = ExoPlayer.Builder(context).build()
                player = exoPlayer
                
                // Set up media item
                val mediaItem = MediaItem.fromUri(streamUrl)
                exoPlayer.setMediaItem(mediaItem)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
                exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
                
                // Configure player view
                useController = true
                controllerShowTimeoutMs = 5000
            }
        },
        modifier = Modifier.fillMaxSize(),
        update = { playerView ->
            // Update stream URL if changed
            playerView.player?.let { player ->
                val currentUrl = player.currentMediaItem?.localConfiguration?.uri?.toString()
                if (currentUrl != streamUrl) {
                    val mediaItem = MediaItem.fromUri(streamUrl)
                    player.setMediaItem(mediaItem)
                    player.prepare()
                    player.playWhenReady = true
                }
            }
        }
    )
}

@Composable
fun LoadingPlayer() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ThreeDotsLoader(
                dotSize = 12.dp,
                dotColor = Color(0xFFE50914)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Loading channel...",
                color = Color.White,
                fontSize = 14.sp
            )
        }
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
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = message,
                color = Color.White,
                fontSize = 16.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE50914)
                )
            ) {
                Text("Retry", color = androidx.compose.ui.graphics.Color.White)
            }
        }
    }
}
