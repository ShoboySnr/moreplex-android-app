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
    val currentPage: Int = 1,
    val pagination: ChannelPagination? = null,
    val isLoadingChannels: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val error: String? = null
)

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
                        android.util.Log.d("LiveTVViewModel", "Categories loaded: ${categories.size}")
                        _uiState.update { 
                            it.copy(
                                categories = categories,
                                isLoadingCategories = false
                            )
                        }
                    }
                    is Resource.Error -> {
                        android.util.Log.e("LiveTVViewModel", "Error loading categories: ${result.message}")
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
        slug: String? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingChannels = true, error = null) }
            
            android.util.Log.d("LiveTVViewModel", "Loading channels - category: $category, page: $page, slug: $slug")
            
            getLiveChannelsUseCase(category, page, slug).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val (channels, pagination) = result.data ?: Pair(emptyList(), null)
                        android.util.Log.d("LiveTVViewModel", "Channels loaded: ${channels.size}")
                        
                        // If slug is provided, set the first channel as selected
                        val selectedChannel = if (slug != null && channels.isNotEmpty()) {
                            channels.first()
                        } else {
                            _uiState.value.selectedChannel
                        }
                        
                        _uiState.update { 
                            it.copy(
                                channels = channels,
                                pagination = pagination,
                                currentPage = page,
                                selectedChannel = selectedChannel,
                                isLoadingChannels = false
                            )
                        }
                    }
                    is Resource.Error -> {
                        android.util.Log.e("LiveTVViewModel", "Error loading channels: ${result.message}")
                        _uiState.update { 
                            it.copy(
                                isLoadingChannels = false,
                                error = result.message
                            )
                        }
                    }
                    is Resource.Loading -> {
                        _uiState.update { it.copy(isLoadingChannels = true) }
                    }
                }
            }
        }
    }

    fun selectChannel(channel: LiveChannel) {
        android.util.Log.d("LiveTVViewModel", "Channel selected: ${channel.title}")
        _uiState.update { it.copy(selectedChannel = channel) }
    }

    fun clearSelectedChannel() {
        android.util.Log.d("LiveTVViewModel", "Clearing selected channel")
        _uiState.update { it.copy(selectedChannel = null) }
    }

    fun filterByCategory(categorySlug: String?) {
        android.util.Log.d("LiveTVViewModel", "Filtering by category: $categorySlug")
        _uiState.update { it.copy(selectedCategory = categorySlug) }
        loadChannels(category = categorySlug, page = 1)
    }

    fun loadPage(page: Int) {
        if (page < 1 || page > (_uiState.value.pagination?.lastPage ?: 1)) {
            return
        }
        loadChannels(page = page)
    }

    fun retry() {
        android.util.Log.d("LiveTVViewModel", "Retrying...")
        _uiState.update { it.copy(error = null) }
        loadCategories()
        loadChannels()
    }
}
