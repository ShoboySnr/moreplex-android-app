package com.moreplex.moreplexplus.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.moreplex.moreplexplus.data.local.entity.MovieEntity

@Dao
interface MovieDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovies(movies: List<MovieEntity>)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovie(movie: MovieEntity)
    
    @Query("SELECT * FROM movies WHERE cacheType = :cacheType ORDER BY cachedAt DESC")
    suspend fun getMoviesByType(cacheType: String): List<MovieEntity>
    
    @Query("SELECT * FROM movies WHERE id = :movieId LIMIT 1")
    suspend fun getMovieById(movieId: Int): MovieEntity?
    
    @Query("DELETE FROM movies WHERE cacheType = :cacheType")
    suspend fun deleteMoviesByType(cacheType: String)
    
    @Query("DELETE FROM movies WHERE cachedAt < :timestamp")
    suspend fun deleteOldMovies(timestamp: Long)
    
    @Query("SELECT COUNT(*) FROM movies WHERE cacheType = :cacheType")
    suspend fun getMoviesCountByType(cacheType: String): Int
}
