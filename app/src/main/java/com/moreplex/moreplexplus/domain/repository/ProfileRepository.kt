package com.moreplex.moreplexplus.domain.repository

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Profile
import kotlinx.coroutines.flow.Flow
import java.io.File

sealed class ProfileActivation {
    object Allowed : ProfileActivation()
    data class ChangeFeeRequired(
        val fee: com.moreplex.moreplexplus.data.remote.dto.device.DeviceSlotPriceDto?
    ) : ProfileActivation()
    data class Failed(val message: String) : ProfileActivation()
}

interface ProfileRepository {
    suspend fun getProfiles(): Result<List<Profile>>
    suspend fun createProfile(name: String, language: String, pictureUri: String?): Result<Profile>
    suspend fun updateProfile(id: Int, name: String, language: String, pictureUri: String?): Result<Profile>
    suspend fun deleteProfile(id: Int): Result<Unit>
    suspend fun activateProfile(id: Int): Flow<Resource<Unit>>
    // Activates the profile via the server (registers the device + enforces device-change policy),
    // surfacing a required change fee (HTTP 402) so the UI can prompt payment.
    suspend fun activateForSelection(id: Int): ProfileActivation
    // Returns whether the current device can be added under the subscription's device limit
    suspend fun checkDeviceLimit(profileId: String): Result<Boolean>
}
