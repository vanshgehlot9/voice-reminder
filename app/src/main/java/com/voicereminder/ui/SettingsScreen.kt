package com.voicereminder.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.R
import com.voicereminder.data.ReminderEntity
import com.voicereminder.network.AuthManager
import com.voicereminder.ui.components.RhiviiCharacterAvatar
import com.voicereminder.ui.theme.CompanionCharacterId
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.HomeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    reminders: List<ReminderEntity> = emptyList(),
    uiState: HomeUiState = HomeUiState(),
    activeCompanionName: String = "Aria",
    favoriteCount: Int = 0,
    onNavigateToReminders: () -> Unit = {},
    onNavigateToTasks: () -> Unit = {},
    onNavigateToNotes: () -> Unit = {},
    onNavigateToCharacters: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onNavigateToMemory: () -> Unit = {},
    onOpenEditProfile: (() -> Unit)? = null,
    onOpenVoiceSettings: (() -> Unit)? = null,
    onOpenAiBehaviour: (() -> Unit)? = null,
    onOpenNotificationSettings: (() -> Unit)? = null,
    onOpenNotificationCentre: (() -> Unit)? = null,
    onOpenPrivacySecurity: (() -> Unit)? = null,
    onOpenAppSettings: (() -> Unit)? = null,
    onSetWakeWordEnabled: (Boolean) -> Unit = {},
    onSignOut: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    val profileContext = androidx.compose.ui.platform.LocalContext.current
    val profilePrefs = remember {
        profileContext.getSharedPreferences("rhivii_profile_prefs", android.content.Context.MODE_PRIVATE)
    }
    var displayName by rememberSaveable {
        mutableStateOf(profilePrefs.getString("full_name", "")?.ifBlank { "RHIVII User" } ?: "RHIVII User")
    }
    var email by rememberSaveable {
        mutableStateOf(profilePrefs.getString("email", "") ?: "")
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        displayName = profilePrefs.getString("full_name", displayName) ?: displayName
        email = profilePrefs.getString("email", email) ?: email
    }
    val voicePrefs = remember {
        profileContext.getSharedPreferences("rhivii_voice_prefs", android.content.Context.MODE_PRIVATE)
    }
    val hasMicPermission = remember {
        ContextCompat.checkSelfPermission(profileContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }
    var notificationsEnabled by rememberSaveable { mutableStateOf(true) }
    var wakeWordEnabled by rememberSaveable {
        mutableStateOf(voicePrefs.getBoolean("wake_word_enabled", false) && hasMicPermission)
    }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showPreferencesSheet by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val remindersCount = remember(reminders) { reminders.count { it.scheduledAt > 0L } }
    val tasksCount = remember(reminders) { reminders.count { !it.isCompleted } }
    val notesCount = remember(reminders) { reminders.count { it.scheduledAt == 0L } }
    val conversationsCount = remember(uiState.messages) { uiState.messages.size.coerceAtLeast(1) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))

        // ── 1. Top Header Bar ───────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.rhivii_symbol_transparent_charcoal_orange),
                    contentDescription = "RHIVII",
                    modifier = Modifier.size(30.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.width(8.dp))
                Image(
                    painter = painterResource(id = R.drawable.rhivii_wordmark_transparent_charcoal),
                    contentDescription = null,
                    modifier = Modifier
                        .height(22.dp)
                        .width(64.dp),
                    contentScale = ContentScale.Fit,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onNavigateToReminders,
                    shape = CircleShape,
                    color = RhiviiColors.SurfaceWhite,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = RhiviiColors.DeepCharcoal,
                            modifier = Modifier.size(20.dp),
                        )
                        if (reminders.any { !it.isCompleted && it.scheduledAt > 0L }) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 9.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(RhiviiColors.PrimaryOrange),
                            )
                        }
                    }
                }

                Surface(
                    onClick = { if (onOpenNotificationCentre != null) onOpenNotificationCentre() else showEditProfileDialog = true },
                    shape = CircleShape,
                    color = RhiviiColors.SecondaryCream,
                    border = BorderStroke(1.2.dp, RhiviiColors.PrimaryOrange.copy(alpha = 0.55f)),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = displayName.firstOrNull()?.uppercase() ?: "V",
                            color = RhiviiColors.PrimaryOrange,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── 2. Editorial Heading & Subtitle ─────────────────────────────────────
        Text(
            text = "Profile",
            color = RhiviiColors.TextPrimary,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = RhiviiTypography.EditorialSerif,
        )
        Spacer(Modifier.height(16.dp))

        // ── 3. Personal Information Card (Universal Pure White) ────────────────
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFEAEAEA)),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(68.dp)) {
                        RhiviiCharacterAvatar(
                            characterId = CompanionCharacterId.KABIR,
                            backdropColor = RhiviiColors.SecondaryCream,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                        )
                        Surface(
                            onClick = { if (onOpenEditProfile != null) onOpenEditProfile() else showEditProfileDialog = true },
                            shape = CircleShape,
                            color = RhiviiColors.PrimaryOrange,
                            border = BorderStroke(1.5.dp, Color.White),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = "Edit avatar",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            color = RhiviiColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RhiviiTypography.EditorialSerif,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = email,
                            color = RhiviiColors.TextSecondary,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    OutlinedButton(
                        onClick = { if (onOpenEditProfile != null) onOpenEditProfile() else showEditProfileDialog = true },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = RhiviiColors.SurfaceWhite,
                            contentColor = RhiviiColors.TextPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = RhiviiColors.PrimaryOrange,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Edit Profile", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── 4. Productivity Statistics Row ──────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard(
                icon = Icons.Outlined.CalendarMonth,
                iconTint = Color(0xFFC96A2E),
                cardTint = Color.White,
                count = remindersCount,
                label = "Reminders",
                onClick = onNavigateToReminders,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                icon = Icons.Outlined.CheckCircle,
                iconTint = Color(0xFF258653),
                cardTint = Color.White,
                count = tasksCount,
                label = "Tasks",
                onClick = onNavigateToTasks,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                icon = Icons.Outlined.Description,
                iconTint = Color(0xFF3977A8),
                cardTint = Color.White,
                count = notesCount,
                label = "Notes",
                onClick = onNavigateToNotes,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                icon = Icons.Outlined.ChatBubbleOutline,
                iconTint = Color(0xFFC96A2E),
                cardTint = Color.White,
                count = conversationsCount,
                label = "Chats",
                onClick = onNavigateToHistory,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(22.dp))

        // ── 5. My AI Experience ─────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = RhiviiColors.PrimaryOrange,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "My AI Experience",
                    color = RhiviiColors.TextPrimary,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onNavigateToCharacters)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "See all",
                    color = RhiviiColors.PrimaryOrange,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = RhiviiColors.PrimaryOrange,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiExperienceChip(
                icon = Icons.Outlined.Group,
                label = "Default\n$activeCompanionName",
                onClick = onNavigateToCharacters,
            )
            AiExperienceChip(
                icon = Icons.Outlined.FavoriteBorder,
                label = "Favourites\n($favoriteCount)",
                onClick = onNavigateToCharacters,
            )
            AiExperienceChip(
                icon = Icons.Outlined.Tune,
                label = "Personalisation\nPreferences",
                onClick = { if (onOpenAiBehaviour != null) onOpenAiBehaviour() else showPreferencesSheet = true },
            )
            AiExperienceChip(
                icon = Icons.Outlined.Layers,
                label = "AI\nMemory",
                onClick = onNavigateToMemory,
            )
            AiExperienceChip(
                icon = Icons.Outlined.ChatBubbleOutline,
                label = "Conversation\nHistory",
                onClick = onNavigateToHistory,
            )
        }

        Spacer(Modifier.height(18.dp))

        // ── 5b. Quick Actions ───────────────────────────────────────────────────
        Text(
            text = "Quick Actions",
            color = Color(0xFF252525),
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiExperienceChip(
                icon = Icons.Outlined.DarkMode,
                label = "Theme",
                onClick = { if (onOpenAppSettings != null) onOpenAppSettings() else showPreferencesSheet = true },
                modifier = Modifier.weight(1f),
            )
            AiExperienceChip(
                icon = Icons.Outlined.Language,
                label = "Language",
                onClick = { if (onOpenAppSettings != null) onOpenAppSettings() else showPreferencesSheet = true },
                modifier = Modifier.weight(1f),
            )
            AiExperienceChip(
                icon = Icons.Outlined.Download,
                label = "Export",
                onClick = { if (onOpenPrivacySecurity != null) onOpenPrivacySecurity() else onNavigateToMemory() },
                modifier = Modifier.weight(1f),
            )
            AiExperienceChip(
                icon = Icons.Outlined.Backup,
                label = "Backup",
                onClick = { if (onOpenAppSettings != null) onOpenAppSettings() else showPreferencesSheet = true },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(18.dp))

        // ── 6. Settings Sections ────────────────────────────────────────────────
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileSettingCard(
                icon = Icons.Outlined.Person,
                title = "Account",
                subtitle = "Edit profile & personal details",
                onClick = { if (onOpenEditProfile != null) onOpenEditProfile() else showEditProfileDialog = true },
            )
            ProfileSettingCard(
                icon = Icons.Outlined.Mic,
                title = "Voice & AI",
                subtitle = when {
                    !hasMicPermission -> "Microphone permission needed"
                    wakeWordEnabled -> "Wake-word active · Voice assistant ready"
                    else -> "Tap-to-talk mode"
                },
                onClick = { if (onOpenVoiceSettings != null) onOpenVoiceSettings() else showVoiceSheet = true },
            )
            ProfileSettingCard(
                icon = Icons.Outlined.Notifications,
                title = "Notifications",
                subtitle = if (notificationsEnabled) "Reminders, tasks and daily summaries on" else "Notifications paused",
                onClick = { if (onOpenNotificationSettings != null) onOpenNotificationSettings() else showNotificationsSheet = true },
            )
            ProfileSettingCard(
                icon = Icons.Outlined.Shield,
                title = "Privacy & Security",
                subtitle = "Manage memory, chat history and permissions",
                onClick = { if (onOpenPrivacySecurity != null) onOpenPrivacySecurity() else onNavigateToMemory() },
            )
            ProfileSettingCard(
                icon = Icons.Outlined.Tune,
                title = "App Preferences",
                subtitle = "Pure White theme, default screen & language",
                onClick = { if (onOpenAppSettings != null) onOpenAppSettings() else showPreferencesSheet = true },
            )
            ProfileSettingCard(
                icon = Icons.Outlined.Storage,
                title = "Data & Storage",
                subtitle = "Offline data, export, cache and storage info",
                onClick = { if (onOpenAppSettings != null) onOpenAppSettings() else showPreferencesSheet = true },
            )
            ProfileSettingCard(
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                title = "Help & Support",
                subtitle = "FAQs, user guide & contact support",
                onClick = { showHelpDialog = true },
            )
            ProfileSettingCard(
                icon = Icons.Outlined.Info,
                title = "About RHIVII",
                subtitle = "Version, privacy policy & licences",
                onClick = { showAboutDialog = true },
            )
        }

        Spacer(Modifier.height(18.dp))

        // ── 7. Sign Out Button (With Confirmation) ──────────────────────────────
        Surface(
            onClick = { showSignOutConfirm = true },
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFEAEAEA)),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = "Sign Out",
                    tint = Color(0xFFC94B32),
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Sign Out",
                    color = Color(0xFFC94B32),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    // ── Sign Out Confirmation Dialog ────────────────────────────────────────
    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Sign Out?",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF252525),
                )
            },
            text = {
                Text(
                    text = "You will need to sign in again to sync your RHIVII data.",
                    color = Color(0xFF6B6B6B),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        AuthManager.clear()
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC84444)),
                ) {
                    Text("Sign Out", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text("Cancel", color = Color(0xFF6B6B6B))
                }
            },
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = Color.White,
            title = { Text("Help & Support", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "Need help with voice reminders, companions, or offline sync? Check Privacy & Security for permissions or contact RHIVII support.",
                    color = Color(0xFF6B6B6B),
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Close", color = Color(0xFFC96A2E))
                }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = Color.White,
            title = { Text("About RHIVII", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "RHIVII — Personal AI Companion & Productivity App.\nUses on-device preferences, Android Speech & Notification APIs, and Material Symbols.",
                    color = Color(0xFF6B6B6B),
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = Color(0xFFC96A2E))
                }
            },
        )
    }

    // ── Edit Profile Dialog ─────────────────────────────────────────────────────
    if (showEditProfileDialog) {
        var nameDraft by remember { mutableStateOf(displayName) }
        var emailDraft by remember { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = RhiviiColors.WarmIvory,
            title = {
                Text(
                    text = "Edit Profile",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.Bold,
                    color = RhiviiColors.TextPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RhiviiColors.PrimaryOrange,
                            focusedLabelColor = RhiviiColors.PrimaryOrange,
                        ),
                    )
                    OutlinedTextField(
                        value = emailDraft,
                        onValueChange = { emailDraft = it },
                        label = { Text("Email") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RhiviiColors.PrimaryOrange,
                            focusedLabelColor = RhiviiColors.PrimaryOrange,
                        ),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameDraft.isNotBlank()) displayName = nameDraft.trim()
                        if (emailDraft.isNotBlank()) email = emailDraft.trim()
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = RhiviiColors.TextSecondary)
                }
            },
        )
    }

    // ── Voice & AI Sheet ────────────────────────────────────────────────────────
    if (showVoiceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVoiceSheet = false },
            containerColor = RhiviiColors.WarmIvory,
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                Text(
                    text = "Voice & AI",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = RhiviiColors.TextPrimary,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Always-on wake word", fontWeight = FontWeight.SemiBold, color = RhiviiColors.TextPrimary)
                        Text("Say 'Hey RHIVII' to activate silently", fontSize = 12.5.sp, color = RhiviiColors.TextSecondary)
                    }
                    Switch(
                        checked = wakeWordEnabled,
                        onCheckedChange = { enabled ->
                            wakeWordEnabled = enabled
                            voicePrefs.edit().putBoolean("wake_word_enabled", enabled).apply()
                            profileContext.getSharedPreferences("rhivii_voice_settings", android.content.Context.MODE_PRIVATE)
                                .edit().putBoolean("wake_word_enabled", enabled).apply()
                            onSetWakeWordEnabled(enabled)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = RhiviiColors.PrimaryOrange,
                        ),
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // ── Notifications Sheet ─────────────────────────────────────────────────────
    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = RhiviiColors.WarmIvory,
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                Text(
                    text = "Notifications",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = RhiviiColors.TextPrimary,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reminder & task alerts", fontWeight = FontWeight.SemiBold, color = RhiviiColors.TextPrimary)
                        Text("Receive spoken and push reminders on time", fontSize = 12.5.sp, color = RhiviiColors.TextSecondary)
                    }
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { notificationsEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = RhiviiColors.PrimaryOrange,
                        ),
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // ── App Preferences Sheet ───────────────────────────────────────────────────
    if (showPreferencesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPreferencesSheet = false },
            containerColor = RhiviiColors.WarmIvory,
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                Text(
                    text = "App Preferences",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = RhiviiColors.TextPrimary,
                )
                Spacer(Modifier.height(12.dp))
                Text("Theme: RHIVII Warm Ivory", color = RhiviiColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                Text("Default Companion: $activeCompanionName", color = RhiviiColors.TextSecondary, fontSize = 13.5.sp)
                Spacer(Modifier.height(6.dp))
                Text("Language: English (India)", color = RhiviiColors.TextSecondary, fontSize = 13.5.sp)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    iconTint: Color,
    cardTint: Color,
    count: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cardTint,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
        shadowElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = count.toString(),
                color = RhiviiColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                color = RhiviiColors.TextSecondary,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AiExperienceChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(88.dp),
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
        shadowElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(RhiviiColors.TintChat),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = RhiviiColors.PrimaryOrange,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                color = RhiviiColors.TextPrimary,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun ProfileSettingCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(RhiviiColors.TintChat),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = RhiviiColors.PrimaryOrange,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = RhiviiColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    color = RhiviiColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = RhiviiColors.TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
