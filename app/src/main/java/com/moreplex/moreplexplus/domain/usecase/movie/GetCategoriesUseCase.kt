package com.moreplex.moreplexplus.domain.usecase.movie

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Category
import com.moreplex.moreplexplus.domain.repository.MovieRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetCategoriesUseCase @Inject constructor(
    private val repository: MovieRepository
) {
    suspend operator fun invoke(): Flow<Resource<List<Category>>> {
        return repository.getCategories()
    }
}
