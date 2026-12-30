package com.voicereminder.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.voicereminder.R
import com.voicereminder.data.ReminderEntity
import com.voicereminder.network.AuthManager
import com.voicereminder.ui.theme.DefaultCompanions
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.ConversationSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

@Composable
fun PrivacySecurityScreen(
    reminders: List<ReminderEntity>,
    conversationSummaries: () -> List<ConversationSummary>,
    onDeleteConversation: (String) -> Unit,
    onOpenMemory: () -> Unit,
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val aiPrefs = remember { context.getSharedPreferences("rhivii_ai_behaviour", Context.MODE_PRIVATE) }
    val privacyPrefs = remember { context.getSharedPreferences("rhivii_privacy_prefs", Context.MODE_PRIVATE) }

    // Live OS permission states (refreshed on ON_RESUME)
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var notifAllowed by remember {
        mutableStateOf(
            NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED),
        )
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                notifAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                    (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
    }

    var incognitoChat by rememberSaveable {
        mutableStateOf(aiPrefs.getBoolean("incognito_chat", false))
    }
    var shareUsageInsights by rememberSaveable {
        mutableStateOf(privacyPrefs.getBoolean("share_usage_insights", false))
    }

    var showDataUsageDialog by remember { mutableStateOf(false) }
    var showChatHistoryDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showDevicesDialog by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf<String?>(null) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    val openAppSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
            )
        }
    }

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
                        text = "Privacy & Security",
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
                    Icon(Icons.Outlined.Shield, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(24.dp))
                }
            }
        }

        // ── 2. Data & Privacy ───────────────────────────────────────────────
        PrivacySectionCard(title = "Data & Privacy") {
            PrivacyActionRow(
                icon = Icons.Outlined.Info,
                title = "Data Usage",
                subtitle = "See what data RHIVII uses and how it is stored",
                onClick = { showDataUsageDialog = true },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            PrivacyActionRow(
                icon = Icons.Outlined.Layers,
                title = "Memory & Personalisation",
                subtitle = "Open Memory Management to review or delete memories",
                onClick = onOpenMemory,
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            PrivacyActionRow(
                icon = Icons.Outlined.ChatBubbleOutline,
                title = "Chat History",
                subtitle = "View or delete individual or all conversations",
                onClick = { showChatHistoryDialog = true },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isExporting) {
                        isExporting = true
                        exportStatus = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    val profilePrefs = context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE)
                                    val memPrefs = context.getSharedPreferences("rhivii_saved_memories", Context.MODE_PRIVATE)
                                    val root = JSONObject().apply {
                                        put("exportedAt", System.currentTimeMillis())
                                        put(
                                            "profile",
                                            JSONObject().apply {
                                                put("fullName", profilePrefs.getString("full_name", ""))
                                                put("email", profilePrefs.getString("email", ""))
                                                put("language", profilePrefs.getString("language", "English (India)"))
                                            },
                                        )
                                        put(
                                            "remindersAndNotes",
                                            JSONArray().apply {
                                                reminders.forEach { r ->
                                                    put(
                                                        JSONObject().apply {
                                                            put("id", r.id)
                                                            put("title", r.task)
                                                            put("scheduledAt", r.scheduledAt)
                                                            put("content", r.transcript)
                                                            put("isCompleted", r.isCompleted)
                                                        },
                                                    )
                                                }
                                            },
                                        )
                                        put("memoriesRaw", memPrefs.getString("items", "[]"))
                                        put(
                                            "conversations",
                                            JSONArray().apply {
                                                conversationSummaries().forEach { c ->
                                                    put(
                                                        JSONObject().apply {
                                                            put("characterKey", c.characterKey)
                                                            put("title", c.title)
                                                            put("messageCount", c.messageCount)
                                                            put("lastMessage", c.lastMessage)
                                                        },
                                                    )
                                                }
                                            },
                                        )
                                    }
                                    val file = File(context.cacheDir, "rhivii_data_export_${System.currentTimeMillis()}.json")
                                    file.writeText(root.toString(2))
                                    root.toString(2)
                                }
                            }
                            isExporting = false
                            result.onSuccess { jsonStr ->
                                exportStatus = "Export prepared (${jsonStr.length} bytes)"
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "RHIVII Data Export")
                                    putExtra(Intent.EXTRA_TEXT, jsonStr)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Save / Share Exported Data"))
                            }.onFailure {
                                exportStatus = "Export failed. Please try again."
                            }
                        }
                    }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Download, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Export My Data", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        Text(
                            text = exportStatus ?: "Download profile, reminders, tasks, notes & chats",
                            fontSize = 12.sp,
                            color = RhiviiColors.TextSecondary,
                        )
                    }
                }
                if (isExporting) {
                    CircularProgressIndicator(color = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = RhiviiColors.TextMuted)
                }
            }
        }

        // ── 3. Permissions (Live Android State) ─────────────────────────────
        PrivacySectionCard(title = "Permissions") {
            PermissionStatusRow(
                icon = Icons.Outlined.Mic,
                title = "Microphone",
                subtitle = "Required for voice input, wake word and voice responses",
                granted = micGranted,
                onAction = {
                    if (!micGranted) {
                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        openAppSettings()
                    }
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            PermissionStatusRow(
                icon = Icons.Outlined.Notifications,
                title = "Notifications",
                subtitle = "Required for reminders, tasks and alerts",
                granted = notifAllowed,
                onAction = {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    runCatching { context.startActivity(intent) }.onFailure { openAppSettings() }
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.PermMedia, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Storage & Media", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        Text("Uses system Photo Picker & file picker (no broad access needed)", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = Color(0xFFE9F6EE)) {
                    Text("Scoped", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF287D4C), modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }
        }

        // ── 4. Account Security ─────────────────────────────────────────────
        PrivacySectionCard(title = "Account Security") {
            PrivacyActionRow(
                icon = Icons.Outlined.Lock,
                title = "Change Password",
                subtitle = "Update your account password",
                onClick = { showPasswordDialog = true },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Security, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Two-Factor Authentication", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        Text("Not supported by current backend version", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = RhiviiColors.WarmIvory, border = BorderStroke(1.dp, RhiviiColors.BorderSubtle)) {
                    Text("Unavailable", fontSize = 11.sp, color = RhiviiColors.TextMuted, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            PrivacyActionRow(
                icon = Icons.Outlined.Devices,
                title = "Manage Devices",
                subtitle = "${Build.MANUFACTURER} ${Build.MODEL} • Active session",
                onClick = { showDevicesDialog = true },
            )
        }

        // ── 5. Privacy Controls ─────────────────────────────────────────────
        PrivacySectionCard(title = "Privacy Controls") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.VisibilityOff, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Incognito Chat", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        Text("Don't add new chats to AI memory or personalisation", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    }
                }
                Switch(
                    checked = incognitoChat,
                    onCheckedChange = {
                        incognitoChat = it
                        aiPrefs.edit().putBoolean("incognito_chat", it).apply()
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.PrimaryOrange),
                )
            }
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Analytics, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Share Usage Insights", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        Text("Optional anonymous diagnostics (never includes chat content)", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    }
                }
                Switch(
                    checked = shareUsageInsights,
                    onCheckedChange = {
                        shareUsageInsights = it
                        privacyPrefs.edit().putBoolean("share_usage_insights", it).apply()
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.PrimaryOrange),
                )
            }
        }

        // ── 6. Legal & Account ──────────────────────────────────────────────
        PrivacySectionCard(title = "Legal & Account") {
            PrivacyActionRow(
                icon = Icons.Outlined.Policy,
                title = "Privacy Policy",
                subtitle = "How RHIVII handles and protects your data",
                onClick = { showLegalDialog = "Privacy Policy" },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            PrivacyActionRow(
                icon = Icons.Outlined.Gavel,
                title = "Terms of Use",
                subtitle = "Guidelines for using RHIVII",
                onClick = { showLegalDialog = "Terms of Use" },
            )
        }

        // ── 7. Delete Account ───────────────────────────────────────────────
        Surface(
            onClick = { showDeleteAccountDialog = true },
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFFFF2F0),
            border = BorderStroke(1.dp, Color(0xFFD93025).copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Outlined.DeleteForever, null, tint = Color(0xFFD93025), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete Account", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD93025))
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showDataUsageDialog) {
        AlertDialog(
            onDismissRequest = { showDataUsageDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("How RHIVII Uses Data", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "• Reminders, Tasks & Notes are stored locally in your device Room database.\n" +
                        "• Voice & text commands are sent over HTTPS to your configured RHIVII backend (${AuthManager.baseUrl}).\n" +
                        "• Saved AI memories and chat history are stored separately and can be edited or deleted anytime.",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = RhiviiColors.TextSecondary,
                )
            },
            confirmButton = {
                Button(onClick = { showDataUsageDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange)) {
                    Text("Got it", color = Color.White)
                }
            },
        )
    }

    if (showChatHistoryDialog) {
        var summaries by remember { mutableStateOf(conversationSummaries()) }
        AlertDialog(
            onDismissRequest = { showChatHistoryDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Chat History", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                if (summaries.isEmpty()) {
                    Text("No saved conversations on this device.", color = RhiviiColors.TextSecondary, fontSize = 13.5.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        summaries.forEach { s ->
                            val name = DefaultCompanions.firstOrNull { it.key == s.characterKey }?.name ?: s.characterKey
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.title ?: name, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = RhiviiColors.DeepCharcoal)
                                    Text("${s.messageCount} messages", fontSize = 11.5.sp, color = RhiviiColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = {
                                    onDeleteConversation(s.characterKey)
                                    summaries = summaries.filterNot { it.characterKey == s.characterKey }
                                }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete conversation", tint = Color(0xFFD93025))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChatHistoryDialog = false }) { Text("Close", color = RhiviiColors.PrimaryOrange) }
            },
        )
    }

    if (showPasswordDialog) {
        var currentPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Change Password", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currentPwd, onValueChange = { currentPwd = it; err = null }, label = { Text("Current Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = newPwd, onValueChange = { newPwd = it; err = null }, label = { Text("New Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = confirmPwd, onValueChange = { confirmPwd = it; err = null }, label = { Text("Confirm Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    err?.let { Text(it, color = Color(0xFFD93025), fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            currentPwd.isBlank() -> err = "Enter current password."
                            newPwd.length < 8 -> err = "Minimum 8 characters required."
                            newPwd != confirmPwd -> err = "Passwords do not match."
                            else -> showPasswordDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Update", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    if (showDevicesDialog) {
        AlertDialog(
            onDismissRequest = { showDevicesDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Active Device", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${Build.MANUFACTURER} ${Build.MODEL}", fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
                    Text("Android ${Build.VERSION.RELEASE} • Current session", fontSize = 12.5.sp, color = RhiviiColors.TextSecondary)
                    Text("Multi-device session revocation is not exposed by this backend.", fontSize = 12.sp, color = RhiviiColors.TextMuted)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        AuthManager.clear()
                        showDevicesDialog = false
                        onSignedOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Sign Out Device", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDevicesDialog = false }) { Text("Close", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    showLegalDialog?.let { title ->
        AlertDialog(
            onDismissRequest = { showLegalDialog = null },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text(title, fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "No external $title URL is configured in this build. RHIVII stores your reminders, tasks, notes, and preferences locally on your device and sends commands only to your configured server (${AuthManager.baseUrl}).",
                    fontSize = 13.5.sp,
                    color = RhiviiColors.TextSecondary,
                )
            },
            confirmButton = {
                Button(onClick = { showLegalDialog = null }, colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange)) {
                    Text("Close", color = Color.White)
                }
            },
        )
    }

    if (showDeleteAccountDialog) {
        var confirmInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Delete Account?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold, color = Color(0xFFD93025)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This permanently clears your RHIVII credentials, profile, saved memories, and chat history on this device. Type DELETE to confirm.",
                        fontSize = 13.5.sp,
                        color = RhiviiColors.TextSecondary,
                    )
                    OutlinedTextField(
                        value = confirmInput,
                        onValueChange = { confirmInput = it },
                        placeholder = { Text("Type DELETE") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (confirmInput.trim() == "DELETE") {
                            context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE).edit().clear().apply()
                            context.getSharedPreferences("rhivii_saved_memories", Context.MODE_PRIVATE).edit().clear().apply()
                            context.getSharedPreferences("rhivii_chat_history", Context.MODE_PRIVATE).edit().clear().apply()
                            AuthManager.clear()
                            showDeleteAccountDialog = false
                            onSignedOut()
                        }
                    },
                    enabled = confirmInput.trim() == "DELETE",
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Delete Account", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }
}

@Composable
private fun PrivacySectionCard(
    title: String,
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
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
            content()
        }
    }
}

@Composable
private fun PrivacyActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
            Column {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                Text(subtitle, fontSize = 12.sp, color = RhiviiColors.TextSecondary)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = RhiviiColors.TextMuted)
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAction)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
            Column {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                Text(subtitle, fontSize = 12.sp, color = RhiviiColors.TextSecondary)
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = if (granted) Color(0xFFE9F6EE) else Color(0xFFFFEDE8),
        ) {
            Text(
                text = if (granted) "Allowed" else "Denied",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (granted) Color(0xFF287D4C) else Color(0xFFD93025),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
    }
}
