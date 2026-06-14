package com.moreplex.moreplexplus.presentation.player.offline

import android.net.Uri
import com.moreplex.moreplexplus.domain.model.LocalMovie

/**
 * In-memory hand-off for offline playback: the list screen resolves the selected movie's
 * HLS files (name → content URI) and stashes them here before navigating to the player,
 * since these (URIs + key) can't be passed as navigation route arguments.
 */
object LocalMovieCache {
    @Volatile var selected: LocalMovie? = null
    @Volatile var hlsFiles: Map<String, Uri> = emptyMap()
}
