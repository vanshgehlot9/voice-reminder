package com.voicereminder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.voicereminder.ui.theme.RhiviiTypography
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val CalPrimaryOrange = Color(0xFFC96A2E)
private val CalLightOrange = Color(0xFFFCEBDD)
private val CalBgWhite = Color(0xFFFFFFFF)
private val CalTextPrimary = Color(0xFF252525)
private val CalTextSecondary = Color(0xFF6B6B6B)
private val CalDisabledText = Color(0xFFB5B5B5)
private val CalBorder = Color(0xFFEAEAEA)

private val WeekdayHeaders = listOf("S", "M", "T", "W", "T", "F", "S")

/**
 * Custom RHIVII-branded Calendar Date Picker Dialog replacing the default teal Android DatePicker.
 * Uses real [Calendar] date calculations, month/year navigation, inline year selector,
 * today indicator, disabled-date handling, and explicit Cancel / OK confirmation.
 */
@Composable
fun RhiviiCalendarDatePickerDialog(
    initialDayKey: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    disableFutureDates: Boolean = true,
) {
    val sdfKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val sdfHeaderDate = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }
    val sdfMonthYear = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }

    val todayCal = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val todayKey = remember { sdfKey.format(todayCal.time) }
    val currentYear = remember { todayCal.get(Calendar.YEAR) }

    val initialCal = remember(initialDayKey) {
        Calendar.getInstance().apply {
            time = runCatching { sdfKey.parse(initialDayKey) }.getOrNull() ?: todayCal.time
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    var selectedDayKey by remember(initialDayKey) { mutableStateOf(sdfKey.format(initialCal.time)) }
    var displayedYear by remember(initialDayKey) { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayedMonth by remember(initialDayKey) { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var showYearPicker by remember { mutableStateOf(false) }

    val selectedCal = remember(selectedDayKey) {
        Calendar.getInstance().apply {
            time = runCatching { sdfKey.parse(selectedDayKey) }.getOrNull() ?: todayCal.time
        }
    }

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

    val leadingEmptySlots = monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = remember(displayedYear, displayedMonth) {
        buildList<Int?> {
            repeat(leadingEmptySlots) { add(null) }
            for (day in 1..daysInMonth) add(day)
        }
    }

    val canGoNextMonth = !disableFutureDates ||
        displayedYear < currentYear ||
        (displayedYear == currentYear && displayedMonth < todayCal.get(Calendar.MONTH))

    val years = remember(currentYear) {
        val maxY = if (disableFutureDates) currentYear else currentYear + 10
        (currentYear - 10..maxY).toList()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CalBgWhite,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, CalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Column {
                // ── Orange Branded Header ───────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CalPrimaryOrange)
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = selectedCal.get(Calendar.YEAR).toString(),
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = if (showYearPicker) 1f else 0.85f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showYearPicker = !showYearPicker }
                            .padding(vertical = 2.dp, horizontal = 2.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = sdfHeaderDate.format(selectedCal.time),
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showYearPicker = false },
                    )
                }

                // ── White Calendar / Year Surface ───────────────────────────
                if (showYearPicker) {
                    val gridState = rememberLazyGridState()
                    LaunchedEffect(Unit) {
                        val idx = years.indexOf(displayedYear).coerceAtLeast(0)
                        gridState.scrollToItem((idx - 3).coerceAtLeast(0))
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(years) { yr ->
                            val isSelectedYear = yr == displayedYear
                            Surface(
                                onClick = {
                                    displayedYear = yr
                                    if (disableFutureDates && yr == currentYear && displayedMonth > todayCal.get(Calendar.MONTH)) {
                                        displayedMonth = todayCal.get(Calendar.MONTH)
                                    }
                                    showYearPicker = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelectedYear) CalPrimaryOrange else CalBgWhite,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelectedYear) CalPrimaryOrange else CalBorder,
                                ),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = yr.toString(),
                                        fontFamily = RhiviiTypography.UiSans,
                                        fontSize = 15.sp,
                                        fontWeight = if (isSelectedYear) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelectedYear) Color.White else CalTextPrimary,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        // Month & Year navigation bar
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
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                    tint = CalTextPrimary,
                                )
                            }

                            Surface(
                                onClick = { showYearPicker = true },
                                shape = RoundedCornerShape(10.dp),
                                color = CalLightOrange.copy(alpha = 0.55f),
                            ) {
                                Text(
                                    text = sdfMonthYear.format(monthCal.time),
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CalTextPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }

                            IconButton(
                                enabled = canGoNextMonth,
                                onClick = {
                                    if (displayedMonth == 11) {
                                        displayedMonth = 0
                                        displayedYear++
                                    } else {
                                        displayedMonth++
                                    }
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                    tint = if (canGoNextMonth) CalTextPrimary else CalDisabledText,
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Weekday column headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            WeekdayHeaders.forEach { wd ->
                                Text(
                                    text = wd,
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CalTextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Calendar date rows
                        val weeks = cells.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            weeks.forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (i in 0 until 7) {
                                        val day = week.getOrNull(i)
                                        if (day == null) {
                                            Spacer(Modifier.weight(1f).height(42.dp))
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
                                            val isDisabled = disableFutureDates && cellCal.after(todayCal)

                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp)
                                                    .clip(CircleShape)
                                                    .then(
                                                        if (!isDisabled) {
                                                            Modifier.clickable { selectedDayKey = cellKey }
                                                        } else {
                                                            Modifier
                                                        },
                                                    ),
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSelected) CalPrimaryOrange else Color.Transparent,
                                                    border = if (!isSelected && isToday) {
                                                        BorderStroke(1.5.dp, CalPrimaryOrange)
                                                    } else null,
                                                    modifier = Modifier.size(36.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = day.toString(),
                                                            fontFamily = RhiviiTypography.UiSans,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = when {
                                                                isSelected || isToday -> FontWeight.SemiBold
                                                                else -> FontWeight.Normal
                                                            },
                                                            color = when {
                                                                isSelected -> Color.White
                                                                isDisabled -> CalDisabledText
                                                                isToday -> CalPrimaryOrange
                                                                else -> CalTextPrimary
                                                            },
                                                        )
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

                // ── Footer: Cancel & Orange OK ──────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(
                            text = "Cancel",
                            fontFamily = RhiviiTypography.UiSans,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = CalTextSecondary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(selectedDayKey) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CalPrimaryOrange),
                        modifier = Modifier.height(44.dp),
                    ) {
                        Text(
                            text = "OK",
                            fontFamily = RhiviiTypography.UiSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
