package com.moreplex.moreplexplus.presentation.more

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import java.util.Calendar

data class MenuItem(
    val title: String,
    val icon: ImageVector,
    val route: String,
    val showDivider: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreMenuBottomSheet(
    currentProfileName: String,
    profileImageUrl: String?,
    onMenuItemClick: (String) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState,
    modifier: Modifier = Modifier
) {
    val menuItems = listOf(
        MenuItem(com.moreplex.moreplexplus.core.i18n.tr("NavBar.switch_profile"), Icons.Default.SwapHoriz, "switch_profile"),
        MenuItem(com.moreplex.moreplexplus.core.i18n.tr("NavBar.my_profile"), Icons.Default.Person, "my_profile", showDivider = true),
        MenuItem(com.moreplex.moreplexplus.core.i18n.tr("NavBar.account_settings"), Icons.Default.Settings, "account_settings"),
        MenuItem(com.moreplex.moreplexplus.core.i18n.tr("all_movies"), Icons.Default.Movie, "all_movies"),
        MenuItem(com.moreplex.moreplexplus.core.i18n.tr("NavBar.my_list"), Icons.Default.Favorite, "my_list"),
        MenuItem(com.moreplex.moreplexplus.core.i18n.tr("play_offline"), Icons.Default.FolderOpen, "offline_movies"),
        MenuItem(com.moreplex.moreplexplus.core.i18n.tr("NavBar.dish_tv"), Icons.Default.SettingsInputAntenna, "dish_tv"),
        MenuItem(com.moreplex.moreplexplus.core.i18n.tr("contact_us"), Icons.Default.Help, "contact_us", showDivider = true),
        MenuItem(com.moreplex.moreplexplus.core.i18n.tr("log_out"), Icons.Default.Logout, "logout")
    )
    val context = androidx.compose.ui.platform.LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Black,
        shape = RoundedCornerShape(0.dp),
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Header with close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
            }

            // Profile Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onMenuItemClick("switch_profile") }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Profile Image
                if (profileImageUrl != null) {
                    Image(
                        painter = rememberAsyncImagePainter(profileImageUrl),
                        contentDescription = com.moreplex.moreplexplus.core.i18n.tr("profile"),
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = CircleShape,
                        color = Color(0xFF1E1E1E)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = com.moreplex.moreplexplus.core.i18n.tr("profile"),
                            tint = Color.White,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Column {
                    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                        in 0..11 -> com.moreplex.moreplexplus.core.i18n.tr("good_morning")
                        in 12..16 -> com.moreplex.moreplexplus.core.i18n.tr("good_afternoon")
                        else -> com.moreplex.moreplexplus.core.i18n.tr("good_evening")
                    }
                    Text(
                        text = "Hello $currentProfileName,",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = greeting,
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            }

            Divider(color = Color(0xFF333333))

            // Menu Items
            LazyColumn(
                modifier = Modifier.weight(1f)
            ) {
                items(menuItems) { item ->
                    MenuItemRow(
                        item = item,
                        onClick = {
                            if (item.route == "dish_tv") {
                                // Open the DISH TV site externally (matches frontend's external link)
                                try {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("http://www.moreplextv.com/")
                                        )
                                    )
                                } catch (_: Exception) { }
                            } else {
                                onMenuItemClick(item.route)
                            }
                        }
                    )
                    if (item.showDivider) {
                        Divider(
                            color = Color(0xFF333333),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItemRow(
    item: MenuItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = if (item.route == "logout") Color(0xFFE50914) else Color.White,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = item.title,
            fontSize = 16.sp,
            color = if (item.route == "logout") Color(0xFFE50914) else Color.White,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color.Gray,
            modifier = Modifier.size(20.dp)
        )
    }
}
