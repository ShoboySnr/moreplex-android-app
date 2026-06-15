package com.moreplex.moreplexplus.presentation.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.home.components.ContinueWatchingSection
import com.moreplex.moreplexplus.presentation.home.components.MovieSection
import com.moreplex.moreplexplus.presentation.home.components.MovieSectionSkeleton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.moreplex.moreplexplus.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

enum class ModuleType { MOVIES, OFFLINE_MOVIES, LIVE_TV, LEARN, AIRTIME, DATA, ELECTRICITY }

data class ServiceModule(
    val id: String,
    val nameKey: String,
    val icon: ImageVector? = null,
    val iconDrawable: Int? = null,
    val moduleType: ModuleType
)

@Composable
fun DashboardScreen(
    onModuleClick: (ModuleType) -> Unit,
    onMovieClick: (String) -> Unit = {},
    onContinueWatchingClick: (String, Int) -> Unit = { _, _ -> },
    onNavigateToNotifications: () -> Unit = {},
    onTransactionHistoryClick: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    // VTU modules (airtime/data/electricity/TV) are only shown to Nigeria users.
    val modules = remember(state.isNigeria) {
        buildList {
            add(ServiceModule("movies", "movies", icon = Icons.Default.Movie, moduleType = ModuleType.MOVIES))
            add(ServiceModule("offline_movies", "offline_movies", icon = Icons.Default.FolderOpen, moduleType = ModuleType.OFFLINE_MOVIES))
            add(ServiceModule("live_tv", "live_tv", icon = Icons.Default.LiveTv, moduleType = ModuleType.LIVE_TV))
            add(ServiceModule("learn", "learn", iconDrawable = R.drawable.icon_learn, moduleType = ModuleType.LEARN))
            if (state.isNigeria) {
                add(ServiceModule("airtime", "airtime", icon = Icons.Default.Phone, moduleType = ModuleType.AIRTIME))
                add(ServiceModule("data", "data", icon = Icons.Default.SignalCellularAlt, moduleType = ModuleType.DATA))
                add(ServiceModule("electricity", "electricity", icon = Icons.Default.Bolt, moduleType = ModuleType.ELECTRICITY))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            DashboardHeader(
                userName = state.userName,
                onTransactionHistoryClick = onTransactionHistoryClick
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = tr("what_would_you_like_to_do"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        modules.chunked(4).forEach { rowModules ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Top
                            ) {
                                rowModules.forEach { module ->
                                    ServiceModuleCard(
                                        module = module,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onModuleClick(module.moduleType) }
                                    )
                                }
                                repeat(4 - rowModules.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (state.isLoadingComingSoon) {
                    MovieSectionSkeleton(title = tr("coming_soon"))
                } else if (state.comingSoon.isNotEmpty()) {
                    MovieSection(
                        title = tr("coming_soon"),
                        movies = state.comingSoon,
                        onMovieClick = { onMovieClick(it.slug) },
                        modifier = Modifier.fillMaxWidth(),
                        showComingSoonBadge = false
                    )
                }

                if (state.isLoadingContinueWatching) {
                    MovieSectionSkeleton(title = tr("continue_watching"))
                } else if (state.continueWatching.isNotEmpty()) {
                    ContinueWatchingSection(
                        continueWatching = state.continueWatching,
                        onMovieClick = { onContinueWatchingClick(it.movie.slug, it.progress) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun DashboardHeader(
    userName: String,
    onTransactionHistoryClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "${tr("welcome_back")}, ", fontSize = 14.sp, color = Color.Gray)
            Text(
                text = userName.ifBlank { tr("user") },
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        
        Row(
            modifier = Modifier.clickable(onClick = onTransactionHistoryClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Receipt,
                contentDescription = tr("transaction_history"),
                tint = Color(0xFFE50914),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = tr("transaction_history"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFE50914)
            )
        }
    }
}

@Composable
fun ServiceModuleCard(
    module: ServiceModule,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            when {
                module.iconDrawable != null -> {
                    Image(
                        painter = painterResource(id = module.iconDrawable),
                        contentDescription = tr(module.nameKey),
                        modifier = Modifier.size(24.dp)
                    )
                }
                module.icon != null -> {
                    Icon(
                        imageVector = module.icon,
                        contentDescription = tr(module.nameKey),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = tr(module.nameKey),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 13.sp
        )
    }
}

