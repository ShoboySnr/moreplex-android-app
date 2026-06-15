package com.moreplex.moreplexplus.domain.usecase.livetv

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.ChannelPagination
import com.moreplex.moreplexplus.domain.model.LiveChannel
import com.moreplex.moreplexplus.domain.repository.LiveTVRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetLiveChannelsUseCase @Inject constructor(
    private val repository: LiveTVRepository
) {
    suspend operator fun invoke(
        category: String? = null,
        page: Int = 1,
        slug: String? = null,
        countryCode: String? = null
    ): Flow<Resource<Pair<List<LiveChannel>, ChannelPagination?>>> {
        return repository.getLiveChannels(category, page, slug, countryCode)
    }
}
