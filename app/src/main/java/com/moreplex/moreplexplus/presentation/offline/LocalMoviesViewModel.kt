package com.moreplex.moreplexplus.presentation.offline

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.offline.LocalMoviesManager
import com.moreplex.moreplexplus.domain.model.LocalMovie
import com.moreplex.moreplexplus.presentation.player.offline.LocalMovieCache
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LocalMoviesUiState(
    val movies: List<LocalMovie> = emptyList(),
    val folderName: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val preparingSlug: String? = null,
    val readyToPlaySlug: String? = null
)

@HiltViewModel
class LocalMoviesViewModel @Inject constructor(
    private val manager: LocalMoviesManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {

    private val _state = MutableStateFlow(LocalMoviesUiState())
    val state: StateFlow<LocalMoviesUiState> = _state.asStateFlow()

    init {
        // Auto-load from a previously selected folder.
        manager.savedFolderUri()?.let { scan(it) }
        _state.update { it.copy(folderName = manager.savedFolderName()) }
    }

    fun onFolderSelected(uri: Uri) {
        manager.persistFolder(uri)
        scan(uri)
    }

    private fun scan(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            manager.scanFolder(uri).fold(
                onSuccess = { movies ->
                    _state.update {
                        it.copy(isLoading = false, movies = movies, folderName = manager.savedFolderName())
                    }
                },
                onFailure = { e ->
                    _state.update { it.copy(isLoading = false, error = e.message ?: localizationManager.tr("failed_load_folder")) }
                }
            )
        }
    }

    fun prepare(movie: LocalMovie) {
        if (_state.value.preparingSlug != null) return
        viewModelScope.launch {
            _state.update { it.copy(preparingSlug = movie.slug) }
            val files = manager.resolveHlsFiles(movie)
            if (files.isEmpty()) {
                _state.update { it.copy(preparingSlug = null, error = localizationManager.tr("could_not_open_movie_files")) }
                return@launch
            }
            LocalMovieCache.selected = movie
            LocalMovieCache.hlsFiles = files
            _state.update { it.copy(preparingSlug = null, readyToPlaySlug = movie.slug) }
        }
    }

    fun clearReady() = _state.update { it.copy(readyToPlaySlug = null) }

    fun clearFolder() {
        manager.clear()
        _state.update { LocalMoviesUiState() }
    }
}
