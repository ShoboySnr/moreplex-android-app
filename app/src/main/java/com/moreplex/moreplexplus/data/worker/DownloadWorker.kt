package com.moreplex.moreplexplus.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moreplex.moreplexplus.domain.repository.DownloadRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class DownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: DownloadRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val movieId = inputData.getInt(KEY_MOVIE_ID, -1)
        if (movieId < 0) return Result.failure()
        val slug = inputData.getString(KEY_SLUG) ?: ""
        val title = inputData.getString(KEY_TITLE) ?: ""
        val poster = inputData.getString(KEY_POSTER)
        val quality = inputData.getString(KEY_QUALITY) ?: "720p"

        val ok = repository.performDownload(movieId, slug, title, poster, quality)
        return if (ok) Result.success() else Result.failure()
    }

    companion object {
        const val KEY_MOVIE_ID = "movie_id"
        const val KEY_SLUG = "slug"
        const val KEY_TITLE = "title"
        const val KEY_POSTER = "poster"
        const val KEY_QUALITY = "quality"
    }
}
