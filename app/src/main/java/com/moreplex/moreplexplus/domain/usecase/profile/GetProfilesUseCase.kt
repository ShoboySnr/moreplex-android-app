package com.moreplex.moreplexplus.domain.usecase.profile

import com.moreplex.moreplexplus.domain.model.Profile
import com.moreplex.moreplexplus.domain.repository.ProfileRepository
import javax.inject.Inject

class GetProfilesUseCase @Inject constructor(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(): Result<List<Profile>> {
        return repository.getProfiles()
    }
}
