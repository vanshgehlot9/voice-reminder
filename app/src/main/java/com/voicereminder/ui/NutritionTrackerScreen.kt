package com.voicereminder.ui

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalDining
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.voicereminder.ui.components.RhiviiCalendarDatePickerDialog
import com.voicereminder.ui.components.WellbeingVoiceCommandDialog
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.data.FoodItemEntry
import com.voicereminder.data.LifeManagementStore
import com.voicereminder.data.MealEntry
import com.voicereminder.data.MealPlanEntry
import com.voicereminder.data.NutritionData
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class NutritionTab(val label: String) {
    TODAY("Today"),
    INSIGHTS("Insights"),
    MEALS("Meals"),
    PLAN("Plan"),
}

private val MealCategories = listOf("Breakfast", "Lunch", "Dinner", "Snacks")

private val IndianFoodCatalog = listOf(
    FoodItemEntry(name = "Poha (1 bowl)", servingSize = "150 g", calories = 250, proteinG = 5f, carbsG = 45f, fatG = 5f, isEstimated = true),
    FoodItemEntry(name = "Idli with Sambar", servingSize = "2 idlis + bowl", calories = 280, proteinG = 9f, carbsG = 52f, fatG = 3f, isEstimated = true),
    FoodItemEntry(name = "Masala Dosa", servingSize = "1 medium", calories = 380, proteinG = 8f, carbsG = 56f, fatG = 13f, isEstimated = true),
    FoodItemEntry(name = "Upma (1 bowl)", servingSize = "160 g", calories = 260, proteinG = 6f, carbsG = 42f, fatG = 7f, isEstimated = true),
    FoodItemEntry(name = "Besan Chilla (2 pcs)", servingSize = "2 medium", calories = 240, proteinG = 12f, carbsG = 28f, fatG = 8f, isEstimated = true),
    FoodItemEntry(name = "Dal Tadka (1 bowl)", servingSize = "200 ml", calories = 220, proteinG = 11f, carbsG = 28f, fatG = 7f, isEstimated = true),
    FoodItemEntry(name = "Whole Wheat Roti", servingSize = "1 medium", calories = 95, proteinG = 3f, carbsG = 18f, fatG = 1f, isEstimated = true),
    FoodItemEntry(name = "Steamed Basmati Rice", servingSize = "1 cup (150 g)", calories = 195, proteinG = 4f, carbsG = 42f, fatG = 0.5f, isEstimated = true),
    FoodItemEntry(name = "Rajma Chawal", servingSize = "1 plate", calories = 430, proteinG = 15f, carbsG = 72f, fatG = 8f, isEstimated = true),
    FoodItemEntry(name = "Paneer Bhurji", servingSize = "150 g", calories = 340, proteinG = 18f, carbsG = 8f, fatG = 26f, isEstimated = true),
    FoodItemEntry(name = "Chole with 2 Rotis", servingSize = "1 plate", calories = 450, proteinG = 16f, carbsG = 68f, fatG = 12f, isEstimated = true),
    FoodItemEntry(name = "Khichdi (Moong Dal)", servingSize = "1 bowl", calories = 290, proteinG = 10f, carbsG = 48f, fatG = 6f, isEstimated = true),
    FoodItemEntry(name = "Sprouts Salad", servingSize = "1 bowl", calories = 140, proteinG = 9f, carbsG = 22f, fatG = 1.5f, isEstimated = true),
    FoodItemEntry(name = "Curd / Dahi (Plain)", servingSize = "150 g", calories = 95, proteinG = 5f, carbsG = 7f, fatG = 5f, isEstimated = true),
    FoodItemEntry(name = "Masala Chai (with milk)", servingSize = "1 cup", calories = 90, proteinG = 3f, carbsG = 11f, fatG = 3.5f, isEstimated = true),
    FoodItemEntry(name = "Banana", servingSize = "1 medium", calories = 105, proteinG = 1.3f, carbsG = 27f, fatG = 0.3f, isEstimated = true),
    FoodItemEntry(name = "Roasted Makhana", servingSize = "30 g", calories = 110, proteinG = 3f, carbsG = 21f, fatG = 1f, isEstimated = true),
)

private fun formatNutritionDay(dayKey: String): String {
    if (dayKey == LifeManagementStore.todayKey()) return "Today"
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val d = runCatching { sdf.parse(dayKey) }.getOrNull() ?: return dayKey
    return SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(d)
}

private fun shiftNutritionDay(dayKey: String, delta: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    cal.time = runCatching { sdf.parse(dayKey) }.getOrNull() ?: Date()
    cal.add(Calendar.DAY_OF_YEAR, delta)
    return sdf.format(cal.time)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionTrackerScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(NutritionTab.TODAY) }
    var selectedDayKey by rememberSaveable { mutableStateOf(LifeManagementStore.todayKey()) }

    var nutrition by remember(selectedDayKey) {
        mutableStateOf(LifeManagementStore.getNutrition(context, selectedDayKey))
    }
    var weeklyHistory by remember(selectedDayKey) {
        mutableStateOf(LifeManagementStore.getWeeklyNutritionHistory(context, selectedDayKey))
    }
    var customFoods by remember { mutableStateOf(LifeManagementStore.getCustomFoods(context)) }
    var mealPlan by remember { mutableStateOf(LifeManagementStore.getMealPlan(context)) }
    var favoriteMeals by remember { mutableStateOf(LifeManagementStore.getFavoriteMeals(context)) }

    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showAddMealDialog by remember { mutableStateOf(false) }
    var addMealInitialCategory by remember { mutableStateOf("Breakfast") }
    var editingMeal by remember { mutableStateOf<MealEntry?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
        }
    }

    fun refreshNutrition() {
        nutrition = LifeManagementStore.getNutrition(context, selectedDayKey)
        weeklyHistory = LifeManagementStore.getWeeklyNutritionHistory(context, selectedDayKey)
    }

    var showCalendarPicker by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }

    fun openDatePicker() {
        showCalendarPicker = true
    }

    Scaffold(
        containerColor = RhiviiColors.DashboardBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showVoiceDialog = true },
                shape = CircleShape,
                containerColor = RhiviiColors.DashboardPrimary,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier.size(56.dp),
            ) {
                Icon(Icons.Outlined.Mic, contentDescription = "Voice Meal Log", modifier = Modifier.size(24.dp))
            }
        },
    ) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .background(RhiviiColors.DashboardBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        // ── 1. Nutrition Header ─────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Nutrition",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 25.sp,
                        color = RhiviiColors.DashboardTextPrimary,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { searchExpanded = !searchExpanded },
                    shape = CircleShape,
                    color = if (searchExpanded) RhiviiColors.DashboardPrimary.copy(alpha = 0.12f) else RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search foods", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    onClick = { showHistorySheet = true },
                    shape = CircleShape,
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.History, contentDescription = "Food history", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        AnimatedVisibility(visible = searchExpanded) {
            Column {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search meals or Indian foods...") },
                    singleLine = true,
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RhiviiColors.DashboardPrimary,
                        unfocusedBorderColor = RhiviiColors.DashboardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // ── Date Selector ───────────────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { selectedDayKey = shiftNutritionDay(selectedDayKey, -1) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous day")
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { openDatePicker() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.CalendarMonth, null, tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = formatNutritionDay(selectedDayKey),
                        fontFamily = RhiviiTypography.UiSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = RhiviiColors.DashboardTextPrimary,
                    )
                }
                IconButton(onClick = { selectedDayKey = shiftNutritionDay(selectedDayKey, 1) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next day")
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ── 3. Four Navigation Tabs ─────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NutritionTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                Surface(
                    onClick = { selectedTab = tab },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, if (selected) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBorder),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.label,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) Color.White else RhiviiColors.DashboardTextPrimary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        when (selectedTab) {
            NutritionTab.TODAY -> NutritionTodaySection(
                nutrition = nutrition,
                favoriteMeals = favoriteMeals,
                searchQuery = searchQuery,
                onAddMeal = { cat ->
                    addMealInitialCategory = cat
                    showAddMealDialog = true
                },
                onScanMealPhoto = { photoPickerLauncher.launch("image/*") },
                onEditMeal = { editingMeal = it },
                onDeleteMeal = { id ->
                    LifeManagementStore.saveNutrition(
                        context,
                        nutrition.calorieTarget,
                        nutrition.meals.filterNot { it.id == id },
                        selectedDayKey,
                    )
                    refreshNutrition()
                },
                onToggleFavorite = { meal ->
                    val exists = favoriteMeals.any { it.name.equals(meal.name, ignoreCase = true) }
                    favoriteMeals = if (exists) {
                        LifeManagementStore.saveFavoriteMeals(context, favoriteMeals.filterNot { it.name.equals(meal.name, ignoreCase = true) })
                    } else {
                        LifeManagementStore.saveFavoriteMeals(context, favoriteMeals + meal)
                    }
                },
            )

            NutritionTab.INSIGHTS -> NutritionInsightsSection(weeklyHistory = weeklyHistory)

            NutritionTab.MEALS -> NutritionMealsLibrarySection(
                customFoods = customFoods,
                favoriteMeals = favoriteMeals,
                searchQuery = searchQuery,
                onQuickLogFood = { food ->
                    val meal = MealEntry(
                        name = food.name,
                        calories = food.calories,
                        isEstimated = food.isEstimated,
                        category = "Snacks",
                        mealTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()),
                        proteinG = food.proteinG,
                        carbsG = food.carbsG,
                        fatG = food.fatG,
                        items = listOf(food),
                    )
                    LifeManagementStore.saveNutrition(context, nutrition.calorieTarget, nutrition.meals + meal, selectedDayKey)
                    refreshNutrition()
                    selectedTab = NutritionTab.TODAY
                },
                onAddCustomFood = { custom ->
                    customFoods = LifeManagementStore.saveCustomFoods(context, customFoods + custom)
                },
                onDeleteCustomFood = { id ->
                    customFoods = LifeManagementStore.saveCustomFoods(context, customFoods.filterNot { it.id == id })
                },
            )

            NutritionTab.PLAN -> NutritionPlanSection(
                calorieTarget = nutrition.calorieTarget,
                mealPlan = mealPlan,
                favoriteMeals = favoriteMeals,
                onUpdateTarget = { newTarget ->
                    LifeManagementStore.saveNutrition(context, newTarget, nutrition.meals, selectedDayKey)
                    refreshNutrition()
                },
                onSavePlan = { updated ->
                    mealPlan = LifeManagementStore.saveMealPlan(context, updated)
                },
                onLogFavoriteToday = { fav ->
                    val logged = fav.copy(
                        id = java.util.UUID.randomUUID().toString(),
                        timestampMs = System.currentTimeMillis(),
                        mealTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()),
                    )
                    LifeManagementStore.saveNutrition(context, nutrition.calorieTarget, nutrition.meals + logged, selectedDayKey)
                    refreshNutrition()
                    selectedTab = NutritionTab.TODAY
                },
            )
        }

        Spacer(Modifier.height(92.dp))
    }
    }

    if (showCalendarPicker) {
        RhiviiCalendarDatePickerDialog(
            initialDayKey = selectedDayKey,
            disableFutureDates = true,
            onDismiss = { showCalendarPicker = false },
            onConfirm = { newKey ->
                selectedDayKey = newKey
                showCalendarPicker = false
            },
        )
    }

    if (showVoiceDialog) {
        WellbeingVoiceCommandDialog(
            title = "Voice Nutrition Log",
            exampleHint = "Try: \"Log my breakfast.\"",
            confirmationLabel = "Review & Log",
            disclaimer = "Review meal items and estimated nutritional values before saving.",
            onDismiss = { showVoiceDialog = false },
            onConfirmTranscript = { _ ->
                showVoiceDialog = false
                editingMeal = null
                showAddMealDialog = true
            },
        )
    }

    // ── Add / Edit Meal Dialog ──────────────────────────────────────────────────
    if (showAddMealDialog || editingMeal != null) {
        AddOrEditMealDialog(
            initialMeal = editingMeal,
            initialCategory = addMealInitialCategory,
            customFoods = customFoods,
            onDismiss = {
                showAddMealDialog = false
                editingMeal = null
            },
            onSaveCustomFood = { custom ->
                customFoods = LifeManagementStore.saveCustomFoods(context, customFoods + custom)
            },
            onSaveMeal = { saved ->
                val updated = if (editingMeal != null) {
                    nutrition.meals.map { if (it.id == saved.id) saved else it }
                } else {
                    nutrition.meals + saved
                }
                LifeManagementStore.saveNutrition(context, nutrition.calorieTarget, updated, selectedDayKey)
                refreshNutrition()
                showAddMealDialog = false
                editingMeal = null
            },
        )
    }

    // ── Photo-Based Food Review Dialog ──────────────────────────────────────────
    pickedPhotoUri?.let { uri ->
        PhotoFoodReviewDialog(
            photoUri = uri,
            customFoods = customFoods,
            onDismiss = { pickedPhotoUri = null },
            onConfirmMeal = { meal ->
                LifeManagementStore.saveNutrition(context, nutrition.calorieTarget, nutrition.meals + meal, selectedDayKey)
                refreshNutrition()
                pickedPhotoUri = null
            },
        )
    }

    // ── Food History Sheet ──────────────────────────────────────────────────────
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = RhiviiColors.DashboardBg,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "7-Day Meal History",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = RhiviiColors.DashboardTextPrimary,
                )
                val anyMeals = weeklyHistory.any { it.second.meals.isNotEmpty() }
                if (!anyMeals) {
                    Text(
                        text = "No meals logged in the past 7 days.",
                        fontSize = 13.sp,
                        color = RhiviiColors.DashboardTextSecondary,
                    )
                } else {
                    weeklyHistory.reversed().forEach { (day, data) ->
                        if (data.meals.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RhiviiColors.DashboardSurface,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(formatNutritionDay(day), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("${data.meals.size} meals · ${data.totalCalories} kcal", fontSize = 12.5.sp, color = RhiviiColors.DashboardTextSecondary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun NutritionTodaySection(
    nutrition: NutritionData,
    favoriteMeals: List<MealEntry>,
    searchQuery: String,
    onAddMeal: (String) -> Unit,
    onScanMealPhoto: () -> Unit,
    onEditMeal: (MealEntry) -> Unit,
    onDeleteMeal: (String) -> Unit,
    onToggleFavorite: (MealEntry) -> Unit,
) {
    val q = searchQuery.trim()
    val visibleMeals = remember(nutrition.meals, q) {
        if (q.isEmpty()) nutrition.meals
        else nutrition.meals.filter {
            it.name.contains(q, ignoreCase = true) || it.category.contains(q, ignoreCase = true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // ── Today Summary Card ──────────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val ratio = (nutrition.totalCalories.toFloat() / nutrition.calorieTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .semantics {
                                contentDescription = "${nutrition.totalCalories} of ${nutrition.calorieTarget} calories consumed"
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 10.dp.toPx()
                            drawArc(
                                color = RhiviiColors.DashboardBorder,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = RhiviiColors.DashboardPrimary,
                                startAngle = -90f,
                                sweepAngle = ratio * 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${nutrition.totalCalories}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = RhiviiColors.DashboardTextPrimary,
                            )
                            Text(
                                text = "kcal",
                                fontSize = 11.sp,
                                color = RhiviiColors.DashboardTextSecondary,
                            )
                        }
                    }

                    Spacer(Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Daily Target: ${nutrition.calorieTarget} kcal",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RhiviiColors.DashboardTextPrimary,
                        )
                        Text(
                            text = "Remaining: ${nutrition.remainingCalories} kcal",
                            fontSize = 13.sp,
                            color = RhiviiColors.DashboardPrimary,
                            fontWeight = FontWeight.Medium,
                        )
                        if (nutrition.hasEstimatedValues) {
                            Text(
                                text = "Includes estimated nutrition values",
                                fontSize = 11.sp,
                                color = RhiviiColors.DashboardTextSecondary,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = RhiviiColors.DashboardBorder)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MacroChip(label = "Protein", value = "${nutrition.totalProteinG.toInt()} g", modifier = Modifier.weight(1f))
                    MacroChip(label = "Carbs", value = "${nutrition.totalCarbsG.toInt()} g", modifier = Modifier.weight(1f))
                    MacroChip(label = "Fat", value = "${nutrition.totalFatG.toInt()} g", modifier = Modifier.weight(1f))
                }
            }
        }

        // ── Action Buttons: Add Meal + Optional Photo Recognition ───────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { onAddMeal("Breakfast") },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier.weight(1.25f),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Meal", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            }

            OutlinedButton(
                onClick = onScanMealPhoto,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Photo Log", color = RhiviiColors.DashboardTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        // ── Today's Meals by Category ───────────────────────────────────────────
        if (visibleMeals.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.LocalDining,
                title = "No meals logged",
                description = "Tap Add Meal to log Indian dishes, custom foods, or manual nutrition.",
                primaryActionLabel = "Add Meal",
                onPrimaryAction = { onAddMeal("Breakfast") },
                compact = true,
            )
        } else {
            MealCategories.forEach { category ->
                val catMeals = visibleMeals.filter { it.category.equals(category, ignoreCase = true) }
                if (catMeals.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = category,
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                color = RhiviiColors.DashboardTextPrimary,
                            )
                            Text(
                                text = "${catMeals.sumOf { it.calories }} kcal",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = RhiviiColors.DashboardTextSecondary,
                            )
                        }
                        catMeals.forEach { meal ->
                            val isFav = favoriteMeals.any { it.name.equals(meal.name, ignoreCase = true) }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = RhiviiColors.DashboardSurface,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = meal.name,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp,
                                            color = RhiviiColors.DashboardTextPrimary,
                                        )
                                        if (meal.items.isNotEmpty()) {
                                            Text(
                                                text = meal.items.joinToString(", ") { it.name },
                                                fontSize = 12.sp,
                                                color = RhiviiColors.DashboardTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        val timePart = if (meal.mealTime.isNotBlank()) "${meal.mealTime} · " else ""
                                        val estPart = if (meal.isEstimated) " (Est.)" else ""
                                        Text(
                                            text = "$timePart${meal.calories} kcal$estPart · P ${meal.proteinG.toInt()}g · C ${meal.carbsG.toInt()}g · F ${meal.fatG.toInt()}g",
                                            fontSize = 11.5.sp,
                                            color = RhiviiColors.DashboardTextSecondary,
                                        )
                                    }
                                    IconButton(onClick = { onToggleFavorite(meal) }, modifier = Modifier.size(30.dp)) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Favourite meal",
                                            tint = if (isFav) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardTextSecondary,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                    IconButton(onClick = { onEditMeal(meal) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit meal", tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = { onDeleteMeal(meal.id) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete meal", tint = RhiviiColors.DashboardTextSecondary, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = RhiviiColors.DashboardBg,
        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RhiviiColors.DashboardTextPrimary)
            Text(label, fontSize = 11.sp, color = RhiviiColors.DashboardTextSecondary)
        }
    }
}

@Composable
private fun NutritionInsightsSection(weeklyHistory: List<Pair<String, NutritionData>>) {
    val activeDays = weeklyHistory.filter { it.second.meals.isNotEmpty() }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (activeDays.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.RestaurantMenu,
                title = "No weekly nutrition data yet",
                description = "Log meals across the week to see calorie trends, macro averages, and meal consistency.",
                compact = true,
            )
        } else {
            val avgCal = activeDays.map { it.second.totalCalories }.average().toInt()
            val avgProtein = activeDays.map { it.second.totalProteinG.toDouble() }.average().toInt()
            val avgCarbs = activeDays.map { it.second.totalCarbsG.toDouble() }.average().toInt()
            val avgFat = activeDays.map { it.second.totalFatG.toDouble() }.average().toInt()

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Weekly Calorie Trends", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    val maxCal = (weeklyHistory.maxOfOrNull { it.second.totalCalories } ?: 1).coerceAtLeast(1)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .semantics { contentDescription = "Weekly calorie intake chart, average $avgCal kcal" },
                    ) {
                        val slotW = size.width / weeklyHistory.size
                        val barW = slotW * 0.48f
                        weeklyHistory.forEachIndexed { idx, (_, data) ->
                            val ratio = (data.totalCalories.toFloat() / maxCal).coerceIn(0f, 1f)
                            val barH = (size.height - 8.dp.toPx()) * ratio
                            drawRoundRect(
                                color = if (data.totalCalories > 0) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBorder,
                                topLeft = Offset(idx * slotW + (slotW - barW) / 2f, size.height - barH.coerceAtLeast(4.dp.toPx())),
                                size = Size(barW, barH.coerceAtLeast(4.dp.toPx())),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        weeklyHistory.forEach { (day, _) ->
                            Text(day.takeLast(2), fontSize = 10.sp, color = RhiviiColors.DashboardTextSecondary)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("7-Day Averages (${activeDays.size}/7 days logged)", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text("Average daily intake: $avgCal kcal", fontSize = 13.5.sp, color = RhiviiColors.DashboardTextPrimary)
                    Text("Protein: ${avgProtein} g · Carbohydrates: ${avgCarbs} g · Fat: ${avgFat} g", fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)
                    Text("Meal consistency: ${activeDays.size} of 7 days", fontSize = 13.sp, color = RhiviiColors.DashboardPrimary, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun NutritionMealsLibrarySection(
    customFoods: List<FoodItemEntry>,
    favoriteMeals: List<MealEntry>,
    searchQuery: String,
    onQuickLogFood: (FoodItemEntry) -> Unit,
    onAddCustomFood: (FoodItemEntry) -> Unit,
    onDeleteCustomFood: (String) -> Unit,
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    val allFoods = remember(customFoods) { customFoods + IndianFoodCatalog }
    val filtered = remember(allFoods, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) allFoods else allFoods.filter { it.name.contains(q, ignoreCase = true) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Indian & Custom Foods", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Button(
                onClick = { showCustomDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text("+ Custom Food", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        if (customFoods.isNotEmpty()) {
            Text("Your Custom Foods", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardPrimary)
            customFoods.forEach { food ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(food.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${food.servingSize} · ${food.calories} kcal · P ${food.proteinG.toInt()}g", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                        }
                        TextButton(onClick = { onQuickLogFood(food) }) {
                            Text("Log", color = RhiviiColors.DashboardPrimary, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { onDeleteCustomFood(food.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        Text("Regional & Common Foods (Approximate Estimates)", fontSize = 12.5.sp, color = RhiviiColors.DashboardTextSecondary)
        filtered.forEach { food ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(food.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = RhiviiColors.DashboardTextPrimary)
                        Text("${food.servingSize} · ~${food.calories} kcal · P ${food.proteinG.toInt()}g · C ${food.carbsG.toInt()}g · F ${food.fatG.toInt()}g", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                    }
                    TextButton(onClick = { onQuickLogFood(food) }) {
                        Text("+ Log", color = RhiviiColors.DashboardPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        CreateCustomFoodDialog(
            onDismiss = { showCustomDialog = false },
            onSave = {
                onAddCustomFood(it)
                showCustomDialog = false
            },
        )
    }
}

@Composable
private fun NutritionPlanSection(
    calorieTarget: Int,
    mealPlan: List<MealPlanEntry>,
    favoriteMeals: List<MealEntry>,
    onUpdateTarget: (Int) -> Unit,
    onSavePlan: (List<MealPlanEntry>) -> Unit,
    onLogFavoriteToday: (MealEntry) -> Unit,
) {
    var targetInput by remember(calorieTarget) { mutableStateOf(calorieTarget.toString()) }
    var planCategory by remember { mutableStateOf("Breakfast") }
    var planTitle by remember { mutableStateOf("") }
    var planCal by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Daily Goal Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Daily Calorie Goal", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text(
                    text = "Personal tracking target only — not medical advice.",
                    fontSize = 12.sp,
                    color = RhiviiColors.DashboardTextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it.filter(Char::isDigit) },
                        label = { Text("Daily Target (kcal)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            val t = targetInput.toIntOrNull() ?: calorieTarget
                            onUpdateTarget(t.coerceIn(800, 6000))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                    ) {
                        Text("Save", color = Color.White)
                    }
                }
            }
        }

        // Meal Plan Builder
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Meal Plan", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text("Plan your Breakfast, Lunch, Dinner & Snacks. Any ideas are general suggestions, not medical prescriptions.", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    MealCategories.forEach { cat ->
                        val active = planCategory == cat
                        Surface(
                            onClick = { planCategory = cat },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) {
                            Text(cat, fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = planTitle,
                        onValueChange = { planTitle = it },
                        label = { Text("Planned meal") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f),
                    )
                    OutlinedTextField(
                        value = planCal,
                        onValueChange = { planCal = it.filter(Char::isDigit) },
                        label = { Text("kcal") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f),
                    )
                }

                Button(
                    enabled = planTitle.isNotBlank(),
                    onClick = {
                        onSavePlan(mealPlan + MealPlanEntry(category = planCategory, title = planTitle.trim(), calories = planCal.toIntOrNull() ?: 0))
                        planTitle = ""
                        planCal = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Add to Plan", color = Color.White)
                }

                if (mealPlan.isNotEmpty()) {
                    HorizontalDivider(color = RhiviiColors.DashboardBorder)
                    mealPlan.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.category}: ${p.title}", fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                if (p.calories > 0) Text("~${p.calories} kcal", fontSize = 11.5.sp, color = RhiviiColors.DashboardTextSecondary)
                            }
                            IconButton(onClick = { onSavePlan(mealPlan.filterNot { it.id == p.id }) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove plan", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Saved Favourite Meals
        if (favoriteMeals.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saved Favourite Meals", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    favoriteMeals.forEach { fav ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fav.name, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text("${fav.calories} kcal", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                            }
                            TextButton(onClick = { onLogFavoriteToday(fav) }) {
                                Text("Log Today", color = RhiviiColors.DashboardPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddOrEditMealDialog(
    initialMeal: MealEntry?,
    initialCategory: String,
    customFoods: List<FoodItemEntry>,
    onDismiss: () -> Unit,
    onSaveCustomFood: (FoodItemEntry) -> Unit,
    onSaveMeal: (MealEntry) -> Unit,
) {
    var category by remember { mutableStateOf(initialMeal?.category ?: initialCategory) }
    var mealName by remember { mutableStateOf(initialMeal?.name ?: "") }
    var foodSearch by remember { mutableStateOf("") }
    var selectedItems by remember { mutableStateOf(initialMeal?.items ?: emptyList()) }
    var manualCalories by remember { mutableStateOf(initialMeal?.calories?.toString() ?: "") }
    var manualProtein by remember { mutableStateOf(if ((initialMeal?.proteinG ?: 0f) > 0f) initialMeal!!.proteinG.toInt().toString() else "") }
    var manualCarbs by remember { mutableStateOf(if ((initialMeal?.carbsG ?: 0f) > 0f) initialMeal!!.carbsG.toInt().toString() else "") }
    var manualFat by remember { mutableStateOf(if ((initialMeal?.fatG ?: 0f) > 0f) initialMeal!!.fatG.toInt().toString() else "") }
    var isEstimated by remember { mutableStateOf(initialMeal?.isEstimated ?: true) }
    var saveAsCustom by remember { mutableStateOf(false) }

    val catalog = remember(customFoods) { customFoods + IndianFoodCatalog }
    val matchingFoods = remember(catalog, foodSearch) {
        val q = foodSearch.trim()
        if (q.isEmpty()) catalog.take(5) else catalog.filter { it.name.contains(q, ignoreCase = true) }.take(6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = {
            Text(
                text = if (initialMeal == null) "Add Meal" else "Edit Meal",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.SemiBold,
                color = RhiviiColors.DashboardTextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    MealCategories.forEach { cat ->
                        val active = category == cat
                        Surface(
                            onClick = { category = cat },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) {
                            Text(cat, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = mealName,
                    onValueChange = { mealName = it },
                    label = { Text("Meal name (e.g. Breakfast)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = foodSearch,
                    onValueChange = { foodSearch = it },
                    label = { Text("Search Indian & regional foods") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                matchingFoods.forEach { food ->
                    Surface(
                        onClick = {
                            selectedItems = selectedItems + food
                            if (mealName.isBlank()) mealName = food.name
                            val totalCal = (selectedItems.sumOf { it.calories })
                            manualCalories = totalCal.toString()
                            manualProtein = selectedItems.sumOf { it.proteinG.toDouble() }.toInt().toString()
                            manualCarbs = selectedItems.sumOf { it.carbsG.toDouble() }.toInt().toString()
                            manualFat = selectedItems.sumOf { it.fatG.toDouble() }.toInt().toString()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = RhiviiColors.DashboardBg,
                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(food.name, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                            Text("+ ${food.calories} kcal", fontSize = 12.sp, color = RhiviiColors.DashboardPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (selectedItems.isNotEmpty()) {
                    Text("Added items (${selectedItems.size}): ${selectedItems.joinToString(", ") { it.name }}", fontSize = 11.5.sp, color = RhiviiColors.DashboardPrimary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manualCalories,
                        onValueChange = { manualCalories = it.filter(Char::isDigit) },
                        label = { Text("Calories") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = manualProtein,
                        onValueChange = { manualProtein = it.filter(Char::isDigit) },
                        label = { Text("Protein (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manualCarbs,
                        onValueChange = { manualCarbs = it.filter(Char::isDigit) },
                        label = { Text("Carbs (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = manualFat,
                        onValueChange = { manualFat = it.filter(Char::isDigit) },
                        label = { Text("Fat (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isEstimated, onCheckedChange = { isEstimated = it }, colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.DashboardPrimary))
                    Text("Estimated nutrition values", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                }
                if (initialMeal == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveAsCustom, onCheckedChange = { saveAsCustom = it }, colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.DashboardPrimary))
                        Text("Also save as custom food", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                    }
                }
            }
        },
        confirmButton = {
            val cal = manualCalories.toIntOrNull() ?: 0
            Button(
                enabled = mealName.isNotBlank() && cal > 0,
                onClick = {
                    val p = manualProtein.toFloatOrNull() ?: 0f
                    val c = manualCarbs.toFloatOrNull() ?: 0f
                    val f = manualFat.toFloatOrNull() ?: 0f
                    if (saveAsCustom) {
                        onSaveCustomFood(
                            FoodItemEntry(
                                name = mealName.trim(),
                                calories = cal,
                                proteinG = p,
                                carbsG = c,
                                fatG = f,
                                isEstimated = isEstimated,
                            ),
                        )
                    }
                    onSaveMeal(
                        (initialMeal ?: MealEntry(name = mealName.trim(), calories = cal)).copy(
                            name = mealName.trim(),
                            calories = cal,
                            isEstimated = isEstimated,
                            category = category,
                            mealTime = initialMeal?.mealTime?.ifBlank { SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()) }
                                ?: SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()),
                            proteinG = p,
                            carbsG = c,
                            fatG = f,
                            items = selectedItems,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) {
                Text("Save Meal", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RhiviiColors.DashboardTextSecondary)
            }
        },
    )
}

@Composable
private fun PhotoFoodReviewDialog(
    photoUri: Uri,
    customFoods: List<FoodItemEntry>,
    onDismiss: () -> Unit,
    onConfirmMeal: (MealEntry) -> Unit,
) {
    var mealTitle by remember { mutableStateOf("") }
    var caloriesInput by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Lunch") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = {
            Text("Review Photo Meal Estimate", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Photo selected (${photoUri.lastPathSegment ?: "image"}). Photo-based calorie estimates are approximate and not medically accurate — please review or select matching foods below before saving.",
                    fontSize = 12.sp,
                    color = RhiviiColors.DashboardTextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    (customFoods + IndianFoodCatalog).take(6).forEach { food ->
                        Surface(
                            onClick = {
                                mealTitle = food.name
                                caloriesInput = food.calories.toString()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) {
                            Text(food.name, fontSize = 11.5.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                        }
                    }
                }
                OutlinedTextField(
                    value = mealTitle,
                    onValueChange = { mealTitle = it },
                    label = { Text("Food / meal name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = caloriesInput,
                    onValueChange = { caloriesInput = it.filter(Char::isDigit) },
                    label = { Text("Estimated calories (kcal)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            val cal = caloriesInput.toIntOrNull() ?: 0
            Button(
                enabled = mealTitle.isNotBlank() && cal > 0,
                onClick = {
                    onConfirmMeal(
                        MealEntry(
                            name = mealTitle.trim(),
                            calories = cal,
                            isEstimated = true,
                            category = category,
                            mealTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()),
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) {
                Text("Confirm & Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = RhiviiColors.DashboardTextSecondary) }
        },
    )
}

@Composable
private fun CreateCustomFoodDialog(
    onDismiss: () -> Unit,
    onSave: (FoodItemEntry) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var serving by remember { mutableStateOf("1 bowl") }
    var cal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = { Text("Create Custom Food", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Food name") }, singleLine = true)
                OutlinedTextField(value = serving, onValueChange = { serving = it }, label = { Text("Serving size") }, singleLine = true)
                OutlinedTextField(value = cal, onValueChange = { cal = it.filter(Char::isDigit) }, label = { Text("Calories (kcal)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = protein, onValueChange = { protein = it.filter(Char::isDigit) }, label = { Text("P (g)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = carbs, onValueChange = { carbs = it.filter(Char::isDigit) }, label = { Text("C (g)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fat, onValueChange = { fat = it.filter(Char::isDigit) }, label = { Text("F (g)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            val kcal = cal.toIntOrNull() ?: 0
            Button(
                enabled = name.isNotBlank() && kcal > 0,
                onClick = {
                    onSave(
                        FoodItemEntry(
                            name = name.trim(),
                            servingSize = serving.trim().ifEmpty { "1 serving" },
                            calories = kcal,
                            proteinG = protein.toFloatOrNull() ?: 0f,
                            carbsG = carbs.toFloatOrNull() ?: 0f,
                            fatG = fat.toFloatOrNull() ?: 0f,
                            isEstimated = false,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) { Text("Save Food", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
