package com.voicereminder.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Interests
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.voicereminder.network.RhiviiBackendClient
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.components.RhiviiSearchEmptyState
import com.voicereminder.ui.components.SkeletonLoader
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val MEMORY_PREFS = "rhivii_saved_memories"

private enum class MemoryTab(val label: String) {
    ALL("All Memories"),
    PREFERENCES("Preferences"),
    INTERESTS("Interests"),
    CONTEXTS("Contexts"),
}

private data class SavedMemoryItem(
    val id: String,
    val title: String,
    val description: String,
    val bucket: String, // "Preferences", "Interests", "Contexts"
    val subCategory: String, // e.g. "Education", "Work", "Preferences", "Goals", "Travel", "Habits"
    val tags: List<String>,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val source: String? = null,
)

private fun loadSavedMemories(context: Context): List<SavedMemoryItem> {
    val raw = context.getSharedPreferences(MEMORY_PREFS, Context.MODE_PRIVATE)
        .getString("items", null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tagsJson = o.optJSONArray("tags")
                val tagList = buildList {
                    if (tagsJson != null) {
                        for (j in 0 until tagsJson.length()) {
                            tagsJson.optString(j).takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                    }
                }
                add(
                    SavedMemoryItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title", "Memory"),
                        description = o.optString("description", ""),
                        bucket = o.optString("bucket", "Preferences"),
                        subCategory = o.optString("subCategory", "Preferences"),
                        tags = tagList,
                        createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                        updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
                        source = o.optString("source", "").takeIf { it.isNotEmpty() },
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun persistSavedMemories(context: Context, items: List<SavedMemoryItem>) {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("description", item.description)
                put("bucket", item.bucket)
                put("subCategory", item.subCategory)
                put("tags", JSONArray(item.tags))
                put("createdAtMs", item.createdAtMs)
                put("updatedAtMs", item.updatedAtMs)
                if (item.source != null) put("source", item.source)
            },
        )
    }
    context.getSharedPreferences(MEMORY_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString("items", arr.toString())
        .apply()
}

private fun mapBackendCategoryToBucket(cat: String): String {
    val lower = cat.lowercase()
    return when {
        lower.contains("pref") -> "Preferences"
        lower.contains("interest") || lower.contains("hobby") || lower.contains("goal") -> "Interests"
        else -> "Contexts"
    }
}

private fun memoryCategoryIcon(subCategory: String): ImageVector {
    return when (subCategory.lowercase()) {
        "education" -> Icons.Outlined.School
        "work" -> Icons.Outlined.WorkOutline
        "interests" -> Icons.Outlined.Interests
        "goals" -> Icons.Outlined.TrackChanges
        "travel" -> Icons.Outlined.Flight
        "habits" -> Icons.Outlined.AutoAwesome
        "preferences" -> Icons.Outlined.Tune
        else -> Icons.Outlined.Layers
    }
}

private fun formatMemoryDate(ms: Long): String {
    return SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(ms))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryManagementScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val aiPrefs = remember { context.getSharedPreferences("rhivii_ai_behaviour", Context.MODE_PRIVATE) }

    var memories by remember { mutableStateOf(loadSavedMemories(context)) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncNotice by remember { mutableStateOf<String?>(null) }

    var rememberPreferences by rememberSaveable {
        mutableStateOf(aiPrefs.getBoolean("remember_preferences", true))
    }
    var useChatHistory by rememberSaveable {
        mutableStateOf(aiPrefs.getBoolean("use_chat_history", true))
    }

    var selectedTab by rememberSaveable { mutableStateOf(MemoryTab.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf("All Types") }
    var showTypeFilterMenu by remember { mutableStateOf(false) }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    var editingItem by remember { mutableStateOf<SavedMemoryItem?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }
    var detailItem by remember { mutableStateOf<SavedMemoryItem?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<SavedMemoryItem?>(null) }
    var showClearSelectedConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    // Sync real memories from backend if available (preserves local data offline)
    LaunchedEffect(Unit) {
        isSyncing = true
        runCatching {
            val res = RhiviiBackendClient.get().getMemories()
            if (res.isSuccessful) {
                @Suppress("UNCHECKED_CAST")
                val remote = (res.body()?.get("items") as? List<Map<String, Any?>>).orEmpty()
                if (remote.isNotEmpty()) {
                    val existingIds = memories.map { it.id }.toSet()
                    val now = System.currentTimeMillis()
                    val merged = memories + remote.mapNotNull { item ->
                        val id = item["id"]?.toString() ?: return@mapNotNull null
                        if (id in existingIds) return@mapNotNull null
                        val cat = item["category"]?.toString() ?: "preference"
                        val content = item["content"]?.toString() ?: ""
                        SavedMemoryItem(
                            id = id,
                            title = cat.replaceFirstChar { it.uppercase() },
                            description = content,
                            bucket = mapBackendCategoryToBucket(cat),
                            subCategory = cat.replaceFirstChar { it.uppercase() },
                            tags = listOf(cat),
                            createdAtMs = now,
                            updatedAtMs = now,
                            source = "Synced from RHIVII",
                        )
                    }
                    memories = merged
                    persistSavedMemories(context, merged)
                }
            }
        }.onFailure {
            syncNotice = "Showing locally saved memories (offline)"
        }
        isSyncing = false
    }

    val prefsCount = remember(memories) { memories.count { it.bucket == "Preferences" } }
    val interestsCount = remember(memories) { memories.count { it.bucket == "Interests" } }
    val contextsCount = remember(memories) { memories.count { it.bucket == "Contexts" } }

    val filteredMemories = remember(memories, selectedTab, searchQuery, typeFilter) {
        val tabFiltered = when (selectedTab) {
            MemoryTab.ALL -> memories
            MemoryTab.PREFERENCES -> memories.filter { it.bucket == "Preferences" }
            MemoryTab.INTERESTS -> memories.filter { it.bucket == "Interests" }
            MemoryTab.CONTEXTS -> memories.filter { it.bucket == "Contexts" }
        }
        val typeFiltered = if (typeFilter == "All Types") {
            tabFiltered
        } else {
            tabFiltered.filter { it.subCategory.equals(typeFilter, ignoreCase = true) }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            typeFiltered.sortedByDescending { it.updatedAtMs }
        } else {
            typeFiltered.filter {
                it.title.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.tags.any { t -> t.lowercase().contains(q) }
            }.sortedByDescending { it.updatedAtMs }
        }
    }

    val isMemoryActive = rememberPreferences || useChatHistory

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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

                        Surface(
                            onClick = {
                                editingItem = null
                                isAddingNew = true
                            },
                            shape = RoundedCornerShape(50),
                            color = RhiviiColors.PrimaryOrange,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Add", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                                text = "Memory Management",
                                style = TextStyle(
                                    fontFamily = RhiviiTypography.EditorialSerif,
                                    fontSize = 27.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RhiviiColors.DeepCharcoal,
                                ),
                            )
                        }

                        Box(
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(RhiviiColors.SecondaryCream),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(color = RhiviiColors.PrimaryOrange, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.Psychology, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(24.dp))
                            }
                        }
                    }

                    syncNotice?.let { notice ->
                        Spacer(Modifier.height(6.dp))
                        Text(notice, fontSize = 11.5.sp, color = RhiviiColors.TextMuted)
                    }
                }
            }

            // ── 2. Memory Overview Card ─────────────────────────────────────
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = RhiviiColors.SurfaceWhite,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    shadowElevation = 2.dp,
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
                            Text("Memory Overview", fontFamily = RhiviiTypography.EditorialSerif, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isMemoryActive) Color(0xFFE9F6EE) else RhiviiColors.SecondaryCream,
                            ) {
                                Text(
                                    text = if (isMemoryActive) "Active" else "Paused",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isMemoryActive) Color(0xFF287D4C) else RhiviiColors.DeepCharcoal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OverviewCountBox("Total", memories.size, Modifier.weight(1f))
                            OverviewCountBox("Prefs", prefsCount, Modifier.weight(1f))
                            OverviewCountBox("Interests", interestsCount, Modifier.weight(1f))
                            OverviewCountBox("Contexts", contextsCount, Modifier.weight(1f))
                        }
                    }
                }
            }

            // ── 3. Memory Controls ──────────────────────────────────────────
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = RhiviiColors.SurfaceWhite,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MemoryControlSwitchRow(
                            title = "Remember My Preferences",
                            subtitle = "Use saved preferences for personalisation (disabling keeps existing memories stored)",
                            checked = rememberPreferences,
                            onCheckedChange = {
                                rememberPreferences = it
                                aiPrefs.edit().putBoolean("remember_preferences", it).apply()
                            },
                        )
                        HorizontalDivider(color = RhiviiColors.BorderSubtle)
                        MemoryControlSwitchRow(
                            title = "Use Chat History for Better Responses",
                            subtitle = "Reference relevant recent turns (disabling does not delete chat history)",
                            checked = useChatHistory,
                            onCheckedChange = {
                                useChatHistory = it
                                aiPrefs.edit().putBoolean("use_chat_history", it).apply()
                            },
                        )
                    }
                }
            }

            // ── 4. Category Tabs ────────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val counts = mapOf(
                        MemoryTab.ALL to memories.size,
                        MemoryTab.PREFERENCES to prefsCount,
                        MemoryTab.INTERESTS to interestsCount,
                        MemoryTab.CONTEXTS to contextsCount,
                    )
                    MemoryTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Text(
                                text = "${tab.label} (${counts[tab] ?: 0})",
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // ── 5. Search & Filter + Bulk Actions ───────────────────────────
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            modifier = Modifier.weight(1f).height(44.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Search, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) Text("Search your memories...", color = RhiviiColors.TextMuted, fontSize = 13.5.sp)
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
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        tint = RhiviiColors.TextSecondary,
                                        modifier = Modifier.size(16.dp).clickable { searchQuery = "" },
                                    )
                                }
                            }
                        }

                        Box {
                            Surface(
                                onClick = { showTypeFilterMenu = true },
                                shape = CircleShape,
                                color = if (typeFilter != "All Types") RhiviiColors.SecondaryCream else RhiviiColors.SurfaceWhite,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.FilterList, contentDescription = "Filter type", tint = RhiviiColors.DeepCharcoal, modifier = Modifier.size(19.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = showTypeFilterMenu,
                                onDismissRequest = { showTypeFilterMenu = false },
                                containerColor = RhiviiColors.SurfaceWhite,
                            ) {
                                listOf("All Types", "Preferences", "Interests", "Education", "Work", "Goals", "Travel", "Habits").forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text(t) },
                                        onClick = { typeFilter = t; showTypeFilterMenu = false },
                                    )
                                }
                            }
                        }
                    }

                    if (memories.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        selectionMode = !selectionMode
                                        selectedIds = emptySet()
                                    },
                                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Outlined.CheckBox, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (selectionMode) "Cancel Selection" else "Select", fontSize = 12.sp, color = RhiviiColors.DeepCharcoal)
                                }

                                if (selectionMode && selectedIds.isNotEmpty()) {
                                    Button(
                                        onClick = { showClearSelectedConfirm = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Text("Clear Selected (${selectedIds.size})", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }

                            TextButton(onClick = { showClearAllConfirm = true }) {
                                Text("Clear All Memory", color = Color(0xFFD93025), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // ── 6. Memory List / Empty State ────────────────────────────────
            if (isSyncing && memories.isEmpty()) {
                item {
                    SkeletonLoader(itemCount = 2)
                }
            } else if (filteredMemories.isEmpty()) {
                item {
                    if (searchQuery.isNotBlank() || typeFilter != "All Types") {
                        RhiviiSearchEmptyState(
                            onTryAnotherSearch = { searchQuery = "" },
                            onClearSearch = { searchQuery = ""; typeFilter = "All Types" },
                        )
                    } else {
                        EmptyStateView(
                            icon = Icons.Outlined.Psychology,
                            title = "No Saved Memories Yet",
                            description = "Tap Add to save a preference or personalisation detail for RHIVII.",
                            primaryActionLabel = "Add Memory",
                            onPrimaryAction = { editingItem = null; isAddingNew = true },
                        )
                    }
                }
            } else {
                items(filteredMemories, key = { it.id }) { item ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val isSelected = selectedIds.contains(item.id)

                    Surface(
                        onClick = {
                            if (selectionMode) {
                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                            } else {
                                detailItem = item
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = RhiviiColors.SurfaceWhite,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle,
                        ),
                        shadowElevation = 1.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            if (selectionMode) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = {
                                        selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.PrimaryOrange),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(RhiviiColors.SecondaryCream),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(memoryCategoryIcon(item.subCategory), null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(3.dp))
                                Text(item.description, fontSize = 13.sp, color = RhiviiColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(shape = RoundedCornerShape(50), color = RhiviiColors.WarmIvory, border = BorderStroke(1.dp, RhiviiColors.BorderSubtle)) {
                                        Text(item.subCategory, fontSize = 10.5.sp, color = RhiviiColors.PrimaryOrange, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                    item.tags.take(3).forEach { tag ->
                                        Surface(shape = RoundedCornerShape(50), color = RhiviiColors.WarmIvory) {
                                            Text("#$tag", fontSize = 10.5.sp, color = RhiviiColors.TextSecondary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Updated ${formatMemoryDate(item.updatedAtMs)}", fontSize = 11.sp, color = RhiviiColors.TextMuted)
                            }

                            Box {
                                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Memory actions", tint = RhiviiColors.DeepCharcoal)
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                    containerColor = RhiviiColors.SurfaceWhite,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("View details") },
                                        leadingIcon = { Icon(Icons.Outlined.Visibility, null) },
                                        onClick = { menuOpen = false; detailItem = item },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Edit") },
                                        leadingIcon = { Icon(Icons.Outlined.Edit, null, tint = RhiviiColors.PrimaryOrange) },
                                        onClick = { menuOpen = false; editingItem = item; isAddingNew = false },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = Color(0xFFD93025)) },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFD93025)) },
                                        onClick = { menuOpen = false; pendingDeleteItem = item },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Memory Dialog
    if (isAddingNew || editingItem != null) {
        val target = editingItem
        var titleInput by remember(target?.id) { mutableStateOf(target?.title ?: "") }
        var descInput by remember(target?.id) { mutableStateOf(target?.description ?: "") }
        var bucketInput by remember(target?.id) { mutableStateOf(target?.bucket ?: "Preferences") }
        var subCatInput by remember(target?.id) { mutableStateOf(target?.subCategory ?: "Preferences") }
        var tagsInput by remember(target?.id) { mutableStateOf(target?.tags?.joinToString(", ") ?: "") }
        var validationError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { isAddingNew = false; editingItem = null },
            containerColor = RhiviiColors.SurfaceWhite,
            title = {
                Text(
                    text = if (target == null) "Add Memory" else "Edit Memory",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it; validationError = null },
                        label = { Text("Title") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RhiviiColors.PrimaryOrange),
                    )
                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { descInput = it; validationError = null },
                        label = { Text("Description") },
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RhiviiColors.PrimaryOrange),
                    )
                    Text("Memory Group", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Preferences", "Interests", "Contexts").forEach { b ->
                            val active = bucketInput == b
                            Surface(
                                onClick = { bucketInput = b },
                                shape = RoundedCornerShape(50),
                                color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Text(b, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DeepCharcoal, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                    Text("Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Preferences", "Interests", "Education", "Work", "Goals", "Travel", "Habits").forEach { sc ->
                            val active = subCatInput == sc
                            Surface(
                                onClick = { subCatInput = sc },
                                shape = RoundedCornerShape(50),
                                color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Text(sc, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DeepCharcoal, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text("Tags (comma separated)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RhiviiColors.PrimaryOrange),
                    )
                    validationError?.let { Text(it, color = Color(0xFFD93025), fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanTitle = titleInput.trim()
                        val cleanDesc = descInput.trim()
                        if (cleanTitle.isEmpty() || cleanDesc.isEmpty()) {
                            validationError = "Title and description are required."
                            return@Button
                        }
                        val now = System.currentTimeMillis()
                        val parsedTags = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val updatedList = if (target == null) {
                            memories + SavedMemoryItem(
                                id = UUID.randomUUID().toString(),
                                title = cleanTitle,
                                description = cleanDesc,
                                bucket = bucketInput,
                                subCategory = subCatInput,
                                tags = parsedTags,
                                createdAtMs = now,
                                updatedAtMs = now,
                                source = "Added by you",
                            )
                        } else {
                            memories.map {
                                if (it.id == target.id) {
                                    it.copy(
                                        title = cleanTitle,
                                        description = cleanDesc,
                                        bucket = bucketInput,
                                        subCategory = subCatInput,
                                        tags = parsedTags,
                                        updatedAtMs = now,
                                    )
                                } else {
                                    it
                                }
                            }
                        }
                        memories = updatedList
                        persistSavedMemories(context, updatedList)
                        isAddingNew = false
                        editingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Save", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { isAddingNew = false; editingItem = null }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    // Memory Details Dialog
    detailItem?.let { item ->
        AlertDialog(
            onDismissRequest = { detailItem = null },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text(item.title, fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.description, fontSize = 14.sp, color = RhiviiColors.DeepCharcoal)
                    HorizontalDivider(color = RhiviiColors.BorderSubtle)
                    Text("Category: ${item.subCategory} (${item.bucket})", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    Text("Created: ${formatMemoryDate(item.createdAtMs)}", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    Text("Last updated: ${formatMemoryDate(item.updatedAtMs)}", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    if (!item.source.isNullOrBlank()) {
                        Text("Source: ${item.source}", fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        detailItem = null
                        editingItem = item
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Edit", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = {
                    detailItem = null
                    pendingDeleteItem = item
                }) { Text("Delete", color = Color(0xFFD93025)) }
            },
        )
    }

    // Delete Individual Memory Confirmation
    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Delete Memory?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${item.title}\" will be deleted and will no longer be used to personalise RHIVII responses.", color = RhiviiColors.TextSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = memories.filterNot { it.id == item.id }
                        memories = updated
                        persistSavedMemories(context, updated)
                        pendingDeleteItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    // Clear Selected Confirmation
    if (showClearSelectedConfirm) {
        AlertDialog(
            onDismissRequest = { showClearSelectedConfirm = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Delete ${selectedIds.size} Memories?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = { Text("Selected memories will be permanently removed. Your chat history, notes, tasks, and reminders will not be affected.", color = RhiviiColors.TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = memories.filterNot { it.id in selectedIds }
                        memories = updated
                        persistSavedMemories(context, updated)
                        selectedIds = emptySet()
                        selectionMode = false
                        showClearSelectedConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showClearSelectedConfirm = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    // Clear All Memory Confirmation
    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Clear All Memories?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold, color = Color(0xFFD93025)) },
            text = {
                Text("This permanently deletes all saved AI memories. Your chat history, notes, tasks, and reminders will remain intact.", color = RhiviiColors.TextSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        memories = emptyList()
                        persistSavedMemories(context, emptyList())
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

@Composable
private fun OverviewCountBox(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = RhiviiColors.WarmIvory,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(count.toString(), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.PrimaryOrange)
            Text(label, fontSize = 11.sp, color = RhiviiColors.TextSecondary)
        }
    }
}

@Composable
private fun MemoryControlSwitchRow(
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
