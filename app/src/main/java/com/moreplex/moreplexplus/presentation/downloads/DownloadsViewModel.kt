package com.moreplex.moreplexplus.presentation.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.model.DownloadStats
import com.moreplex.moreplexplus.domain.model.DownloadStatus
import com.moreplex.moreplexplus.domain.model.MovieDownload
import com.moreplex.moreplexplus.domain.repository.DownloadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DownloadsUiState(
    val downloads: List<MovieDownload> = emptyList(),
    val stats: DownloadStats? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val deletingId: String? = null,
    val validatingId: String? = null,
    val playUrl: String? = null
)

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val downloadRepository: DownloadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DownloadsUiState())
    val uiState: StateFlow<DownloadsUiState> = _uiState.asStateFlow()

    init {
        observeLocalDownloads()
        loadFromServer()
        pollActiveDownloads()
    }

    private fun observeLocalDownloads() {
        viewModelScope.launch {
            downloadRepository.getLocalDownloads().collect { downloads ->
                _uiState.update { it.copy(downloads = downloads) }
            }
        }
    }

    fun loadFromServer() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            downloadRepository.getDownloadsFromServer().fold(
                onSuccess = { _uiState.update { it.copy(isLoading = false) } },
                onFailure = { e -> _uiState.update { it.copy(isLoading = false, error = e.message) } }
            )
            downloadRepository.getDownloadStats().fold(
                onSuccess = { stats -> _uiState.update { it.copy(stats = stats) } },
                onFailure = {}
            )
        }
    }

    private fun pollActiveDownloads() {
        viewModelScope.launch {
            while (true) {
                delay(5000)
                _uiState.value.downloads.filter { it.isDownloading }.forEach { download ->
                    downloadRepository.getDownloadStatus(download.downloadId)
                }
            }
        }
    }

    fun playDownload(download: MovieDownload) {
        if (_uiState.value.validatingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(validatingId = download.downloadId) }
            downloadRepository.validateLicense(download.downloadId).fold(
                onSuccess = { streamUrl ->
                    val url = streamUrl ?: download.downloadUrl
                    _uiState.update { it.copy(validatingId = null, playUrl = url) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(validatingId = null, error = e.message) }
                }
            )
        }
    }

    fun clearPlayUrl() = _uiState.update { it.copy(playUrl = null) }

    fun deleteDownload(downloadId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(deletingId = downloadId) }
            downloadRepository.deleteDownload(downloadId).fold(
                onSuccess = { _uiState.update { it.copy(deletingId = null) } },
                onFailure = { e -> _uiState.update { it.copy(deletingId = null, error = e.message) } }
            )
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
