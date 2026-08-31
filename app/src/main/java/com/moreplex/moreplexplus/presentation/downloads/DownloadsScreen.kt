package com.moreplex.moreplexplus.presentation.downloads

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.moreplex.moreplexplus.domain.model.DownloadStatus
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.domain.model.MovieDownload
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader

@Composable
fun DownloadsScreen(
    onPlayOffline: (url: String, title: String) -> Unit = { _, _ -> },
    viewModel: DownloadsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.playUrl) {
        val url = uiState.playUrl ?: return@LaunchedEffect
        if (url.isBlank()) { viewModel.clearPlayUrl(); return@LaunchedEffect }
        // Play the resolved stream/local URL directly (don't re-load by slug).
        val title = uiState.downloads.find {
            it.downloadUrl == url || it.localFilePath == url
        }?.movieTitle ?: ""
        onPlayOffline(url, title)
        viewModel.clearPlayUrl()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("my_downloads"),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (uiState.isLoading) {
                ThreeDotsLoader(dotSize = 8.dp, dotColor = Color(0xFFE50914))
            }
        }

        // Stats bar
        uiState.stats?.let { stats ->
            StorageStatsBar(stats = stats)
        }

        // Error banner
        if (uiState.error != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .background(Color(0xFFE50914).copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = uiState.error!!,
                    color = Color(0xFFE50914),
                    fontSize = 13.sp
                )
            }
        }

        val localMovieIds = uiState.downloads.map { it.movieId }.toSet()
        val cloudOnly = uiState.serverDownloads.filter { it.isReady && it.movieId !in localMovieIds }

        when {
            uiState.isLoading && uiState.downloads.isEmpty() && cloudOnly.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ThreeDotsLoader(dotSize = 12.dp, dotColor = Color(0xFFE50914))
                }
            }
            uiState.downloads.isEmpty() && cloudOnly.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = tr("no_downloads_yet"),
                            color = Color.Gray,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = tr("download_movies_offline"),
                            color = Color.Gray.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.downloads, key = { it.id }) { download ->
                        DownloadItem(
                            download = download,
                            isDeleting = uiState.deletingId == download.downloadId,
                            isValidating = uiState.validatingId == download.downloadId,
                            onPlay = { viewModel.playDownload(download) },
                            onDelete = { viewModel.deleteDownload(download.downloadId) }
                        )
                    }

                    if (cloudOnly.isNotEmpty()) {
                        item {
                            Text(
                                text = tr("download_to_this_device"),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                            )
                        }
                        items(cloudOnly, key = { "cloud_" + it.id }) { d ->
                            CloudDownloadItem(download = d, onDownload = { viewModel.redownload(d) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudDownloadItem(
    download: com.moreplex.moreplexplus.domain.model.MovieDownload,
    onDownload: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A1A1A), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(download.movieTitle, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            download.quality?.let {
                Text(it, color = Color.Gray, fontSize = 12.sp)
            }
        }
        IconButton(onClick = onDownload) {
            Icon(Icons.Default.Download, contentDescription = tr("download_to_this_device"), tint = Color(0xFFE50914))
        }
    }
}

@Composable
private fun StorageStatsBar(stats: com.moreplex.moreplexplus.domain.model.DownloadStats) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(Color(0xFF1A1A1A), RoundedCornerShape(8.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "${stats.totalDownloads} downloads",
                fontSize = 13.sp,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "%.1f GB / %.0f GB".format(stats.totalStorageGb, stats.storageLimitGb),
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${stats.remainingSlots} slots left",
                fontSize = 13.sp,
                color = if (stats.remainingSlots > 0) Color(0xFF4CAF50) else Color(0xFFE50914),
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Max ${stats.maxAllowed}",
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun DownloadItem(
    download: MovieDownload,
    isDeleting: Boolean,
    isValidating: Boolean,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(width = 100.dp, height = 65.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF2A2A2A)),
                contentAlignment = Alignment.Center
            ) {
                if (!download.moviePoster.isNullOrBlank()) {
                    AsyncImage(
                        model = download.moviePoster,
                        contentDescription = download.movieTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Status overlay
                when (download.status) {
                    DownloadStatus.COMPLETED -> {
                        if (!download.isExpired) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.4f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = tr("play"),
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    else -> {}
                }
            }

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = download.movieTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (download.quality != null) {
                        Text(
                            text = download.quality,
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                    if (download.fileSize > 0) {
                        Text(
                            text = "%.0f MB".format(download.fileSizeMb),
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Status / progress
                when {
                    download.isDownloading -> {
                        Column {
                            LinearProgressIndicator(
                                progress = { download.progress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = Color(0xFFE50914),
                                trackColor = Color.Gray.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${download.progress}% • ${download.status.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                fontSize = 11.sp,
                                color = Color(0xFFE50914)
                            )
                        }
                    }
                    download.status == DownloadStatus.COMPLETED && !download.isExpired -> {
                        Text(
                            text = tr("ready_to_watch"),
                            fontSize = 11.sp,
                            color = Color(0xFF4CAF50)
                        )
                    }
                    download.isExpired || download.status == DownloadStatus.EXPIRED -> {
                        Text(
                            text = tr("expired"),
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                    download.status == DownloadStatus.FAILED -> {
                        Text(
                            text = tr("download_failed"),
                            fontSize = 11.sp,
                            color = Color(0xFFE50914)
                        )
                    }
                    else -> {}
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (download.isReady) {
                    if (isValidating) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = Color(0xFFE50914))
                    } else {
                        IconButton(onClick = onPlay, modifier = Modifier.size(36.dp)) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = tr("play"), tint = Color(0xFFE50914), modifier = Modifier.size(22.dp))
                        }
                    }
                }
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = Color.Gray
                    )
                } else {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = tr("delete"),
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr("delete_download"), color = Color.White) },
            text = { Text("Remove \"${download.movieTitle}\" from your downloads?", color = Color.Gray) },
            containerColor = Color(0xFF1A1A1A),
            confirmButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false; onDelete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE50914))
                ) { Text(tr("delete")) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                ) { Text(tr("cancel")) }
            }
        )
    }
}
