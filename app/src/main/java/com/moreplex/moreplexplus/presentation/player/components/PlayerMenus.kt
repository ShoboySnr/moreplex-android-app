package com.moreplex.moreplexplus.presentation.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import com.moreplex.moreplexplus.domain.model.Movie

@Composable
fun QualityMenu(
    exoPlayer: ExoPlayer,
    currentQuality: String,
    onQualitySelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val qualities = remember(exoPlayer) {
        val trackGroups = exoPlayer.currentTracks
        val videoQualities = mutableListOf("Auto")
        
        for (trackGroup in trackGroups.groups) {
            if (trackGroup.type == C.TRACK_TYPE_VIDEO) {
                for (i in 0 until trackGroup.length) {
                    val format = trackGroup.getTrackFormat(i)
                    val height = format.height
                    if (height > 0) {
                        val quality = "${height}p"
                        if (!videoQualities.contains(quality)) {
                            videoQualities.add(quality)
                        }
                    }
                }
            }
        }
        
        videoQualities.sortedByDescending {
            if (it == "Auto") Int.MAX_VALUE
            else it.replace("p", "").toIntOrNull() ?: 0
        }
    }
    
    PlayerMenu(
        title = "Quality",
        currentSelection = currentQuality,
        items = qualities,
        onItemSelected = onQualitySelected,
        onDismiss = onDismiss
    )
}

@Composable
fun SubtitleMenu(
    movie: Movie,
    currentSubtitle: String,
    onSubtitleSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val subtitles = remember(movie) {
        val list = mutableListOf("Off")
        movie.subtitles?.forEach { subtitle ->
            list.add(subtitle.language)
        }
        list
    }
    
    PlayerMenu(
        title = "Subtitles",
        currentSelection = currentSubtitle,
        items = subtitles,
        onItemSelected = onSubtitleSelected,
        onDismiss = onDismiss
    )
}

@Composable
fun AudioMenu(
    exoPlayer: ExoPlayer,
    currentAudio: String,
    onAudioSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val audioTracks = remember(exoPlayer) {
        val trackGroups = exoPlayer.currentTracks
        val audios = mutableListOf<String>()
        
        for (trackGroup in trackGroups.groups) {
            if (trackGroup.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until trackGroup.length) {
                    val format = trackGroup.getTrackFormat(i)
                    val language = format.language ?: "Track ${i + 1}"
                    val label = format.label ?: language
                    if (!audios.contains(label)) {
                        audios.add(label.capitalize())
                    }
                }
            }
        }
        
        if (audios.isEmpty()) {
            audios.add("Default")
        }
        
        audios
    }
    
    PlayerMenu(
        title = "Audio",
        currentSelection = currentAudio,
        items = audioTracks,
        onItemSelected = onAudioSelected,
        onDismiss = onDismiss
    )
}

@Composable
fun SpeedMenu(
    exoPlayer: ExoPlayer,
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    val speedLabels = speeds.map { speed ->
        if (speed == 1.0f) "${speed}x (Normal)" else "${speed}x"
    }
    
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .width(200.dp)
                .heightIn(max = 400.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1A1A1A)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header
                Text(
                    text = "Speed (${currentSpeed}x)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(16.dp)
                )
                
                Divider(color = Color.Gray.copy(alpha = 0.3f))
                
                // Speed options
                LazyColumn {
                    items(speeds.size) { index ->
                        val speed = speeds[index]
                        val label = speedLabels[index]
                        val isSelected = speed == currentSpeed
                        
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            color = if (isSelected) Color(0xFFE50914) else Color.White,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSpeedSelected(speed)
                                }
                                .background(
                                    if (isSelected) Color.White.copy(alpha = 0.1f)
                                    else Color.Transparent
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerMenu(
    title: String,
    currentSelection: String,
    items: List<String>,
    onItemSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .width(200.dp)
                .heightIn(max = 400.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1A1A1A)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header
                Text(
                    text = "$title ($currentSelection)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(16.dp)
                )
                
                Divider(color = Color.Gray.copy(alpha = 0.3f))
                
                // Menu items
                LazyColumn {
                    items(items) { item ->
                        val isSelected = item == currentSelection
                        
                        Text(
                            text = item,
                            fontSize = 14.sp,
                            color = if (isSelected) Color(0xFFE50914) else Color.White,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onItemSelected(item)
                                }
                                .background(
                                    if (isSelected) Color.White.copy(alpha = 0.1f)
                                    else Color.Transparent
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

fun String.capitalize(): String {
    return this.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}
