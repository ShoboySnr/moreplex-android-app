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
        slug: String?
    ): Flow<Resource<Pair<List<LiveChannel>, ChannelPagination?>>> = flow {
        emit(Resource.Loading())
        
        try {
            val languageCode = preferencesManager.locale.first()
            android.util.Log.d("LiveTVRepository", "getLiveChannels - category: $category, page: $page, slug: $slug, languageCode: $languageCode")
            
            val response = api.getLiveChannels(
                languageCode = languageCode,
                category = category,
                page = page,
                slug = slug
            )
            
            android.util.Log.d("LiveTVRepository", "getLiveChannels - Response code: ${response.code()}")
            
            if (response.isSuccessful && response.body() != null) {
                val channelsResponse = response.body()!!
                android.util.Log.d("LiveTVRepository", "getLiveChannels - Status: ${channelsResponse.status}")
                
                val isSuccess = when (val status = channelsResponse.status) {
                    is Boolean -> status
                    is String -> status.contains("success", ignoreCase = true)
                    else -> false
                }
                
                if (isSuccess) {
                    val channelDtos = channelsResponse.data?.channels ?: emptyList()
                    val channels = channelDtos.map { mapToLiveChannel(it) }
                    
                    val pagination = channelsResponse.data?.let {
                        ChannelPagination(
                            currentPage = it.currentPage ?: 1,
                            lastPage = it.lastPage ?: 1,
                            perPage = it.perPage ?: 10,
                            total = it.total ?: 0
                        )
                    }
                    
                    android.util.Log.d("LiveTVRepository", "getLiveChannels - Found ${channels.size} channels")
                    emit(Resource.Success(Pair(channels, pagination)))
                } else {
                    android.util.Log.e("LiveTVRepository", "getLiveChannels - Status not success: ${channelsResponse.status}")
                    emit(Resource.Error(channelsResponse.status?.toString() ?: "Unknown error"))
                }
            } else {
                android.util.Log.e("LiveTVRepository", "getLiveChannels - Response not successful: ${response.code()}")
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            android.util.Log.e("LiveTVRepository", "getLiveChannels - HTTP Exception: ${e.code()}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            android.util.Log.e("LiveTVRepository", "getLiveChannels - IO Exception: ${e.message}", e)
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            android.util.Log.e("LiveTVRepository", "getLiveChannels - Exception: ${e.message}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }

    override suspend fun getChannelCategories(): Flow<Resource<List<LiveChannelCategory>>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            android.util.Log.d("LiveTVRepository", "getChannelCategories - locale: $locale")
            
            val response = api.getChannelCategories(locale)
            
            android.util.Log.d("LiveTVRepository", "getChannelCategories - Response code: ${response.code()}")
            
            if (response.isSuccessful && response.body() != null) {
                val categoriesResponse = response.body()!!
                android.util.Log.d("LiveTVRepository", "getChannelCategories - Status: ${categoriesResponse.status}")
                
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
                    android.util.Log.d("LiveTVRepository", "getChannelCategories - Found ${categories.size} categories")
                    emit(Resource.Success(categories))
                } else {
                    android.util.Log.e("LiveTVRepository", "getChannelCategories - Status not success: ${categoriesResponse.status}")
                    emit(Resource.Error(categoriesResponse.status?.toString() ?: "Unknown error"))
                }
            } else {
                android.util.Log.e("LiveTVRepository", "getChannelCategories - Response not successful: ${response.code()}")
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            android.util.Log.e("LiveTVRepository", "getChannelCategories - HTTP Exception: ${e.code()}", e)
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            android.util.Log.e("LiveTVRepository", "getChannelCategories - IO Exception: ${e.message}", e)
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            android.util.Log.e("LiveTVRepository", "getChannelCategories - Exception: ${e.message}", e)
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
            categoryName = dto.category?.name
        )
    }
}
