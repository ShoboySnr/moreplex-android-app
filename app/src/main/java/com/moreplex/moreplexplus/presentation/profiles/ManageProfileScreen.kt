package com.moreplex.moreplexplus.presentation.profiles

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.moreplex.moreplexplus.domain.model.Profile
import com.moreplex.moreplexplus.core.i18n.tr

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
    profileId: Int? = null,
    onSuccess: () -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: ManageProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val browseViewModel: BrowseProfilesViewModel = hiltViewModel()
    val browseState by browseViewModel.state.collectAsStateWithLifecycle()
    
    // Find profile if editing
    val profile = remember(profileId, browseState.profiles) {
        profileId?.let { id ->
            browseState.profiles.find { it.id == id }
        }
    }
    
    var profileName by remember(profile) { mutableStateOf(profile?.name ?: "") }
    var selectedLanguage by remember { mutableStateOf("en") }
    var expandedLanguage by remember { mutableStateOf(false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    val isEditMode = profile != null
    val scrollState = rememberScrollState()
    
    // Load profiles if editing
    LaunchedEffect(profileId) {
        if (profileId != null) {
        }
    }
    
    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
        }
    }
    
    // Handle success
    LaunchedEffect(state.success) {
        if (state.success) {
            viewModel.resetState()
            browseViewModel.loadProfiles() // Reload profiles list
            onSuccess()
        }
    }
    
    // Show error
    state.error?.let { error ->
        LaunchedEffect(error) {
            // TODO: Show snackbar or toast
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Back button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = tr("back"),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = if (isEditMode) tr("edit_profile") else tr("new_profile"),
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
                        .clickable { imagePickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = coil.request.ImageRequest.Builder(LocalContext.current)
                            .data(selectedImageUri ?: profile?.picture?.takeIf { it.isNotEmpty() })
                            .crossfade(true)
                            .placeholder(com.moreplex.moreplexplus.R.drawable.default_user)
                            .error(com.moreplex.moreplexplus.R.drawable.default_user)
                            .fallback(com.moreplex.moreplexplus.R.drawable.default_user)
                            .build(),
                        contentDescription = tr("profile_picture"),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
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
                        contentDescription = tr("change_picture"),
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
                    text = tr("name"),
                    fontSize = 14.sp,
                    color = Color(0xFFA7ADB7)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    placeholder = { Text(tr("name"), color = Color(0xFFA7ADB7)) },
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
                    text = tr("language"),
                    fontSize = 14.sp,
                    color = Color(0xFFA7ADB7)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                ExposedDropdownMenuBox(
                    expanded = expandedLanguage,
                    onExpandedChange = { expandedLanguage = !expandedLanguage }
                ) {
                    OutlinedTextField(
                        value = languages.find { it.code == selectedLanguage }?.name ?: tr("select_language"),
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
                        onClick = {
                            if (profileName.isNotBlank()) {
                                if (isEditMode && profile != null) {
                                    viewModel.updateProfile(
                                        id = profile.id,
                                        name = profileName,
                                        language = selectedLanguage,
                                        pictureUri = selectedImageUri
                                    )
                                } else {
                                    viewModel.createProfile(
                                        name = profileName,
                                        language = selectedLanguage,
                                        pictureUri = selectedImageUri
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        enabled = profileName.isNotBlank() && !state.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE50914),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFE50914).copy(alpha = 0.5f),
                            disabledContentColor = Color.White
                        ),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(tr("save"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    if (isEditMode && profile != null) {
                        OutlinedButton(
                            onClick = {
                                viewModel.deleteProfile(profile.id)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            enabled = !state.isLoading,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            ),
                            border = androidx.compose.foundation.BorderStroke(2.dp, Color.White),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(tr("delete_profile"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
