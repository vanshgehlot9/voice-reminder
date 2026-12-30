package com.voicereminder.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Patterns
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.R
import com.voicereminder.network.AuthManager
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.min

private const val PROFILE_PREFS = "rhivii_profile_prefs"
private const val AVATAR_FILE_NAME = "profile_avatar.jpg"

private fun centerCropSquare(bitmap: Bitmap): Bitmap {
    val size = min(bitmap.width, bitmap.height)
    val x = (bitmap.width - size) / 2
    val y = (bitmap.height - size) / 2
    return Bitmap.createBitmap(bitmap, x, y, size, size)
}

private fun saveProfileBitmap(context: Context, bitmap: Bitmap): ImageBitmap? {
    return runCatching {
        val cropped = centerCropSquare(bitmap)
        val scaled = Bitmap.createScaledBitmap(cropped, 384, 384, true)
        val file = File(context.filesDir, AVATAR_FILE_NAME)
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        scaled.asImageBitmap()
    }.getOrNull()
}

private fun loadSavedProfileBitmap(context: Context): ImageBitmap? {
    val file = File(context.filesDir, AVATAR_FILE_NAME)
    if (!file.exists()) return null
    return runCatching {
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    activeCompanionName: String = "Aria",
    onBack: () -> Unit,
    onAccountDeleted: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PROFILE_PREFS, Context.MODE_PRIVATE) }
    val charPrefs = remember { context.getSharedPreferences("rhivii_character_prefs", Context.MODE_PRIVATE) }

    var fullName by rememberSaveable {
        mutableStateOf(prefs.getString("full_name", "") ?: "")
    }
    var email by rememberSaveable {
        mutableStateOf(prefs.getString("email", "") ?: "")
    }
    var countryCode by rememberSaveable {
        mutableStateOf(prefs.getString("country_code", "+91") ?: "+91")
    }
    var phoneNumber by rememberSaveable {
        mutableStateOf(prefs.getString("phone", "") ?: "")
    }
    var aboutMe by rememberSaveable {
        mutableStateOf(prefs.getString("about_me", "") ?: "")
    }

    var language by rememberSaveable {
        mutableStateOf(prefs.getString("language", "English (India)") ?: "English (India)")
    }
    var theme by rememberSaveable {
        mutableStateOf(prefs.getString("theme", "Light") ?: "Light")
    }
    var timeFormat by rememberSaveable {
        mutableStateOf(prefs.getString("time_format", "12-hour") ?: "12-hour")
    }
    var firstDayOfWeek by rememberSaveable {
        mutableStateOf(prefs.getString("first_day", "Monday") ?: "Monday")
    }

    var defaultVoice by rememberSaveable {
        mutableStateOf(prefs.getString("default_voice", "$activeCompanionName · Warm & Natural") ?: "$activeCompanionName · Warm & Natural")
    }
    var responseStyle by rememberSaveable {
        mutableStateOf(prefs.getString("response_style", "Balanced") ?: "Balanced")
    }

    var avatarBitmap by remember { mutableStateOf(loadSavedProfileBitmap(context)) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var showPhotoSheet by remember { mutableStateOf(false) }

    var showCountryMenu by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    // TTS preview for Default Voice card
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = engine.setLanguage(Locale.getDefault())
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { isPreviewPlaying = true }
            override fun onDone(utteranceId: String?) { isPreviewPlaying = false }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { isPreviewPlaying = false }
        })
        ttsEngine = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            ttsEngine = null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) {
            isUploadingPhoto = true
            photoError = null
            val saved = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }?.let { bmp -> saveProfileBitmap(context, bmp) }
            }.getOrNull()
            isUploadingPhoto = false
            if (saved != null) {
                avatarBitmap = saved
            } else {
                photoError = "Could not load selected image."
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bmp: Bitmap? ->
        if (bmp != null) {
            isUploadingPhoto = true
            photoError = null
            val saved = saveProfileBitmap(context, bmp)
            isUploadingPhoto = false
            if (saved != null) {
                avatarBitmap = saved
            } else {
                photoError = "Could not save captured photo."
            }
        }
    }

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
                            text = "Edit Profile",
                            style = TextStyle(
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontSize = 29.sp,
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
                        Icon(Icons.Outlined.Person, contentDescription = null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(24.dp))
                    }
                }
            }

            // ── 2. Centered Circular Profile Photo ──────────────────────────
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Surface(
                        onClick = { showPhotoSheet = true },
                        shape = CircleShape,
                        color = RhiviiColors.SecondaryCream,
                        border = BorderStroke(2.dp, RhiviiColors.PrimaryOrange.copy(alpha = 0.55f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(98.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                isUploadingPhoto -> CircularProgressIndicator(color = RhiviiColors.PrimaryOrange, modifier = Modifier.size(28.dp))
                                avatarBitmap != null -> Image(
                                    bitmap = avatarBitmap!!,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                )
                                else -> Text(
                                    text = fullName.trim().firstOrNull()?.uppercase() ?: "V",
                                    fontFamily = RhiviiTypography.EditorialSerif,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RhiviiColors.PrimaryOrange,
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { showPhotoSheet = true },
                        shape = CircleShape,
                        color = RhiviiColors.PrimaryOrange,
                        border = BorderStroke(2.dp, RhiviiColors.WarmIvory),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = "Change photo", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                photoError?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = Color(0xFFD93025), fontSize = 12.sp)
                }
            }

            // ── 3. Basic Information Card ───────────────────────────────────
            ProfileSectionCard(title = "Basic Information") {
                ProfileInputField(
                    label = "Full Name",
                    icon = Icons.Outlined.Person,
                    value = fullName,
                    onValueChange = { fullName = it; nameError = null },
                    placeholder = "Enter your full name",
                    error = nameError,
                )

                ProfileInputField(
                    label = "Email",
                    icon = Icons.Outlined.Email,
                    value = email,
                    onValueChange = { email = it; emailError = null },
                    placeholder = "you@example.com",
                    keyboardType = KeyboardType.Email,
                    trailingBadge = if (Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) "Verified" else null,
                    error = emailError,
                )

                // Phone Number with Country Code selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Phone Number", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = RhiviiColors.TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            Surface(
                                onClick = { showCountryMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                color = RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(countryCode, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                                    Icon(Icons.Filled.KeyboardArrowDown, null, tint = RhiviiColors.TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = showCountryMenu,
                                onDismissRequest = { showCountryMenu = false },
                                containerColor = RhiviiColors.SurfaceWhite,
                            ) {
                                listOf("+91", "+1", "+44", "+61", "+971").forEach { code ->
                                    DropdownMenuItem(
                                        text = { Text(code) },
                                        onClick = { countryCode = code; showCountryMenu = false },
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, if (phoneError != null) Color(0xFFD93025) else RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Phone, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (phoneNumber.isEmpty()) Text("Optional phone number", color = RhiviiColors.TextMuted, fontSize = 13.5.sp)
                                    BasicTextField(
                                        value = phoneNumber,
                                        onValueChange = {
                                            if (it.length <= 15) {
                                                phoneNumber = it
                                                phoneError = null
                                            }
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 13.5.sp),
                                        cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                    phoneError?.let { Text(it, color = Color(0xFFD93025), fontSize = 11.5.sp) }
                }

                // About Me (max 250 chars)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("About Me (Optional)", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = RhiviiColors.TextSecondary)
                        Text("${aboutMe.length}/250", fontSize = 11.5.sp, color = RhiviiColors.TextMuted)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RhiviiColors.WarmIvory,
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(78.dp)
                                .padding(12.dp),
                        ) {
                            if (aboutMe.isEmpty()) {
                                Text("Share your goals, interests, or how you like RHIVII to help...", color = RhiviiColors.TextMuted, fontSize = 13.sp)
                            }
                            BasicTextField(
                                value = aboutMe,
                                onValueChange = { if (it.length <= 250) aboutMe = it },
                                textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 13.5.sp, lineHeight = 19.sp),
                                cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }

            // ── 4. Preferences Card ─────────────────────────────────────────
            ProfileSectionCard(title = "Preferences") {
                PreferenceDropdownRow(
                    icon = Icons.Outlined.Language,
                    label = "Language",
                    selectedValue = language,
                    options = listOf("English (India)", "Hindi", "English (US)", "Spanish"),
                    onSelect = { language = it },
                )
                HorizontalDivider(color = RhiviiColors.BorderSubtle)
                PreferenceDropdownRow(
                    icon = Icons.Outlined.DarkMode,
                    label = "Theme",
                    selectedValue = theme,
                    options = listOf("Light", "Dark", "System default"),
                    onSelect = { theme = it },
                )
                HorizontalDivider(color = RhiviiColors.BorderSubtle)
                PreferenceDropdownRow(
                    icon = Icons.Outlined.Schedule,
                    label = "Time Format",
                    selectedValue = timeFormat,
                    options = listOf("12-hour", "24-hour"),
                    onSelect = { timeFormat = it },
                )
                HorizontalDivider(color = RhiviiColors.BorderSubtle)
                PreferenceDropdownRow(
                    icon = Icons.Outlined.CalendarToday,
                    label = "First Day of Week",
                    selectedValue = firstDayOfWeek,
                    options = listOf("Monday", "Sunday", "Saturday"),
                    onSelect = { firstDayOfWeek = it },
                )
            }

            // ── 5. AI Companion Preferences ─────────────────────────────────
            ProfileSectionCard(title = "AI Companion Preferences") {
                // Default Voice card
                Surface(
                    onClick = { showVoiceSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    color = RhiviiColors.WarmIvory,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.RecordVoiceOver, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default Voice", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                            Text(defaultVoice, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Surface(
                            onClick = {
                                val engine = ttsEngine
                                if (engine != null) {
                                    if (isPreviewPlaying) {
                                        engine.stop()
                                        isPreviewPlaying = false
                                    } else {
                                        val rate = charPrefs.getFloat("tts_rate", 1.0f)
                                        engine.setSpeechRate(rate)
                                        val params = Bundle().apply {
                                            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_MUSIC)
                                        }
                                        engine.speak("Hi! This is your default RHIVII voice.", TextToSpeech.QUEUE_FLUSH, params, "profile_voice_preview")
                                    }
                                }
                            },
                            shape = CircleShape,
                            color = RhiviiColors.SecondaryCream,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = "Preview voice",
                                    tint = RhiviiColors.PrimaryOrange,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Response Style selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(16.dp))
                        Text("Response Style", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Balanced", "Concise", "Detailed", "Friendly", "Professional").forEach { style ->
                            val active = responseStyle == style
                            Surface(
                                onClick = { responseStyle = style },
                                shape = RoundedCornerShape(50),
                                color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                            ) {
                                Text(
                                    text = style,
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

            // ── 6. Privacy & Account Card ───────────────────────────────────
            ProfileSectionCard(title = "Privacy & Account") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPasswordDialog = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Lock, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Change Password", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                            Text("Update your account password", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = RhiviiColors.TextMuted)
                }

                HorizontalDivider(color = RhiviiColors.BorderSubtle)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDeleteAccountDialog = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.DeleteForever, null, tint = Color(0xFFD93025), modifier = Modifier.size(20.dp))
                        Column {
                            Text("Delete Account", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFD93025))
                            Text("Permanently remove your account & data", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color(0xFFD93025))
                }
            }

            saveError?.let {
                Text(it, color = Color(0xFFD93025), fontSize = 12.5.sp)
            }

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
                    val cleanName = fullName.trim()
                    val cleanEmail = email.trim()
                    val cleanPhone = phoneNumber.trim()

                    if (cleanName.isEmpty()) {
                        nameError = "Full name is required."
                        return@Button
                    }
                    if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                        emailError = "Enter a valid email address."
                        return@Button
                    }
                    if (cleanPhone.isNotEmpty() && !cleanPhone.all { it.isDigit() || it == ' ' || it == '-' } || (cleanPhone.isNotEmpty() && cleanPhone.count { it.isDigit() } < 7)) {
                        phoneError = "Enter a valid phone number."
                        return@Button
                    }

                    isSaving = true
                    saveError = null
                    runCatching {
                        prefs.edit()
                            .putString("full_name", cleanName)
                            .putString("email", cleanEmail)
                            .putString("country_code", countryCode)
                            .putString("phone", cleanPhone)
                            .putString("about_me", aboutMe.trim())
                            .putString("language", language)
                            .putString("theme", theme)
                            .putString("time_format", timeFormat)
                            .putString("first_day", firstDayOfWeek)
                            .putString("default_voice", defaultVoice)
                            .putString("response_style", responseStyle)
                            .apply()
                        charPrefs.edit().putString("response_style", responseStyle).apply()
                    }.onSuccess {
                        isSaving = false
                        showSuccessDialog = true
                    }.onFailure {
                        isSaving = false
                        saveError = "Could not save profile changes. Please try again."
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

    // Photo Picker Bottom Sheet
    if (showPhotoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPhotoSheet = false },
            containerColor = RhiviiColors.WarmIvory,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Profile Photo", fontFamily = RhiviiTypography.EditorialSerif, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
                PhotoOptionRow(Icons.Outlined.Image, "Upload from gallery") {
                    showPhotoSheet = false
                    galleryLauncher.launch("image/*")
                }
                PhotoOptionRow(Icons.Outlined.CameraAlt, "Capture using camera") {
                    showPhotoSheet = false
                    cameraLauncher.launch(null)
                }
                if (avatarBitmap != null) {
                    PhotoOptionRow(Icons.Outlined.DeleteOutline, "Remove profile photo", tint = Color(0xFFD93025)) {
                        File(context.filesDir, AVATAR_FILE_NAME).delete()
                        avatarBitmap = null
                        showPhotoSheet = false
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Voice Selection Sheet
    if (showVoiceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVoiceSheet = false },
            containerColor = RhiviiColors.WarmIvory,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Default AI Voice", fontFamily = RhiviiTypography.EditorialSerif, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
                listOf(
                    "$activeCompanionName · Warm & Natural",
                    "Calm · Slow & Steady (0.9x)",
                    "Brisk · Clear & Energetic (1.1x)",
                    "System Default Voice",
                ).forEach { v ->
                    val active = defaultVoice == v
                    Surface(
                        onClick = {
                            defaultVoice = v
                            val rate = when {
                                v.contains("0.9x") -> 0.9f
                                v.contains("1.1x") -> 1.1f
                                else -> 1.0f
                            }
                            charPrefs.edit().putFloat("tts_rate", rate).apply()
                            showVoiceSheet = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) RhiviiColors.SecondaryCream else RhiviiColors.SurfaceWhite,
                        border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(v, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = RhiviiColors.DeepCharcoal)
                            if (active) Icon(Icons.Filled.Check, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Change Password Dialog
    if (showPasswordDialog) {
        var currentPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var pwdError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Change Password", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentPwd,
                        onValueChange = { currentPwd = it; pwdError = null },
                        label = { Text("Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it; pwdError = null },
                        label = { Text("New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it; pwdError = null },
                        label = { Text("Confirm New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    pwdError?.let { Text(it, color = Color(0xFFD93025), fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            currentPwd.isBlank() -> pwdError = "Enter your current password."
                            newPwd.length < 8 -> pwdError = "New password must be at least 8 characters."
                            newPwd != confirmPwd -> pwdError = "Passwords do not match."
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

    // Delete Account Confirmation Flow
    if (showDeleteAccountDialog) {
        var confirmInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = {
                Text("Delete Account?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold, color = Color(0xFFD93025))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This permanently deletes your RHIVII profile, saved preferences, and signs you out of this device. Type DELETE to confirm.",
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
                            prefs.edit().clear().apply()
                            File(context.filesDir, AVATAR_FILE_NAME).delete()
                            AuthManager.clear()
                            showDeleteAccountDialog = false
                            onAccountDeleted()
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
            title = { Text("Profile Updated", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = { Text("Your RHIVII profile and preferences have been saved.", color = RhiviiColors.TextSecondary) },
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
private fun ProfileSectionCard(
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
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
            content()
        }
    }
}

@Composable
private fun ProfileInputField(
    label: String,
    icon: ImageVector,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    trailingBadge: String? = null,
    error: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = RhiviiColors.TextSecondary)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = RhiviiColors.WarmIvory,
            border = BorderStroke(1.dp, if (error != null) Color(0xFFD93025) else RhiviiColors.BorderSubtle),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, color = RhiviiColors.TextMuted, fontSize = 13.5.sp)
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 13.5.sp),
                        cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (trailingBadge != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.Verified, null, tint = Color(0xFF2E9E5B), modifier = Modifier.size(14.dp))
                        Text(trailingBadge, fontSize = 11.sp, color = Color(0xFF2E9E5B), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        error?.let { Text(it, color = Color(0xFFD93025), fontSize = 11.5.sp) }
    }
}

@Composable
private fun PreferenceDropdownRow(
    icon: ImageVector,
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = true }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(19.dp))
            Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = RhiviiColors.DeepCharcoal)
        }
        Box {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(selectedValue, fontSize = 13.sp, color = RhiviiColors.TextSecondary)
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = RhiviiColors.TextMuted, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = RhiviiColors.SurfaceWhite,
            ) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt, color = RhiviiColors.DeepCharcoal) },
                        onClick = { onSelect(opt); expanded = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoOptionRow(
    icon: ImageVector,
    label: String,
    tint: Color = RhiviiColors.DeepCharcoal,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = tint)
        }
    }
}
