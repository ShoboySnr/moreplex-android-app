package com.moreplex.moreplexplus.domain.usecase.movie

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.PaginatedMovies
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetCategoryMoviesUseCase @Inject constructor(
    private val repository: MovieRepository
) {
    suspend operator fun invoke(slug: String, page: Int = 1, perPage: Int? = null): Flow<Resource<PaginatedMovies>> {
        return repository.getCategoryMovies(slug, page, perPage)
    }
}
