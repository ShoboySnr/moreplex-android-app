package com.moreplex.moreplexplus.presentation.components

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moreplex.moreplexplus.core.i18n.tr

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.moreplex.moreplexplus.R

data class Language(
    val code: String,
    val name: String
)

val availableLanguages = listOf(
    Language("en", "English"),
    Language("fr", "Français"),
    Language("af", "Afrikaans"),
    Language("yo", "Yoruba"),
    Language("ig", "Igbo"),
    Language("ha", "Hausa"),
    Language("es", "Español"),
    Language("zu", "Zulu"),
    Language("sp", "Spanish"),
    Language("xh", "Xhosa"),
    Language("ar", "العربية"),
    Language("pt", "Português"),
    Language("ln", "Lingala"),
    Language("rw", "Kinyarwanda"),
    Language("sw", "Swahili"),
    Language("am", "Amharic"),
    Language("bm", "Bambara"),
    Language("sn", "Shona"),
    Language("tw", "Twi"),
    Language("wo", "Wolof")
)

@Composable
fun AppHeader(
    onProfileClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onLogoClick: () -> Unit = {},
    unreadCount: Int = 0,
    showProfile: Boolean = true,
    modifier: Modifier = Modifier,
    languageViewModel: com.moreplex.moreplexplus.presentation.more.LanguageViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val langState by languageViewModel.uiState.collectAsStateWithLifecycle()
    val selectedLanguage = availableLanguages.find { it.code == langState.currentLocale } ?: availableLanguages[0]
    var expanded by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Get profile picture from preferences
    val preferencesManager = remember {
        com.moreplex.moreplexplus.data.local.preferences.PreferencesManager(
            context.applicationContext as android.app.Application
        )
    }
    val profilePicture by preferencesManager.profilePicture.collectAsStateWithLifecycle(initialValue = null)
    val profileName by preferencesManager.profileName.collectAsStateWithLifecycle(initialValue = null)
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.moreplex_logo),
            contentDescription = "Moreplex App",
            modifier = Modifier
                .height(40.dp)
                .wrapContentWidth()
                .clickable(onClick = onLogoClick),
            contentScale = ContentScale.Fit
        )
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Language Selector
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1E1E1E))
                        .clickable { expanded = true }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedLanguage.name,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier
                        .background(Color.Black)
                        .width(180.dp)
                        .heightIn(max = 300.dp)
                ) {
                    availableLanguages.forEach { language ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = language.name,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            },
                            onClick = {
                                expanded = false
                                // Recreate the activity so content (movie titles, descriptions, etc.)
                                // is re-fetched from the API in the newly selected language.
                                languageViewModel.selectLanguage(language.code) {
                                    (context as? android.app.Activity)?.recreate()
                                }
                            },
                            modifier = Modifier.background(
                                if (selectedLanguage.code == language.code) 
                                    Color(0xFF1E1E1E) 
                                else 
                                    Color.Transparent
                            )
                        )
                    }
                }
            }
            
            // Notification Icon with Badge
            Box(
                modifier = Modifier.clickable(onClick = onNotificationClick)
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = tr("notifications"),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-3).dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE50914)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            // Profile Icon — only shown inside the Movies & Live TV (OTT) module
            if (showProfile) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE50914))
                        .clickable(onClick = onProfileClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (!profilePicture.isNullOrBlank()) {
                        Image(
                            painter = rememberAsyncImagePainter(profilePicture),
                            contentDescription = tr("profile"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Text(
                            text = profileName?.firstOrNull()?.uppercase() ?: "U",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
