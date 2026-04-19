package com.moreplex.moreplexplus.presentation.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.moreplex.moreplexplus.domain.model.ContinueWatching

@Composable
fun ContinueWatchingSection(
    continueWatching: List<ContinueWatching>,
    onMovieClick: (ContinueWatching) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (continueWatching.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        // Section Title
        Text(
            text = "Continue Watching",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // Horizontal scrolling list
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(continueWatching) { watching ->
                ContinueWatchingCard(
                    continueWatching = watching,
                    onClick = { onMovieClick(watching) }
                )
            }
        }
    }
}

@Composable
fun ContinueWatchingCard(
    continueWatching: ContinueWatching,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(200.dp)
            .clickable(onClick = onClick)
    ) {
        // Movie Cover with Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
        ) {
            // Cover Image
            android.util.Log.d("ContinueWatchingCard", "Loading image for ${continueWatching.movie.title}: ${continueWatching.movie.coverImageUrl}")
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(continueWatching.movie.coverImageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = continueWatching.movie.title,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.DarkGray),
                contentScale = ContentScale.Crop,
                onError = { error ->
                    android.util.Log.e("ContinueWatchingCard", "Image load failed for ${continueWatching.movie.title}: ${error.result.throwable.message}")
                }
            )

            // Progress Bar at Bottom
            LinearProgressIndicator(
                progress = continueWatching.progressPercentage / 100f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .align(Alignment.BottomCenter),
                color = Color(0xFFE50914),
                trackColor = Color.White.copy(alpha = 0.3f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Movie Title
        Text(
            text = continueWatching.movie.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
