package com.moreplex.moreplexplus.domain.usecase.livetv

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.LiveChannelCategory
import com.moreplex.moreplexplus.domain.repository.LiveTVRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetChannelCategoriesUseCase @Inject constructor(
    private val repository: LiveTVRepository
) {
    suspend operator fun invoke(): Flow<Resource<List<LiveChannelCategory>>> {
        return repository.getChannelCategories()
    }
}
