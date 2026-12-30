package com.voicereminder

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Scaffold
import androidx.navigation.compose.currentBackStackEntryAsState
import com.voicereminder.ui.AppBottomNavigation
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import com.voicereminder.voice.VoiceActivationOverlay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.voicereminder.notification.NotificationHelper
import com.voicereminder.ui.AiBehaviourSettingsScreen
import com.voicereminder.ui.AppSettingsScreen
import com.voicereminder.ui.CharacterDetailsScreen
import com.voicereminder.ui.DashboardScreen
import com.voicereminder.ui.DevotionalSpaceScreen
import com.voicereminder.ui.EditProfileScreen
import com.voicereminder.ui.EmotionalSupportScreen
import com.voicereminder.ui.ConversationHistoryScreen
import com.voicereminder.ui.DocumentAIViewScreen
import com.voicereminder.ui.DocumentsScreen
import com.voicereminder.ui.HealthHubScreen
import com.voicereminder.ui.MedicineManagerScreen
import com.voicereminder.ui.MemoryManagementScreen
import com.voicereminder.ui.MemoryScreen
import com.voicereminder.ui.NewReminderScreen
import com.voicereminder.ui.NewTaskScreen
import com.voicereminder.ui.NoteEditorScreen
import com.voicereminder.ui.NotesScreen
import com.voicereminder.ui.NotificationCentreScreen
import com.voicereminder.ui.NotificationSettingsScreen
import com.voicereminder.ui.NutritionTrackerScreen
import com.voicereminder.ui.OnboardingFlowScreen
import com.voicereminder.ui.PersonalTrackerScreen
import com.voicereminder.ui.PrivacySecurityScreen
import com.voicereminder.ui.RhiviiSplashScreen
import com.voicereminder.ui.SearchResultsScreen
import com.voicereminder.ui.ReminderDetailScreen
import com.voicereminder.ui.RemindersScreen
import com.voicereminder.ui.ResearchScreen
import com.voicereminder.ui.SettingsScreen
import com.voicereminder.ui.TasksScreen
import com.voicereminder.ui.VoiceWakeWordSettingsScreen
import com.voicereminder.ui.WellbeingScreen
import com.voicereminder.ui.theme.VoiceReminderTheme
import com.voicereminder.viewmodel.ReminderViewModel

// ============================================================
// Application class
// ============================================================

class VoiceReminderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                getSharedPreferences("rhivii_crash_prefs", MODE_PRIVATE)
                    .edit()
                    .putString("last_crash", "${throwable.javaClass.name}: ${throwable.message}\n${android.util.Log.getStackTraceString(throwable).take(4000)}")
                    .putLong("last_crash_ms", System.currentTimeMillis())
                    .commit()
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
        // Initialize Rive native runtime once at application startup
        app.rive.runtime.kotlin.core.Rive.init(this)
        // Create notification channel on app start (safe to call repeatedly)
        NotificationHelper.createNotificationChannel(this)
        com.voicereminder.network.AuthManager.init(this)
    }
}

// ============================================================
// Navigation routes
// ============================================================

private object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val CHARACTERS = "characters"
    const val CHARACTER_DETAILS = "character_details"
    const val REMINDERS = "reminders"
    const val NEW_REMINDER = "new_reminder"
    const val TASKS = "tasks"
    const val NEW_TASK = "new_task"
    const val NOTES = "notes"
    const val NOTE_EDITOR = "note_editor"
    const val DOCUMENTS = "documents"
    const val DOCUMENT_AI = "document_ai"
    const val RESEARCH = "research"
    const val MEMORY = "memory"
    const val SETTINGS = "settings"
    const val EDIT_PROFILE = "edit_profile"
    const val VOICE_SETTINGS = "voice_settings"
    const val AI_BEHAVIOUR = "ai_behaviour"
    const val NOTIFICATION_SETTINGS = "notification_settings"
    const val NOTIFICATION_CENTRE = "notification_centre"
    const val SEARCH = "search"
    const val PRIVACY_SECURITY = "privacy_security"
    const val APP_SETTINGS = "app_settings"
    const val HISTORY = "history"
    const val TRACK = "track"
    const val WELLBEING = "wellbeing"
    const val HEALTH = "health"
    const val DEVOTION = "devotion"
    const val EMOTIONAL_SUPPORT = "emotional_support"
    const val WORKSPACE = "workspace"
    const val REMINDER_DETAIL = "reminder_detail"
}

// ============================================================
// MainActivity
// ============================================================

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        super.onCreate(savedInstanceState)

        setContent {
            VoiceReminderTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    VoiceReminderAppUI()
                    CrashDiagnosticDialogIfPresent()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.voicereminder.voice.VoiceSessionManager.instance?.onAppResumed()
            ?: run { com.voicereminder.voice.VoiceSessionManager.isAppInForeground = true }
        com.voicereminder.voice.RhiviiOverlayService.stop(this)
    }

    override fun onPause() {
        super.onPause()
        com.voicereminder.voice.VoiceSessionManager.instance?.onAppPaused()
            ?: run { com.voicereminder.voice.VoiceSessionManager.isAppInForeground = false }
        val wakeEnabled = getSharedPreferences(
            com.voicereminder.voice.VoiceSessionManager.PREFS_VOICE,
            MODE_PRIVATE,
        ).getBoolean(com.voicereminder.voice.VoiceSessionManager.KEY_WAKE_WORD_ENABLED, false)
        val listeningMode = getSharedPreferences(
            com.voicereminder.voice.VoiceSessionManager.PREFS_VOICE_SETTINGS,
            MODE_PRIVATE,
        ).getString(
            com.voicereminder.voice.VoiceSessionManager.KEY_LISTENING_MODE,
            com.voicereminder.voice.VoiceSessionManager.MODE_APP_ACTIVE,
        )
        if (wakeEnabled &&
            listeningMode == com.voicereminder.voice.VoiceSessionManager.MODE_ALWAYS_ON &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this))
        ) {
            com.voicereminder.voice.RhiviiOverlayService.start(this)
        }
    }
}

// ============================================================
// Root composable with permission handling + navigation
// ============================================================

@Composable
private fun VoiceReminderAppUI() {
    val navController = rememberNavController()
    val viewModel: ReminderViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val allReminders by viewModel.allReminders.collectAsState()

    // ── Permission handling ─────────────────────────────────
    val context = androidx.compose.ui.platform.LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasMicPermission = granted
            if (granted) viewModel.onMicPermissionGranted()
        },
    )

    // ── Overlay permission handling ────────────────────────
    var hasOverlayPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else true
        )
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Settings.canDrawOverlays(context)
                } else true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // ── Navigation ──────────────────────────────────────────
    // First-time and returning users see the premium RHIVII animated brand screen
    val startDest = Routes.SPLASH
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isSplash = currentRoute == null || currentRoute == Routes.SPLASH
    val showBottomBar = currentRoute != null && currentRoute !in listOf(
        Routes.SPLASH,
        Routes.ONBOARDING,
        Routes.LOGIN,
        Routes.REGISTER,
    )

    var favoriteCharacterIds by remember {
        mutableStateOf(emptySet<com.voicereminder.ui.theme.CompanionCharacterId>())
    }
    var activeCompanion by remember {
        mutableStateOf(com.voicereminder.ui.theme.DefaultCompanions.first())
    }
    val toggleFavorite: (com.voicereminder.ui.theme.CompanionCharacterId) -> Unit = { id ->
        favoriteCharacterIds = if (favoriteCharacterIds.contains(id)) {
            favoriteCharacterIds - id
        } else {
            favoriteCharacterIds + id
        }
    }

    // Request permission after splash completes, and start engine if already granted
    var hasCheckedInitialPermission by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (com.voicereminder.network.RhiviiCloudSync.hasRealSession()) {
            com.voicereminder.network.RhiviiCloudSync.syncAll(context)
        }
    }
    LaunchedEffect(currentRoute) {
        if (!isSplash && currentRoute != Routes.ONBOARDING && currentRoute != Routes.LOGIN && currentRoute != Routes.REGISTER && !hasCheckedInitialPermission) {
            hasCheckedInitialPermission = true
            if (hasMicPermission) {
                viewModel.onMicPermissionGranted()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.White,
        bottomBar = {
            if (showBottomBar) {
                AppBottomNavigation(
                    currentRoute = currentRoute,
                    onNavigateToHome = {
                        navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                    },
                    onNavigateToTrack = { navController.navigate(Routes.TRACK) { popUpTo(Routes.HOME) } },
                    onNavigateToWellbeing = { navController.navigate(Routes.WELLBEING) { popUpTo(Routes.HOME) } },
                    onNavigateToCompanions = { navController.navigate(Routes.CHARACTERS) { popUpTo(Routes.HOME) } },
                    onNavigateToProfile = { navController.navigate(Routes.SETTINGS) { popUpTo(Routes.HOME) } },
                )
            }
        }
    ) { innerPadding ->
        val contentModifier = if (isSplash) {
            Modifier.fillMaxSize()
        } else {
            Modifier.fillMaxSize().padding(innerPadding)
        }
        Box(modifier = contentModifier) {

        NavHost(navController = navController, startDestination = startDest) {

        composable(Routes.SPLASH) {
            RhiviiSplashScreen(
                onAnimationComplete = {
                    val done = context.getSharedPreferences("rhivii_onboarding_prefs", android.content.Context.MODE_PRIVATE)
                        .getBoolean("onboarding_completed", false)
                    val target = if (done) Routes.HOME else Routes.ONBOARDING
                    navController.navigate(target) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.ONBOARDING) {
            OnboardingFlowScreen(
                onOnboardingFinished = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.LOGIN) {
            com.voicereminder.ui.LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) }
            )
        }

        composable(Routes.REGISTER) {
            com.voicereminder.ui.RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToLogin = { navController.popBackStack() },
            )
        }

        composable(Routes.HOME) {
            DashboardScreen(
                uiState = uiState,
                reminders = allReminders,
                favoriteCharacterIds = favoriteCharacterIds,
                activeCompanion = activeCompanion,
                onToggleFavorite = toggleFavorite,
                onSelectCompanion = { activeCompanion = it },
                onToggleReminder = { viewModel.updateReminder(it.copy(isCompleted = !it.isCompleted)) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismiss = { viewModel.dismissState() },
                onNavigateToCharacters = { navController.navigate(Routes.CHARACTERS) },
                onNavigateToReminders = { navController.navigate(Routes.REMINDERS) },
                onNavigateToNotificationCentre = { navController.navigate(Routes.NOTIFICATION_CENTRE) },
                onNavigateToTasks = { navController.navigate(Routes.TASKS) },
                onNavigateToNotes = { navController.navigate(Routes.NOTES) },
                onNavigateToDocuments = { navController.navigate(Routes.DOCUMENTS) },
                onNavigateToResearch = { navController.navigate(Routes.RESEARCH) },
                onNavigateToHistory = { navController.navigate(Routes.HISTORY) },
                onNavigateToMemory = { navController.navigate(Routes.MEMORY) },
                onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
                onNavigateToSearch = { navController.navigate(Routes.SEARCH) },
                onNavigateToTrack = { navController.navigate(Routes.TRACK) },
                onNavigateToWellbeing = { navController.navigate(Routes.WELLBEING) },
                onNavigateToHealth = { tab -> navController.navigate("${Routes.HEALTH}/$tab") },
                onNavigateToDevotion = { navController.navigate(Routes.DEVOTION) },
                onNavigateToEmotionalSupport = { navController.navigate(Routes.EMOTIONAL_SUPPORT) },
                onOpenReminderDetail = { reminder -> navController.navigate("${Routes.REMINDER_DETAIL}/${reminder.id}") },
                onSubmitText = { text -> viewModel.submitManualText(text) },
                hasOverlayPermission = hasOverlayPermission,
                onRequestOverlayPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        try {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                }
            )
        }

        composable(Routes.WELLBEING) {
            WellbeingScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenNutrition = { navController.navigate("${Routes.HEALTH}/nutrition") },
                onOpenMedicine = { navController.navigate("${Routes.HEALTH}/medicine") },
                onOpenEmotionalSupport = { navController.navigate(Routes.EMOTIONAL_SUPPORT) },
                onOpenDevotion = { navController.navigate(Routes.DEVOTION) },
                onOpenNotes = { navController.navigate(Routes.NOTES) },
                onStartVoiceRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onSubmitVoiceCommand = { cmd -> viewModel.submitManualText(cmd) },
                onOpenProfile = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.TRACK) {
            PersonalTrackerScreen(
                onBack = { navController.popBackStack() },
                onOpenEmotionalSupport = { navController.navigate(Routes.EMOTIONAL_SUPPORT) },
                onOpenProfile = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.EMOTIONAL_SUPPORT) {
            EmotionalSupportScreen(
                onBack = { navController.popBackStack() },
                onStartSupportChat = { prompt ->
                    viewModel.submitManualText(prompt)
                    navController.navigate(Routes.HISTORY)
                },
            )
        }

        composable(
            route = "${Routes.HEALTH}/{tab}",
            arguments = listOf(navArgument("tab") { type = NavType.StringType })
        ) { backStackEntry ->
            val tab = backStackEntry.arguments?.getString("tab") ?: "nutrition"
            if (tab == "nutrition") {
                NutritionTrackerScreen(
                    onBack = { navController.popBackStack() }
                )
            } else if (tab == "medicine") {
                MedicineManagerScreen(
                    onBack = { navController.popBackStack() }
                )
            } else {
                HealthHubScreen(
                    initialTab = tab,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(Routes.DEVOTION) {
            DevotionalSpaceScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CHARACTERS) {
            com.voicereminder.ui.CharactersScreen(
                favoriteIds = favoriteCharacterIds,
                activeCompanionKey = activeCompanion.key,
                hasUnreadNotifications = allReminders.any { !it.isCompleted && it.scheduledAt > 0L },
                recentCompanionKeys = viewModel.getConversationSummaries().map { it.characterKey },
                onToggleFavorite = toggleFavorite,
                onStartChat = { character ->
                    activeCompanion = character
                    navController.navigate(Routes.HISTORY)
                },
                onOpenCharacterDetails = { character ->
                    activeCompanion = character
                    navController.navigate("${Routes.CHARACTER_DETAILS}/${character.key}")
                },
                onNotificationClick = { navController.navigate(Routes.NOTIFICATION_CENTRE) },
                onProfileClick = { navController.navigate(Routes.SETTINGS) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = "${Routes.CHARACTER_DETAILS}/{characterKey}",
            arguments = listOf(navArgument("characterKey") { type = NavType.StringType }),
        ) { backStackEntry ->
            val key = backStackEntry.arguments?.getString("characterKey")
            val character = com.voicereminder.ui.theme.DefaultCompanions.firstOrNull { it.key == key }
                ?: activeCompanion
            CharacterDetailsScreen(
                character = character,
                isFavorite = favoriteCharacterIds.contains(character.id),
                reminders = allReminders,
                hasMicPermission = hasMicPermission,
                hasOverlayPermission = hasOverlayPermission,
                onToggleFavorite = { toggleFavorite(character.id) },
                onChatWithCharacter = { chosen ->
                    activeCompanion = chosen
                    navController.navigate(Routes.HISTORY)
                },
                onStartVoiceConversation = { chosen ->
                    activeCompanion = chosen
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onNavigateToReminders = { navController.navigate(Routes.REMINDERS) },
                onNavigateToTasks = { navController.navigate(Routes.TASKS) },
                onNavigateToNotes = { navController.navigate(Routes.NOTES) },
                onPlanMyDay = { chosen ->
                    activeCompanion = chosen
                    viewModel.submitManualText("Help me plan my day with priorities, breaks, and reminders.")
                    navController.navigate(Routes.HISTORY)
                },
                onOpenMemory = { navController.navigate(Routes.MEMORY) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.REMINDERS) {
            RemindersScreen(
                reminders = allReminders,
                uiState = uiState,
                onOpenDetail = { reminder -> navController.navigate("${Routes.REMINDER_DETAIL}/${reminder.id}") },
                onOpenNewReminder = { navController.navigate(Routes.NEW_REMINDER) },
                onComplete = { viewModel.markReminderCompleted(it) },
                onRestore = { viewModel.restoreReminder(it) },
                onSnooze = { viewModel.snoozeReminder(it) },
                onReschedule = { viewModel.rescheduleReminder(it) },
                onDelete = { viewModel.deleteReminder(it) },
                onCreateManualReminder = { title, desc, millis, repeat, notify, priority ->
                    viewModel.createManualReminder(title, desc, millis, repeat, notify, priority)
                },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissState = { viewModel.dismissState() },
                onAttachFile = { },
                onCaptureDocument = { },
                onOpenCamera = { },
                onSubmitText = { text -> viewModel.submitManualText(text) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.NEW_REMINDER) {
            NewReminderScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onCreateReminder = { title, desc, millis, repeat, notify, priority ->
                    viewModel.createManualReminder(title, desc, millis, repeat, notify, priority)
                },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissVoiceState = { viewModel.dismissState() },
            )
        }

        composable(Routes.TASKS) {
            TasksScreen(
                tasks = allReminders,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenDetail = { reminder -> navController.navigate("${Routes.REMINDER_DETAIL}/${reminder.id}") },
                onOpenNewTask = { navController.navigate(Routes.NEW_TASK) },
                onComplete = { viewModel.markReminderCompleted(it) },
                onRestore = { viewModel.restoreReminder(it) },
                onSnooze = { viewModel.snoozeReminder(it) },
                onReschedule = { viewModel.rescheduleReminder(it) },
                onDelete = { viewModel.deleteReminder(it) },
                onCreateManualTask = { title, desc, millis, repeat, notify, priority ->
                    viewModel.createManualReminder(title, desc, millis, repeat, notify, priority)
                },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissState = { viewModel.dismissState() },
                onSubmitText = { text -> viewModel.submitManualText(text) },
            )
        }

        composable(Routes.NEW_TASK) {
            NewTaskScreen(
                onBack = { navController.popBackStack() },
                onCreateTask = { title, desc, millis, repeat, notify, priority ->
                    viewModel.createManualReminder(title, desc, millis, repeat, notify, priority)
                },
            )
        }

        composable(Routes.NOTES) {
            NotesScreen(
                notes = allReminders,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onOpenNoteEditor = { note ->
                    if (note != null) {
                        navController.navigate("${Routes.NOTE_EDITOR}?noteId=${note.id}")
                    } else {
                        navController.navigate(Routes.NOTE_EDITOR)
                    }
                },
                onSaveNote = { id, title, content, category, tags, isPinned, isArchived, createdAt ->
                    viewModel.saveNote(
                        id = id,
                        title = title,
                        content = content,
                        category = category,
                        tags = tags,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = createdAt,
                    )
                },
                onTogglePin = { note, isPinned, category, tags ->
                    viewModel.toggleNotePin(note, isPinned, category, tags)
                },
                onToggleArchive = { note ->
                    viewModel.toggleNoteArchive(note)
                },
                onDelete = { viewModel.deleteReminder(it) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissState = { viewModel.dismissState() },
                onSubmitText = { text -> viewModel.submitManualText(text) },
            )
        }

        composable(
            route = "${Routes.NOTE_EDITOR}?noteId={noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId")
            val existing = remember(noteId, allReminders) {
                if (noteId != null) allReminders.firstOrNull { it.id == noteId } else null
            }
            NoteEditorScreen(
                initialNote = existing,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSaveNote = { id, title, content, category, tags, isPinned, isArchived, createdAt ->
                    viewModel.saveNote(
                        id = id,
                        title = title,
                        content = content,
                        category = category,
                        tags = tags,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = createdAt,
                    )
                },
                onDeleteNote = { viewModel.deleteReminder(it) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissVoiceState = { viewModel.dismissState() },
            )
        }

        composable(
            route = "${Routes.NOTE_EDITOR}?noteId={noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId")
            val existing = remember(noteId, allReminders) {
                if (noteId != null) allReminders.firstOrNull { it.id == noteId } else null
            }
            NoteEditorScreen(
                initialNote = existing,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSaveNote = { id, title, content, category, tags, isPinned, isArchived, createdAt ->
                    viewModel.saveNote(
                        id = id,
                        title = title,
                        content = content,
                        category = category,
                        tags = tags,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = createdAt,
                    )
                },
                onDeleteNote = { viewModel.deleteReminder(it) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissVoiceState = { viewModel.dismissState() },
            )
        }

        composable(Routes.DOCUMENTS) {
            DocumentsScreen(
                onBack = { navController.popBackStack() },
                onOpenDocument = { name -> navController.navigate("${Routes.DOCUMENT_AI}/${name}") },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissState = { viewModel.dismissState() },
                onAttachFile = { },
                onCaptureDocument = { },
                onOpenCamera = { },
                onSubmitText = { text -> viewModel.submitManualText(text) },
            )
        }

        composable(
            route = "${Routes.NOTE_EDITOR}?noteId={noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId")
            val existing = remember(noteId, allReminders) {
                if (noteId != null) allReminders.firstOrNull { it.id == noteId } else null
            }
            NoteEditorScreen(
                initialNote = existing,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSaveNote = { id, title, content, category, tags, isPinned, isArchived, createdAt ->
                    viewModel.saveNote(
                        id = id,
                        title = title,
                        content = content,
                        category = category,
                        tags = tags,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = createdAt,
                    )
                },
                onDeleteNote = { viewModel.deleteReminder(it) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissVoiceState = { viewModel.dismissState() },
            )
        }

        composable(
            route = "${Routes.NOTE_EDITOR}?noteId={noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId")
            val existing = remember(noteId, allReminders) {
                if (noteId != null) allReminders.firstOrNull { it.id == noteId } else null
            }
            NoteEditorScreen(
                initialNote = existing,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSaveNote = { id, title, content, category, tags, isPinned, isArchived, createdAt ->
                    viewModel.saveNote(
                        id = id,
                        title = title,
                        content = content,
                        category = category,
                        tags = tags,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = createdAt,
                    )
                },
                onDeleteNote = { viewModel.deleteReminder(it) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissVoiceState = { viewModel.dismissState() },
            )
        }

        composable(
            route = "${Routes.DOCUMENT_AI}/{name}",
            arguments = listOf(navArgument("name") { type = NavType.StringType }),
        ) { backStackEntry ->
            val name = backStackEntry.arguments?.getString("name") ?: "Document"
            DocumentAIViewScreen(
                documentName = name,
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.RESEARCH) {
            ResearchScreen(
                onBack = { navController.popBackStack() },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissState = { viewModel.dismissState() },
                onAttachFile = { },
                onCaptureDocument = { },
                onOpenCamera = { },
                onSubmitText = { text -> viewModel.submitManualText(text) },
            )
        }

        composable(
            route = "${Routes.NOTE_EDITOR}?noteId={noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId")
            val existing = remember(noteId, allReminders) {
                if (noteId != null) allReminders.firstOrNull { it.id == noteId } else null
            }
            NoteEditorScreen(
                initialNote = existing,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSaveNote = { id, title, content, category, tags, isPinned, isArchived, createdAt ->
                    viewModel.saveNote(
                        id = id,
                        title = title,
                        content = content,
                        category = category,
                        tags = tags,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = createdAt,
                    )
                },
                onDeleteNote = { viewModel.deleteReminder(it) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissVoiceState = { viewModel.dismissState() },
            )
        }

        composable(
            route = "${Routes.NOTE_EDITOR}?noteId={noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId")
            val existing = remember(noteId, allReminders) {
                if (noteId != null) allReminders.firstOrNull { it.id == noteId } else null
            }
            NoteEditorScreen(
                initialNote = existing,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSaveNote = { id, title, content, category, tags, isPinned, isArchived, createdAt ->
                    viewModel.saveNote(
                        id = id,
                        title = title,
                        content = content,
                        category = category,
                        tags = tags,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = createdAt,
                    )
                },
                onDeleteNote = { viewModel.deleteReminder(it) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissVoiceState = { viewModel.dismissState() },
            )
        }

        composable(Routes.MEMORY) {
            MemoryManagementScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = "${Routes.NOTE_EDITOR}?noteId={noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId")
            val existing = remember(noteId, allReminders) {
                if (noteId != null) allReminders.firstOrNull { it.id == noteId } else null
            }
            NoteEditorScreen(
                initialNote = existing,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSaveNote = { id, title, content, category, tags, isPinned, isArchived, createdAt ->
                    viewModel.saveNote(
                        id = id,
                        title = title,
                        content = content,
                        category = category,
                        tags = tags,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = createdAt,
                    )
                },
                onDeleteNote = { viewModel.deleteReminder(it) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissVoiceState = { viewModel.dismissState() },
            )
        }

        composable(
            route = "${Routes.NOTE_EDITOR}?noteId={noteId}",
            arguments = listOf(
                navArgument("noteId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId")
            val existing = remember(noteId, allReminders) {
                if (noteId != null) allReminders.firstOrNull { it.id == noteId } else null
            }
            NoteEditorScreen(
                initialNote = existing,
                uiState = uiState,
                onBack = { navController.popBackStack() },
                onSaveNote = { id, title, content, category, tags, isPinned, isArchived, createdAt ->
                    viewModel.saveNote(
                        id = id,
                        title = title,
                        content = content,
                        category = category,
                        tags = tags,
                        isPinned = isPinned,
                        isArchived = isArchived,
                        createdAt = createdAt,
                    )
                },
                onDeleteNote = { viewModel.deleteReminder(it) },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissVoiceState = { viewModel.dismissState() },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                reminders = allReminders,
                uiState = uiState,
                activeCompanionName = activeCompanion.name,
                favoriteCount = favoriteCharacterIds.size,
                onNavigateToReminders = { navController.navigate(Routes.REMINDERS) },
                onNavigateToTasks = { navController.navigate(Routes.TASKS) },
                onNavigateToNotes = { navController.navigate(Routes.NOTES) },
                onNavigateToCharacters = { navController.navigate(Routes.CHARACTERS) },
                onNavigateToHistory = { navController.navigate(Routes.HISTORY) },
                onNavigateToMemory = { navController.navigate(Routes.MEMORY) },
                onOpenEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                onOpenVoiceSettings = { navController.navigate(Routes.VOICE_SETTINGS) },
                onOpenAiBehaviour = { navController.navigate(Routes.AI_BEHAVIOUR) },
                onOpenNotificationSettings = { navController.navigate(Routes.NOTIFICATION_SETTINGS) },
                onOpenNotificationCentre = { navController.navigate(Routes.NOTIFICATION_CENTRE) },
                onOpenPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                onOpenAppSettings = { navController.navigate(Routes.APP_SETTINGS) },
                onSetWakeWordEnabled = { enabled ->
                    if (enabled && !hasMicPermission) {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else if (enabled) {
                        viewModel.onMicPermissionGranted()
                    }
                    viewModel.setWakeWordEnabled(enabled)
                },
                onSignOut = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.EDIT_PROFILE) {
            EditProfileScreen(
                activeCompanionName = activeCompanion.name,
                onBack = { navController.popBackStack() },
                onAccountDeleted = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.VOICE_SETTINGS) {
            val voiceUiState by viewModel.voiceUiState.collectAsState()
            VoiceWakeWordSettingsScreen(
                voiceUiState = voiceUiState,
                hasMicPermission = hasMicPermission,
                hasOverlayPermission = hasOverlayPermission,
                onSetWakeWordEnabled = { enabled ->
                    if (enabled && hasMicPermission) {
                        viewModel.onMicPermissionGranted()
                    }
                    viewModel.setWakeWordEnabled(enabled)
                },
                onMicPermissionGranted = {
                    hasMicPermission = true
                    viewModel.onMicPermissionGranted()
                },
                onClearVoiceHistory = { viewModel.clearConversation(activeCompanion.key) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.AI_BEHAVIOUR) {
            AiBehaviourSettingsScreen(
                onOpenMemory = { navController.navigate(Routes.MEMORY) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.NOTIFICATION_SETTINGS) {
            NotificationSettingsScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.NOTIFICATION_CENTRE) {
            NotificationCentreScreen(
                onBack = { navController.popBackStack() },
                onOpenNotificationSettings = { navController.navigate(Routes.NOTIFICATION_SETTINGS) },
                onNavigateToTarget = { record ->
                    when (record.relatedEntityType) {
                        "reminder" -> {
                            if (record.relatedEntityId.isNotBlank()) {
                                navController.navigate("${Routes.REMINDER_DETAIL}/${record.relatedEntityId}")
                            } else {
                                navController.navigate(Routes.REMINDERS)
                            }
                        }
                        "task" -> navController.navigate(Routes.TASKS)
                        "note" -> {
                            if (record.relatedEntityId.isNotBlank()) {
                                navController.navigate("${Routes.NOTE_EDITOR}?noteId=${record.relatedEntityId}")
                            } else {
                                navController.navigate(Routes.NOTES)
                            }
                        }
                        "chat" -> {
                            val targetCompanion = com.voicereminder.ui.theme.DefaultCompanions
                                .firstOrNull { it.key == record.relatedEntityId }
                            if (targetCompanion != null) {
                                activeCompanion = targetCompanion
                            }
                            navController.navigate(Routes.HISTORY)
                        }
                        else -> navController.navigate(Routes.APP_SETTINGS)
                    }
                },
            )
        }

        composable(Routes.SEARCH) {
            SearchResultsScreen(
                allReminders = allReminders,
                searchableChatMessages = { viewModel.getAllSearchableChatMessages() },
                onBack = { navController.popBackStack() },
                onOpenChat = { charKey ->
                    val target = com.voicereminder.ui.theme.DefaultCompanions.firstOrNull { it.key == charKey }
                    if (target != null) activeCompanion = target
                    navController.navigate(Routes.HISTORY)
                },
                onOpenNote = { noteId ->
                    navController.navigate("${Routes.NOTE_EDITOR}?noteId=$noteId")
                },
                onOpenReminderOrTask = { id ->
                    navController.navigate("${Routes.REMINDER_DETAIL}/$id")
                },
                onToggleTaskComplete = { entity ->
                    viewModel.updateReminder(entity.copy(isCompleted = !entity.isCompleted))
                },
            )
        }

        composable(Routes.PRIVACY_SECURITY) {
            PrivacySecurityScreen(
                reminders = allReminders,
                conversationSummaries = { viewModel.getConversationSummaries() },
                onDeleteConversation = { key -> viewModel.clearConversation(key) },
                onOpenMemory = { navController.navigate(Routes.MEMORY) },
                onBack = { navController.popBackStack() },
                onSignedOut = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.APP_SETTINGS) {
            AppSettingsScreen(
                onOpenAiBehaviour = { navController.navigate(Routes.AI_BEHAVIOUR) },
                onOpenVoiceSettings = { navController.navigate(Routes.VOICE_SETTINGS) },
                onOpenNotificationSettings = { navController.navigate(Routes.NOTIFICATION_SETTINGS) },
                onOpenMemory = { navController.navigate(Routes.MEMORY) },
                onOpenPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.HISTORY) {
            LaunchedEffect(activeCompanion.key) {
                viewModel.setActiveCharacter(activeCompanion.key)
            }
            com.voicereminder.ui.RhiviiChatScreen(
                companion = activeCompanion,
                uiState = uiState,
                conversationSummaries = { viewModel.getConversationSummaries() },
                onBack = { navController.popBackStack() },
                onSubmitText = { text, replyTo -> viewModel.submitChatMessage(text, replyTo) },
                onSendAttachment = { name, mime, size, uri ->
                    viewModel.sendAttachmentMessage(name, mime, size, uri)
                },
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDeleteMessage = { id -> viewModel.deleteMessage(id) },
                onEditMessage = { id, newText -> viewModel.editUserMessage(id, newText) },
                onReactMessage = { id, emoji -> viewModel.toggleMessageReaction(id, emoji) },
                onRegenerateLast = { viewModel.regenerateLastResponse() },
                onSpeakMessage = { text -> viewModel.speakMessage(text) },
                onClearConversation = { key -> viewModel.clearConversation(key) },
                onRenameConversation = { key, title -> viewModel.renameConversation(key, title) },
                onSwitchCompanion = { chosen ->
                    activeCompanion = chosen
                    viewModel.setActiveCharacter(chosen.key)
                },
                onOpenCharacterProfile = { chosen ->
                    navController.navigate("${Routes.CHARACTER_DETAILS}/${chosen.key}")
                },
                onSaveReminderOrTask = { title, scheduledAtMillis, isTask ->
                    viewModel.createManualReminder(
                        title = title,
                        description = if (isTask) "Created from chat" else "Reminder from chat",
                        scheduledAtMillis = scheduledAtMillis,
                        repeatFrequency = "None",
                        notify = !isTask,
                        priority = "Medium",
                    )
                },
                onSaveNote = { title, content ->
                    viewModel.saveNote(
                        title = title,
                        content = content,
                        category = "My Notes",
                    )
                },
                onOpenCharacters = { navController.navigate(Routes.CHARACTERS) },
                onOpenReminders = { navController.navigate(Routes.REMINDERS) },
            )
        }

        composable(
            route = "${Routes.REMINDER_DETAIL}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { backStackEntry ->
            val reminderId = backStackEntry.arguments?.getString("id")
            val reminder = allReminders.firstOrNull { it.id == reminderId }
            if (reminder != null) {
                ReminderDetailScreen(
                    reminder = reminder,
                    onBack = { navController.popBackStack() },
                    onSave = { viewModel.updateReminder(it) },
                    onDelete = { viewModel.deleteReminder(it) },
                )
            }
        }

        composable(Routes.WORKSPACE) {
            com.voicereminder.ui.WorkspaceScreen(
                uiState = uiState,
                onStartRecording = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onStopRecording = { viewModel.stopRecordingAndProcess() },
                onCancelRecording = { viewModel.cancelRecording() },
                onDismissState = { viewModel.dismissState() },
                onAttachFile = { },
                onCaptureDocument = { },
                onOpenCamera = { },
                onSubmitText = { text -> viewModel.submitManualText(text) },
                onBack = { navController.popBackStack() },
            )
        }
    }

        if (showBottomBar && currentRoute != Routes.HISTORY) {
            val hasBottomEndFab = currentRoute in listOf(
                Routes.TASKS,
                Routes.NOTES,
                Routes.REMINDERS,
                Routes.WELLBEING,
                Routes.DEVOTION,
                Routes.EMOTIONAL_SUPPORT,
            ) || currentRoute?.startsWith(Routes.HEALTH) == true
            androidx.compose.material3.FloatingActionButton(
                onClick = {
                    if (currentRoute == Routes.HISTORY) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Routes.HISTORY) { popUpTo(Routes.HOME) }
                    }
                },
                shape = androidx.compose.foundation.shape.CircleShape,
                containerColor = androidx.compose.ui.graphics.Color(0xFFC96A2E),
                contentColor = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier
                    .align(if (hasBottomEndFab) Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(16.dp)
                    .size(50.dp),
            ) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Toggle AI Chat",
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        if (currentRoute != Routes.SPLASH) {
            val voiceUiState by viewModel.voiceUiState.collectAsState()
            VoiceActivationOverlay(
                uiState = voiceUiState,
                onCancel = { viewModel.cancelRecording() },
                onMicTap = {
                    if (hasMicPermission) {
                        viewModel.startRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                onConfirmCommand = { edited -> viewModel.confirmVoiceCommand(edited) },
                bottomPadding = if (showBottomBar && currentRoute != Routes.HISTORY) 74.dp else 18.dp,
                applySystemBarPadding = false,
            )
        }
    }
    }
}

@Composable
private fun CrashDiagnosticDialogIfPresent() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("rhivii_crash_prefs", android.content.Context.MODE_PRIVATE)
    }
    var crashText by remember {
        mutableStateOf(prefs.getString("last_crash", null)?.takeIf { it.isNotBlank() })
    }
    val log = crashText ?: return
    val scroll = androidx.compose.foundation.rememberScrollState()

    androidx.compose.material3.AlertDialog(
        onDismissRequest = {
            prefs.edit().remove("last_crash").remove("last_crash_ms").apply()
            crashText = null
        },
        title = { androidx.compose.material3.Text("Previous Crash Details") },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.verticalScroll(scroll),
            ) {
                androidx.compose.material3.Text(
                    text = log.take(2000),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                        as? android.content.ClipboardManager
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("RHIVII Crash", log))
                },
            ) {
                androidx.compose.material3.Text("Copy")
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = {
                    prefs.edit().remove("last_crash").remove("last_crash_ms").apply()
                    crashText = null
                },
            ) {
                androidx.compose.material3.Text("Dismiss")
            }
        },
    )
}
