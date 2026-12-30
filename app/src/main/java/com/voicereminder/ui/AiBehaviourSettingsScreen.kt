package com.voicereminder.ui

import android.content.Context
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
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
import com.voicereminder.R
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography

private data class ResponseStyleOption(val name: String, val desc: String)

private val ResponseStyleOptions = listOf(
    ResponseStyleOption("Balanced", "Clear and helpful"),
    ResponseStyleOption("Concise", "Short and to the point"),
    ResponseStyleOption("Detailed", "In-depth and comprehensive"),
    ResponseStyleOption("Friendly", "Casual and warm"),
    ResponseStyleOption("Professional", "Formal and focused"),
)

private val PersonalityToneOptions = listOf(
    "Calm",
    "Supportive",
    "Analytical",
    "Motivating",
    "Creative",
)

private val InterestFocusOptions = listOf(
    "Study & Learning",
    "Productivity",
    "Planning",
    "Health & Habits",
    "Travel",
    "Technology",
    "Creative Work",
    "General Assistance",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiBehaviourSettingsScreen(
    onOpenMemory: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val aiPrefs = remember { context.getSharedPreferences("rhivii_ai_behaviour", Context.MODE_PRIVATE) }
    val profilePrefs = remember { context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE) }

    var responseStyle by rememberSaveable {
        val fallback = profilePrefs.getString("response_style", "Balanced") ?: "Balanced"
        mutableStateOf(aiPrefs.getString("response_style", fallback) ?: fallback)
    }
    var selectedTones by rememberSaveable {
        val saved = aiPrefs.getString("personality_tones", "Calm,Supportive") ?: "Calm,Supportive"
        mutableStateOf(saved.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet())
    }
    var selectedInterests by rememberSaveable {
        val saved = aiPrefs.getString("interests", "Productivity,Planning") ?: "Productivity,Planning"
        mutableStateOf(saved.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet())
    }
    var rememberPreferences by rememberSaveable {
        mutableStateOf(aiPrefs.getBoolean("remember_preferences", true))
    }
    var useChatHistory by rememberSaveable {
        mutableStateOf(aiPrefs.getBoolean("use_chat_history", true))
    }
    var customInstructions by rememberSaveable {
        mutableStateOf(aiPrefs.getString("custom_instructions", "") ?: "")
    }

    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory)
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            // ── 1. Header ───────────────────────────────────────────────────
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
                            text = "AI Behaviour Settings",
                            style = TextStyle(
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                color = RhiviiColors.DeepCharcoal,
                            ),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(RhiviiColors.SecondaryCream),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(24.dp))
                    }
                }
            }

            // ── 2. Response Style ───────────────────────────────────────────
            BehaviourCard(title = "Response Style", icon = Icons.Outlined.Tune) {
                ResponseStyleOptions.forEach { opt ->
                    val selected = responseStyle == opt.name
                    Surface(
                        onClick = { responseStyle = opt.name },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) RhiviiColors.SecondaryCream.copy(alpha = 0.7f) else RhiviiColors.WarmIvory,
                        border = BorderStroke(1.dp, if (selected) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                            Column {
                                Text(opt.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                                Text(opt.desc, fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                            }
                        }
                    }
                }
            }

            // ── 3. Personality & Tone ───────────────────────────────────────
            BehaviourCard(title = "Personality & Tone", icon = Icons.Outlined.Psychology) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PersonalityToneOptions.forEach { tone ->
                        val active = selectedTones.contains(tone)
                        Surface(
                            onClick = {
                                selectedTones = if (active && selectedTones.size > 1) {
                                    selectedTones - tone
                                } else {
                                    selectedTones + tone
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Text(
                                text = tone,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            // ── 4. Interests & Focus Areas ──────────────────────────────────
            BehaviourCard(title = "Interests & Focus Areas", icon = Icons.Outlined.Interests) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InterestFocusOptions.forEach { interest ->
                        val active = selectedInterests.contains(interest)
                        Surface(
                            onClick = {
                                selectedInterests = if (active) selectedInterests - interest else selectedInterests + interest
                            },
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Text(
                                text = interest,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            // ── 5. Memory & Context ─────────────────────────────────────────
            BehaviourCard(title = "Memory & Context", icon = Icons.Outlined.Layers) {
                BehaviourSwitchRow(
                    title = "Remember My Preferences",
                    subtitle = "Apply saved preferences to future AI responses",
                    checked = rememberPreferences,
                    onCheckedChange = { rememberPreferences = it },
                )
                HorizontalDivider(color = RhiviiColors.BorderSubtle)
                BehaviourSwitchRow(
                    title = "Use Chat History for Better Responses",
                    subtitle = "Reference recent turns for context (disabling keeps existing history)",
                    checked = useChatHistory,
                    onCheckedChange = { useChatHistory = it },
                )
                HorizontalDivider(color = RhiviiColors.BorderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenMemory)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Manage Memory", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        Text("Review, update, or remove saved AI context", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = RhiviiColors.TextMuted)
                }
            }

            // ── 6. Custom Instructions ──────────────────────────────────────
            BehaviourCard(
                title = "Custom Instructions",
                trailing = "${customInstructions.length}/500",
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RhiviiColors.WarmIvory,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .padding(12.dp),
                    ) {
                        if (customInstructions.isEmpty()) {
                            Text(
                                text = "e.g. Answer in simple language, focus on exam preparation, give more real-world examples...",
                                color = RhiviiColors.TextMuted,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            )
                        }
                        BasicTextField(
                            value = customInstructions,
                            onValueChange = { if (it.length <= 500) customInstructions = it },
                            textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 13.5.sp, lineHeight = 19.sp),
                            cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                if (customInstructions.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { customInstructions = "" }) {
                            Text("Clear", color = RhiviiColors.PrimaryOrange, fontSize = 12.sp)
                        }
                    }
                }
            }

            saveError?.let { Text(it, color = Color(0xFFD93025), fontSize = 12.5.sp) }
            Spacer(Modifier.height(8.dp))
        }

        // ── 7. Save Changes CTA ─────────────────────────────────────────────
        Surface(
            color = RhiviiColors.WarmIvory,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    if (isSaving) return@Button
                    isSaving = true
                    saveError = null
                    runCatching {
                        aiPrefs.edit()
                            .putString("response_style", responseStyle)
                            .putString("personality_tones", selectedTones.joinToString(","))
                            .putString("interests", selectedInterests.joinToString(","))
                            .putBoolean("remember_preferences", rememberPreferences)
                            .putBoolean("use_chat_history", useChatHistory)
                            .putString("custom_instructions", customInstructions.trim())
                            .apply()
                        profilePrefs.edit().putString("response_style", responseStyle).apply()
                    }.onSuccess {
                        isSaving = false
                        showSuccessDialog = true
                    }.onFailure {
                        isSaving = false
                        saveError = "Could not save AI behaviour settings. Please try again."
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .height(52.dp),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Save Changes", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false; onBack() },
            containerColor = RhiviiColors.SurfaceWhite,
            icon = {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(RhiviiColors.SecondaryCream),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, null, tint = RhiviiColors.PrimaryOrange)
                }
            },
            title = { Text("Settings Saved", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = { Text("Your AI behaviour preferences will guide future RHIVII responses.", color = RhiviiColors.TextSecondary) },
            confirmButton = {
                Button(
                    onClick = { showSuccessDialog = false; onBack() },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Done", color = Color.White) }
            },
        )
    }
}

@Composable
private fun BehaviourCard(
    title: String,
    icon: ImageVector? = null,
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
                    if (icon != null) {
                        Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                    }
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
private fun BehaviourSwitchRow(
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
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
            Text(subtitle, fontSize = 12.sp, color = RhiviiColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.PrimaryOrange),
        )
    }
}
