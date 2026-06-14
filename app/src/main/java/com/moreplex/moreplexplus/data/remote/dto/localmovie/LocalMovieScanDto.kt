package com.moreplex.moreplexplus.data.remote.dto.localmovie

import com.google.gson.annotations.SerializedName

/** POST /local-movies/scan-from-metas — body is the raw (encrypted) movie.meta contents. */
data class ScanMetasRequest(
    @SerializedName("metas") val metas: List<String>
)

data class ScanMetasResponse(
    @SerializedName("success") val success: Boolean?,
    @SerializedName("movies") val movies: List<LocalMovieDto>?
)

data class LocalMovieDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("title") val title: String?,
    @SerializedName("slug") val slug: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("synopsis") val synopsis: String?,
    @SerializedName("duration") val duration: String?,
    @SerializedName("release_date") val releaseDate: String?,
    @SerializedName("genre") val genre: String?,
    @SerializedName("rating") val rating: String?,
    @SerializedName("type") val type: String?,
    @SerializedName("obfuscated_folder") val obfuscatedFolder: String?,
    @SerializedName("encryption_key") val encryptionKey: String?,
    @SerializedName("hls") val hls: HlsMetaDto?,
    @SerializedName("translations") val translations: Map<String, TranslationDto>?
)

data class HlsMetaDto(
    @SerializedName("folder") val folder: String?,
    @SerializedName("master_playlist") val masterPlaylist: String?,
    @SerializedName("thumbnails") val thumbnails: String?,
    @SerializedName("thumbnail_file") val thumbnailFile: String?
)

data class TranslationDto(
    @SerializedName("title") val title: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("thumbnail_file") val thumbnailFile: String?
)
