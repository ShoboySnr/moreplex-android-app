package com.moreplex.moreplexplus.data.repository

import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.channel.LiveChannelDto
import com.moreplex.moreplexplus.domain.model.ChannelPagination
import com.moreplex.moreplexplus.domain.model.LiveChannel
import com.moreplex.moreplexplus.domain.model.LiveChannelCategory
import com.moreplex.moreplexplus.domain.repository.LiveTVRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

class LiveTVRepositoryImpl @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : LiveTVRepository {

    override suspend fun getLiveChannels(
        category: String?,
        page: Int,
        slug: String?,
        countryCode: String?
    ): Flow<Resource<Pair<List<LiveChannel>, ChannelPagination?>>> = flow {
        emit(Resource.Loading())

        try {
            val languageCode = preferencesManager.locale.first()

            val response = api.getLiveChannels(
                languageCode = languageCode,
                category = category,
                page = page,
                slug = slug,
                countryCode = countryCode
            )
            
            
            if (response.isSuccessful && response.body() != null) {
                val channelsResponse = response.body()!!
                
                android.util.Log.d("LiveTVRepo", "Response status: ${channelsResponse.status}")
                android.util.Log.d("LiveTVRepo", "Response data: ${channelsResponse.data}")
                android.util.Log.d("LiveTVRepo", "Channels count: ${channelsResponse.data?.channels?.size ?: 0}")
                
                val isSuccess = when (val status = channelsResponse.status) {
                    is Boolean -> status
                    is String -> status.contains("success", ignoreCase = true) || status == "true"
                    else -> false
                }
                
                if (isSuccess) {
                    val channelDtos = channelsResponse.data?.channels ?: emptyList()
                    android.util.Log.d("LiveTVRepo", "Mapping ${channelDtos.size} channels")
                    val channels = channelDtos.map { mapToLiveChannel(it) }
                    
                    val pagination = channelsResponse.data?.let {
                        ChannelPagination(
                            currentPage = it.currentPage ?: 1,
                            lastPage = it.lastPage ?: 1,
                            perPage = it.perPage ?: 10,
                            total = it.total ?: 0
                        )
                    }
                    
                    android.util.Log.d("LiveTVRepo", "Success: ${channels.size} channels loaded")
                    emit(Resource.Success(Pair(channels, pagination)))
                } else {
                    android.util.Log.e("LiveTVRepo", "Status check failed: ${channelsResponse.status}")
                    emit(Resource.Error(channelsResponse.status?.toString() ?: "Unknown error"))
                }
            } else {
                android.util.Log.e("LiveTVRepo", "Response failed: ${response.code()} - ${response.message()}")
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

    override suspend fun getChannelCategories(): Flow<Resource<List<LiveChannelCategory>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            
            val response = api.getChannelCategories(locale)
            
            
            if (response.isSuccessful && response.body() != null) {
                val categoriesResponse = response.body()!!
                
                val isSuccess = when (val status = categoriesResponse.status) {
                    is Boolean -> status
                    is String -> status.contains("success", ignoreCase = true)
                    else -> false
                }
                
                if (isSuccess) {
                    val categoryDtos = categoriesResponse.data ?: emptyList()
                    val categories = categoryDtos.map { dto ->
                        LiveChannelCategory(
                            id = dto.id,
                            name = dto.name,
                            slug = dto.slug
                        )
                    }
                    emit(Resource.Success(categories))
                } else {
                    emit(Resource.Error(categoriesResponse.status?.toString() ?: "Unknown error"))
                }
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

    override suspend fun getChannelBySlug(slug: String): Result<LiveChannel> {
        return try {
            val languageCode = preferencesManager.locale.first()
            val response = api.getLiveChannels(
                languageCode = languageCode,
                slug = slug,
                page = 1
            )
            
            if (response.isSuccessful && response.body() != null) {
                val channelsResponse = response.body()!!
                val channels = channelsResponse.data?.channels ?: emptyList()
                
                if (channels.isNotEmpty()) {
                    val channel = mapToLiveChannel(channels.first())
                    Result.success(channel)
                } else {
                    Result.failure(Exception("Channel not found"))
                }
            } else {
                Result.failure(Exception(response.message() ?: "Failed to load channel"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapToLiveChannel(dto: LiveChannelDto): LiveChannel {
        return LiveChannel(
            id = dto.id,
            title = dto.title,
            slug = dto.slug,
            description = dto.description,
            feed = dto.feed,
            banner = dto.banner,
            bannerFullPath = dto.bannerFullPath,
            topBannerWebsitePath = dto.topBannerWebsitePath,
            audio = dto.audio,
            censorGrading = dto.censorGrading,
            releasedDate = dto.releasedDate,
            restrictDevice = dto.restrictDevice,
            categoryId = dto.categoryId,
            categoryName = dto.category?.name,
            programs = dto.channelProgram?.map { p ->
                com.moreplex.moreplexplus.domain.model.EpgProgram(
                    id = p.id,
                    title = p.title,
                    description = p.description,
                    startTime = p.startTime,
                    endTime = p.endTime,
                    startMillis = parseEpgTime(p.startTime),
                    endMillis = parseEpgTime(p.endTime)
                )
            } ?: emptyList()
        )
    }

    // EPG times are returned as UTC "yyyy-MM-dd HH:mm:ss" (or ISO). Parse to epoch millis.
    private fun parseEpgTime(time: String?): Long? {
        if (time.isNullOrBlank()) return null
        val patterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss")
        for (pattern in patterns) {
            try {
                val sdf = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
                sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                return sdf.parse(time)?.time
            } catch (_: Exception) { }
        }
        return null
    }
}
