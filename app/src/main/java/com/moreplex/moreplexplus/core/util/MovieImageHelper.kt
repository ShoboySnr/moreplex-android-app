package com.moreplex.moreplexplus.core.util

import com.moreplex.moreplexplus.data.remote.dto.movie.MovieDto

object MovieImageHelper {
    
    /**
     * Extract cover image based on current language, following the same logic as moreplex-frontend
     * Priority:
     * 1. cover_images array (filtered by language_code)
     * 2. featured_image_path
     * 3. thumbnail_path
     * 4. cover_image_url (first item)
     * 5. cover_image_path
     */
    fun extractCoverImage(movie: MovieDto, currentLang: String = "en"): String? {
        var imagePath: String? = null
        
        // 1. Try to find cover image for current language
        if (imagePath == null && currentLang.isNotEmpty() && !movie.coverImages.isNullOrEmpty()) {
            val coverImage = movie.coverImages.find { it.languageCode == currentLang }
            imagePath = coverImage?.coverPath
        }
        
        // 2. Try featured_image_path
        if (imagePath == null && !movie.featuredImagePath.isNullOrEmpty()) {
            imagePath = movie.featuredImagePath
        }
        
        // 3. Try thumbnail_path
        if (imagePath == null && !movie.thumbnailPath.isNullOrEmpty()) {
            imagePath = movie.thumbnailPath
        }
        
        // 4. Try cover_image_url (first item)
        if (imagePath == null && !movie.coverImageUrl.isNullOrEmpty()) {
            imagePath = movie.coverImageUrl.firstOrNull()
        }
        
        // 5. Try cover_image_path
        if (imagePath == null && !movie.coverImagePath.isNullOrEmpty()) {
            imagePath = movie.coverImagePath
        }
        
        return imagePath
    }
    
    /**
     * Extract movie title based on current language
     */
    fun extractMovieTitle(movie: MovieDto, currentLang: String = "en"): String {
        var movieTitle = ""
        
        // Try to find title for current language in cover_images
        if (movieTitle.isEmpty() && currentLang.isNotEmpty() && !movie.coverImages.isNullOrEmpty()) {
            val translation = movie.coverImages.find { it.languageCode == currentLang }
            movieTitle = translation?.title ?: ""
        }
        
        // Fallback to default title
        if (movieTitle.isEmpty()) {
            movieTitle = movie.title
        }
        
        return movieTitle
    }
    
    /**
     * Extract movie description based on current language
     */
    fun extractMovieDescription(movie: MovieDto, currentLang: String = "en"): String? {
        var movieDescription: String? = null
        
        // Try to find description for current language in cover_images
        if (movieDescription == null && currentLang.isNotEmpty() && !movie.coverImages.isNullOrEmpty()) {
            val translation = movie.coverImages.find { it.languageCode == currentLang }
            movieDescription = translation?.description
        }
        
        // Fallback to default description
        if (movieDescription == null) {
            movieDescription = movie.description
        }
        
        return movieDescription
    }
    
    /**
     * Extract featured image based on current language
     */
    fun extractFeaturedImage(movie: MovieDto, currentLang: String = "en"): String? {
        var imagePath: String? = null
        
        // Try to find featured image for current language
        if (imagePath == null && currentLang.isNotEmpty() && !movie.featuredImages.isNullOrEmpty()) {
            val featuredImage = movie.featuredImages.find { it.languageCode == currentLang }
            imagePath = featuredImage?.imagePath
        }
        
        // Fallback to default featured_image_path
        if (imagePath == null && !movie.featuredImagePath.isNullOrEmpty()) {
            imagePath = movie.featuredImagePath
        }
        
        return imagePath
    }
}
