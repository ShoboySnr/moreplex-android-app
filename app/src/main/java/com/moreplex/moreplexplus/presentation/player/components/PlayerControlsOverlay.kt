package com.moreplex.moreplexplus.presentation.player.components

import com.moreplex.moreplexplus.core.i18n.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.presentation.player.MoviePlayerUiState
import com.moreplex.moreplexplus.presentation.player.MoviePlayerViewModel

@Composable
fun PlayerControlsOverlay(
    exoPlayer: ExoPlayer,
    movie: Movie,
    uiState: MoviePlayerUiState,
    viewModel: MoviePlayerViewModel,
    onBackClick: () -> Unit,
    onInteraction: () -> Unit
) {
    var showQualityMenu by remember { mutableStateOf(false) }
    var showSubtitleMenu by remember { mutableStateOf(false) }
    var showAudioMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Top Gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.8f),
                            Color.Transparent
                        )
                    )
                )
        )
        
        // Back Button
        IconButton(
            onClick = {
                onBackClick()
                onInteraction()
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
        
        // Bottom Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.8f),
                                Color.Black
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    // Keep the seek track and buttons above the device's system nav buttons.
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Progress Bar — sits low in the control bar (no top spacer) so the
                // center of the screen stays clear.
                ProgressBar(
                    currentPosition = uiState.currentPosition,
                    duration = uiState.duration,
                    onSeek = { position ->
                        exoPlayer.seekTo(position * 1000)
                        onInteraction()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))
                
                // Control Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Play/Pause
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    exoPlayer.play()
                                }
                                onInteraction()
                            }
                        ) {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        
                        // Skip Backward 10s
                        IconButton(
                            onClick = {
                                val newPosition = (exoPlayer.currentPosition - 10000).coerceAtLeast(0)
                                exoPlayer.seekTo(newPosition)
                                onInteraction()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay10,
                                contentDescription = tr("rewind_10s"),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        
                        // Skip Forward 10s
                        IconButton(
                            onClick = {
                                val newPosition = (exoPlayer.currentPosition + 10000).coerceAtMost(exoPlayer.duration)
                                exoPlayer.seekTo(newPosition)
                                onInteraction()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forward10,
                                contentDescription = tr("forward_10s"),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        
                        // Time Display
                        Text(
                            text = "${formatTime(uiState.currentPosition)} / ${formatTime(uiState.duration)}",
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                    
                    // Right Controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Volume/Mute
                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                exoPlayer.volume = if (isMuted) 0f else 1f
                                onInteraction()
                            }
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        
                        // Subtitles
                        Box {
                            IconButton(
                                onClick = {
                                    showSubtitleMenu = !showSubtitleMenu
                                    onInteraction()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ClosedCaption,
                                    contentDescription = tr("subtitles"),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            
                            if (showSubtitleMenu) {
                                SubtitleMenu(
                                    movie = movie,
                                    currentSubtitle = uiState.selectedSubtitle,
                                    onSubtitleSelected = { subtitle ->
                                        viewModel.updateSubtitle(subtitle)
                                        showSubtitleMenu = false
                                        onInteraction()
                                    },
                                    onDismiss = { showSubtitleMenu = false }
                                )
                            }
                        }
                        
                        // Audio
                        Box {
                            IconButton(
                                onClick = {
                                    showAudioMenu = !showAudioMenu
                                    onInteraction()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = tr("audio"),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            
                            if (showAudioMenu) {
                                AudioMenu(
                                    exoPlayer = exoPlayer,
                                    currentAudio = uiState.selectedAudio,
                                    onAudioSelected = { audio ->
                                        viewModel.updateAudio(audio)
                                        showAudioMenu = false
                                        onInteraction()
                                    },
                                    onDismiss = { showAudioMenu = false }
                                )
                            }
                        }
                        
                        // Speed
                        Box {
                            IconButton(
                                onClick = {
                                    showSpeedMenu = !showSpeedMenu
                                    onInteraction()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = tr("speed"),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            
                            if (showSpeedMenu) {
                                SpeedMenu(
                                    exoPlayer = exoPlayer,
                                    currentSpeed = uiState.playbackSpeed,
                                    onSpeedSelected = { speed ->
                                        exoPlayer.setPlaybackSpeed(speed)
                                        viewModel.updatePlaybackSpeed(speed)
                                        showSpeedMenu = false
                                        onInteraction()
                                    },
                                    onDismiss = { showSpeedMenu = false }
                                )
                            }
                        }
                        
                        // Quality
                        Box {
                            IconButton(
                                onClick = {
                                    showQualityMenu = !showQualityMenu
                                    onInteraction()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HighQuality,
                                    contentDescription = tr("quality"),
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            
                            if (showQualityMenu) {
                                QualityMenu(
                                    exoPlayer = exoPlayer,
                                    currentQuality = uiState.selectedQuality,
                                    onQualitySelected = { quality ->
                                        viewModel.updateQuality(quality)
                                        showQualityMenu = false
                                        onInteraction()
                                    },
                                    onDismiss = { showQualityMenu = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressBar(
    currentPosition: Long,
    duration: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isHovered by remember { mutableStateOf(false) }
    
    Column(modifier = modifier) {
        // Progress slider
        Slider(
            value = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f,
            onValueChange = { value ->
                val newPosition = (value * duration).toLong()
                onSeek(newPosition)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFE50914),
                activeTrackColor = Color(0xFFE50914),
                inactiveTrackColor = Color.Gray
            )
        )
    }
}

fun formatTime(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format("%02d:%02d", minutes, secs)
    }
}
