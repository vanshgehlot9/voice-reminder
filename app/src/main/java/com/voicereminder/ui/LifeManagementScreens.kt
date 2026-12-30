package com.voicereminder.ui

import android.app.TimePickerDialog
import android.media.MediaPlayer
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalDining
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.R
import com.voicereminder.data.DevotionData
import com.voicereminder.data.HabitEntry
import com.voicereminder.data.LifeManagementStore
import com.voicereminder.data.MealEntry
import com.voicereminder.data.MedicineEntry
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
private fun LifeScreenHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RhiviiColors.DashboardTextPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Image(
                painter = painterResource(id = R.drawable.rhivii_symbol_transparent_charcoal_orange),
                contentDescription = "RHIVII",
                modifier = Modifier.size(22.dp),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "RHIVII",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = RhiviiColors.DashboardTextPrimary,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            fontFamily = RhiviiTypography.EditorialSerif,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = RhiviiColors.DashboardTextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontSize = 13.5.sp,
            color = RhiviiColors.DashboardTextSecondary,
        )
    }
}

@Composable
fun HealthHubScreen(
    initialTab: String = "nutrition",
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var activeSection by rememberSaveable { mutableStateOf(initialTab) }
    var nutrition by remember { mutableStateOf(LifeManagementStore.getNutrition(context)) }
    var medicines by remember { mutableStateOf(LifeManagementStore.getMedicines(context)) }

    var mealName by remember { mutableStateOf("") }
    var mealCalories by remember { mutableStateOf("") }
    var isEstimated by remember { mutableStateOf(true) }

    var medName by remember { mutableStateOf("") }
    var medDosage by remember { mutableStateOf("") }
    var medTime by remember { mutableStateOf("8:00 PM") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.DashboardBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LifeScreenHeader(
            title = "Health",
            subtitle = "Track your nutrition intake and scheduled medicines.",
            onBack = onBack,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("nutrition" to "Nutrition", "medicine" to "Medicine").forEach { (key, label) ->
                val active = activeSection == key
                Surface(
                    onClick = { activeSection = key },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50),
                    color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBorder),
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(vertical = 10.dp),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) Color.White else RhiviiColors.DashboardTextPrimary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }

        if (activeSection == "nutrition") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.LocalDining, null, tint = RhiviiColors.DashboardPrimary)
                        Column {
                            Text("${nutrition.totalCalories} / ${nutrition.calorieTarget} kcal", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DashboardTextPrimary)
                            if (nutrition.hasEstimatedValues) {
                                Text("Includes estimated calorie entries", fontSize = 11.5.sp, color = RhiviiColors.DashboardTextSecondary)
                            }
                        }
                    }

                    HorizontalDivider(color = RhiviiColors.DashboardBorder)

                    if (nutrition.meals.isEmpty()) {
                        Text("No meals logged today.", fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)
                    } else {
                        nutrition.meals.forEach { meal ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(meal.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = RhiviiColors.DashboardTextPrimary)
                                    Text(
                                        text = "${meal.calories} kcal" + if (meal.isEstimated) " (Estimated)" else "",
                                        fontSize = 12.sp,
                                        color = RhiviiColors.DashboardTextSecondary,
                                    )
                                }
                                IconButton(onClick = {
                                    nutrition = LifeManagementStore.saveNutrition(context, nutrition.calorieTarget, nutrition.meals.filterNot { it.id == meal.id })
                                }) {
                                    Icon(Icons.Outlined.DeleteOutline, null, tint = RhiviiColors.DashboardTextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = mealName,
                        onValueChange = { mealName = it },
                        label = { Text("Meal or food item") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = mealCalories,
                        onValueChange = { mealCalories = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Calories (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Estimated value", fontSize = 13.sp, color = RhiviiColors.DashboardTextPrimary)
                        Switch(
                            checked = isEstimated,
                            onCheckedChange = { isEstimated = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.DashboardPrimary),
                        )
                    }
                    Button(
                        onClick = {
                            val name = mealName.trim()
                            val kcal = mealCalories.toIntOrNull() ?: 0
                            if (name.isNotEmpty() && kcal > 0) {
                                val updated = nutrition.meals + MealEntry(name = name, calories = kcal, isEstimated = isEstimated)
                                nutrition = LifeManagementStore.saveNutrition(context, nutrition.calorieTarget, updated)
                                mealName = ""
                                mealCalories = ""
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Log Meal", color = Color.White) }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Medication, null, tint = RhiviiColors.DashboardPrimary)
                        Text("${medicines.size} scheduled medicines", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DashboardTextPrimary)
                    }
                    HorizontalDivider(color = RhiviiColors.DashboardBorder)
                    if (medicines.isEmpty()) {
                        Text("No medicines scheduled.", fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)
                    } else {
                        medicines.forEach { med ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = med.takenToday,
                                    onCheckedChange = { checked ->
                                        medicines = LifeManagementStore.saveMedicines(
                                            context,
                                            medicines.map { if (it.id == med.id) it.copy(takenToday = checked) else it },
                                        )
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.DashboardPrimary),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = med.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = RhiviiColors.DashboardTextPrimary,
                                        textDecoration = if (med.takenToday) TextDecoration.LineThrough else TextDecoration.None,
                                    )
                                    Text("${med.dosage.ifBlank { "Scheduled" }} • ${med.timeLabel}", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                                }
                                IconButton(onClick = {
                                    medicines = LifeManagementStore.saveMedicines(context, medicines.filterNot { it.id == med.id })
                                }) {
                                    Icon(Icons.Outlined.DeleteOutline, null, tint = RhiviiColors.DashboardTextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = medName,
                        onValueChange = { medName = it },
                        label = { Text("Medicine name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = medDosage,
                            onValueChange = { medDosage = it },
                            label = { Text("Dosage") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(context, { _, h, m ->
                                    val c = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m) }
                                    medTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(c.time)
                                }, 20, 0, false).show()
                            },
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            Text(medTime, color = RhiviiColors.DashboardTextPrimary)
                        }
                    }
                    Button(
                        onClick = {
                            val clean = medName.trim()
                            if (clean.isNotEmpty()) {
                                medicines = LifeManagementStore.saveMedicines(
                                    context,
                                    medicines + MedicineEntry(name = clean, dosage = medDosage.trim(), timeLabel = medTime),
                                )
                                medName = ""
                                medDosage = ""
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Add Medicine", color = Color.White) }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}
