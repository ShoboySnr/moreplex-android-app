package com.moreplex.moreplexplus.presentation.livetv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.ChannelPagination
import com.moreplex.moreplexplus.domain.model.LiveChannel
import com.moreplex.moreplexplus.domain.model.LiveChannelCategory
import com.moreplex.moreplexplus.domain.usecase.livetv.GetChannelCategoriesUseCase
import com.moreplex.moreplexplus.domain.usecase.livetv.GetLiveChannelsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LiveTVUiState(
    val channels: List<LiveChannel> = emptyList(),
    val categories: List<LiveChannelCategory> = emptyList(),
    val selectedChannel: LiveChannel? = null,
    val selectedCategory: String? = null,
    val selectedCountry: String? = null,
    val currentPage: Int = 1,
    val pagination: ChannelPagination? = null,
    val isLoadingChannels: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val error: String? = null,
    val searchQuery: String = ""
) {
    val hasMorePages: Boolean
        get() = pagination?.let { currentPage < it.lastPage } ?: false

    val filteredChannels: List<LiveChannel>
        get() = if (searchQuery.isBlank()) {
            channels
        } else {
            channels.filter { it.title.contains(searchQuery, ignoreCase = true) }
        }
}

@HiltViewModel
class LiveTVViewModel @Inject constructor(
    private val getLiveChannelsUseCase: GetLiveChannelsUseCase,
    private val getChannelCategoriesUseCase: GetChannelCategoriesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LiveTVUiState())
    val uiState: StateFlow<LiveTVUiState> = _uiState.asStateFlow()

    init {
        loadCategories()
        loadChannels()
    }

    fun loadCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCategories = true) }
            
            getChannelCategoriesUseCase().collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val categories = result.data ?: emptyList()
                        _uiState.update { 
                            it.copy(
                                categories = categories,
                                isLoadingCategories = false
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update { 
                            it.copy(
                                isLoadingCategories = false,
                                error = result.message
                            )
                        }
                    }
                    is Resource.Loading -> {
                        _uiState.update { it.copy(isLoadingCategories = true) }
                    }
                }
            }
        }
    }

    fun loadChannels(
        category: String? = _uiState.value.selectedCategory,
        page: Int = 1,
        slug: String? = null,
        append: Boolean = false
    ) {
        viewModelScope.launch {
            _uiState.update {
                if (append) it.copy(isLoadingMore = true) else it.copy(isLoadingChannels = true, error = null)
            }

            getLiveChannelsUseCase(category, page, slug, _uiState.value.selectedCountry).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val (newChannels, pagination) = result.data ?: Pair(emptyList(), null)
                        val selectedChannel = if (slug != null && newChannels.isNotEmpty()) {
                            newChannels.first()
                        } else {
                            _uiState.value.selectedChannel
                        }
                        _uiState.update {
                            val merged = if (append) {
                                val existingIds = it.channels.map { c -> c.id }.toSet()
                                it.channels + newChannels.filter { c -> c.id !in existingIds }
                            } else newChannels
                            it.copy(
                                channels = merged,
                                pagination = pagination,
                                currentPage = page,
                                selectedChannel = selectedChannel,
                                isLoadingChannels = false,
                                isLoadingMore = false
                            )
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(isLoadingChannels = false, isLoadingMore = false, error = result.message) }
                    }
                    is Resource.Loading -> {}
                }
            }
        }
    }

    fun loadMoreChannels() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isLoadingChannels || !state.hasMorePages) return
        loadChannels(page = state.currentPage + 1, append = true)
    }

    fun selectChannel(channel: LiveChannel) {
        _uiState.update { it.copy(selectedChannel = channel) }
    }

    fun clearSelectedChannel() {
        _uiState.update { it.copy(selectedChannel = null) }
    }

    fun filterByCategory(categorySlug: String?) {
        _uiState.update { it.copy(selectedCategory = categorySlug) }
        loadChannels(category = categorySlug, page = 1)
    }

    fun filterByCountry(countryCode: String?) {
        _uiState.update { it.copy(selectedCountry = countryCode) }
        loadChannels(category = _uiState.value.selectedCategory, page = 1)
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun loadPage(page: Int) {
        if (page < 1 || page > (_uiState.value.pagination?.lastPage ?: 1)) {
            return
        }
        loadChannels(page = page)
    }

    fun retry() {
        _uiState.update { it.copy(error = null) }
        loadCategories()
        loadChannels()
    }
}
