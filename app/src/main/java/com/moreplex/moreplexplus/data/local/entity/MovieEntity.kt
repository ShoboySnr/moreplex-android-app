package com.moreplex.moreplexplus.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey
    val id: Int,
    val title: String,
    val slug: String,
    val subtitle: String?,
    val description: String?,
    val coverImageUrl: String?,
    val trailerUrl: String?,
    val movieUrl: String?,
    val duration: String?,
    val releaseDate: String?,
    val rating: String?,
    val recentlyAdded: Boolean,
    val totalWatchTime: Int,
    val cacheType: String, // "featured", "most_watched", "recent", "coming_soon"
    val cachedAt: Long // Timestamp
)
