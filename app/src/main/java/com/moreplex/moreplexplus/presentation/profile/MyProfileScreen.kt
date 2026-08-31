package com.moreplex.moreplexplus.presentation.profile

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moreplex.moreplexplus.core.i18n.tr

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.rememberAsyncImagePainter

data class ProfileMenuItem(
    val title: String,
    val route: String? = null,
    val action: (() -> Unit)? = null,
    val destructive: Boolean = false
)

@Composable
fun MyProfileScreen(
    onNavigateToMenuItem: (String) -> Unit = {},
    onLogout: () -> Unit = {},
    viewModel: MyProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val items = remember {
        listOf(
            ProfileMenuItem("Personal Information", route = "personal_information"),
            ProfileMenuItem("My Subscription", route = "subscriptions"),
            ProfileMenuItem("Wallet", route = "wallet"),
            ProfileMenuItem("Account Settings", route = "account_settings"),
            ProfileMenuItem("Notifications", route = "notifications_main"),
            ProfileMenuItem("My List", route = "my_list"),
            ProfileMenuItem("Downloads", route = "downloads_screen"),
            ProfileMenuItem("Change Password", route = "reset_password"),
            ProfileMenuItem("Contact Us", route = "contact_us"),
            ProfileMenuItem("Logout", action = onLogout, destructive = true)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        ProfileHeader(
            userName = state.userName,
            userEmail = state.userEmail,
            profilePicture = state.profilePicture,
            onSwitchProfile = { onNavigateToMenuItem("switch_profile") }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            items(items) { item ->
                ProfileMenuRow(item = item) {
                    item.action?.invoke() ?: item.route?.let(onNavigateToMenuItem)
                }
                Divider(color = Color(0xFF1E1E1E), thickness = 1.dp)
            }
        }
    }
}

@Composable
private fun ProfileHeader(userName: String, userEmail: String, profilePicture: String?, onSwitchProfile: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color(0xFFE50914)),
            contentAlignment = Alignment.Center
        ) {
            if (!profilePicture.isNullOrBlank()) {
                Image(
                    painter = rememberAsyncImagePainter(profilePicture),
                    contentDescription = userName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else {
                Text(
                    text = userName.firstOrNull()?.uppercase() ?: "U",
                    fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(userName.ifBlank { "User" }, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = tr("switch_profile"),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFE50914),
            modifier = Modifier.clickable(onClick = onSwitchProfile)
        )
    }
}

@Composable
private fun ProfileMenuRow(item: ProfileMenuItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = item.title,
            fontSize = 15.sp,
            color = if (item.destructive) Color(0xFFE50914) else Color.White,
            modifier = Modifier.weight(1f)
        )
        if (!item.destructive) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
