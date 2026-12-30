package com.voicereminder.ui

import android.content.Context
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.R
import com.voicereminder.data.ReminderEntity
import com.voicereminder.ui.components.RhiviiSearchEmptyState
import com.voicereminder.ui.components.SkeletonLoader
import com.voicereminder.ui.theme.DefaultCompanions
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.ChatMessage
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SearchCategory(val label: String, val icon: ImageVector) {
    ALL("All", Icons.Outlined.GridView),
    CHAT("Chat", Icons.Outlined.ChatBubbleOutline),
    NOTES("Notes", Icons.Outlined.Description),
    TASKS("Tasks", Icons.Outlined.CheckBox),
    REMINDERS("Reminders", Icons.AutoMirrored.Outlined.EventNote),
}

private enum class SearchDateRange(val label: String) {
    ALL_TIME("All Time"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
}

private enum class SearchSortOrder(val label: String) {
    RELEVANCE("Relevance"),
    NEWEST("Newest"),
    OLDEST("Oldest"),
}

private enum class SearchStatusFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    COMPLETED("Completed"),
}

private fun loadSearchHistory(context: Context): List<String> {
    val raw = context.getSharedPreferences("rhivii_search_history", Context.MODE_PRIVATE)
        .getString("queries", null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }.getOrDefault(emptyList())
}

private fun saveSearchHistory(context: Context, list: List<String>) {
    context.getSharedPreferences("rhivii_search_history", Context.MODE_PRIVATE)
        .edit()
        .putString("queries", JSONArray(list.take(10)).toString())
        .apply()
}

private fun buildHighlightedText(text: String, query: String): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val lowerText = text.lowercase()
        val lowerQuery = q.lowercase()
        var index = lowerText.indexOf(lowerQuery)
        while (index >= 0) {
            addStyle(
                style = SpanStyle(
                    background = Color(0xFFFDE3CE),
                    color = RhiviiColors.DeepCharcoal,
                    fontWeight = FontWeight.SemiBold,
                ),
                start = index,
                end = index + lowerQuery.length,
            )
            index = lowerText.indexOf(lowerQuery, startIndex = index + lowerQuery.length)
        }
    }
}

private fun formatSearchTimestamp(ms: Long): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(ms))
}

private fun isTaskEntity(entity: ReminderEntity): Boolean {
    if (entity.scheduledAt <= 0L) return false
    val t = entity.transcript.lowercase()
    return t.contains("subtasks") || t.contains("no deadline") || t.contains("created from chat")
}

private fun withinDateRange(ms: Long, range: SearchDateRange): Boolean {
    if (range == SearchDateRange.ALL_TIME) return true
    val now = System.currentTimeMillis()
    val diff = now - ms
    return when (range) {
        SearchDateRange.TODAY -> diff <= 24L * 3600_000L
        SearchDateRange.THIS_WEEK -> diff <= 7L * 24L * 3600_000L
        SearchDateRange.THIS_MONTH -> diff <= 30L * 24L * 3600_000L
        SearchDateRange.ALL_TIME -> true
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchResultsScreen(
    initialQuery: String = "",
    allReminders: List<ReminderEntity>,
    searchableChatMessages: () -> List<Pair<String?, ChatMessage>>,
    onBack: () -> Unit,
    onOpenChat: (characterKey: String) -> Unit,
    onOpenNote: (noteId: String) -> Unit,
    onOpenReminderOrTask: (entityId: String) -> Unit,
    onToggleTaskComplete: (ReminderEntity) -> Unit,
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var debouncedQuery by rememberSaveable { mutableStateOf(initialQuery) }
    var isSearching by remember { mutableStateOf(false) }

    var selectedCategory by rememberSaveable { mutableStateOf(SearchCategory.ALL) }
    var dateRange by rememberSaveable { mutableStateOf(SearchDateRange.ALL_TIME) }
    var sortOrder by rememberSaveable { mutableStateOf(SearchSortOrder.RELEVANCE) }
    var statusFilter by rememberSaveable { mutableStateOf(SearchStatusFilter.ALL) }
    var showFilterSheet by remember { mutableStateOf(false) }

    var searchHistory by remember { mutableStateOf(loadSearchHistory(context)) }
    val allChats = remember { searchableChatMessages() }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            debouncedQuery = ""
            isSearching = false
        } else {
            isSearching = true
            delay(220L)
            debouncedQuery = query
            isSearching = false
        }
    }

    val recordQueryHistory: (String) -> Unit = { q ->
        val clean = q.trim()
        if (clean.isNotEmpty()) {
            val updated = (listOf(clean) + searchHistory.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
            searchHistory = updated
            saveSearchHistory(context, updated)
        }
    }

    val q = debouncedQuery.trim().lowercase()

    val chatResults = remember(q, allChats, dateRange, sortOrder) {
        if (q.isEmpty()) emptyList()
        else {
            val matched = allChats.filter { (title, msg) ->
                val textMatch = msg.text.lowercase().contains(q) ||
                    (title?.lowercase()?.contains(q) == true) ||
                    (msg.attachmentName?.lowercase()?.contains(q) == true)
                textMatch && withinDateRange(msg.timestampMs, dateRange)
            }
            when (sortOrder) {
                SearchSortOrder.NEWEST, SearchSortOrder.RELEVANCE -> matched.sortedByDescending { it.second.timestampMs }
                SearchSortOrder.OLDEST -> matched.sortedBy { it.second.timestampMs }
            }
        }
    }

    val noteResults = remember(q, allReminders, dateRange, sortOrder) {
        if (q.isEmpty()) emptyList()
        else {
            val matched = allReminders.filter { r ->
                r.scheduledAt == 0L &&
                    (r.task.lowercase().contains(q) || r.transcript.lowercase().contains(q) || (r.replyText?.lowercase()?.contains(q) == true)) &&
                    withinDateRange(r.scheduledAtIso.toLongOrNull() ?: r.createdAt, dateRange)
            }
            when (sortOrder) {
                SearchSortOrder.RELEVANCE -> matched.sortedByDescending { it.task.lowercase().contains(q) }
                SearchSortOrder.NEWEST -> matched.sortedByDescending { it.scheduledAtIso.toLongOrNull() ?: it.createdAt }
                SearchSortOrder.OLDEST -> matched.sortedBy { it.scheduledAtIso.toLongOrNull() ?: it.createdAt }
            }
        }
    }

    val taskResults = remember(q, allReminders, dateRange, sortOrder, statusFilter) {
        if (q.isEmpty()) emptyList()
        else {
            val matched = allReminders.filter { r ->
                isTaskEntity(r) &&
                    (r.task.lowercase().contains(q) || r.transcript.lowercase().contains(q)) &&
                    withinDateRange(r.scheduledAt, dateRange) &&
                    when (statusFilter) {
                        SearchStatusFilter.ALL -> true
                        SearchStatusFilter.PENDING -> !r.isCompleted
                        SearchStatusFilter.COMPLETED -> r.isCompleted
                    }
            }
            when (sortOrder) {
                SearchSortOrder.RELEVANCE -> matched.sortedByDescending { it.task.lowercase().contains(q) }
                SearchSortOrder.NEWEST -> matched.sortedByDescending { it.scheduledAt }
                SearchSortOrder.OLDEST -> matched.sortedBy { it.scheduledAt }
            }
        }
    }

    val reminderResults = remember(q, allReminders, dateRange, sortOrder, statusFilter) {
        if (q.isEmpty()) emptyList()
        else {
            val matched = allReminders.filter { r ->
                r.scheduledAt > 0L && !isTaskEntity(r) &&
                    (r.task.lowercase().contains(q) || r.transcript.lowercase().contains(q)) &&
                    withinDateRange(r.scheduledAt, dateRange) &&
                    when (statusFilter) {
                        SearchStatusFilter.ALL -> true
                        SearchStatusFilter.PENDING -> !r.isCompleted
                        SearchStatusFilter.COMPLETED -> r.isCompleted
                    }
            }
            when (sortOrder) {
                SearchSortOrder.RELEVANCE -> matched.sortedByDescending { it.task.lowercase().contains(q) }
                SearchSortOrder.NEWEST -> matched.sortedByDescending { it.scheduledAt }
                SearchSortOrder.OLDEST -> matched.sortedBy { it.scheduledAt }
            }
        }
    }

    val totalCount = chatResults.size + noteResults.size + taskResults.size + reminderResults.size
    val activeCount = when (selectedCategory) {
        SearchCategory.ALL -> totalCount
        SearchCategory.CHAT -> chatResults.size
        SearchCategory.NOTES -> noteResults.size
        SearchCategory.TASKS -> taskResults.size
        SearchCategory.REMINDERS -> reminderResults.size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ── 1. Header ───────────────────────────────────────────────────
            item {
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
                                text = "Search Results",
                                style = TextStyle(
                                    fontFamily = RhiviiTypography.EditorialSerif,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RhiviiColors.DeepCharcoal,
                                ),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (q.isEmpty()) {
                                    "Find conversations, notes, tasks and reminders."
                                } else {
                                    "$activeCount ${if (activeCount == 1) "result" else "results"} for \"$debouncedQuery\""
                                },
                                fontSize = 13.5.sp,
                                color = RhiviiColors.TextSecondary,
                            )
                        }

                        Box(
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(RhiviiColors.SecondaryCream),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSearching) {
                                CircularProgressIndicator(color = RhiviiColors.PrimaryOrange, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.Search, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
            }

            // ── 2. Prominent Search Bar + Filters ───────────────────────────
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RhiviiColors.SurfaceWhite,
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        shadowElevation = 2.dp,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Search, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text("Search chats, notes, tasks...", color = RhiviiColors.TextMuted, fontSize = 14.sp)
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 14.sp),
                                    cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { recordQueryHistory(query) }),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (query.isNotEmpty()) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = RhiviiColors.TextSecondary,
                                    modifier = Modifier.size(18.dp).clickable { query = "" },
                                )
                            }
                        }
                    }

                    val filterActive = dateRange != SearchDateRange.ALL_TIME || sortOrder != SearchSortOrder.RELEVANCE || statusFilter != SearchStatusFilter.ALL
                    Surface(
                        onClick = { showFilterSheet = true },
                        shape = CircleShape,
                        color = if (filterActive) RhiviiColors.SecondaryCream else RhiviiColors.SurfaceWhite,
                        border = BorderStroke(1.dp, if (filterActive) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Tune,
                                contentDescription = "Filters",
                                tint = if (filterActive) RhiviiColors.PrimaryOrange else RhiviiColors.DeepCharcoal,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // ── 3. Category Filter Chips ────────────────────────────────────
            item {
                val counts = mapOf(
                    SearchCategory.ALL to totalCount,
                    SearchCategory.CHAT to chatResults.size,
                    SearchCategory.NOTES to noteResults.size,
                    SearchCategory.TASKS to taskResults.size,
                    SearchCategory.REMINDERS to reminderResults.size,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchCategory.entries.forEach { cat ->
                        val active = selectedCategory == cat
                        val c = counts[cat] ?: 0
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(cat.icon, null, tint = if (active) Color.White else RhiviiColors.PrimaryOrange, modifier = Modifier.size(15.dp))
                                Text(
                                    text = if (q.isNotEmpty()) "${cat.label} ($c)" else cat.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                )
                            }
                        }
                    }
                }
            }

            // ── 4. Initial Empty Query -> Search History ────────────────────
            if (q.isEmpty()) {
                item {
                    if (searchHistory.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.History, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                                        Text("Recent Searches", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
                                    }
                                    TextButton(onClick = {
                                        searchHistory = emptyList()
                                        saveSearchHistory(context, emptyList())
                                    }) {
                                        Text("Clear", color = RhiviiColors.PrimaryOrange, fontSize = 12.sp)
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    searchHistory.forEach { term ->
                                        Surface(
                                            onClick = { query = term },
                                            shape = RoundedCornerShape(50),
                                            color = RhiviiColors.WarmIvory,
                                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                                        ) {
                                            Text(term, fontSize = 12.5.sp, color = RhiviiColors.DeepCharcoal, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        SearchEmptyBox(
                            title = "Search across RHIVII",
                            subtitle = "Type a keyword to find AI chats, notes, tasks, and scheduled reminders.",
                        )
                    }
                }
            } else if (isSearching && activeCount == 0) {
                item {
                    SkeletonLoader(itemCount = 3)
                }
            } else if (activeCount == 0 && !isSearching) {
                item {
                    RhiviiSearchEmptyState(
                        onTryAnotherSearch = { query = "" },
                        onClearSearch = {
                            query = ""
                            selectedCategory = SearchCategory.ALL
                            dateRange = SearchDateRange.ALL_TIME
                            statusFilter = SearchStatusFilter.ALL
                        },
                    )
                }
            } else {
                // ── 5. Grouped Results ──────────────────────────────────────
                val showLimit = if (selectedCategory == SearchCategory.ALL) 3 else 50

                if ((selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.CHAT) && chatResults.isNotEmpty()) {
                    item {
                        SearchSectionHeader(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = "AI Chat",
                            count = chatResults.size,
                            showViewAll = selectedCategory == SearchCategory.ALL && chatResults.size > showLimit,
                            onViewAll = { selectedCategory = SearchCategory.CHAT },
                        )
                    }
                    items(chatResults.take(showLimit), key = { "chat_${it.second.id}" }) { (convTitle, msg) ->
                        val companionName = DefaultCompanions.firstOrNull { it.key == msg.characterKey }?.name ?: msg.characterKey
                        Surface(
                            onClick = {
                                recordQueryHistory(query)
                                onOpenChat(msg.characterKey)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = buildHighlightedText(convTitle ?: companionName, debouncedQuery),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = RhiviiColors.DeepCharcoal,
                                    )
                                    Text(formatSearchTimestamp(msg.timestampMs), fontSize = 11.sp, color = RhiviiColors.TextMuted)
                                }
                                Text(
                                    text = buildHighlightedText(msg.text, debouncedQuery),
                                    fontSize = 13.sp,
                                    color = RhiviiColors.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if ((selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.NOTES) && noteResults.isNotEmpty()) {
                    item {
                        SearchSectionHeader(
                            icon = Icons.Outlined.Description,
                            title = "Notes",
                            count = noteResults.size,
                            showViewAll = selectedCategory == SearchCategory.ALL && noteResults.size > showLimit,
                            onViewAll = { selectedCategory = SearchCategory.NOTES },
                        )
                    }
                    items(noteResults.take(showLimit), key = { "note_${it.id}" }) { note ->
                        val updatedMs = note.scheduledAtIso.toLongOrNull() ?: note.createdAt
                        Surface(
                            onClick = {
                                recordQueryHistory(query)
                                onOpenNote(note.id)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = buildHighlightedText(note.task, debouncedQuery),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = RhiviiColors.DeepCharcoal,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(formatSearchTimestamp(updatedMs), fontSize = 11.sp, color = RhiviiColors.TextMuted)
                                }
                                if (note.transcript.isNotBlank()) {
                                    Text(
                                        text = buildHighlightedText(note.transcript.replace("**", "").replace("__", ""), debouncedQuery),
                                        fontSize = 13.sp,
                                        color = RhiviiColors.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                if ((selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.TASKS) && taskResults.isNotEmpty()) {
                    item {
                        SearchSectionHeader(
                            icon = Icons.Outlined.CheckBox,
                            title = "Tasks",
                            count = taskResults.size,
                            showViewAll = selectedCategory == SearchCategory.ALL && taskResults.size > showLimit,
                            onViewAll = { selectedCategory = SearchCategory.TASKS },
                        )
                    }
                    items(taskResults.take(showLimit), key = { "task_${it.id}" }) { task ->
                        Surface(
                            onClick = {
                                recordQueryHistory(query)
                                onOpenReminderOrTask(task.id)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = task.isCompleted,
                                    onCheckedChange = { onToggleTaskComplete(task) },
                                    colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.PrimaryOrange),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildHighlightedText(task.task, debouncedQuery),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (task.isCompleted) RhiviiColors.TextMuted else RhiviiColors.DeepCharcoal,
                                    )
                                    if (task.transcript.isNotBlank()) {
                                        Text(
                                            text = buildHighlightedText(task.transcript, debouncedQuery),
                                            fontSize = 12.sp,
                                            color = RhiviiColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(formatSearchTimestamp(task.scheduledAt), fontSize = 11.sp, color = RhiviiColors.TextMuted)
                                }
                            }
                        }
                    }
                }

                if ((selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.REMINDERS) && reminderResults.isNotEmpty()) {
                    item {
                        SearchSectionHeader(
                            icon = Icons.AutoMirrored.Outlined.EventNote,
                            title = "Reminders",
                            count = reminderResults.size,
                            showViewAll = selectedCategory == SearchCategory.ALL && reminderResults.size > showLimit,
                            onViewAll = { selectedCategory = SearchCategory.REMINDERS },
                        )
                    }
                    items(reminderResults.take(showLimit), key = { "rem_${it.id}" }) { rem ->
                        Surface(
                            onClick = {
                                recordQueryHistory(query)
                                onOpenReminderOrTask(rem.id)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildHighlightedText(rem.task, debouncedQuery),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = RhiviiColors.DeepCharcoal,
                                    )
                                    Text(formatSearchTimestamp(rem.scheduledAt), fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (rem.isCompleted) Color(0xFFE9F6EE) else RhiviiColors.SecondaryCream,
                                ) {
                                    Text(
                                        text = if (rem.isCompleted) "Completed" else "Active",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (rem.isCompleted) Color(0xFF287D4C) else RhiviiColors.PrimaryOrange,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = RhiviiColors.WarmIvory,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Search Filters", fontFamily = RhiviiTypography.EditorialSerif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        dateRange = SearchDateRange.ALL_TIME
                        sortOrder = SearchSortOrder.RELEVANCE
                        statusFilter = SearchStatusFilter.ALL
                        selectedCategory = SearchCategory.ALL
                    }) { Text("Reset", color = RhiviiColors.PrimaryOrange, fontWeight = FontWeight.SemiBold) }
                }

                Text("Date Range", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchDateRange.entries.forEach { d ->
                        val active = dateRange == d
                        Surface(
                            onClick = { dateRange = d },
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Text(d.label, fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DeepCharcoal, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }

                Text("Sort By", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchSortOrder.entries.forEach { s ->
                        val active = sortOrder == s
                        Surface(
                            onClick = { sortOrder = s },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Text(s.label, fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DeepCharcoal, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                        }
                    }
                }

                Text("Task & Reminder Status", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchStatusFilter.entries.forEach { st ->
                        val active = statusFilter == st
                        Surface(
                            onClick = { statusFilter = st },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Text(st.label, fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DeepCharcoal, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                        }
                    }
                }

                Button(
                    onClick = { showFilterSheet = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                ) { Text("Apply Filters", color = Color.White, fontWeight = FontWeight.SemiBold) }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(
    icon: ImageVector,
    title: String,
    count: Int,
    showViewAll: Boolean,
    onViewAll: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
            Text(
                text = "$title ($count)",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = RhiviiColors.DeepCharcoal,
            )
        }
        if (showViewAll) {
            Text(
                text = "View All",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = RhiviiColors.PrimaryOrange,
                modifier = Modifier.clickable(onClick = onViewAll),
            )
        }
    }
}

@Composable
private fun SearchEmptyBox(
    title: String,
    subtitle: String,
) {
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
                modifier = Modifier.size(54.dp).clip(CircleShape).background(RhiviiColors.SecondaryCream),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Search, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, fontFamily = RhiviiTypography.EditorialSerif, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, fontSize = 13.sp, color = RhiviiColors.TextSecondary)
        }
    }
}
