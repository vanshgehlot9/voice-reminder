package com.voicereminder.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class HabitEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val completedToday: Boolean = false,
    val category: String = "Wellness",
    val frequency: String = "Daily",
    val reminderTime: String = "",
    val goal: String = "",
    val startDate: String = "",
    val completedDates: Set<String> = emptySet(),
    val targetValue: Float = 0f,
    val unit: String = "",
    val dailyProgress: Map<String, Float> = emptyMap(),
    val selectedWeekdays: Set<Int> = emptySet(),
) {
    fun currentStreak(referenceDayKey: String): Int {
        if (completedDates.isEmpty()) return 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = runCatching { sdf.parse(referenceDayKey) }.getOrNull() ?: Date()
        var streak = 0
        val todayStr = sdf.format(cal.time)
        if (!completedDates.contains(todayStr)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (completedDates.contains(sdf.format(cal.time))) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    fun bestStreak(): Int {
        if (completedDates.isEmpty()) return 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sorted = completedDates.mapNotNull { runCatching { sdf.parse(it)?.time }.getOrNull() }.sorted()
        if (sorted.isEmpty()) return 0
        var best = 1
        var current = 1
        val oneDayMs = 24L * 60L * 60L * 1000L
        for (i in 1 until sorted.size) {
            val diffDays = kotlin.math.round((sorted[i] - sorted[i - 1]).toDouble() / oneDayMs).toInt()
            if (diffDays == 1) {
                current++
                if (current > best) best = current
            } else if (diffDays > 1) {
                current = 1
            }
        }
        return best
    }
}

data class DailyTrackData(
    val dayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val waterGlasses: Int = 0,
    val waterTarget: Int = 8,
    val sleepMinutes: Int = 0,
    val steps: Int = 0,
    val stepsTarget: Int = 8000,
    val habits: List<HabitEntry> = emptyList(),
) {
    val hasAnyData: Boolean
        get() = waterGlasses > 0 || sleepMinutes > 0 || steps > 0 || habits.isNotEmpty()

    val progressPercent: Int
        get() {
            if (!hasAnyData) return 0
            val parts = mutableListOf<Float>()
            if (waterTarget > 0) parts.add((waterGlasses.toFloat() / waterTarget).coerceIn(0f, 1f))
            if (sleepMinutes > 0) parts.add((sleepMinutes.toFloat() / 480f).coerceIn(0f, 1f))
            if (stepsTarget > 0 && steps > 0) parts.add((steps.toFloat() / stepsTarget).coerceIn(0f, 1f))
            if (habits.isNotEmpty()) parts.add(habits.count { it.completedToday }.toFloat() / habits.size)
            return if (parts.isEmpty()) 0 else ((parts.sum() / parts.size) * 100f).toInt().coerceIn(0, 100)
        }
}

data class FoodItemEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val quantity: Float = 1f,
    val servingSize: String = "1 serving",
    val calories: Int = 0,
    val proteinG: Float = 0f,
    val carbsG: Float = 0f,
    val fatG: Float = 0f,
    val isEstimated: Boolean = true,
)

data class MealEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val calories: Int,
    val isEstimated: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis(),
    val category: String = "Snacks",
    val mealTime: String = "",
    val proteinG: Float = 0f,
    val carbsG: Float = 0f,
    val fatG: Float = 0f,
    val items: List<FoodItemEntry> = emptyList(),
)

data class NutritionData(
    val calorieTarget: Int = 2000,
    val meals: List<MealEntry> = emptyList(),
) {
    val totalCalories: Int get() = meals.sumOf { it.calories }
    val remainingCalories: Int get() = (calorieTarget - totalCalories).coerceAtLeast(0)
    val totalProteinG: Float get() = meals.sumOf { it.proteinG.toDouble() }.toFloat()
    val totalCarbsG: Float get() = meals.sumOf { it.carbsG.toDouble() }.toFloat()
    val totalFatG: Float get() = meals.sumOf { it.fatG.toDouble() }.toFloat()
    val hasEstimatedValues: Boolean get() = meals.any { it.isEstimated }
}

data class MealPlanEntry(
    val id: String = UUID.randomUUID().toString(),
    val category: String,
    val title: String,
    val calories: Int = 0,
    val notes: String = "",
)

data class MedicineEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val dosage: String,
    val timeLabel: String,
    val takenToday: Boolean = false,
    val dosageAmount: String = "",
    val dosageUnit: String = "mg",
    val frequency: String = "Daily",
    val selectedWeekdays: Set<Int> = emptySet(),
    val reminderTimes: List<String> = emptyList(),
    val startDate: String = "",
    val endDate: String = "",
    val instructions: String = "",
    val notes: String = "",
    val remindersPaused: Boolean = false,
    val doseLogs: Map<String, String> = emptyMap(),
    val totalQuantity: Int? = null,
    val remainingQuantity: Int? = null,
    val refillThreshold: Int? = null,
    val refillReminderEnabled: Boolean = false,
) {
    val effectiveTimes: List<String>
        get() = reminderTimes.ifEmpty { listOf(timeLabel).filter { it.isNotBlank() } }
}

data class DevotionData(
    val enabled: Boolean = false,
    val phrase: String = "",
    val subtitle: String = "",
    val scheduleTime: String = "",
    val audioUri: String? = null,
)

data class DevotionalRoutine(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val phrase: String,
    val scheduledTime: String = "7:00 AM",
    val frequency: String = "Daily",
    val repetitionTarget: Int = 108,
    val audioUri: String? = null,
    val notificationMode: String = "Silent",
    val enabled: Boolean = true,
    val completedDates: Set<String> = emptySet(),
)

data class MantraLibraryItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val phrase: String,
    val category: String = "Mantras",
    val description: String = "",
    val audioUri: String? = null,
    val isUserProvided: Boolean = true,
    val isFavorite: Boolean = false,
)

data class DevotionalSessionLog(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val repetitions: Int,
    val minutesSpent: Int,
    val dayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val timestampMs: Long = System.currentTimeMillis(),
)

data class ProjectEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val startDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val targetDate: String = "",
    val status: String = "Active",
    val taskIds: Set<String> = emptySet(),
)

data class BodyMetricsEntry(
    val weightKg: Float? = null,
    val heightCm: Float? = null,
    val restingHrBpm: Int? = null,
    val updatedAtMs: Long = 0L,
) {
    val hasAny: Boolean get() = weightKg != null || heightCm != null || restingHrBpm != null
}

data class MoodEntry(
    val id: String = UUID.randomUUID().toString(),
    val mood: String,
    val journalNote: String = "",
    val dayKey: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val tags: List<String> = emptyList(),
)

data class EmotionalJournalEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val promptUsed: String = "",
    val mood: String = "",
    val tags: List<String> = emptyList(),
    val dayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
    val timestampMs: Long = System.currentTimeMillis(),
)

object LifeManagementStore {
    private const val PREFS_NAME = "rhivii_life_management"

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // ── Daily Track ─────────────────────────────────────────────────────────

    fun getDailyTrack(context: Context, dayKey: String = todayKey()): DailyTrackData {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val habitsRaw = prefs.getString("habits_list", null)
        val habits = if (habitsRaw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching {
                val arr = JSONArray(habitsRaw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val id = o.getString("id")
                    val completedDatesJson = o.optJSONArray("completedDates")
                    val dateSet = mutableSetOf<String>()
                    if (completedDatesJson != null) {
                        for (j in 0 until completedDatesJson.length()) {
                            completedDatesJson.optString(j).takeIf { it.isNotBlank() }?.let { dateSet.add(it) }
                        }
                    } else {
                        val legacyDay = o.optString("completedDay", "")
                        if (legacyDay.isNotBlank()) dateSet.add(legacyDay)
                    }
                    val progressObj = o.optJSONObject("dailyProgress")
                    val progressMap = mutableMapOf<String, Float>()
                    if (progressObj != null) {
                        progressObj.keys().forEach { k ->
                            progressMap[k] = progressObj.optDouble(k, 0.0).toFloat()
                        }
                    }
                    val weekdaysArr = o.optJSONArray("selectedWeekdays")
                    val weekdaySet = mutableSetOf<Int>()
                    if (weekdaysArr != null) {
                        for (j in 0 until weekdaysArr.length()) {
                            weekdaySet.add(weekdaysArr.optInt(j))
                        }
                    }
                    HabitEntry(
                        id = id,
                        title = o.getString("title"),
                        completedToday = dateSet.contains(dayKey),
                        category = o.optString("category", "Wellness"),
                        frequency = o.optString("frequency", "Daily"),
                        reminderTime = o.optString("reminderTime", ""),
                        goal = o.optString("goal", ""),
                        startDate = o.optString("startDate", ""),
                        completedDates = dateSet,
                        targetValue = o.optDouble("targetValue", 0.0).toFloat(),
                        unit = o.optString("unit", ""),
                        dailyProgress = progressMap,
                        selectedWeekdays = weekdaySet,
                    )
                }
            }.getOrDefault(emptyList())
        }

        return DailyTrackData(
            dayKey = dayKey,
            waterGlasses = prefs.getInt("water_$dayKey", 0),
            waterTarget = prefs.getInt("water_target", 8),
            sleepMinutes = prefs.getInt("sleep_$dayKey", 0),
            steps = prefs.getInt("steps_$dayKey", 0),
            stepsTarget = prefs.getInt("steps_target", 8000),
            habits = habits,
        )
    }

    fun getWeeklyTrackHistory(context: Context, endDayKey: String = todayKey()): List<DailyTrackData> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = runCatching { sdf.parse(endDayKey) }.getOrNull() ?: Date()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        return (0 until 7).map {
            val key = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            getDailyTrack(context, key)
        }
    }

    fun saveDailyMetrics(
        context: Context,
        water: Int,
        sleepMinutes: Int,
        steps: Int,
        dayKey: String = todayKey(),
    ): DailyTrackData {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("water_$dayKey", water.coerceAtLeast(0))
            .putInt("sleep_$dayKey", sleepMinutes.coerceAtLeast(0))
            .putInt("steps_$dayKey", steps.coerceAtLeast(0))
            .apply()
        return getDailyTrack(context, dayKey)
    }

    fun saveDailyTargets(
        context: Context,
        waterTarget: Int,
        stepsTarget: Int,
        dayKey: String = todayKey(),
    ): DailyTrackData {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("water_target", waterTarget.coerceAtLeast(1))
            .putInt("steps_target", stepsTarget.coerceAtLeast(500))
            .apply()
        return getDailyTrack(context, dayKey)
    }

    fun saveHabits(
        context: Context,
        habits: List<HabitEntry>,
        dayKey: String = todayKey(),
    ): DailyTrackData {
        val arr = JSONArray()
        habits.forEach { h ->
            val updatedDates = h.completedDates.toMutableSet()
            if (h.completedToday) {
                updatedDates.add(dayKey)
            } else {
                updatedDates.remove(dayKey)
            }
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("category", h.category)
                    put("frequency", h.frequency)
                    put("reminderTime", h.reminderTime)
                    put("goal", h.goal)
                    put("startDate", h.startDate)
                    val progressObj = JSONObject()
                    h.dailyProgress.forEach { (k, v) -> progressObj.put(k, v.toDouble()) }
                    put("targetValue", h.targetValue.toDouble())
                    put("unit", h.unit)
                    put("dailyProgress", progressObj)
                    put("selectedWeekdays", JSONArray(h.selectedWeekdays.toList().sorted()))
                    put("completedDay", if (updatedDates.contains(dayKey)) dayKey else "")
                    put("completedDates", JSONArray(updatedDates.toList().sorted()))
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("habits_list", arr.toString())
            .apply()
        return getDailyTrack(context, dayKey)
    }

    // ── Nutrition ───────────────────────────────────────────────────────────

    fun getNutrition(context: Context, dayKey: String = todayKey()): NutritionData {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("meals_$dayKey", null)
        val meals = if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val itemsArr = o.optJSONArray("items")
                    val items = if (itemsArr == null) {
                        emptyList()
                    } else {
                        (0 until itemsArr.length()).map { j ->
                            val itObj = itemsArr.getJSONObject(j)
                            FoodItemEntry(
                                id = itObj.optString("id", UUID.randomUUID().toString()),
                                name = itObj.getString("name"),
                                quantity = itObj.optDouble("quantity", 1.0).toFloat(),
                                servingSize = itObj.optString("servingSize", "1 serving"),
                                calories = itObj.optInt("calories", 0),
                                proteinG = itObj.optDouble("proteinG", 0.0).toFloat(),
                                carbsG = itObj.optDouble("carbsG", 0.0).toFloat(),
                                fatG = itObj.optDouble("fatG", 0.0).toFloat(),
                                isEstimated = itObj.optBoolean("isEstimated", true),
                            )
                        }
                    }
                    MealEntry(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        calories = o.getInt("calories"),
                        isEstimated = o.optBoolean("isEstimated", true),
                        timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                        category = o.optString("category", "Snacks"),
                        mealTime = o.optString("mealTime", ""),
                        proteinG = o.optDouble("proteinG", 0.0).toFloat(),
                        carbsG = o.optDouble("carbsG", 0.0).toFloat(),
                        fatG = o.optDouble("fatG", 0.0).toFloat(),
                        items = items,
                    )
                }
            }.getOrDefault(emptyList())
        }
        return NutritionData(
            calorieTarget = prefs.getInt("calorie_target", 2000),
            meals = meals,
        )
    }

    fun getWeeklyNutritionHistory(context: Context, endDayKey: String = todayKey()): List<Pair<String, NutritionData>> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = runCatching { sdf.parse(endDayKey) }.getOrNull() ?: Date()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        return (0 until 7).map {
            val key = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key to getNutrition(context, key)
        }
    }

    fun saveNutrition(
        context: Context,
        target: Int,
        meals: List<MealEntry>,
        dayKey: String = todayKey(),
    ): NutritionData {
        val arr = JSONArray()
        meals.forEach { m ->
            val itemsArr = JSONArray()
            m.items.forEach { item ->
                itemsArr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("quantity", item.quantity.toDouble())
                        put("servingSize", item.servingSize)
                        put("calories", item.calories)
                        put("proteinG", item.proteinG.toDouble())
                        put("carbsG", item.carbsG.toDouble())
                        put("fatG", item.fatG.toDouble())
                        put("isEstimated", item.isEstimated)
                    },
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("calories", m.calories)
                    put("isEstimated", m.isEstimated)
                    put("timestampMs", m.timestampMs)
                    put("category", m.category)
                    put("mealTime", m.mealTime)
                    put("proteinG", m.proteinG.toDouble())
                    put("carbsG", m.carbsG.toDouble())
                    put("fatG", m.fatG.toDouble())
                    put("items", itemsArr)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("calorie_target", target.coerceAtLeast(500))
            .putString("meals_$dayKey", arr.toString())
            .apply()
        return getNutrition(context, dayKey)
    }

    fun getCustomFoods(context: Context): List<FoodItemEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("custom_foods", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                FoodItemEntry(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    name = o.getString("name"),
                    quantity = o.optDouble("quantity", 1.0).toFloat(),
                    servingSize = o.optString("servingSize", "1 serving"),
                    calories = o.optInt("calories", 0),
                    proteinG = o.optDouble("proteinG", 0.0).toFloat(),
                    carbsG = o.optDouble("carbsG", 0.0).toFloat(),
                    fatG = o.optDouble("fatG", 0.0).toFloat(),
                    isEstimated = o.optBoolean("isEstimated", false),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomFoods(context: Context, list: List<FoodItemEntry>): List<FoodItemEntry> {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("quantity", item.quantity.toDouble())
                    put("servingSize", item.servingSize)
                    put("calories", item.calories)
                    put("proteinG", item.proteinG.toDouble())
                    put("carbsG", item.carbsG.toDouble())
                    put("fatG", item.fatG.toDouble())
                    put("isEstimated", item.isEstimated)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("custom_foods", arr.toString())
            .apply()
        return getCustomFoods(context)
    }

    fun getMealPlan(context: Context): List<MealPlanEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("meal_plan", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MealPlanEntry(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    category = o.getString("category"),
                    title = o.getString("title"),
                    calories = o.optInt("calories", 0),
                    notes = o.optString("notes", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveMealPlan(context: Context, list: List<MealPlanEntry>): List<MealPlanEntry> {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("category", p.category)
                    put("title", p.title)
                    put("calories", p.calories)
                    put("notes", p.notes)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("meal_plan", arr.toString())
            .apply()
        return getMealPlan(context)
    }

    fun getFavoriteMeals(context: Context): List<MealEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("favorite_meals", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MealEntry(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    name = o.getString("name"),
                    calories = o.optInt("calories", 0),
                    isEstimated = o.optBoolean("isEstimated", true),
                    category = o.optString("category", "Snacks"),
                    proteinG = o.optDouble("proteinG", 0.0).toFloat(),
                    carbsG = o.optDouble("carbsG", 0.0).toFloat(),
                    fatG = o.optDouble("fatG", 0.0).toFloat(),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveFavoriteMeals(context: Context, list: List<MealEntry>): List<MealEntry> {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("calories", m.calories)
                    put("isEstimated", m.isEstimated)
                    put("category", m.category)
                    put("proteinG", m.proteinG.toDouble())
                    put("carbsG", m.carbsG.toDouble())
                    put("fatG", m.fatG.toDouble())
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("favorite_meals", arr.toString())
            .apply()
        return getFavoriteMeals(context)
    }

    // ── Body Metrics ────────────────────────────────────────────────────────

    fun getBodyMetrics(context: Context): BodyMetricsEntry {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val weight = if (prefs.contains("body_weight_kg")) prefs.getFloat("body_weight_kg", 0f) else null
        val height = if (prefs.contains("body_height_cm")) prefs.getFloat("body_height_cm", 0f) else null
        val hr = if (prefs.contains("body_resting_hr")) prefs.getInt("body_resting_hr", 0) else null
        return BodyMetricsEntry(
            weightKg = weight?.takeIf { it > 0f },
            heightCm = height?.takeIf { it > 0f },
            restingHrBpm = hr?.takeIf { it > 0 },
            updatedAtMs = prefs.getLong("body_updated_ms", 0L),
        )
    }

    fun saveBodyMetrics(context: Context, entry: BodyMetricsEntry): BodyMetricsEntry {
        val ed = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (entry.weightKg != null && entry.weightKg > 0f) ed.putFloat("body_weight_kg", entry.weightKg) else ed.remove("body_weight_kg")
        if (entry.heightCm != null && entry.heightCm > 0f) ed.putFloat("body_height_cm", entry.heightCm) else ed.remove("body_height_cm")
        if (entry.restingHrBpm != null && entry.restingHrBpm > 0) ed.putInt("body_resting_hr", entry.restingHrBpm) else ed.remove("body_resting_hr")
        ed.putLong("body_updated_ms", System.currentTimeMillis()).apply()
        return getBodyMetrics(context)
    }

    // ── Mood Check-ins ──────────────────────────────────────────────────────

    fun getMoodEntries(context: Context): List<MoodEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("mood_entries", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tagsArr = o.optJSONArray("tags")
                val tags = if (tagsArr == null) emptyList() else (0 until tagsArr.length()).mapNotNull { j ->
                    tagsArr.optString(j).takeIf { it.isNotBlank() }
                }
                MoodEntry(
                    id = o.getString("id"),
                    mood = o.getString("mood"),
                    journalNote = o.optString("journalNote", ""),
                    dayKey = o.optString("dayKey", todayKey()),
                    timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                    tags = tags,
                )
            }.sortedByDescending { it.timestampMs }
        }.getOrDefault(emptyList())
    }

    fun saveMoodEntries(context: Context, entries: List<MoodEntry>): List<MoodEntry> {
        val arr = JSONArray()
        entries.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("mood", m.mood)
                    put("journalNote", m.journalNote)
                    put("dayKey", m.dayKey)
                    put("timestampMs", m.timestampMs)
                    put("tags", JSONArray(m.tags))
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("mood_entries", arr.toString())
            .apply()
        return getMoodEntries(context)
    }

    // ── Emotional Journal & Support Controls ────────────────────────────────

    fun getJournalEntries(context: Context): List<EmotionalJournalEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("emotional_journal", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tagsArr = o.optJSONArray("tags")
                val tags = if (tagsArr == null) emptyList() else (0 until tagsArr.length()).mapNotNull { j ->
                    tagsArr.optString(j).takeIf { it.isNotBlank() }
                }
                EmotionalJournalEntry(
                    id = o.getString("id"),
                    title = o.optString("title", "Journal Entry"),
                    content = o.optString("content", ""),
                    promptUsed = o.optString("promptUsed", ""),
                    mood = o.optString("mood", ""),
                    tags = tags,
                    dayKey = o.optString("dayKey", todayKey()),
                    timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                )
            }.sortedByDescending { it.timestampMs }
        }.getOrDefault(emptyList())
    }

    fun saveJournalEntries(context: Context, entries: List<EmotionalJournalEntry>): List<EmotionalJournalEntry> {
        val arr = JSONArray()
        entries.forEach { j ->
            arr.put(
                JSONObject().apply {
                    put("id", j.id)
                    put("title", j.title)
                    put("content", j.content)
                    put("promptUsed", j.promptUsed)
                    put("mood", j.mood)
                    put("tags", JSONArray(j.tags))
                    put("dayKey", j.dayKey)
                    put("timestampMs", j.timestampMs)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("emotional_journal", arr.toString())
            .apply()
        return getJournalEntries(context)
    }

    fun getFavoriteSupportTools(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet("favorite_support_tools", emptySet()) ?: emptySet()
    }

    fun saveFavoriteSupportTools(context: Context, ids: Set<String>): Set<String> {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet("favorite_support_tools", ids)
            .apply()
        return getFavoriteSupportTools(context)
    }

    fun isMoodTrackingPaused(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("mood_tracking_paused", false)
    }

    fun setMoodTrackingPaused(context: Context, paused: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("mood_tracking_paused", paused)
            .apply()
    }

    fun deleteAllEmotionalSupportRecords(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("mood_entries")
            .remove("emotional_journal")
            .remove("favorite_support_tools")
            .apply()
    }

    // ── Medicine ────────────────────────────────────────────────────────────

    fun getMedicines(context: Context): List<MedicineEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val day = todayKey()
        val raw = prefs.getString("medicines_list", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val timesArr = o.optJSONArray("reminderTimes")
                val times = if (timesArr == null) emptyList() else (0 until timesArr.length()).mapNotNull { j ->
                    timesArr.optString(j).takeIf { it.isNotBlank() }
                }
                val daysArr = o.optJSONArray("selectedWeekdays")
                val weekdays = if (daysArr == null) emptySet() else (0 until daysArr.length()).map { j ->
                    daysArr.optInt(j)
                }.toSet()
                val logsObj = o.optJSONObject("doseLogs")
                val logs = mutableMapOf<String, String>()
                if (logsObj != null) {
                    logsObj.keys().forEach { k ->
                        logs[k] = logsObj.optString(k, "")
                    }
                }
                val timeLabel = o.optString("timeLabel", times.firstOrNull() ?: "")
                val takenDayLegacy = o.optString("takenDay", "") == day
                val takenFromLogs = times.ifEmpty { listOf(timeLabel) }.any { t -> logs["$day|$t"] == "TAKEN" }
                MedicineEntry(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    dosage = o.optString("dosage", ""),
                    timeLabel = timeLabel,
                    takenToday = takenFromLogs || takenDayLegacy,
                    dosageAmount = o.optString("dosageAmount", ""),
                    dosageUnit = o.optString("dosageUnit", "mg"),
                    frequency = o.optString("frequency", "Daily"),
                    selectedWeekdays = weekdays,
                    reminderTimes = times,
                    startDate = o.optString("startDate", ""),
                    endDate = o.optString("endDate", ""),
                    instructions = o.optString("instructions", ""),
                    notes = o.optString("notes", ""),
                    remindersPaused = o.optBoolean("remindersPaused", false),
                    doseLogs = logs,
                    totalQuantity = if (o.has("totalQuantity")) o.optInt("totalQuantity") else null,
                    remainingQuantity = if (o.has("remainingQuantity")) o.optInt("remainingQuantity") else null,
                    refillThreshold = if (o.has("refillThreshold")) o.optInt("refillThreshold") else null,
                    refillReminderEnabled = o.optBoolean("refillReminderEnabled", false),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveMedicines(context: Context, list: List<MedicineEntry>): List<MedicineEntry> {
        val day = todayKey()
        val arr = JSONArray()
        list.forEach { m ->
            val logsObj = JSONObject()
            m.doseLogs.forEach { (k, v) -> logsObj.put(k, v) }
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("dosage", m.dosage)
                    put("timeLabel", m.timeLabel)
                    put("takenDay", if (m.takenToday) day else "")
                    put("dosageAmount", m.dosageAmount)
                    put("dosageUnit", m.dosageUnit)
                    put("frequency", m.frequency)
                    put("selectedWeekdays", JSONArray(m.selectedWeekdays.toList()))
                    put("reminderTimes", JSONArray(m.reminderTimes))
                    put("startDate", m.startDate)
                    put("endDate", m.endDate)
                    put("instructions", m.instructions)
                    put("notes", m.notes)
                    put("remindersPaused", m.remindersPaused)
                    put("doseLogs", logsObj)
                    if (m.totalQuantity != null) put("totalQuantity", m.totalQuantity)
                    if (m.remainingQuantity != null) put("remainingQuantity", m.remainingQuantity)
                    if (m.refillThreshold != null) put("refillThreshold", m.refillThreshold)
                    put("refillReminderEnabled", m.refillReminderEnabled)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("medicines_list", arr.toString())
            .apply()
        return getMedicines(context)
    }

    // ── Devotional Routine (disabled by default) ────────────────────────────

    fun getDevotion(context: Context): DevotionData {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DevotionData(
            enabled = prefs.getBoolean("devotion_enabled", false),
            phrase = prefs.getString("devotion_phrase", "") ?: "",
            subtitle = prefs.getString("devotion_subtitle", "") ?: "",
            scheduleTime = prefs.getString("devotion_time", "") ?: "",
            audioUri = prefs.getString("devotion_audio_uri", null),
        )
    }

    fun saveDevotion(context: Context, data: DevotionData): DevotionData {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("devotion_enabled", data.enabled)
            .putString("devotion_phrase", data.phrase.trim())
            .putString("devotion_subtitle", data.subtitle.trim())
            .putString("devotion_time", data.scheduleTime.trim())
            .putString("devotion_audio_uri", data.audioUri)
            .apply()
        return getDevotion(context)
    }

    fun getDevotionalRoutines(context: Context): List<DevotionalRoutine> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("devotional_routines", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val datesArr = o.optJSONArray("completedDates")
                val dates = mutableSetOf<String>()
                if (datesArr != null) {
                    for (j in 0 until datesArr.length()) {
                        datesArr.optString(j).takeIf { it.isNotBlank() }?.let { dates.add(it) }
                    }
                }
                DevotionalRoutine(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    phrase = o.optString("phrase", ""),
                    scheduledTime = o.optString("scheduledTime", "7:00 AM"),
                    frequency = o.optString("frequency", "Daily"),
                    repetitionTarget = o.optInt("repetitionTarget", 108),
                    audioUri = o.optString("audioUri", "").takeIf { it.isNotBlank() },
                    notificationMode = o.optString("notificationMode", "Silent"),
                    enabled = o.optBoolean("enabled", true),
                    completedDates = dates,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDevotionalRoutines(context: Context, list: List<DevotionalRoutine>): List<DevotionalRoutine> {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("phrase", r.phrase)
                    put("scheduledTime", r.scheduledTime)
                    put("frequency", r.frequency)
                    put("repetitionTarget", r.repetitionTarget)
                    put("audioUri", r.audioUri ?: "")
                    put("notificationMode", r.notificationMode)
                    put("enabled", r.enabled)
                    put("completedDates", JSONArray(r.completedDates.toList()))
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("devotional_routines", arr.toString())
            .apply()
        val primary = list.firstOrNull { it.enabled }
        if (primary != null) {
            saveDevotion(
                context,
                DevotionData(
                    enabled = true,
                    phrase = primary.phrase.ifBlank { primary.title },
                    subtitle = primary.title,
                    scheduleTime = primary.scheduledTime,
                    audioUri = primary.audioUri,
                ),
            )
        } else {
            saveDevotion(context, DevotionData(enabled = false))
        }
        return getDevotionalRoutines(context)
    }

    fun getMantraLibrary(context: Context): List<MantraLibraryItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("mantra_library", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MantraLibraryItem(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    phrase = o.optString("phrase", ""),
                    category = o.optString("category", "Mantras"),
                    description = o.optString("description", ""),
                    audioUri = o.optString("audioUri", "").takeIf { it.isNotBlank() },
                    isUserProvided = o.optBoolean("isUserProvided", true),
                    isFavorite = o.optBoolean("isFavorite", false),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveMantraLibrary(context: Context, list: List<MantraLibraryItem>): List<MantraLibraryItem> {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("phrase", m.phrase)
                    put("category", m.category)
                    put("description", m.description)
                    put("audioUri", m.audioUri ?: "")
                    put("isUserProvided", m.isUserProvided)
                    put("isFavorite", m.isFavorite)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("mantra_library", arr.toString())
            .apply()
        return getMantraLibrary(context)
    }

    fun getDevotionalLogs(context: Context): List<DevotionalSessionLog> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("devotional_logs", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DevotionalSessionLog(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    repetitions = o.optInt("repetitions", 0),
                    minutesSpent = o.optInt("minutesSpent", 0),
                    dayKey = o.optString("dayKey", todayKey()),
                    timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                )
            }.sortedByDescending { it.timestampMs }
        }.getOrDefault(emptyList())
    }

    fun saveDevotionalLogs(context: Context, list: List<DevotionalSessionLog>): List<DevotionalSessionLog> {
        val arr = JSONArray()
        list.forEach { l ->
            arr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("title", l.title)
                    put("repetitions", l.repetitions)
                    put("minutesSpent", l.minutesSpent)
                    put("dayKey", l.dayKey)
                    put("timestampMs", l.timestampMs)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("devotional_logs", arr.toString())
            .apply()
        return getDevotionalLogs(context)
    }

    // ── Projects ────────────────────────────────────────────────────────────

    fun getProjects(context: Context): List<ProjectEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("plan_projects", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val idsArr = o.optJSONArray("taskIds")
                val ids = mutableSetOf<String>()
                if (idsArr != null) {
                    for (j in 0 until idsArr.length()) {
                        idsArr.optString(j).takeIf { it.isNotBlank() }?.let { ids.add(it) }
                    }
                }
                ProjectEntry(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    description = o.optString("description", ""),
                    startDate = o.optString("startDate", todayKey()),
                    targetDate = o.optString("targetDate", ""),
                    status = o.optString("status", "Active"),
                    taskIds = ids,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveProjects(context: Context, list: List<ProjectEntry>): List<ProjectEntry> {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("description", p.description)
                    put("startDate", p.startDate)
                    put("targetDate", p.targetDate)
                    put("status", p.status)
                    put("taskIds", JSONArray(p.taskIds.toList()))
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("plan_projects", arr.toString())
            .apply()
        return getProjects(context)
    }
}
