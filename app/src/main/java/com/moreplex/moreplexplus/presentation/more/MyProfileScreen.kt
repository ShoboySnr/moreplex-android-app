package com.moreplex.moreplexplus.presentation.more

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.core.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyProfileScreen(
    onBackClick: () -> Unit,
    onNavigateToSetting: (String) -> Unit = {}
) {
    val items = listOf(
        ProfileMenuItem("Personal Information", "View and edit your profile details", Icons.Default.Person, "personal_information"),
        ProfileMenuItem("Device Keys", "Manage paired device activation keys", Icons.Default.Key, "device_keys"),
        ProfileMenuItem("Decoders", "Manage your set-top box decoders", Icons.Default.SettingsRemote, "decoders"),
        ProfileMenuItem("Subscription", "View your active subscription", Icons.Default.CardMembership, "subscriptions"),
        ProfileMenuItem("Reset Password", "Change your account password", Icons.Default.Lock, "reset_password")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("my_profile"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = tr("back"), tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items) { item ->
                ProfileMenuCard(item = item, onClick = { onNavigateToSetting(item.route) })
            }
        }
    }
}

@Composable
private fun ProfileMenuCard(
    item: ProfileMenuItem,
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
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF2A2A2A)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = Color(0xFFE50914),
                    modifier = Modifier.padding(12.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                Text(text = item.description, fontSize = 12.sp, color = Color.Gray)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
        }
    }
}

private data class ProfileMenuItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val route: String
)
