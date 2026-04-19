package com.moreplex.moreplexplus.presentation.livetvplayer.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LiveTVWatermark(
    userEmail: String?,
    userId: String?
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp
    
    var currentPositionIndex by remember { mutableStateOf(0) }
    
    val positions = remember {
        listOf(
            Pair(screenHeight * 0.05f, screenWidth * 0.02f),
            Pair(screenHeight * 0.05f, screenWidth * 0.88f),
            Pair(screenHeight * 0.85f, screenWidth * 0.02f),
            Pair(screenHeight * 0.85f, screenWidth * 0.88f),
            Pair(screenHeight * 0.45f, screenWidth * 0.45f),
            Pair(screenHeight * 0.25f, screenWidth * 0.85f),
            Pair(screenHeight * 0.65f, screenWidth * 0.05f)
        )
    }
    
    LaunchedEffect(Unit) {
        while (true) {
            delay(30000)
            currentPositionIndex = (currentPositionIndex + 1) % positions.size
        }
    }
    
    val watermarkText = remember(userEmail, userId) {
        val displayText = userEmail?.take(15) ?: "User ID: ${userId ?: "Guest"}"
        val timestamp = SimpleDateFormat("MM/dd/yyyy hh:mm:ss a", Locale.US).format(Date())
        "Moreplex TV • $displayText • $timestamp"
    }
    
    val currentPosition = positions[currentPositionIndex]
    
    Box(
        modifier = Modifier
            .offset(x = currentPosition.second, y = currentPosition.first)
    ) {
        Text(
            text = watermarkText,
            color = Color.White.copy(alpha = 0.3f),
            fontSize = 10.sp,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}
