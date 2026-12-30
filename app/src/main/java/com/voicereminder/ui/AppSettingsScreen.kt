package com.voicereminder.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.automirrored.outlined.Launch
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.ViewCompact
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.BuildConfig
import com.voicereminder.R
import com.voicereminder.network.VoiceboxApiClient
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private fun calculateDirBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return runCatching {
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}

private fun formatStorageBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format(Locale.getDefault(), "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppSettingsScreen(
    onOpenAiBehaviour: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenPrivacySecurity: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profilePrefs = remember { context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE) }
    val appPrefs = remember { context.getSharedPreferences("rhivii_app_settings", Context.MODE_PRIVATE) }
    val voicePrefs = remember { context.getSharedPreferences("rhivii_voice_settings", Context.MODE_PRIVATE) }

    // Appearance
    var themeMode by rememberSaveable {
        mutableStateOf(profilePrefs.getString("theme", "Light") ?: "Light")
    }
    var fontStyle by rememberSaveable {
        mutableStateOf(appPrefs.getString("font_style", "Default") ?: "Default")
    }
    var fontSize by rememberSaveable {
        mutableStateOf(appPrefs.getString("font_size", "Medium") ?: "Medium")
    }
    var layoutDensity by rememberSaveable {
        mutableStateOf(appPrefs.getString("layout_density", "Comfortable") ?: "Comfortable")
    }

    // Language & Region
    var region by rememberSaveable {
        mutableStateOf(appPrefs.getString("region", "India (en-IN)") ?: "India (en-IN)")
    }

    // Time & Date
    var timeFormat by rememberSaveable {
        mutableStateOf(profilePrefs.getString("time_format", "12-hour") ?: "12-hour")
    }
    var firstDayOfWeek by rememberSaveable {
        mutableStateOf(profilePrefs.getString("first_day", "Monday") ?: "Monday")
    }

    // App Behaviour
    var hapticFeedback by rememberSaveable {
        mutableStateOf(appPrefs.getBoolean("haptic_feedback", true))
    }
    var appAnimations by rememberSaveable {
        mutableStateOf(appPrefs.getBoolean("app_animations", true))
    }
    var autoPlayVoice by rememberSaveable {
        mutableStateOf(voicePrefs.getBoolean("speak_responses", true))
    }

    // Storage
    var cacheBytes by remember {
        mutableLongStateOf(calculateDirBytes(context.cacheDir) + calculateDirBytes(context.codeCacheDir))
    }
    var offlineBytes by remember {
        val dbBytes = calculateDirBytes(context.getDatabasePath("voice_reminder_db").parentFile)
        val filesBytes = calculateDirBytes(context.filesDir)
        mutableLongStateOf(dbBytes + filesBytes)
    }

    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var showOfflineDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showLicencesDialog by remember { mutableStateOf(false) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(4.dp))

        // ── 1. Header ───────────────────────────────────────────────────────
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RhiviiColors.DeepCharcoal)
                }
                Spacer(Modifier.width(4.dp))
                Image(
                    painter = painterResource(id = R.drawable.rhivii_symbol_transparent_charcoal_orange),
                    contentDescription = "RHIVII",
                    modifier = Modifier.size(24.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.width(6.dp))
                Image(
                    painter = painterResource(id = R.drawable.rhivii_wordmark_transparent_charcoal),
                    contentDescription = null,
                    modifier = Modifier.height(18.dp).width(54.dp),
                    contentScale = ContentScale.Fit,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App Settings",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = RhiviiColors.DeepCharcoal,
                        ),
                    )
                }

                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(RhiviiColors.SecondaryCream),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Tune, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(24.dp))
                }
            }
        }

        // ── 2. Appearance Card ──────────────────────────────────────────────
        AppSettingsCard(title = "Appearance", icon = Icons.Outlined.DarkMode) {
            AppChipSelector(
                label = "Theme",
                options = listOf("Light", "Dark", "System Default"),
                selected = themeMode,
                onSelect = {
                    themeMode = it
                    profilePrefs.edit().putString("theme", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            AppChipSelector(
                label = "App Font",
                icon = Icons.Outlined.FormatSize,
                options = listOf("Default", "Serif headings", "Sans-serif"),
                selected = fontStyle,
                onSelect = {
                    fontStyle = it
                    appPrefs.edit().putString("font_style", it).apply()
                },
            )
            AppChipSelector(
                label = "Font Size",
                options = listOf("Small", "Medium", "Large"),
                selected = fontSize,
                onSelect = {
                    fontSize = it
                    appPrefs.edit().putString("font_size", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            AppChipSelector(
                label = "Layout Density",
                icon = Icons.Outlined.ViewCompact,
                options = listOf("Compact", "Comfortable", "Spacious"),
                selected = layoutDensity,
                onSelect = {
                    layoutDensity = it
                    appPrefs.edit().putString("layout_density", it).apply()
                },
            )
        }

        // ── 3. Language & Region ────────────────────────────────────────────
        AppSettingsCard(title = "Language & Region", icon = Icons.Outlined.Language) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("App Language", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                Text(
                    text = "English (India) — only English resources are bundled in this build.",
                    fontSize = 12.sp,
                    color = RhiviiColors.TextSecondary,
                )
            }
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            AppChipSelector(
                label = "Region Format",
                icon = Icons.Outlined.Public,
                options = listOf("India (en-IN)", "United States (en-US)", "United Kingdom (en-GB)"),
                selected = region,
                onSelect = {
                    region = it
                    appPrefs.edit().putString("region", it).apply()
                },
            )
        }

        // ── 4. Time & Date ──────────────────────────────────────────────────
        AppSettingsCard(title = "Time & Date", icon = Icons.Outlined.Schedule) {
            AppChipSelector(
                label = "Time Format",
                options = listOf("12-hour", "24-hour"),
                selected = timeFormat,
                onSelect = {
                    timeFormat = it
                    profilePrefs.edit().putString("time_format", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            AppChipSelector(
                label = "First Day of Week",
                icon = Icons.Outlined.CalendarToday,
                options = listOf("Monday", "Sunday", "Saturday"),
                selected = firstDayOfWeek,
                onSelect = {
                    firstDayOfWeek = it
                    profilePrefs.edit().putString("first_day", it).apply()
                },
            )
        }

        // ── 5. App Behaviour ────────────────────────────────────────────────
        AppSettingsCard(title = "App Behaviour", icon = Icons.Outlined.Animation) {
            AppSwitchRow(
                icon = Icons.Outlined.Vibration,
                title = "Haptic Feedback",
                subtitle = "Subtle touch vibration on key actions",
                checked = hapticFeedback,
                onCheckedChange = {
                    hapticFeedback = it
                    appPrefs.edit().putBoolean("haptic_feedback", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            AppSwitchRow(
                icon = Icons.Outlined.Animation,
                title = "App Animations",
                subtitle = "Smooth transitions (keeps essential loading indicators)",
                checked = appAnimations,
                onCheckedChange = {
                    appAnimations = it
                    appPrefs.edit().putBoolean("app_animations", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            AppSwitchRow(
                icon = Icons.Outlined.RecordVoiceOver,
                title = "Auto-play Voice Replies",
                subtitle = "Speak AI assistant responses aloud via TTS",
                checked = autoPlayVoice,
                onCheckedChange = {
                    autoPlayVoice = it
                    voicePrefs.edit().putBoolean("speak_responses", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                            )
                        }
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Outlined.Launch, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(19.dp))
                    Column {
                        Text("Open RHIVII on Startup", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        Text("Android manages background & autostart permissions in System Settings", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = RhiviiColors.TextMuted)
            }
        }

        // ── 6. Storage & Data ───────────────────────────────────────────────
        AppSettingsCard(title = "Storage & Data", icon = Icons.Outlined.Storage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showClearCacheConfirm = true }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Cached, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Clear Cache", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        Text("Temporary cache: ${formatStorageBytes(cacheBytes)}", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    }
                }
                Text("Clear", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.PrimaryOrange)
            }

            HorizontalDivider(color = RhiviiColors.BorderSubtle)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showOfflineDialog = true }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Storage, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Offline Data", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        Text("Local DB & files: ${formatStorageBytes(offlineBytes)}", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = RhiviiColors.TextMuted)
            }
        }

        // ── 7. Specialised Settings Shortcuts ───────────────────────────────
        AppSettingsCard(title = "More RHIVII Settings", icon = Icons.Outlined.Tune) {
            ShortcutNavRow("AI Behaviour Settings", onOpenAiBehaviour)
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            ShortcutNavRow("Voice & Wake Word Settings", onOpenVoiceSettings)
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            ShortcutNavRow("Notification Settings", onOpenNotificationSettings)
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            ShortcutNavRow("Memory Management", onOpenMemory)
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            ShortcutNavRow("Privacy & Security", onOpenPrivacySecurity)
        }

        // ── 8. About Card ───────────────────────────────────────────────────
        AppSettingsCard(title = "About", icon = Icons.Outlined.Info) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("App Version", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                Text("v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", fontSize = 13.sp, color = RhiviiColors.TextSecondary)
            }

            OutlinedButton(
                onClick = {
                    if (isCheckingUpdate) return@OutlinedButton
                    isCheckingUpdate = true
                    updateStatus = null
                    scope.launch {
                        val statusMsg = withContext(Dispatchers.IO) {
                            runCatching {
                                val res = VoiceboxApiClient.get().healthCheck()
                                if (res.isSuccessful) {
                                    "You're on v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}). Server connection is healthy."
                                } else {
                                    "Could not verify updates (HTTP ${res.code()})."
                                }
                            }.getOrElse {
                                "Unable to check for updates while offline."
                            }
                        }
                        isCheckingUpdate = false
                        updateStatus = statusMsg
                    }
                },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isCheckingUpdate) {
                    CircularProgressIndicator(color = RhiviiColors.PrimaryOrange, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Outlined.SystemUpdate, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text("Check for Updates", color = RhiviiColors.PrimaryOrange, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }

            updateStatus?.let { msg ->
                Text(msg, fontSize = 12.sp, color = RhiviiColors.TextSecondary)
            }

            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            ShortcutNavRow("About RHIVII") { showAboutDialog = true }
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            ShortcutNavRow("Open-Source Licences") { showLicencesDialog = true }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showClearCacheConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCacheConfirm = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Clear Cache?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Clears ${formatStorageBytes(cacheBytes)} of temporary cache files. Your notes, tasks, reminders, memories, and chat history will not be deleted.",
                    color = RhiviiColors.TextSecondary,
                    fontSize = 13.5.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        context.cacheDir?.deleteRecursively()
                        context.codeCacheDir?.deleteRecursively()
                        cacheBytes = calculateDirBytes(context.cacheDir) + calculateDirBytes(context.codeCacheDir)
                        showClearCacheConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Clear Cache", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheConfirm = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    if (showOfflineDialog) {
        AlertDialog(
            onDismissRequest = { showOfflineDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Offline Data", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Locally stored data (${formatStorageBytes(offlineBytes)}) includes your Room database (reminders, tasks, notes) and saved profile image. Cloud records are not affected by local storage cleanup.",
                    color = RhiviiColors.TextSecondary,
                    fontSize = 13.5.sp,
                )
            },
            confirmButton = {
                Button(onClick = { showOfflineDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange)) {
                    Text("Close", color = Color.White)
                }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("About RHIVII", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "RHIVII (v${BuildConfig.VERSION_NAME}) is your personal AI companion for reminders, tasks, notes, and voice-assisted productivity.",
                    color = RhiviiColors.TextSecondary,
                    fontSize = 13.5.sp,
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange)) {
                    Text("Done", color = Color.White)
                }
            },
        )
    }

    if (showLicencesDialog) {
        AlertDialog(
            onDismissRequest = { showLicencesDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Open-Source Licences", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Built with Jetpack Compose, AndroidX Room, Navigation Compose, Retrofit, OkHttp, Moshi, and Rive Android Runtime.",
                    color = RhiviiColors.TextSecondary,
                    fontSize = 13.5.sp,
                )
            },
            confirmButton = {
                Button(onClick = { showLicencesDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange)) {
                    Text("Close", color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun AppSettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppChipSelector(
    label: String,
    options: List<String>,
    selected: String,
    icon: ImageVector? = null,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(16.dp))
            Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { opt ->
                val active = selected == opt
                Surface(
                    onClick = { onSelect(opt) },
                    shape = RoundedCornerShape(50),
                    color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                    border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                ) {
                    Text(
                        text = opt,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(19.dp))
            Column {
                Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                Text(subtitle, fontSize = 12.sp, color = RhiviiColors.TextSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.PrimaryOrange),
        )
    }
}

@Composable
private fun ShortcutNavRow(
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = RhiviiColors.DeepCharcoal)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = RhiviiColors.TextMuted)
    }
}
