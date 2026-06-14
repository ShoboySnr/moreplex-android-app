package com.moreplex.moreplexplus.domain.repository

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Profile
import kotlinx.coroutines.flow.Flow
import java.io.File

interface ProfileRepository {
    suspend fun getProfiles(): Result<List<Profile>>
    suspend fun createProfile(name: String, language: String, pictureUri: String?): Result<Profile>
    suspend fun updateProfile(id: Int, name: String, language: String, pictureUri: String?): Result<Profile>
    suspend fun deleteProfile(id: Int): Result<Unit>
    suspend fun activateProfile(id: Int): Flow<Resource<Unit>>
    // Returns whether the current device can be added under the subscription's device limit
    suspend fun checkDeviceLimit(profileId: String): Result<Boolean>
}
