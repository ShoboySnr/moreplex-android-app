package com.moreplex.moreplexplus.presentation.welcome

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.core.i18n.tr

@Composable
fun WelcomeScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    viewModel: WelcomeViewModel = hiltViewModel()
) {
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val isLanguageDropdownExpanded by viewModel.isLanguageDropdownExpanded.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Image(
            painter = painterResource(id = com.moreplex.moreplexplus.R.drawable.browse_profiles),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
        )
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = com.moreplex.moreplexplus.R.drawable.moreplex_logo),
                contentDescription = "Moreplex+ Logo",
                modifier = Modifier
                    .height(60.dp)
                    .fillMaxWidth(0.6f),
                contentScale = ContentScale.Fit
            )
            
            Spacer(modifier = Modifier.height(40.dp))
            
            // Language Selector
            WelcomeLanguageSelector(
                viewModel = viewModel,
                selectedLanguage = selectedLanguage,
                isExpanded = isLanguageDropdownExpanded,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(40.dp))
            
            Button(
                onClick = onNavigateToLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE50914),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    tr("login"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedButton(
                onClick = onNavigateToRegister,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                ),
                border = ButtonDefaults.outlinedButtonBorder.copy(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(Color.White, Color.White))
                ),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    tr("create_account"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun WelcomeLanguageSelector(
    viewModel: WelcomeViewModel,
    selectedLanguage: String,
    isExpanded: Boolean,
    modifier: Modifier = Modifier
) {
    val languages = listOf(
        "en" to "English",
        "fr" to "Français",
        "es" to "Espanyol",
        "pt" to "Português",
        "af" to "Afrikaans",
        "am" to "Amharic",
        "ar" to "Arabic",
        "bm" to "Bambara",
        "ha" to "Hausa",
        "ig" to "Igbo",
        "rw" to "Kinyarwanda",
        "ln" to "Lingala",
        "sn" to "Shona",
        "sw" to "Swahili",
        "tw" to "Twi",
        "wo" to "Wolof",
        "xh" to "Xhosa",
        "yo" to "Yoruba",
        "zu" to "Zulu"
    )
    
    val selectedLanguageName = languages.find { it.first == selectedLanguage }?.second ?: "English"
    
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { viewModel.toggleLanguageDropdown() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White
            ),
            border = ButtonDefaults.outlinedButtonBorder.copy(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(Color.Gray, Color.Gray))
            ),
            shape = RoundedCornerShape(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedLanguageName,
                    fontSize = 16.sp,
                    color = Color.White
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = tr("select_language"),
                    tint = Color.White
                )
            }
        }
        
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { viewModel.dismissLanguageDropdown() },
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .background(Color(0xFF1E1E1E))
        ) {
            languages.forEach { (code, name) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = name,
                            color = if (code == selectedLanguage) Color(0xFFE50914) else Color.White
                        )
                    },
                    onClick = {
                        viewModel.onLanguageSelected(code)
                    },
                    modifier = Modifier.background(
                        if (code == selectedLanguage) Color(0xFF2E2E2E) else Color.Transparent
                    )
                )
            }
        }
    }
}
