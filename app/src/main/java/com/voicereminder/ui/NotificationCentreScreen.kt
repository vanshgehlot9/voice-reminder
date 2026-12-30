package com.voicereminder.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.R
import com.voicereminder.notification.NotificationCategory
import com.voicereminder.notification.NotificationCentreStore
import com.voicereminder.notification.RhiviiNotificationRecord
import com.voicereminder.ui.components.RhiviiNotificationsEmptyState
import com.voicereminder.ui.components.RhiviiSearchEmptyState
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class NotificationFilterChip(val label: String, val category: NotificationCategory?, val icon: ImageVector) {
    ALL("All", null, Icons.Outlined.GridView),
    REMINDERS("Reminders", NotificationCategory.REMINDER, Icons.AutoMirrored.Outlined.EventNote),
    TASKS("Tasks", NotificationCategory.TASK, Icons.Outlined.CheckBox),
    CHAT("Chat", NotificationCategory.CHAT, Icons.Outlined.ChatBubbleOutline),
    NOTES("Notes", NotificationCategory.NOTE, Icons.Outlined.Description),
    SYSTEM("System", NotificationCategory.SYSTEM, Icons.Outlined.Info),
}

private enum class NotificationDateGroup(val label: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    EARLIER("Earlier"),
}

private fun dateGroupFor(ms: Long): NotificationDateGroup {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = ms }
    val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
    val diff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && diff == 0 -> NotificationDateGroup.TODAY
        sameYear && diff == 1 -> NotificationDateGroup.YESTERDAY
        else -> NotificationDateGroup.EARLIER
    }
}

private fun formatNotifTimestamp(ms: Long): String {
    val group = dateGroupFor(ms)
    return if (group == NotificationDateGroup.TODAY || group == NotificationDateGroup.YESTERDAY) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ms))
    } else {
        SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(ms))
    }
}

private fun categoryAccentAndBg(type: NotificationCategory): Pair<Color, Color> {
    return when (type) {
        NotificationCategory.REMINDER -> RhiviiColors.PrimaryOrange to Color(0xFFFFEFE2)
        NotificationCategory.TASK -> Color(0xFF287D4C) to Color(0xFFE9F6EE)
        NotificationCategory.CHAT -> Color(0xFF4A478A) to Color(0xFFEFEFF9)
        NotificationCategory.NOTE -> Color(0xFFD45B3E) to Color(0xFFFCEBE6)
        NotificationCategory.SYSTEM -> RhiviiColors.DeepCharcoal to RhiviiColors.SecondaryCream
    }
}

private fun categoryIcon(type: NotificationCategory): ImageVector {
    return when (type) {
        NotificationCategory.REMINDER -> Icons.AutoMirrored.Outlined.EventNote
        NotificationCategory.TASK -> Icons.Outlined.CheckBox
        NotificationCategory.CHAT -> Icons.Outlined.ChatBubbleOutline
        NotificationCategory.NOTE -> Icons.Outlined.Description
        NotificationCategory.SYSTEM -> Icons.Outlined.Info
    }
}

@Composable
fun NotificationCentreScreen(
    onBack: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onNavigateToTarget: (RhiviiNotificationRecord) -> Unit,
) {
    val context = LocalContext.current
    var records by remember { mutableStateOf(NotificationCentreStore.getAll(context)) }
    var selectedFilter by rememberSaveable { mutableStateOf(NotificationFilterChip.ALL) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showClearSelectedConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    val unreadCount = remember(records) { records.count { !it.isRead } }

    val filtered = remember(records, selectedFilter, searchQuery) {
        val byCat = if (selectedFilter.category == null) {
            records
        } else {
            records.filter { it.type == selectedFilter.category }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            byCat
        } else {
            byCat.filter {
                it.title.lowercase().contains(q) || it.message.lowercase().contains(q)
            }
        }
    }

    val grouped = remember(filtered) {
        val map = linkedMapOf<NotificationDateGroup, List<RhiviiNotificationRecord>>()
        NotificationDateGroup.entries.forEach { g ->
            val items = filtered.filter { dateGroupFor(it.createdAtMs) == g }
            if (items.isNotEmpty()) map[g] = items
        }
        map
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ── 1. Header ───────────────────────────────────────────────────
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { searchVisible = !searchVisible }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Outlined.Search, contentDescription = "Search", tint = RhiviiColors.DeepCharcoal)
                            }
                            if (unreadCount > 0) {
                                IconButton(
                                    onClick = { records = NotificationCentreStore.markAllRead(context) },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Outlined.DoneAll, contentDescription = "Mark all read", tint = RhiviiColors.PrimaryOrange)
                                }
                            }
                            IconButton(onClick = onOpenNotificationSettings, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Outlined.Settings, contentDescription = "Notification Settings", tint = RhiviiColors.DeepCharcoal)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notification Centre",
                                style = TextStyle(
                                    fontFamily = RhiviiTypography.EditorialSerif,
                                    fontSize = 27.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RhiviiColors.DeepCharcoal,
                                ),
                            )
                        }

                        Box(contentAlignment = Alignment.TopEnd) {
                            Box(
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(RhiviiColors.SecondaryCream),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Notifications, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(24.dp))
                            }
                            if (unreadCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = RhiviiColors.PrimaryOrange,
                                ) {
                                    Text(
                                        text = unreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = searchVisible) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            shape = RoundedCornerShape(50),
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Search, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) Text("Search notifications...", color = RhiviiColors.TextMuted, fontSize = 13.5.sp)
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 13.5.sp),
                                        cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear", tint = RhiviiColors.TextSecondary, modifier = Modifier.size(16.dp).clickable { searchQuery = "" })
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. Category Filter Bar ──────────────────────────────────────
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NotificationFilterChip.entries.forEach { chip ->
                        val active = selectedFilter == chip
                        val count = if (chip.category == null) records.size else records.count { it.type == chip.category }
                        Surface(
                            onClick = { selectedFilter = chip },
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(chip.icon, null, tint = if (active) Color.White else RhiviiColors.PrimaryOrange, modifier = Modifier.size(15.dp))
                                Text(
                                    text = if (count > 0) "${chip.label} ($count)" else chip.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                )
                            }
                        }
                    }
                }
            }

            // ── 3. Empty State or Grouped Notifications ─────────────────────
            if (grouped.isEmpty()) {
                item {
                    if (searchQuery.isNotBlank()) {
                        RhiviiSearchEmptyState(
                            onTryAnotherSearch = { searchQuery = "" },
                            onClearSearch = { searchQuery = "" },
                        )
                    } else {
                        val desc = when (selectedFilter) {
                            NotificationFilterChip.REMINDERS -> "No reminders here."
                            NotificationFilterChip.TASKS -> "No task notifications yet."
                            NotificationFilterChip.CHAT -> "No new chat updates."
                            NotificationFilterChip.NOTES -> "No note updates yet."
                            NotificationFilterChip.SYSTEM -> "No system updates."
                            else -> "No new notifications. We'll let you know when something important arrives."
                        }
                        RhiviiNotificationsEmptyState(description = desc)
                    }
                }
            } else {
                grouped.forEach { (group, groupItems) ->
                    item(key = "header_${group.name}") {
                        val groupUnread = groupItems.count { !it.isRead }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = group.label,
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = RhiviiColors.DeepCharcoal,
                            )
                            Text(
                                text = if (groupUnread > 0) "$groupUnread unread" else "${groupItems.size} updates",
                                fontSize = 12.sp,
                                color = RhiviiColors.TextSecondary,
                            )
                        }
                    }

                    items(groupItems, key = { it.id }) { item ->
                        NotificationCardRow(
                            record = item,
                            selectionMode = selectionMode,
                            selected = selectedIds.contains(item.id),
                            onTap = {
                                if (selectionMode) {
                                    selectedIds = if (selectedIds.contains(item.id)) selectedIds - item.id else selectedIds + item.id
                                } else {
                                    records = NotificationCentreStore.setRead(context, item.id, true)
                                    onNavigateToTarget(item)
                                }
                            },
                            onLongPress = {
                                selectionMode = true
                                selectedIds = selectedIds + item.id
                            },
                            onToggleRead = {
                                records = NotificationCentreStore.setRead(context, item.id, !item.isRead)
                            },
                            onDelete = {
                                records = NotificationCentreStore.deleteIds(context, setOf(item.id))
                            },
                        )
                    }
                }
            }
        }

        // ── 4. Bulk Management Bar (when in selection mode) ─────────────────
        AnimatedVisibility(visible = selectionMode) {
            Surface(
                color = RhiviiColors.SurfaceWhite,
                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            selectedIds = filtered.map { it.id }.toSet()
                        }) { Text("Select All", color = RhiviiColors.PrimaryOrange, fontSize = 12.sp) }
                        TextButton(onClick = {
                            selectionMode = false
                            selectedIds = emptySet()
                        }) { Text("Cancel", color = RhiviiColors.TextSecondary, fontSize = 12.sp) }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (selectedIds.isNotEmpty()) {
                            TextButton(onClick = {
                                records = NotificationCentreStore.markManyRead(context, selectedIds)
                                selectionMode = false
                                selectedIds = emptySet()
                            }) { Text("Mark Read", color = RhiviiColors.DeepCharcoal, fontSize = 12.sp) }

                            Button(
                                onClick = { showClearSelectedConfirm = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) { Text("Clear (${selectedIds.size})", color = Color.White, fontSize = 12.sp) }
                        } else {
                            TextButton(onClick = { showClearAllConfirm = true }) {
                                Text("Clear All", color = Color(0xFFD93025), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearSelectedConfirm) {
        AlertDialog(
            onDismissRequest = { showClearSelectedConfirm = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Clear ${selectedIds.size} Notifications?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = { Text("Only notification records will be removed. Your reminders, tasks, notes, and chats will stay intact.", color = RhiviiColors.TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        records = NotificationCentreStore.deleteIds(context, selectedIds)
                        selectedIds = emptySet()
                        selectionMode = false
                        showClearSelectedConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Clear", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showClearSelectedConfirm = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Clear All Notifications?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = { Text("All notification records will be removed. Underlying reminders, tasks, notes, and chats will not be deleted.", color = RhiviiColors.TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        records = NotificationCentreStore.clearAll(context)
                        selectedIds = emptySet()
                        selectionMode = false
                        showClearAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Clear All", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun NotificationCardRow(
    record: RhiviiNotificationRecord,
    selectionMode: Boolean,
    selected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onToggleRead: () -> Unit,
    onDelete: () -> Unit,
) {
    val (accent, bgTint) = remember(record.type) { categoryAccentAndBg(record.type) }
    val icon = remember(record.type) { categoryIcon(record.type) }
    var menuOpen by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    true
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleRead()
                    false
                }
                else -> false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RhiviiColors.SecondaryCream)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Dismiss", tint = Color(0xFFD93025))
            }
        },
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (record.isRead) RhiviiColors.SurfaceWhite else Color(0xFFFFFBF7),
            border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle,
            ),
            shadowElevation = if (record.isRead) 1.dp else 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = onLongPress,
                ),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Subtle left category accent bar
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(68.dp)
                        .background(accent),
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selectionMode) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = { onTap() },
                            colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.PrimaryOrange),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(bgTint),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, null, tint = accent, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = record.title,
                                fontSize = 14.sp,
                                fontWeight = if (record.isRead) FontWeight.SemiBold else FontWeight.Bold,
                                color = RhiviiColors.DeepCharcoal,
                            )
                            if (!record.isRead) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(RhiviiColors.PrimaryOrange),
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = record.message,
                            fontSize = 12.5.sp,
                            color = RhiviiColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formatNotifTimestamp(record.createdAtMs),
                            fontSize = 11.sp,
                            color = RhiviiColors.TextMuted,
                        )
                    }

                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Options", tint = RhiviiColors.DeepCharcoal)
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            containerColor = RhiviiColors.SurfaceWhite,
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (record.isRead) "Mark as unread" else "Mark as read") },
                                leadingIcon = {
                                    Icon(if (record.isRead) Icons.Outlined.MarkEmailUnread else Icons.Outlined.MarkEmailRead, null)
                                },
                                onClick = { menuOpen = false; onToggleRead() },
                            )
                            DropdownMenuItem(
                                text = { Text("View related item") },
                                onClick = { menuOpen = false; onTap() },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = Color(0xFFD93025)) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFD93025)) },
                                onClick = { menuOpen = false; onDelete() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationEmptyState(
    filter: NotificationFilterChip,
    hasSearch: Boolean,
) {
    val message = when {
        hasSearch -> "No matching notifications."
        filter == NotificationFilterChip.REMINDERS -> "No reminders here."
        filter == NotificationFilterChip.TASKS -> "No task notifications yet."
        filter == NotificationFilterChip.CHAT -> "No new chat updates."
        filter == NotificationFilterChip.NOTES -> "No note updates yet."
        filter == NotificationFilterChip.SYSTEM -> "No system updates."
        else -> "You're all caught up."
    }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape).background(RhiviiColors.SecondaryCream),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.NotificationsNone, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                fontFamily = RhiviiTypography.EditorialSerif,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = RhiviiColors.DeepCharcoal,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Important reminders, tasks, note syncs, and companion replies will appear here.",
                fontSize = 13.sp,
                color = RhiviiColors.TextSecondary,
            )
        }
    }
}
