package com.voicereminder.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.ui.theme.RhiviiTypography
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PrevPrimaryOrange = Color(0xFFC96A2E)
private val PrevLightOrange = Color(0xFFFCEBDD)
private val PrevBgWhite = Color(0xFFFFFFFF)
private val PrevSurfaceSecondary = Color(0xFFFAFAFA)
private val PrevTextPrimary = Color(0xFF252525)
private val PrevTextSecondary = Color(0xFF6B6B6B)
private val PrevIconDefault = Color(0xFF303030)
private val PrevBorder = Color(0xFFEAEAEA)

enum class RhiviiCalendarMode(val label: String, val icon: ImageVector) {
    WEEK("Week", Icons.Outlined.CalendarViewWeek),
    MONTH("Month", Icons.Outlined.CalendarViewMonth),
    COMPACT("Compact", Icons.Outlined.ViewAgenda),
}

object RhiviiCalendarPrefs {
    private const val PREFS_NAME = "rhivii_calendar_prefs"
    private const val KEY_MODE = "calendar_preview_mode"

    fun getMode(context: Context): RhiviiCalendarMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MODE, RhiviiCalendarMode.WEEK.name)
        return RhiviiCalendarMode.entries.firstOrNull { it.name == raw } ?: RhiviiCalendarMode.WEEK
    }

    fun setMode(context: Context, mode: RhiviiCalendarMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, mode.name)
            .apply()
    }
}

/**
 * Shared RHIVII Calendar Preview supporting persistent Week, Month, and Compact modes.
 * Preserves [selectedDayKey] across mode switches and shows real activity indicators from [indicatorDayKeys].
 */
@Composable
fun RhiviiCalendarPreview(
    selectedDayKey: String,
    onSelectDay: (String) -> Unit,
    indicatorDayKeys: Set<String> = emptySet(),
    disableFutureDates: Boolean = false,
    onModeChanged: ((RhiviiCalendarMode) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(RhiviiCalendarPrefs.getMode(context)) }
    var showFullPicker by remember { mutableStateOf(false) }

    val sdfKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val sdfDayName = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val sdfDayNum = remember { SimpleDateFormat("d", Locale.getDefault()) }
    val sdfMonthYear = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
    val sdfCompact = remember { SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()) }

    val todayCal = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val todayKey = remember { sdfKey.format(todayCal.time) }

    val selectedCal = remember(selectedDayKey) {
        Calendar.getInstance().apply {
            time = runCatching { sdfKey.parse(selectedDayKey) }.getOrNull() ?: Date()
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    var displayedYear by remember(selectedDayKey) { mutableIntStateOf(selectedCal.get(Calendar.YEAR)) }
    var displayedMonth by remember(selectedDayKey) { mutableIntStateOf(selectedCal.get(Calendar.MONTH)) }

    fun shiftDay(delta: Int) {
        val cal = (selectedCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, delta) }
        onSelectDay(sdfKey.format(cal.time))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PrevBgWhite,
        border = BorderStroke(1.dp, PrevBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Mode Switcher: Week | Month | Compact
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrevSurfaceSecondary, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RhiviiCalendarMode.entries.forEach { m ->
                    val active = mode == m
                    Surface(
                        onClick = {
                            mode = m
                            RhiviiCalendarPrefs.setMode(context, m)
                            onModeChanged?.invoke(m)
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) PrevPrimaryOrange else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = m.icon,
                                contentDescription = null,
                                tint = if (active) Color.White else PrevIconDefault,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = m.label,
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Color.White else PrevTextPrimary,
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "calendar_preview_mode",
            ) { currentMode ->
                when (currentMode) {
                    RhiviiCalendarMode.WEEK -> {
                        val weekDays = remember(selectedDayKey) {
                            val cal = (selectedCal.clone() as Calendar).apply {
                                val dow = get(Calendar.DAY_OF_WEEK)
                                val offsetFromMon = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
                                add(Calendar.DAY_OF_YEAR, offsetFromMon)
                            }
                            (0 until 7).map {
                                val key = sdfKey.format(cal.time)
                                val name = sdfDayName.format(cal.time)
                                val num = sdfDayNum.format(cal.time)
                                cal.add(Calendar.DAY_OF_YEAR, 1)
                                Triple(key, name, num)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            weekDays.forEach { (key, name, num) ->
                                val isSelected = key == selectedDayKey
                                val isToday = key == todayKey
                                val hasDot = indicatorDayKeys.contains(key)
                                Surface(
                                    onClick = { onSelectDay(key) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) PrevPrimaryOrange else PrevBgWhite,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isSelected -> PrevPrimaryOrange
                                            isToday -> PrevPrimaryOrange.copy(alpha = 0.55f)
                                            else -> PrevBorder
                                        },
                                    ),
                                    modifier = Modifier.widthIn(min = 44.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = name.take(3),
                                            fontFamily = RhiviiTypography.UiSans,
                                            fontSize = 10.5.sp,
                                            color = if (isSelected) Color.White.copy(alpha = 0.85f) else PrevTextSecondary,
                                        )
                                        Text(
                                            text = num,
                                            fontFamily = RhiviiTypography.UiSans,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else if (isToday) PrevPrimaryOrange else PrevTextPrimary,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        hasDot && isSelected -> Color.White
                                                        hasDot -> PrevPrimaryOrange
                                                        else -> Color.Transparent
                                                    },
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    RhiviiCalendarMode.MONTH -> {
                        val monthCal = remember(displayedYear, displayedMonth) {
                            Calendar.getInstance().apply {
                                set(Calendar.YEAR, displayedYear)
                                set(Calendar.MONTH, displayedMonth)
                                set(Calendar.DAY_OF_MONTH, 1)
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                        }
                        val leadingEmpty = monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
                        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                        val cells = remember(displayedYear, displayedMonth) {
                            buildList<Int?> {
                                repeat(leadingEmpty) { add(null) }
                                for (d in 1..daysInMonth) add(d)
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {
                                        if (displayedMonth == 0) {
                                            displayedMonth = 11
                                            displayedYear--
                                        } else {
                                            displayedMonth--
                                        }
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = PrevTextPrimary)
                                }
                                Text(
                                    text = sdfMonthYear.format(monthCal.time),
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = PrevTextPrimary,
                                )
                                IconButton(
                                    onClick = {
                                        if (displayedMonth == 11) {
                                            displayedMonth = 0
                                            displayedYear++
                                        } else {
                                            displayedMonth++
                                        }
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = PrevTextPrimary)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("S", "M", "T", "W", "T", "F", "S").forEach { wd ->
                                    Text(
                                        text = wd,
                                        fontFamily = RhiviiTypography.UiSans,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrevTextSecondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            cells.chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (i in 0 until 7) {
                                        val day = week.getOrNull(i)
                                        if (day == null) {
                                            Spacer(Modifier.weight(1f).height(36.dp))
                                        } else {
                                            val cellCal = Calendar.getInstance().apply {
                                                set(Calendar.YEAR, displayedYear)
                                                set(Calendar.MONTH, displayedMonth)
                                                set(Calendar.DAY_OF_MONTH, day)
                                                set(Calendar.HOUR_OF_DAY, 0)
                                                set(Calendar.MINUTE, 0)
                                                set(Calendar.SECOND, 0)
                                                set(Calendar.MILLISECOND, 0)
                                            }
                                            val cellKey = sdfKey.format(cellCal.time)
                                            val isSelected = cellKey == selectedDayKey
                                            val isToday = cellKey == todayKey
                                            val hasDot = indicatorDayKeys.contains(cellKey)

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onSelectDay(cellKey) },
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSelected) PrevPrimaryOrange else Color.Transparent,
                                                    border = if (!isSelected && isToday) BorderStroke(1.dp, PrevPrimaryOrange) else null,
                                                    modifier = Modifier.size(28.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = day.toString(),
                                                            fontFamily = RhiviiTypography.UiSans,
                                                            fontSize = 12.sp,
                                                            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                                            color = if (isSelected) Color.White else if (isToday) PrevPrimaryOrange else PrevTextPrimary,
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(if (hasDot) PrevPrimaryOrange else Color.Transparent),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    RhiviiCalendarMode.COMPACT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { shiftDay(-1) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day", tint = PrevTextPrimary)
                            }
                            Surface(
                                onClick = { showFullPicker = true },
                                shape = RoundedCornerShape(10.dp),
                                color = PrevLightOrange.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, PrevPrimaryOrange.copy(alpha = 0.25f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = "Open full calendar",
                                        tint = PrevPrimaryOrange,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (selectedDayKey == todayKey) "Today · ${sdfCompact.format(selectedCal.time)}"
                                        else sdfCompact.format(selectedCal.time),
                                        fontFamily = RhiviiTypography.UiSans,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrevTextPrimary,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { shiftDay(1) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day", tint = PrevTextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullPicker) {
        RhiviiCalendarDatePickerDialog(
            initialDayKey = selectedDayKey,
            disableFutureDates = disableFutureDates,
            onDismiss = { showFullPicker = false },
            onConfirm = { newKey ->
                onSelectDay(newKey)
                showFullPicker = false
            },
        )
    }
}
