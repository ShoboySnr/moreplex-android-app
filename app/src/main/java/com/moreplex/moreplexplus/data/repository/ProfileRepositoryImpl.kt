package com.moreplex.moreplexplus.data.repository

import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.domain.model.Profile
import com.moreplex.moreplexplus.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import javax.inject.Inject

class ProfileRepositoryImpl @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ProfileRepository {
    
    override suspend fun getProfiles(): Result<List<Profile>> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.getProfiles(locale)
            
            if (response.isSuccessful && response.body() != null) {
                val profilesResponse = response.body()!!
                
                if (profilesResponse.status.contains("success", ignoreCase = true)) {
                    val profiles = profilesResponse.data.map { dto ->
                        Profile(
                            id = dto.id,
                            name = dto.name,
                            picture = dto.picture,
                            isKids = dto.isKids ?: false
                        )
                    }
                    Result.success(profiles)
                } else {
                    Result.failure(Exception(profilesResponse.status))
                }
            } else {
                Result.failure(Exception(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun createProfile(name: String, language: String, pictureUri: String?): Result<Profile> {
        return try {
            val locale = preferencesManager.locale.first()
            val nameBody = name.toRequestBody("text/plain".toMediaTypeOrNull())
            val languageBody = language.toRequestBody("text/plain".toMediaTypeOrNull())
            val picturePart = pictureUri?.let { uri ->
                val file = File(uri)
                if (file.exists()) {
                    val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                    MultipartBody.Part.createFormData("picture", file.name, requestFile)
                } else null
            }
            
            val response = api.createProfile(locale, nameBody, languageBody, picturePart)
            
            if (response.isSuccessful && response.body() != null) {
                val profilesResponse = response.body()!!
                if (profilesResponse.data.isNotEmpty()) {
                    val dto = profilesResponse.data.first()
                    val profile = Profile(
                        id = dto.id,
                        name = dto.name,
                        picture = dto.picture,
                        isKids = dto.isKids ?: false
                    )
                    Result.success(profile)
                } else {
                    Result.failure(Exception("Failed to create profile"))
                }
            } else {
                Result.failure(Exception(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun updateProfile(id: Int, name: String, language: String, pictureUri: String?): Result<Profile> {
        return try {
            val locale = preferencesManager.locale.first()
            val nameBody = name.toRequestBody("text/plain".toMediaTypeOrNull())
            val languageBody = language.toRequestBody("text/plain".toMediaTypeOrNull())
            val picturePart = pictureUri?.let { uri ->
                val file = File(uri)
                if (file.exists()) {
                    val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                    MultipartBody.Part.createFormData("picture", file.name, requestFile)
                } else null
            }
            
            val response = api.updateProfile(id, locale, nameBody, languageBody, picturePart)
            
            if (response.isSuccessful && response.body() != null) {
                val profilesResponse = response.body()!!
                if (profilesResponse.data.isNotEmpty()) {
                    val dto = profilesResponse.data.first()
                    val profile = Profile(
                        id = dto.id,
                        name = dto.name,
                        picture = dto.picture,
                        isKids = dto.isKids ?: false
                    )
                    Result.success(profile)
                } else {
                    Result.failure(Exception("Failed to update profile"))
                }
            } else {
                Result.failure(Exception(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun deleteProfile(id: Int): Result<Unit> {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.deleteProfile(id, locale)
            
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun activateProfile(id: Int): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.activateProfile(id, locale)
            
            if (response.isSuccessful) {
                emit(Resource.Success(Unit))
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
}
