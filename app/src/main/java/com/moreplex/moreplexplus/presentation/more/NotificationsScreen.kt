package com.moreplex.moreplexplus.presentation.more

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.core.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBackClick: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    LaunchedEffect(Unit) {
        viewModel.loadNotificationSettings()
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tr("notifications"),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = tr("back"),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black
                )
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = tr("notification_channels"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            item {
                NotificationToggleCard(
                    title = "Email Notifications",
                    description = "Receive notifications via email",
                    icon = Icons.Default.Email,
                    checked = uiState.settings?.emailNotifications ?: false,
                    onCheckedChange = { /* TODO: Update individual setting */ }
                )
            }
            
            item {
                NotificationToggleCard(
                    title = "Push Notifications",
                    description = "Receive push notifications on your device",
                    icon = Icons.Default.Notifications,
                    checked = uiState.settings?.pushNotifications ?: false,
                    onCheckedChange = { /* TODO: Update individual setting */ }
                )
            }
            
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tr("notification_types"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            item {
                NotificationToggleCard(
                    title = "New Releases",
                    description = "Get notified about new movies and shows",
                    icon = Icons.Default.NewReleases,
                    checked = uiState.settings?.newReleases ?: false,
                    onCheckedChange = { /* TODO: Update individual setting */ }
                )
            }
            
            item {
                NotificationToggleCard(
                    title = "Recommendations",
                    description = "Receive personalized recommendations",
                    icon = Icons.Default.Recommend,
                    checked = uiState.settings?.recommendations ?: false,
                    onCheckedChange = { /* TODO: Update individual setting */ }
                )
            }
            
            item {
                NotificationToggleCard(
                    title = "Promotions & Offers",
                    description = "Get updates about special offers",
                    icon = Icons.Default.LocalOffer,
                    checked = uiState.settings?.promotions ?: false,
                    onCheckedChange = { /* TODO: Update individual setting */ }
                )
            }
            
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        // TODO: Collect all settings and save
                        // viewModel.updateNotificationSettings(...)
                    },
                    enabled = !uiState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE50914)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = tr("save_preferences"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationToggleCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFE50914),
                modifier = Modifier.size(22.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = description,
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
            
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFFE50914),
                    uncheckedThumbColor = Color.Gray,
                    uncheckedTrackColor = Color(0xFF2A2A2A)
                )
            )
        }
    }
}
