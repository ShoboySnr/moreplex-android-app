package com.moreplex.moreplexplus.domain.usecase.movie

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.ContinueWatching
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetContinueWatchingUseCase @Inject constructor(
    private val repository: MovieRepository
) {
    suspend operator fun invoke(profileId: String): Flow<Resource<List<ContinueWatching>>> {
        return repository.getContinueWatching(profileId)
    }
}
