package com.moreplex.moreplexplus.core.util

import com.moreplex.moreplexplus.domain.model.Episode
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EpisodeCache @Inject constructor() {
    private val cache = HashMap<Int, Episode>()

    fun put(episode: Episode) {
        cache[episode.id] = episode
    }

    fun get(episodeId: Int): Episode? = cache[episodeId]
}
