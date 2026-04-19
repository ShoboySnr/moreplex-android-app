package com.moreplex.moreplexplus.presentation.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.domain.model.Movie
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WatermarkOverlay(
    modifier: Modifier = Modifier
) {
    // Get user info (you can pass this from ViewModel)
    val watermarkText = remember {
        val timestamp = SimpleDateFormat("MM/dd/yyyy hh:mm:ss a", Locale.getDefault()).format(Date())
        "Moreplex TV • $timestamp"
    }
    
    // Watermark positions
    val positions = remember {
        listOf(
            Alignment.TopStart,
            Alignment.TopEnd,
            Alignment.BottomStart,
            Alignment.BottomEnd,
            Alignment.Center,
            Alignment.CenterStart,
            Alignment.CenterEnd
        )
    }
    
    var currentPositionIndex by remember { mutableStateOf(0) }
    
    // Change position every 30 seconds
    LaunchedEffect(Unit) {
        while (true) {
            delay(30000)
            currentPositionIndex = (currentPositionIndex + 1) % positions.size
        }
    }
    
    Box(
        modifier = modifier,
        contentAlignment = positions[currentPositionIndex]
    ) {
        Text(
            text = watermarkText,
            color = Color.White.copy(alpha = 0.3f),
            fontSize = 10.sp,
            modifier = Modifier
                .padding(16.dp)
                .alpha(0.3f)
        )
    }
}

@Composable
fun CenterPlayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(80.dp)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.6f)
        ) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

@Composable
fun MovieInfoOverlay(
    movie: Movie,
    duration: Long,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = movie.title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .background(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}
