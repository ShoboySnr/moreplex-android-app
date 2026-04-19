package com.moreplex.moreplexplus.presentation.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.model.Decoder
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DecodersUiState(
    val isLoading: Boolean = false,
    val decoders: List<Decoder> = emptyList(),
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class DecodersViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(DecodersUiState())
    val uiState: StateFlow<DecodersUiState> = _uiState.asStateFlow()
    
    init {
        loadDecoders()
    }
    
    fun loadDecoders() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.getDecoders().fold(
                onSuccess = { decoders ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        decoders = decoders
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to load decoders"
                    )
                }
            )
        }
    }
    
    fun addDecoder(name: String, serialNumber: String, location: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.addDecoder(name, serialNumber, location).fold(
                onSuccess = { newDecoder ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Decoder added successfully"
                    )
                    // Reload decoders
                    loadDecoders()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to add decoder"
                    )
                }
            )
        }
    }
    
    fun removeDecoder(decoderId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.removeDecoder(decoderId).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Decoder removed successfully"
                    )
                    // Reload decoders
                    loadDecoders()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to remove decoder"
                    )
                }
            )
        }
    }
    
    fun refreshDecoder(decoderId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.refreshDecoder(decoderId).fold(
                onSuccess = { updatedDecoder ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Decoder refreshed successfully"
                    )
                    // Reload decoders
                    loadDecoders()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to refresh decoder"
                    )
                }
            )
        }
    }
    
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
