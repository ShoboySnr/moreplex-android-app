package com.moreplex.moreplexplus.presentation.modules

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.R

private data class ModuleTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val gradient: List<Color>,
    val onClick: () -> Unit
)

@Composable
fun ModulesScreen(
    onSelectOtt: () -> Unit,
    onSelectAirtime: () -> Unit,
    onSelectData: () -> Unit,
    onLogout: () -> Unit
) {
    val modules = listOf(
        ModuleTile("OTT", "Movies, series & live TV", Icons.Default.Movie,
            listOf(Color(0xFFE50914), Color(0xFF7B0A11)), onSelectOtt),
        ModuleTile("Airtime", "Top up airtime instantly", Icons.Default.PhoneAndroid,
            listOf(Color(0xFF1E88E5), Color(0xFF0D3B66)), onSelectAirtime),
        ModuleTile("Data", "Buy data bundles", Icons.Default.Wifi,
            listOf(Color(0xFF43A047), Color(0xFF14532D)), onSelectData)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.moreplexplus_logo),
                    contentDescription = "Moreplex+",
                    modifier = Modifier.height(40.dp),
                    contentScale = ContentScale.Fit
                )
                IconButton(onClick = onLogout) {
                    Icon(Icons.Default.Logout, contentDescription = "Log out", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text("Welcome", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Choose a service to get started", fontSize = 15.sp, color = Color(0xFF9CA3AF))

            Spacer(modifier = Modifier.height(28.dp))

            modules.forEach { module ->
                ModuleCard(module)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ModuleCard(module: ModuleTile) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(module.gradient))
            .clickable { module.onClick() }
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(module.icon, contentDescription = module.title, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(module.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(2.dp))
                Text(module.subtitle, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
            }
        }
    }
}
