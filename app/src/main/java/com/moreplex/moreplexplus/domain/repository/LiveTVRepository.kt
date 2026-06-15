package com.moreplex.moreplexplus.domain.repository

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.ChannelPagination
import com.moreplex.moreplexplus.domain.model.LiveChannel
import com.moreplex.moreplexplus.domain.model.LiveChannelCategory
import kotlinx.coroutines.flow.Flow

interface LiveTVRepository {
    suspend fun getLiveChannels(
        category: String? = null,
        page: Int = 1,
        slug: String? = null,
        countryCode: String? = null
    ): Flow<Resource<Pair<List<LiveChannel>, ChannelPagination?>>>
    
    suspend fun getChannelCategories(): Flow<Resource<List<LiveChannelCategory>>>
    
    suspend fun getChannelBySlug(slug: String): Result<LiveChannel>
}
