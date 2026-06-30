package com.moreplex.moreplexplus.presentation.player.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.moreplex.moreplexplus.domain.model.Movie
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import com.moreplex.moreplexplus.core.i18n.tr

@Composable
fun WatermarkOverlay(
    modifier: Modifier = Modifier,
    userEmail: String? = null
) {
    // Anti-piracy watermark — matches the frontend: "Moreplex TV • <email≤15> • <timestamp>".
    val guestLabel = tr("guest")
    val watermarkText = remember(userEmail, guestLabel) {
        val display = when {
            userEmail.isNullOrBlank() -> guestLabel
            userEmail.length > 15 -> userEmail.substring(0, 15) + "..."
            else -> userEmail
        }
        val timestamp = SimpleDateFormat("MM/dd/yyyy, hh:mm:ss a", Locale.US).format(Date())
        "Moreplex TV • $display • $timestamp"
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
                    contentDescription = tr("play"),
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

// ─── Up Next Overlay ──────────────────────────────────────────────────────────
// Shown when the current video ends. Counts down 10 seconds then auto-navigates.

@Composable
fun UpNextOverlay(
    nextMovie: Movie,
    countdownSeconds: Int = 10,
    onPlayNow: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var remaining by remember { mutableStateOf(countdownSeconds) }
    val progress by animateFloatAsState(
        targetValue = remaining.toFloat() / countdownSeconds.toFloat(),
        animationSpec = tween(durationMillis = 1000),
        label = "countdown"
    )

    LaunchedEffect(Unit) {
        while (remaining > 0) {
            delay(1000)
            remaining--
        }
        onPlayNow()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f)),
        contentAlignment = Alignment.BottomEnd
    ) {
        Card(
            modifier = Modifier
                .padding(24.dp)
                .width(280.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("up_next"),
                        fontSize = 12.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = tr("cancel"),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                // Thumbnail
                if (!nextMovie.featuredImagePath.isNullOrBlank()) {
                    AsyncImage(
                        model = nextMovie.featuredImagePath,
                        contentDescription = nextMovie.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Text(
                    text = nextMovie.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Countdown progress bar
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = Color(0xFFE50914),
                    trackColor = Color.Gray.copy(alpha = 0.3f)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = androidx.compose.ui.graphics.SolidColor(Color.Gray)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(tr("cancel"), fontSize = 13.sp)
                    }
                    Button(
                        onClick = onPlayNow,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play ($remaining)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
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
            // Cap the width so long titles actually truncate with an ellipsis.
            .widthIn(max = 240.dp)
            // Respect status bar, display cutout and the system nav bar (which sits on the
            // side in landscape) so the right-aligned title is never hidden behind them.
            .statusBarsPadding()
            .displayCutoutPadding()
            .navigationBarsPadding()
            .padding(top = 16.dp, end = 16.dp) // Align to right side
    ) {
        Text(
            text = movie.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .background(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
