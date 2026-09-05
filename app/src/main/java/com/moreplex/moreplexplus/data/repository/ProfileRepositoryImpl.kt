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
import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import javax.inject.Inject

class ProfileRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ProfileRepository {

    /**
     * Builds the multipart "picture" part from the picker's content:// URI (or a file path),
     * mirroring the web frontend which appends the selected File to FormData.
     */
    private fun buildPicturePart(pictureUri: String?): MultipartBody.Part? {
        if (pictureUri.isNullOrBlank()) return null
        return try {
            if (pictureUri.startsWith("content://")) {
                val uri = Uri.parse(pictureUri)
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "jpg"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return null
                val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
                MultipartBody.Part.createFormData("picture", "picture.$ext", body)
            } else {
                val file = File(pictureUri)
                if (file.exists()) {
                    val body = file.asRequestBody("image/*".toMediaTypeOrNull())
                    MultipartBody.Part.createFormData("picture", file.name, body)
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }
    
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
            val picturePart = buildPicturePart(pictureUri)

            val response = api.createProfile(locale, nameBody, languageBody, picturePart)
            
            if (response.isSuccessful && response.body() != null) {
                val profileResponse = response.body()!!
                val dto = profileResponse.data
                val profile = Profile(
                    id = dto.id,
                    name = dto.name,
                    picture = dto.picture,
                    isKids = dto.isKids ?: false
                )
                Result.success(profile)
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
            val picturePart = buildPicturePart(pictureUri)

            val response = api.updateProfile(id, locale, nameBody, languageBody, picturePart)
            
            if (response.isSuccessful && response.body() != null) {
                val profileResponse = response.body()!!
                val dto = profileResponse.data
                val profile = Profile(
                    id = dto.id,
                    name = dto.name,
                    picture = dto.picture,
                    isKids = dto.isKids ?: false
                )
                Result.success(profile)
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

    override suspend fun activateForSelection(id: Int): com.moreplex.moreplexplus.domain.repository.ProfileActivation {
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.activateProfile(id, locale)

            if (response.isSuccessful) {
                com.moreplex.moreplexplus.domain.repository.ProfileActivation.Allowed
            } else if (response.code() == 402) {
                val body = response.errorBody()?.string()
                val parsed = try {
                    com.google.gson.Gson().fromJson(body, com.moreplex.moreplexplus.data.remote.dto.device.ActivateBlockedResponse::class.java)
                } catch (e: Exception) { null }
                if (parsed?.code == "device_change_fee_required") {
                    com.moreplex.moreplexplus.domain.repository.ProfileActivation.ChangeFeeRequired(parsed.data?.changeFee)
                } else {
                    com.moreplex.moreplexplus.domain.repository.ProfileActivation.Failed(parsed?.message ?: Constants.ErrorMessages.UNKNOWN_ERROR)
                }
            } else {
                com.moreplex.moreplexplus.domain.repository.ProfileActivation.Failed(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR)
            }
        } catch (e: Exception) {
            com.moreplex.moreplexplus.domain.repository.ProfileActivation.Failed(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR)
        }
    }

    override suspend fun checkDeviceLimit(profileId: String): Result<Boolean> {
        // The endpoint returns HTTP 200 when a device can be added and HTTP 403
        // ("Device limit reached") when it can't (404 means no restriction is set).
        return try {
            val locale = preferencesManager.locale.first()
            val response = api.checkDeviceLimit(profileId, locale)
            when {
                response.isSuccessful -> Result.success(true)   // 200 → limit not reached
                response.code() == 403 -> Result.success(false) // 403 → limit reached
                else -> Result.success(true)                     // 404/other → don't block
            }
        } catch (e: Exception) {
            // Don't block the user if the limit check itself fails
            Result.success(true)
        }
    }
}
