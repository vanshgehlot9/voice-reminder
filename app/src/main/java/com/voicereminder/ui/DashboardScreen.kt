package com.voicereminder.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalDining
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.voicereminder.R
import com.voicereminder.data.LifeManagementStore
import com.voicereminder.data.ReminderEntity
import com.voicereminder.notification.NotificationCentreStore
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.components.RhiviiHeroMascotIllustration
import com.voicereminder.ui.theme.CompanionCharacter
import com.voicereminder.ui.theme.CompanionCharacterId
import com.voicereminder.ui.theme.DefaultCompanions
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.HomeUiState
import com.voicereminder.viewmodel.RecordingState
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PaperBg = Color(0xFFFFFFFF)
private val CardWhite = Color(0xFFFFFFFF)
private val BrandOrange = Color(0xFFC96A2E)
private val BrandOrangeSoft = Color(0xFFE9B17E)
private val InkPrimary = Color(0xFF302820)
private val InkSecondary = Color(0xFF786C63)
private val BorderLight = Color(0xFFEAE6E1)

@Composable
fun DashboardScreen(
    uiState: HomeUiState,
    reminders: List<ReminderEntity>,
    favoriteCharacterIds: Set<CompanionCharacterId> = emptySet(),
    activeCompanion: CompanionCharacter = DefaultCompanions.first(),
    onToggleFavorite: (CompanionCharacterId) -> Unit = {},
    onSelectCompanion: (CompanionCharacter) -> Unit = {},
    onToggleReminder: (ReminderEntity) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onDismiss: () -> Unit,
    onNavigateToCharacters: () -> Unit = {},
    onNavigateToReminders: () -> Unit,
    onNavigateToNotificationCentre: () -> Unit = onNavigateToReminders,
    onNavigateToTasks: () -> Unit,
    onNavigateToNotes: () -> Unit,
    onNavigateToDocuments: () -> Unit,
    onNavigateToResearch: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToMemory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToSearch: () -> Unit = {},
    onNavigateToTrack: () -> Unit = {},
    onNavigateToWellbeing: () -> Unit = onNavigateToTrack,
    onNavigateToHealth: (String) -> Unit = {},
    onNavigateToDevotion: () -> Unit = {},
    onNavigateToEmotionalSupport: () -> Unit = {},
    onOpenReminderDetail: (ReminderEntity) -> Unit = {},
    onSubmitText: (String) -> Unit,
    hasOverlayPermission: Boolean = true,
    onRequestOverlayPermission: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    var dailyTrack by remember { mutableStateOf(LifeManagementStore.getDailyTrack(context)) }
    var weeklyTrack by remember { mutableStateOf(LifeManagementStore.getWeeklyTrackHistory(context)) }
    var unreadNotifs by remember { mutableStateOf(NotificationCentreStore.getAll(context).count { !it.isRead }) }
    var profileName by remember { mutableStateOf(loadDashboardProfileName(context)) }
    var profilePhotoPath by remember { mutableStateOf(loadDashboardProfilePhoto(context)) }
    var askInput by rememberSaveable { mutableStateOf("") }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dailyTrack = LifeManagementStore.getDailyTrack(context)
                weeklyTrack = LifeManagementStore.getWeeklyTrackHistory(context)
                unreadNotifs = NotificationCentreStore.getAll(context).count { !it.isRead }
                profileName = loadDashboardProfileName(context)
                profilePhotoPath = loadDashboardProfilePhoto(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val scheduledItems = remember(reminders) {
        reminders.filter { it.scheduledAt > 0L }.sortedBy { it.scheduledAt }
    }
    val todayItems = remember(scheduledItems) {
        val calToday = Calendar.getInstance()
        scheduledItems.filter { item ->
            val c = Calendar.getInstance().apply { timeInMillis = item.scheduledAt }
            c.get(Calendar.YEAR) == calToday.get(Calendar.YEAR) &&
                c.get(Calendar.DAY_OF_YEAR) == calToday.get(Calendar.DAY_OF_YEAR)
        }
    }
    val focusTask = remember(scheduledItems) {
        val pending = scheduledItems.filter { !it.isCompleted }
        pending.firstOrNull { it.transcript.contains("Priority: High", ignoreCase = true) }
            ?: pending.firstOrNull()
    }
    val hasUnread = unreadNotifs > 0 || scheduledItems.any { !it.isCompleted }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperBg),
    ) {
        // Extremely subtle paper fiber texture (imperceptible, preserves pure white readability)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 28.dp.toPx()
            var y = 0f
            while (y < size.height) {
                var x = ((y.toInt() % 2) * (step * 0.5f))
                while (x < size.width) {
                    drawCircle(
                        color = InkPrimary.copy(alpha = 0.016f),
                        radius = 0.8.dp.toPx(),
                        center = Offset(x, y),
                    )
                    x += step
                }
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))

            // ── 3. Header ───────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            coroutineScope.launch { scrollState.animateScrollTo(0) }
                        }
                        .padding(vertical = 4.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.rhivii_symbol_transparent_charcoal_orange),
                        contentDescription = "RHIVII Home",
                        modifier = Modifier.size(28.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.width(8.dp))
                    Image(
                        painter = painterResource(id = R.drawable.rhivii_wordmark_transparent_charcoal),
                        contentDescription = null,
                        modifier = Modifier.height(19.dp).width(62.dp),
                        contentScale = ContentScale.Fit,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onNavigateToNotificationCentre,
                        shape = CircleShape,
                        color = CardWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = InkPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            if (hasUnread) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(9.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(BrandOrange),
                                )
                            }
                        }
                    }

                    DashboardAvatarButton(
                        name = profileName,
                        photoPath = profilePhotoPath,
                        onClick = onNavigateToSettings,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            val firstName = profileName.trim().substringBefore(" ").ifEmpty { "there" }
            Text(
                text = "${timeGreetingPrefix()}, $firstName",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 26.sp,
                lineHeight = 31.sp,
                color = InkPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "A good day to stay consistent.",
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 14.sp,
                color = InkSecondary,
            )

            // Offline / Voice error status banner
            if (uiState.serverReachable == false) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.WifiOff, null, tint = BrandOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Offline mode — local reminders and trackers remain available.",
                            fontSize = 12.5.sp,
                            color = InkSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── 4. AI Companion Area ────────────────────────────────────────────
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ask RHIVII",
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 19.sp,
                                color = InkPrimary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Chat, plan your day, or capture a quick reminder by voice.",
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = InkSecondary,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onNavigateToHistory() },
                            contentAlignment = Alignment.Center,
                        ) {
                            RhiviiHeroMascotIllustration(modifier = Modifier.fillMaxSize())
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PaperBg,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (askInput.isEmpty()) {
                                    Text(
                                        text = "Ask Rhivii anything...",
                                        fontFamily = RhiviiTypography.UiSans,
                                        fontSize = 14.sp,
                                        color = InkSecondary,
                                    )
                                }
                                BasicTextField(
                                    value = askInput,
                                    onValueChange = { askInput = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = RhiviiTypography.UiSans,
                                        fontSize = 14.sp,
                                        color = InkPrimary,
                                    ),
                                    cursorBrush = SolidColor(BrandOrange),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            val q = askInput.trim()
                                            if (q.isNotEmpty()) {
                                                onSubmitText(q)
                                                askInput = ""
                                                onNavigateToHistory()
                                            } else {
                                                onNavigateToHistory()
                                            }
                                        },
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            if (askInput.trim().isNotEmpty()) {
                                Surface(
                                    onClick = {
                                        val q = askInput.trim()
                                        onSubmitText(q)
                                        askInput = ""
                                        onNavigateToHistory()
                                    },
                                    shape = CircleShape,
                                    color = BrandOrange,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Send to Rhivii",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                            }

                            Surface(
                                onClick = {
                                    if (uiState.recordingState is RecordingState.Recording) {
                                        onStopRecording()
                                    } else {
                                        onStartRecording()
                                    }
                                },
                                shape = CircleShape,
                                color = if (uiState.recordingState is RecordingState.Recording) BrandOrange else BrandOrange.copy(alpha = 0.12f),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = "Activate voice assistant",
                                        tint = if (uiState.recordingState is RecordingState.Recording) Color.White else BrandOrange,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── 5. Quick Access (4 compact cards) ───────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HomeQuickShortcutCard(
                    icon = Icons.Outlined.CheckBox,
                    label = "Tasks",
                    onClick = onNavigateToTasks,
                    modifier = Modifier.weight(1f),
                )
                HomeQuickShortcutCard(
                    icon = Icons.Outlined.NotificationsNone,
                    label = "Reminders",
                    onClick = onNavigateToReminders,
                    modifier = Modifier.weight(1f),
                )
                HomeQuickShortcutCard(
                    icon = Icons.Outlined.SelfImprovement,
                    label = "Routine",
                    onClick = onNavigateToDevotion,
                    modifier = Modifier.weight(1f),
                )
                HomeQuickShortcutCard(
                    icon = Icons.Outlined.Description,
                    label = "Notes",
                    onClick = onNavigateToNotes,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(20.dp))

            // ── 6. Today's Schedule ("Your Day") ────────────────────────────────
            val todayDateFormatted = remember {
                SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date())
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Your Day",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    color = InkPrimary,
                )
                Text(
                    text = todayDateFormatted,
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkSecondary,
                )
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val upcomingItems = remember(scheduledItems, todayItems) {
                    val now = System.currentTimeMillis()
                    scheduledItems.filter { !it.isCompleted && it.scheduledAt >= now }.take(3)
                }
                if (todayItems.isEmpty() && upcomingItems.isEmpty()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "No tasks or reminders scheduled for today.",
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 13.5.sp,
                            color = InkSecondary,
                        )
                        Text(
                            text = "Plan a task →",
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandOrange,
                            modifier = Modifier.clickable { onNavigateToTasks() },
                        )
                    }
                } else if (todayItems.isEmpty()) {
                    val fmt = remember { SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()) }
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Upcoming",
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InkSecondary,
                        )
                        upcomingItems.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenReminderDetail(item) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = item.task,
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = fmt.format(Date(item.scheduledAt)),
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 11.5.sp,
                                    color = BrandOrange,
                                )
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        todayItems.take(5).forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenReminderDetail(item) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = item.isCompleted,
                                    onCheckedChange = { onToggleReminder(item) },
                                    colors = CheckboxDefaults.colors(checkedColor = BrandOrange),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.task,
                                        fontFamily = RhiviiTypography.UiSans,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (item.isCompleted) InkSecondary else InkPrimary,
                                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(item.scheduledAt)),
                                        fontFamily = RhiviiTypography.UiSans,
                                        fontSize = 12.sp,
                                        color = InkSecondary,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open details",
                                    tint = InkSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            if (idx < todayItems.take(5).lastIndex) {
                                HorizontalDivider(color = BorderLight, modifier = Modifier.padding(horizontal = 14.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ── 7. Habit Encouragement Card ─────────────────────────────────────
            Surface(
                onClick = onNavigateToTrack,
                shape = RoundedCornerShape(16.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandOrange.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Build a small habit today",
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            color = InkPrimary,
                        )
                        Text(
                            text = "Even 10 minutes makes a difference.",
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.5.sp,
                            color = InkSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Personal Tracker",
                        tint = InkSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // ── 8. Personal Progress Section ────────────────────────────────────
            Text(
                text = "Personal Progress",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                color = InkPrimary,
            )
            Spacer(Modifier.height(10.dp))

            // Daily Progress + Today's Focus
            Surface(
                onClick = onNavigateToTrack,
                shape = RoundedCornerShape(18.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val pct = dailyTrack.progressPercent
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .semantics { contentDescription = "Daily progress $pct percent" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 7.dp.toPx()
                            drawArc(
                                color = BorderLight,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = BrandOrange,
                                startAngle = -90f,
                                sweepAngle = (pct / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = "$pct%",
                            fontFamily = RhiviiTypography.UiSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = InkPrimary,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Daily Progress",
                            fontFamily = RhiviiTypography.UiSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = InkPrimary,
                        )
                        Text(
                            text = if (!dailyTrack.hasAnyData) {
                                "No tracker logs recorded today yet."
                            } else {
                                "${dailyTrack.waterGlasses}/${dailyTrack.waterTarget} water · ${dailyTrack.steps} steps · ${dailyTrack.habits.count { it.completedToday }}/${dailyTrack.habits.size} habits"
                            },
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.5.sp,
                            color = InkSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Quick Actions (Health, Nutrition, Medicine, Devotion, Plan, Journal)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProgressQuickActionTile(Icons.Outlined.FavoriteBorder, "Health", onNavigateToWellbeing, Modifier.weight(1f))
                    ProgressQuickActionTile(Icons.Outlined.LocalDining, "Nutrition", { onNavigateToHealth("nutrition") }, Modifier.weight(1f))
                    ProgressQuickActionTile(Icons.Outlined.Medication, "Medicine", { onNavigateToHealth("medicine") }, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProgressQuickActionTile(Icons.Outlined.SelfImprovement, "Devotion", onNavigateToDevotion, Modifier.weight(1f))
                    ProgressQuickActionTile(Icons.Outlined.TrackChanges, "Plan", onNavigateToTasks, Modifier.weight(1f))
                    ProgressQuickActionTile(Icons.Outlined.Book, "Journal", onNavigateToEmotionalSupport, Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(12.dp))

            // Today's Focus (actual priority task)
            Surface(
                onClick = {
                    if (focusTask != null) onOpenReminderDetail(focusTask) else onNavigateToTasks()
                },
                shape = RoundedCornerShape(16.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Today's Focus",
                        fontFamily = RhiviiTypography.UiSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = BrandOrange,
                    )
                    Text(
                        text = focusTask?.task ?: "No priority task pending today.",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = InkPrimary,
                    )
                    if (focusTask != null) {
                        Text(
                            text = "Due at ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(focusTask.scheduledAt))}",
                            fontSize = 12.sp,
                            color = InkSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Weekly Insights (real user data only)
            val activeWeekDays = weeklyTrack.filter { it.hasAnyData }
            Surface(
                onClick = onNavigateToTrack,
                shape = RoundedCornerShape(16.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Weekly Insights",
                        fontFamily = RhiviiTypography.UiSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = InkPrimary,
                    )
                    if (activeWeekDays.isEmpty()) {
                        Text(
                            text = "Log activity, water, or sleep in Track to view your 7-day insights.",
                            fontSize = 12.5.sp,
                            color = InkSecondary,
                        )
                    } else {
                        val totalSteps = activeWeekDays.sumOf { it.steps }
                        val avgWater = activeWeekDays.filter { it.waterGlasses > 0 }.map { it.waterGlasses }.let {
                            if (it.isEmpty()) 0 else it.average().toInt()
                        }
                        val avgSleepMins = activeWeekDays.filter { it.sleepMinutes > 0 }.map { it.sleepMinutes }.let {
                            if (it.isEmpty()) 0 else it.average().toInt()
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WeeklyInsightMetric(Icons.AutoMirrored.Outlined.DirectionsWalk, "$totalSteps", "steps (7d)")
                            WeeklyInsightMetric(Icons.Outlined.WaterDrop, "$avgWater gl", "avg water")
                            WeeklyInsightMetric(
                                Icons.Outlined.Bedtime,
                                if (avgSleepMins == 0) "—" else "${avgSleepMins / 60}h ${avgSleepMins % 60}m",
                                "avg sleep",
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun HomeQuickShortcutCard(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BrandOrange.copy(alpha = 0.09f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(18.dp))
            }
            Text(
                text = label,
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = InkPrimary,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ProgressQuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = InkPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WeeklyInsightMetric(
    icon: ImageVector,
    value: String,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Column {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = InkPrimary)
            Text(label, fontSize = 11.sp, color = InkSecondary)
        }
    }
}

@Composable
private fun DashboardAvatarButton(
    name: String,
    photoPath: String?,
    onClick: () -> Unit,
) {
    val bitmap = remember(photoPath) {
        photoPath?.let { path ->
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(path)?.asImageBitmap() else null
        }
    }
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = BrandOrange.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Profile",
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    text = initial,
                    fontFamily = RhiviiTypography.UiSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = BrandOrange,
                )
            }
        }
    }
}

private fun timeGreetingPrefix(): String {
    val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hr < 12 -> "Good Morning"
        hr < 17 -> "Good Afternoon"
        else -> "Good Evening"
    }
}

private fun loadDashboardProfileName(context: Context): String {
    val prefs = context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE)
    return prefs.getString("full_name", null)?.takeIf { it.isNotBlank() } ?: ""
}

private fun loadDashboardProfilePhoto(context: Context): String? {
    val prefs = context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE)
    return prefs.getString("profile_photo_path", null)?.takeIf { it.isNotBlank() }
}
