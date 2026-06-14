package com.moreplex.moreplexplus.domain.model

import android.graphics.Bitmap
import android.net.Uri

data class LocalMovie(
    val slug: String,
    val title: String,
    val description: String? = null,
    val synopsis: String? = null,
    val duration: Int? = null, // in seconds
    val year: String? = null,
    val genre: String? = null,
    val censor: String? = null,
    val rating: String? = null,
    val audio: String? = null,
    val subtitle: String? = null,
    val cast: String? = null,
    val director: String? = null,
    val type: String? = null, // "movie", "episode", etc.
    
    // Encrypted movie specific fields
    val isEncrypted: Boolean = true,
    val obfuscatedFolder: String,
    val originalFolder: String? = null,
    val metaContent: String, // Encrypted metadata for key fetching
    
    // Per-movie AES key (base64) from scan-from-metas — needed to decrypt files
    val encryptionKey: String = "",

    // HLS info
    val hlsFolder: String? = null,
    val masterPlaylist: String? = null,

    // Thumbnail
    val thumbnailPath: String? = null,
    val thumbnailUri: Uri? = null,
    val thumbnailDataUrl: String? = null,
    val thumbnailsFolder: String? = null,
    val thumbnailFile: String? = null,
    val thumbnailBitmap: Bitmap? = null,

    // Folder info
    val folderUri: Uri, // Parent folder URI
    /** content:// URI of this movie's obfuscated folder within the selected tree. */
    val movieFolderUri: Uri? = null,
    val fileSize: Long? = null,
    
    // Series info (if type == "episode")
    val seriesSlug: String? = null,
    val seriesTitle: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null
)
