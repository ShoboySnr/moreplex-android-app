package com.moreplex.moreplexplus.domain.usecase.movie

import com.moreplex.moreplexplus.domain.model.AdBanner
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import javax.inject.Inject

class GetAdBannersUseCase @Inject constructor(
    private val repository: MovieRepository
) {
    suspend operator fun invoke(): Result<List<AdBanner>> = repository.getAdBanners()
}
