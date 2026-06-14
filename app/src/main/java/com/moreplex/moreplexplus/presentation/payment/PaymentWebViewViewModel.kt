package com.moreplex.moreplexplus.presentation.payment

import androidx.lifecycle.ViewModel
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

@HiltViewModel
class PaymentWebViewViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager
) : ViewModel() {
    
    val paymentReference: Flow<String?> = preferencesManager.paymentReference
}
