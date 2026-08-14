package com.moreplex.moreplexplus.core.interaction

import com.moreplex.moreplexplus.domain.repository.MovieRepository
import com.moreplex.moreplexplus.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** App-wide, slug-keyed source of truth for like/like-count/My-List state, shared across screens. */
@Singleton
class MovieInteractionStore @Inject constructor(
    private val movieRepository: MovieRepository,
    private val userRepository: UserRepository,
) {
    private val _likedSlugs = MutableStateFlow<Set<String>>(emptySet())
    val likedSlugs: StateFlow<Set<String>> = _likedSlugs.asStateFlow()

    private val _likeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val likeCounts: StateFlow<Map<String, Int>> = _likeCounts.asStateFlow()

    private val _myListSlugs = MutableStateFlow<Set<String>>(emptySet())
    val myListSlugs: StateFlow<Set<String>> = _myListSlugs.asStateFlow()

    fun isLiked(slug: String): Boolean = _likedSlugs.value.contains(slug)
    fun likeCount(slug: String): Int? = _likeCounts.value[slug]
    fun isInList(slug: String): Boolean = _myListSlugs.value.contains(slug)

    fun seedLiked(slug: String, liked: Boolean) =
        _likedSlugs.update { if (liked) it + slug else it - slug }

    fun seedLikeCount(slug: String, count: Int) =
        _likeCounts.update { it + (slug to count) }

    fun seedInList(slug: String, inList: Boolean) =
        _myListSlugs.update { if (inList) it + slug else it - slug }

    suspend fun toggleLike(profileId: String, slug: String) {
        val wasLiked = _likedSlugs.value.contains(slug)
        setLiked(slug, !wasLiked)
        bumpCount(slug, if (wasLiked) -1 else 1)
        movieRepository.toggleLike(profileId, slug).fold(
            onSuccess = { liked -> setLiked(slug, liked) },
            onFailure = {
                setLiked(slug, wasLiked)
                bumpCount(slug, if (wasLiked) 1 else -1)
            }
        )
    }

    suspend fun toggleMyList(profileId: String, slug: String): Result<Boolean> {
        val inList = _myListSlugs.value.contains(slug)
        val result = if (inList) userRepository.removeFromMyList(profileId, slug)
                     else userRepository.addToMyList(profileId, slug)
        return result.map {
            seedInList(slug, !inList)
            !inList
        }
    }

    suspend fun addToMyList(profileId: String, slug: String): Result<Unit> =
        userRepository.addToMyList(profileId, slug).onSuccess { seedInList(slug, true) }

    private fun setLiked(slug: String, liked: Boolean) =
        _likedSlugs.update { if (liked) it + slug else it - slug }

    private fun bumpCount(slug: String, delta: Int) =
        _likeCounts.update {
            val next = ((it[slug] ?: 0) + delta).coerceAtLeast(0)
            it + (slug to next)
        }
}
