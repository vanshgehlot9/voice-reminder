package com.voicereminder.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.voicereminder.R
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private const val NOTIF_PREFS = "rhivii_notification_prefs"

private fun formatMinutesOfDay(minutes: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, minutes / 60)
        set(Calendar.MINUTE, minutes % 60)
    }
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(NOTIF_PREFS, Context.MODE_PRIVATE) }

    var osNotificationsEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    var postPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        postPermissionGranted = granted
        osNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    // General
    var masterEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("master_enabled", true)) }
    var soundMode by rememberSaveable { mutableStateOf(prefs.getString("sound_mode", "Default") ?: "Default") }
    var vibrationEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("vibration_enabled", true)) }

    // Reminders & Tasks
    var remindersEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("reminders_enabled", true)) }
    var tasksEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("tasks_enabled", true)) }
    var alertOffsetMinutes by rememberSaveable { mutableIntStateOf(prefs.getInt("alert_offset_min", 0)) }
    var showCustomOffsetDialog by remember { mutableStateOf(false) }

    // Chat & Voice
    var chatRepliesEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("chat_replies_enabled", true)) }
    var voiceEventsEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("voice_events_enabled", true)) }

    // Notes & Other
    var notesUpdatesEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("notes_enabled", true)) }
    var tipsEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("tips_enabled", false)) }
    var productUpdatesEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("product_updates_enabled", false)) }

    // Do Not Disturb (Quiet Hours)
    var dndEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("dnd_enabled", false)) }
    var dndStartMin by rememberSaveable { mutableIntStateOf(prefs.getInt("dnd_start_min", 22 * 60)) }
    var dndEndMin by rememberSaveable { mutableIntStateOf(prefs.getInt("dnd_end_min", 7 * 60)) }
    var dndDays by rememberSaveable {
        val saved = prefs.getString("dnd_days", "Mon,Tue,Wed,Thu,Fri,Sat,Sun") ?: "Mon,Tue,Wed,Thu,Fri,Sat,Sun"
        mutableStateOf(saved.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet())
    }

    var showResetConfirm by remember { mutableStateOf(false) }
    var activeRingtone by remember { mutableStateOf<Ringtone?>(null) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            activeRingtone?.stop()
            activeRingtone = null
        }
    }

    val tzLabel = remember { TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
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

                TextButton(onClick = { showResetConfirm = true }) {
                    Text("Reset", color = RhiviiColors.PrimaryOrange, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Notification Settings",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            color = RhiviiColors.DeepCharcoal,
                        ),
                    )
                }

                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(RhiviiColors.SecondaryCream),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (masterEnabled && osNotificationsEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                        contentDescription = null,
                        tint = RhiviiColors.PrimaryOrange,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        // ── 2. General Notifications ────────────────────────────────────────
        NotifSectionCard(title = "General Notifications", icon = Icons.Outlined.NotificationsActive) {
            NotifSwitchRow(
                title = "Allow Notifications",
                subtitle = if (osNotificationsEnabled && postPermissionGranted) {
                    "System notifications enabled"
                } else {
                    "System permission required"
                },
                checked = masterEnabled && osNotificationsEnabled && postPermissionGranted,
                onCheckedChange = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !postPermissionGranted) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    masterEnabled = enabled
                    prefs.edit().putBoolean("master_enabled", enabled).apply()
                },
            )

            if (!osNotificationsEnabled || !postPermissionGranted) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open Android Notification Settings", color = RhiviiColors.PrimaryOrange, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalDivider(color = RhiviiColors.BorderSubtle)

            // Sound selection + preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                    Text("Notification Sound", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                }
                Surface(
                    onClick = {
                        if (isPreviewPlaying) {
                            activeRingtone?.stop()
                            isPreviewPlaying = false
                        } else if (soundMode != "Silent") {
                            val type = if (soundMode == "Alarm Tone") RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION
                            val uri = RingtoneManager.getDefaultUri(type)
                            val ringtone = RingtoneManager.getRingtone(context, uri)
                            activeRingtone = ringtone
                            ringtone?.play()
                            isPreviewPlaying = true
                        }
                    },
                    shape = CircleShape,
                    color = RhiviiColors.SecondaryCream,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = "Preview sound",
                            tint = RhiviiColors.PrimaryOrange,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Default", "Alarm Tone", "Silent").forEach { mode ->
                    val active = soundMode == mode
                    Surface(
                        onClick = {
                            soundMode = mode
                            prefs.edit().putString("sound_mode", mode).apply()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                        border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                    ) {
                        Text(
                            text = mode,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = RhiviiColors.BorderSubtle)

            NotifSwitchRow(
                title = "Vibration",
                subtitle = "Vibrate on reminders and alerts",
                icon = Icons.Outlined.Vibration,
                checked = vibrationEnabled,
                onCheckedChange = {
                    vibrationEnabled = it
                    prefs.edit().putBoolean("vibration_enabled", it).apply()
                },
            )
        }

        // ── 3. Reminders & Tasks ────────────────────────────────────────────
        NotifSectionCard(title = "Reminders & Tasks", icon = Icons.AutoMirrored.Outlined.EventNote) {
            NotifSwitchRow(
                title = "Reminders",
                subtitle = "Alerts for scheduled reminders",
                checked = remindersEnabled,
                onCheckedChange = {
                    remindersEnabled = it
                    prefs.edit().putBoolean("reminders_enabled", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            NotifSwitchRow(
                title = "Tasks",
                subtitle = "Due-date and deadline alerts",
                checked = tasksEnabled,
                onCheckedChange = {
                    tasksEnabled = it
                    prefs.edit().putBoolean("tasks_enabled", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)

            Text("Alert Timing", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val presets = listOf(
                    0 to "At time of event",
                    5 to "5 min before",
                    15 to "15 min before",
                    30 to "30 min before",
                    60 to "1 hour before",
                )
                presets.forEach { (mins, label) ->
                    val active = alertOffsetMinutes == mins
                    Surface(
                        onClick = {
                            alertOffsetMinutes = mins
                            prefs.edit().putInt("alert_offset_min", mins).apply()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                        border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
                val isCustom = alertOffsetMinutes !in listOf(0, 5, 15, 30, 60)
                Surface(
                    onClick = { showCustomOffsetDialog = true },
                    shape = RoundedCornerShape(50),
                    color = if (isCustom) RhiviiColors.PrimaryOrange else RhiviiColors.SecondaryCream,
                    border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = if (isCustom) "$alertOffsetMinutes min before" else "Custom",
                        fontSize = 12.sp,
                        color = if (isCustom) Color.White else RhiviiColors.DeepCharcoal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // ── 4. Chat & AI Companion ──────────────────────────────────────────
        NotifSectionCard(title = "Chat & AI Companion", icon = Icons.Outlined.ChatBubbleOutline) {
            NotifSwitchRow(
                title = "Chat Replies",
                subtitle = "Notify when a companion responds while you're away from Chat",
                checked = chatRepliesEnabled,
                onCheckedChange = {
                    chatRepliesEnabled = it
                    prefs.edit().putBoolean("chat_replies_enabled", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            NotifSwitchRow(
                title = "Voice Assistant Events",
                subtitle = "Notify on errors or missed voice actions (keeps foreground service status separate)",
                checked = voiceEventsEnabled,
                onCheckedChange = {
                    voiceEventsEnabled = it
                    prefs.edit().putBoolean("voice_events_enabled", it).apply()
                },
            )
        }

        // ── 5. Notes & Other Updates ────────────────────────────────────────
        NotifSectionCard(title = "Notes & Other Updates", icon = Icons.Outlined.Description) {
            NotifSwitchRow(
                title = "Notes",
                subtitle = "Note sync status and shared updates",
                checked = notesUpdatesEnabled,
                onCheckedChange = {
                    notesUpdatesEnabled = it
                    prefs.edit().putBoolean("notes_enabled", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            NotifSwitchRow(
                title = "Tips & Suggestions",
                subtitle = "Optional daily planning and learning tips",
                checked = tipsEnabled,
                onCheckedChange = {
                    tipsEnabled = it
                    prefs.edit().putBoolean("tips_enabled", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            NotifSwitchRow(
                title = "Product Updates",
                subtitle = "New features and announcements (off by default)",
                checked = productUpdatesEnabled,
                onCheckedChange = {
                    productUpdatesEnabled = it
                    prefs.edit().putBoolean("product_updates_enabled", it).apply()
                },
            )
        }

        // ── 6. Do Not Disturb (Quiet Hours) ─────────────────────────────────
        NotifSectionCard(title = "Do Not Disturb", icon = Icons.Outlined.Bedtime, trailing = tzLabel) {
            NotifSwitchRow(
                title = "Quiet Hours",
                subtitle = "Silence optional alerts without cancelling scheduled reminders",
                checked = dndEnabled,
                onCheckedChange = {
                    dndEnabled = it
                    prefs.edit().putBoolean("dnd_enabled", it).apply()
                },
            )

            AnimatedVisibility(visible = dndEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        dndStartMin = h * 60 + m
                                        prefs.edit().putInt("dnd_start_min", dndStartMin).apply()
                                    },
                                    dndStartMin / 60,
                                    dndStartMin % 60,
                                    false,
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Outlined.Schedule, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(17.dp))
                                Column {
                                    Text("Start", fontSize = 11.sp, color = RhiviiColors.TextSecondary)
                                    Text(formatMinutesOfDay(dndStartMin), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        dndEndMin = h * 60 + m
                                        prefs.edit().putInt("dnd_end_min", dndEndMin).apply()
                                    },
                                    dndEndMin / 60,
                                    dndEndMin % 60,
                                    false,
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Outlined.Schedule, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(17.dp))
                                Column {
                                    Text("End", fontSize = 11.sp, color = RhiviiColors.TextSecondary)
                                    Text(
                                        text = formatMinutesOfDay(dndEndMin) + if (dndStartMin > dndEndMin) " (Next day)" else "",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RhiviiColors.DeepCharcoal,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                            val active = dndDays.contains(day)
                            Surface(
                                onClick = {
                                    val next = if (active && dndDays.size > 1) dndDays - day else dndDays + day
                                    dndDays = next
                                    prefs.edit().putString("dnd_days", next.joinToString(",")).apply()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                            ) {
                                Text(
                                    text = day,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showCustomOffsetDialog) {
        var minsInput by remember { mutableStateOf(alertOffsetMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomOffsetDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Custom Alert Timing", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = minsInput,
                    onValueChange = { minsInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Minutes before event") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = minsInput.toIntOrNull()?.coerceIn(0, 1440) ?: 10
                        alertOffsetMinutes = parsed
                        prefs.edit().putInt("alert_offset_min", parsed).apply()
                        showCustomOffsetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Set", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomOffsetDialog = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Reset Notification Settings?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = { Text("Restore all notification, sound, timing, and Do Not Disturb settings to defaults.", color = RhiviiColors.TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        prefs.edit().clear().apply()
                        masterEnabled = true
                        soundMode = "Default"
                        vibrationEnabled = true
                        remindersEnabled = true
                        tasksEnabled = true
                        alertOffsetMinutes = 0
                        chatRepliesEnabled = true
                        voiceEventsEnabled = true
                        notesUpdatesEnabled = true
                        tipsEnabled = false
                        productUpdatesEnabled = false
                        dndEnabled = false
                        dndStartMin = 22 * 60
                        dndEndMin = 7 * 60
                        dndDays = setOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Reset", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }
}

@Composable
private fun NotifSectionCard(
    title: String,
    icon: ImageVector,
    trailing: String? = null,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
                }
                if (trailing != null) {
                    Text(trailing, fontSize = 11.5.sp, color = RhiviiColors.TextMuted)
                }
            }
            content()
        }
    }
}

@Composable
private fun NotifSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
            }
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
