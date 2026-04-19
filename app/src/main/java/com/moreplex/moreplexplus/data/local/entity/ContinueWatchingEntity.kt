package com.moreplex.moreplexplus.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "continue_watching")
data class ContinueWatchingEntity(
    @PrimaryKey
    val id: Int,
    val movieId: Int,
    val progress: Int,
    val duration: Int,
    val profileId: String,
    val cachedAt: Long
)

data class ContinueWatchingWithMovie(
    @Embedded
    val continueWatching: ContinueWatchingEntity,
    @Embedded(prefix = "movie_")
    val movie: MovieEntity
)
