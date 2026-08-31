package com.moreplex.moreplexplus.presentation.downloads

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moreplex.moreplexplus.domain.model.DownloadStatus
import com.moreplex.moreplexplus.domain.model.MovieDownload
import com.moreplex.moreplexplus.domain.repository.DownloadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SaveMovieViewModel @Inject constructor(
    private val downloadRepository: DownloadRepository
) : ViewModel() {
    private val _download = MutableStateFlow<MovieDownload?>(null)
    val download = _download.asStateFlow()

    fun observe(movieId: Int) {
        viewModelScope.launch {
            downloadRepository.getLocalDownloads().collect { list ->
                _download.value = list.firstOrNull { it.movieId == movieId }
            }
        }
    }

    fun save(movieId: Int, slug: String, title: String, poster: String?, quality: String) {
        downloadRepository.startDownload(movieId, slug, title, poster, quality)
    }
}

@Composable
fun SaveMovieButton(
    movieId: Int,
    slug: String,
    title: String,
    poster: String?,
    viewModel: SaveMovieViewModel = hiltViewModel()
) {
    val download by viewModel.download.collectAsStateWithLifecycle()
    var showMenu by remember { mutableStateOf(false) }
    var starting by remember(movieId) { mutableStateOf(false) }

    LaunchedEffect(movieId) { viewModel.observe(movieId) }
    LaunchedEffect(download) { if (download != null) starting = false }

    val status = download?.status
    val busy = starting || status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PENDING
    val saved = status == DownloadStatus.COMPLETED

    when {
        busy -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
            Spacer(modifier = Modifier.width(4.dp))
            Text("${download?.progress ?: 0}%", color = Color.White, fontSize = 12.sp)
        }
        saved -> Icon(Icons.Default.CheckCircle, contentDescription = "Saved", tint = Color(0xFF22C55E), modifier = Modifier.size(24.dp))
        else -> androidx.compose.foundation.layout.Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.FileDownload, contentDescription = "Save for offline", tint = Color.White, modifier = Modifier.size(24.dp))
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                listOf("480p", "720p", "1080p").forEach { quality ->
                    DropdownMenuItem(
                        text = { Text(quality) },
                        onClick = {
                            showMenu = false
                            starting = true
                            viewModel.save(movieId, slug, title, poster, quality)
                        }
                    )
                }
            }
        }
    }
}
