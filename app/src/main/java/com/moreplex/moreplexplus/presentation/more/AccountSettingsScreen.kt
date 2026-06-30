package com.moreplex.moreplexplus.presentation.more

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsScreen(
    onBackClick: () -> Unit,
    onNavigateToSetting: (String) -> Unit = {},
    onSwitchProfile: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val settingsItems = listOf(
        SettingItem(com.moreplex.moreplexplus.core.i18n.tr("profile_information"), com.moreplex.moreplexplus.core.i18n.tr("profile_subtitle"), Icons.Default.Person, "personal_information"),
        SettingItem(com.moreplex.moreplexplus.core.i18n.tr("NavBar.language"), com.moreplex.moreplexplus.core.i18n.tr("language_subtitle"), Icons.Default.Language, "language"),
        SettingItem(com.moreplex.moreplexplus.core.i18n.tr("notification"), com.moreplex.moreplexplus.core.i18n.tr("notifications_subtitle"), Icons.Default.Notifications, "notifications"),
        SettingItem(com.moreplex.moreplexplus.core.i18n.tr("devices"), com.moreplex.moreplexplus.core.i18n.tr("account_active_sessions_subtitle"), Icons.Default.Devices, "devices"),
        SettingItem(com.moreplex.moreplexplus.core.i18n.tr("security"), com.moreplex.moreplexplus.core.i18n.tr("security_subtitle"), Icons.Default.Security, "security")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = com.moreplex.moreplexplus.core.i18n.tr("NavBar.account_settings"),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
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
                SettingItemCard(
                    item = SettingItem(
                        com.moreplex.moreplexplus.core.i18n.tr("NavBar.switch_profile"),
                        com.moreplex.moreplexplus.core.i18n.tr("switch_profile_subtitle"),
                        Icons.Default.SwapHoriz,
                        "switch_profile"
                    ),
                    onClick = onSwitchProfile
                )
            }

            items(settingsItems) { item ->
                SettingItemCard(
                    item = item,
                    onClick = { onNavigateToSetting(item.route) }
                )
            }

            item {
                SettingItemCard(
                    item = SettingItem(
                        com.moreplex.moreplexplus.core.i18n.tr("log_out"),
                        com.moreplex.moreplexplus.core.i18n.tr("signout_subtitle"),
                        Icons.Default.Logout,
                        "logout"
                    ),
                    onClick = onLogout
                )
            }
        }
    }
}

@Composable
private fun SettingItemCard(
    item: SettingItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF2A2A2A)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = Color(0xFFE50914),
                    modifier = Modifier.padding(9.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = item.description,
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

data class SettingItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val route: String
)
