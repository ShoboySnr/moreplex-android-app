package com.moreplex.moreplexplus.presentation.profiles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.domain.model.Profile

data class ProfileLanguage(
    val code: String,
    val name: String
)

val languages = listOf(
    ProfileLanguage("en", "English"),
    ProfileLanguage("fr", "Français"),
    ProfileLanguage("es", "Espanyol"),
    ProfileLanguage("pt", "Português"),
    ProfileLanguage("af", "Afrikaans"),
    ProfileLanguage("am", "Amharic"),
    ProfileLanguage("ar", "Arabic"),
    ProfileLanguage("bm", "Bambara"),
    ProfileLanguage("ha", "Hausa"),
    ProfileLanguage("ig", "Igbo"),
    ProfileLanguage("rw", "Kinyarwanda"),
    ProfileLanguage("ln", "Lingala"),
    ProfileLanguage("sn", "Shona"),
    ProfileLanguage("sw", "Swahili"),
    ProfileLanguage("tw", "Twi"),
    ProfileLanguage("wo", "Wolof"),
    ProfileLanguage("xh", "Xhosa"),
    ProfileLanguage("yo", "Yoruba"),
    ProfileLanguage("zu", "Zulu")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageProfileScreen(
    profile: Profile? = null,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onNavigateBack: () -> Unit
) {
    var profileName by remember { mutableStateOf(profile?.name ?: "") }
    var selectedLanguage by remember { mutableStateOf("en") }
    var expandedLanguage by remember { mutableStateOf(false) }
    val isEditMode = profile != null
    val scrollState = rememberScrollState()
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030c1f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                text = if (isEditMode) "Edit Profile" else "New Profile",
                fontSize = 40.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Box(
                modifier = Modifier.size(160.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF808080))
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    if (profileName.isNotEmpty()) {
                        Text(
                            text = profileName.first().toString().uppercase(),
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = (-10).dp, y = (-10).dp)
                        .clip(CircleShape)
                        .background(Color(0xFF3A3939)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Change Picture",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "User name",
                    fontSize = 14.sp,
                    color = Color(0xFFA7ADB7)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    placeholder = { Text("Username", color = Color(0xFFA7ADB7)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFFA7ADB7),
                        unfocusedTextColor = Color(0xFFA7ADB7),
                        focusedBorderColor = Color(0xFF4B5563),
                        unfocusedBorderColor = Color(0xFF4B5563),
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        cursorColor = Color(0xFFA7ADB7)
                    ),
                    shape = RoundedCornerShape(4.dp)
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "Language",
                    fontSize = 14.sp,
                    color = Color(0xFFA7ADB7)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                ExposedDropdownMenuBox(
                    expanded = expandedLanguage,
                    onExpandedChange = { expandedLanguage = !expandedLanguage }
                ) {
                    OutlinedTextField(
                        value = languages.find { it.code == selectedLanguage }?.name ?: "Select your language",
                        onValueChange = { },
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFFA7ADB7),
                            unfocusedTextColor = Color(0xFFA7ADB7),
                            focusedBorderColor = Color(0xFF4B5563),
                            unfocusedBorderColor = Color(0xFF4B5563),
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedLanguage)
                        },
                        shape = RoundedCornerShape(4.dp)
                    )
                    
                    ExposedDropdownMenu(
                        expanded = expandedLanguage,
                        onDismissRequest = { expandedLanguage = false },
                        modifier = Modifier.background(Color.Black)
                    ) {
                        languages.forEach { language ->
                            DropdownMenuItem(
                                text = { Text(language.name, color = Color.White) },
                                onClick = {
                                    selectedLanguage = language.code
                                    expandedLanguage = false
                                },
                                colors = MenuDefaults.itemColors(
                                    textColor = Color.White
                                )
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { if (profileName.isNotBlank()) onSave(profileName, selectedLanguage) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        enabled = profileName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE50914),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFE50914).copy(alpha = 0.5f),
                            disabledContentColor = Color.White
                        ),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text("Save", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    
                    OutlinedButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        ),
                        border = androidx.compose.foundation.BorderStroke(2.dp, Color.White),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text("Cancel", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    
                    if (isEditMode && onDelete != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            ),
                            border = androidx.compose.foundation.BorderStroke(2.dp, Color.White),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text("Delete Profile", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
