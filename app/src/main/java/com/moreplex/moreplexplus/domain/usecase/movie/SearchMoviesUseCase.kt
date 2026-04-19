package com.moreplex.moreplexplus.domain.usecase.movie

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SearchMoviesUseCase @Inject constructor(
    private val repository: MovieRepository
) {
    suspend operator fun invoke(query: String): Flow<Resource<List<Movie>>> {
        return repository.searchMovies(query)
    }
}
