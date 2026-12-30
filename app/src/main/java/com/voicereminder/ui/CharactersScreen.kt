package com.voicereminder.ui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.components.ErrorStateView
import com.voicereminder.ui.components.LoadingStateView
import com.voicereminder.ui.components.RhiviiCharacterSymbolIcon
import com.voicereminder.ui.theme.CompanionCategory
import com.voicereminder.ui.theme.CompanionCharacter
import com.voicereminder.ui.theme.CompanionCharacterId
import com.voicereminder.ui.theme.DefaultCompanions
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import org.json.JSONArray
import org.json.JSONObject

private enum class CompanionExploreCategory(val label: String, val icon: ImageVector) {
    ALL("All", Icons.Outlined.GridView),
    FRIENDLY("Friendly", Icons.Outlined.SentimentSatisfied),
    PRODUCTIVITY("Productivity", Icons.Outlined.WorkOutline),
    LEARNING("Learning", Icons.Outlined.School),
    WELLNESS("Wellness", Icons.Outlined.SelfImprovement),
    CREATIVE("Creative", Icons.Outlined.Palette),
}

private data class CompanionMetadata(
    val primaryCategory: CompanionExploreCategory,
    val categories: Set<CompanionExploreCategory>,
    val voiceStyle: String,
    val conversationPurpose: String,
    val availabilityStatus: String,
)

private fun companionMetadata(character: CompanionCharacter): CompanionMetadata {
    return when (character.id) {
        CompanionCharacterId.ARIA -> CompanionMetadata(
            primaryCategory = CompanionExploreCategory.FRIENDLY,
            categories = setOf(CompanionExploreCategory.ALL, CompanionExploreCategory.FRIENDLY),
            voiceStyle = "Warm & Natural",
            conversationPurpose = "Everyday chat, brainstorming & encouragement",
            availabilityStatus = "Available",
        )
        CompanionCharacterId.KABIR -> CompanionMetadata(
            primaryCategory = CompanionExploreCategory.PRODUCTIVITY,
            categories = setOf(
                CompanionExploreCategory.ALL,
                CompanionExploreCategory.PRODUCTIVITY,
                CompanionExploreCategory.LEARNING,
            ),
            voiceStyle = "Calm & Clear",
            conversationPurpose = "Study sprints, workout habits & accountability",
            availabilityStatus = "Available",
        )
        CompanionCharacterId.MEERA -> CompanionMetadata(
            primaryCategory = CompanionExploreCategory.WELLNESS,
            categories = setOf(CompanionExploreCategory.ALL, CompanionExploreCategory.WELLNESS),
            voiceStyle = "Soft & Grounded",
            conversationPurpose = "Evening reflection, calm listening & mindfulness",
            availabilityStatus = "Available",
        )
        CompanionCharacterId.PROF_RAO -> CompanionMetadata(
            primaryCategory = CompanionExploreCategory.LEARNING,
            categories = setOf(CompanionExploreCategory.ALL, CompanionExploreCategory.LEARNING),
            voiceStyle = "Measured & Clear",
            conversationPurpose = "Concept breakdowns, study notes & exam prep",
            availabilityStatus = "Available",
        )
        CompanionCharacterId.ZOYA -> CompanionMetadata(
            primaryCategory = CompanionExploreCategory.CREATIVE,
            categories = setOf(
                CompanionExploreCategory.ALL,
                CompanionExploreCategory.CREATIVE,
                CompanionExploreCategory.FRIENDLY,
            ),
            voiceStyle = "Energetic & Expressive",
            conversationPurpose = "Creative writing, travel ideas & fresh perspectives",
            availabilityStatus = "Available",
        )
        CompanionCharacterId.CAPTAIN_VIKRAM -> CompanionMetadata(
            primaryCategory = CompanionExploreCategory.PRODUCTIVITY,
            categories = setOf(
                CompanionExploreCategory.ALL,
                CompanionExploreCategory.PRODUCTIVITY,
                CompanionExploreCategory.WELLNESS,
            ),
            voiceStyle = "Deep & Focused",
            conversationPurpose = "Morning briefings, routine discipline & goal tracking",
            availabilityStatus = "Available",
        )
        CompanionCharacterId.CHEF_ANJALI -> CompanionMetadata(
            primaryCategory = CompanionExploreCategory.WELLNESS,
            categories = setOf(
                CompanionExploreCategory.ALL,
                CompanionExploreCategory.WELLNESS,
                CompanionExploreCategory.CREATIVE,
            ),
            voiceStyle = "Warm & Nurturing",
            conversationPurpose = "Nourishing meal ideas, recipes & kitchen planning",
            availabilityStatus = "Available",
        )
        CompanionCharacterId.DEV -> CompanionMetadata(
            primaryCategory = CompanionExploreCategory.PRODUCTIVITY,
            categories = setOf(
                CompanionExploreCategory.ALL,
                CompanionExploreCategory.PRODUCTIVITY,
                CompanionExploreCategory.LEARNING,
            ),
            voiceStyle = "Crisp & Analytical",
            conversationPurpose = "Technical problem-solving, code & structured notes",
            availabilityStatus = "Available",
        )
        CompanionCharacterId.CUSTOM -> {
            val mappedCategory = when (character.category) {
                CompanionCategory.ALL,
                CompanionCategory.FRIEND -> CompanionExploreCategory.FRIENDLY
                CompanionCategory.STUDY -> CompanionExploreCategory.LEARNING
                CompanionCategory.FITNESS -> CompanionExploreCategory.PRODUCTIVITY
                CompanionCategory.WELLNESS -> CompanionExploreCategory.WELLNESS
            }
            CompanionMetadata(
                primaryCategory = mappedCategory,
                categories = setOf(CompanionExploreCategory.ALL, mappedCategory, CompanionExploreCategory.CREATIVE),
                voiceStyle = "Custom Voice",
                conversationPurpose = character.tagline.replace("\n", " "),
                availabilityStatus = "Available",
            )
        }
    }
}

private fun loadCustomCharacters(context: Context): List<CompanionCharacter> {
    val prefs = context.getSharedPreferences("rhivii_custom_chars", Context.MODE_PRIVATE)
    val raw = prefs.getString("list", null) ?: return emptyList()
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val name = obj.optString("name").trim()
            if (name.isEmpty()) return@mapNotNull null
            val catName = obj.optString("category", CompanionCategory.FRIEND.name)
            val category = CompanionCategory.entries.firstOrNull { it.name == catName } ?: CompanionCategory.FRIEND
            CompanionCharacter(
                id = CompanionCharacterId.CUSTOM,
                name = name,
                tagline = obj.optString("tagline", "Custom AI companion"),
                bio = obj.optString("bio", "Personalised AI companion tailored to your goals."),
                category = category,
                sampleLastMessage = "Hi! I'm $name. Ready whenever you are.",
                sampleTimestamp = "New",
                cardBackdrop = Color(0xFFF6EBE0),
                key = obj.optString("key", "CUSTOM_${idx}_${name.lowercase()}"),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveCustomCharacters(context: Context, list: List<CompanionCharacter>) {
    val arr = JSONArray()
    list.forEach { c ->
        arr.put(
            JSONObject().apply {
                put("key", c.key)
                put("name", c.name)
                put("tagline", c.tagline)
                put("bio", c.bio)
                put("category", c.category.name)
            },
        )
    }
    context.getSharedPreferences("rhivii_custom_chars", Context.MODE_PRIVATE)
        .edit()
        .putString("list", arr.toString())
        .apply()
}

@Composable
fun CharactersScreen(
    favoriteIds: Set<CompanionCharacterId>,
    activeCompanionKey: String = DefaultCompanions.first().key,
    hasUnreadNotifications: Boolean = false,
    onToggleFavorite: (CompanionCharacterId) -> Unit,
    onStartChat: (CompanionCharacter) -> Unit,
    onOpenCharacterDetails: (CompanionCharacter) -> Unit = onStartChat,
    onNotificationClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onBack: () -> Unit = {},
    recentCompanionKeys: List<String> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
) {
    val context = LocalContext.current
    val discoverPrefs = remember { context.getSharedPreferences("rhivii_discover_prefs", Context.MODE_PRIVATE) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(CompanionExploreCategory.ALL) }
    var isGridView by rememberSaveable { mutableStateOf(discoverPrefs.getBoolean("use_grid_view", false)) }
    var customCharacters by remember { mutableStateOf(loadCustomCharacters(context)) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val useTwoColumns = screenWidthDp >= 340

    val allCompanions = remember(customCharacters) {
        DefaultCompanions + customCharacters
    }

    val featuredCompanion = remember(allCompanions, activeCompanionKey) {
        allCompanions.firstOrNull { it.key == activeCompanionKey } ?: allCompanions.first()
    }

    val recentCompanions = remember(allCompanions, recentCompanionKeys) {
        recentCompanionKeys.distinct().mapNotNull { key ->
            allCompanions.firstOrNull { it.key == key }
        }
    }

    val favoriteCompanions = remember(allCompanions, favoriteIds) {
        if (favoriteIds.isEmpty()) emptyList()
        else allCompanions.filter { favoriteIds.contains(it.id) }
    }

    val filteredCompanions = remember(allCompanions, searchQuery, selectedCategory) {
        val q = searchQuery.trim()
        allCompanions.filter { companion ->
            val meta = companionMetadata(companion)
            val matchesCat = selectedCategory == CompanionExploreCategory.ALL ||
                meta.categories.contains(selectedCategory)
            val matchesQuery = q.isEmpty() ||
                companion.name.contains(q, ignoreCase = true) ||
                companion.bio.contains(q, ignoreCase = true) ||
                meta.conversationPurpose.contains(q, ignoreCase = true) ||
                meta.primaryCategory.label.contains(q, ignoreCase = true) ||
                meta.voiceStyle.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.DashboardBg)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(10.dp))

        // ── 1. Header ───────────────────────────────────────────────────────────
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
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RhiviiColors.DashboardTextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Your Companions",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        color = RhiviiColors.DashboardTextPrimary,
                    )
                }
            }

            Surface(
                onClick = { searchExpanded = !searchExpanded },
                shape = CircleShape,
                color = if (searchExpanded) RhiviiColors.DashboardPrimary.copy(alpha = 0.12f)
                else RhiviiColors.DashboardSurface,
                border = BorderStroke(
                    1.dp,
                    if (searchExpanded) RhiviiColors.DashboardPrimary.copy(alpha = 0.45f)
                    else RhiviiColors.DashboardBorder,
                ),
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search companions",
                        tint = if (searchExpanded) RhiviiColors.DashboardPrimary
                        else RhiviiColors.DashboardTextPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        AnimatedVisibility(visible = searchExpanded || searchQuery.isNotEmpty()) {
            Column {
                Spacer(Modifier.height(14.dp))
                CompanionSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onClear = { searchQuery = "" },
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        when {
            isLoading -> {
                LoadingStateView(
                    message = "Loading your companions...",
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            }

            !errorMessage.isNullOrBlank() -> {
                ErrorStateView(
                    title = "Couldn't load companions",
                    description = errorMessage,
                    primaryActionLabel = "Retry",
                    onPrimaryAction = onRetry,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            }

            else -> {
                // ── 2. Featured Companion ──────────────────────────────────────
                FeaturedCompanionCard(
                    companion = featuredCompanion,
                    metadata = companionMetadata(featuredCompanion),
                    onStartChat = { onStartChat(featuredCompanion) },
                    onViewDetails = { onOpenCharacterDetails(featuredCompanion) },
                )

                // ── 4. Personalised Companions (only shown when real data exists) ─
                if (recentCompanions.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    PersonalisedCompanionRowSection(
                        title = "Recently Used",
                        companions = recentCompanions,
                        favoriteIds = favoriteIds,
                        onToggleFavorite = onToggleFavorite,
                        onOpenDetails = onOpenCharacterDetails,
                        onStartChat = onStartChat,
                    )
                }

                if (favoriteCompanions.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    PersonalisedCompanionRowSection(
                        title = "Favourites",
                        companions = favoriteCompanions,
                        favoriteIds = favoriteIds,
                        onToggleFavorite = onToggleFavorite,
                        onOpenDetails = onOpenCharacterDetails,
                        onStartChat = onStartChat,
                    )
                }

                if (customCharacters.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    PersonalisedCompanionRowSection(
                        title = "Customised by You",
                        companions = customCharacters,
                        favoriteIds = favoriteIds,
                        onToggleFavorite = onToggleFavorite,
                        onOpenDetails = onOpenCharacterDetails,
                        onStartChat = onStartChat,
                    )
                }

                Spacer(Modifier.height(22.dp))

                // ── 3. Explore Companions ───────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Explore Companions",
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = RhiviiColors.DashboardTextPrimary,
                        )
                        Text(
                            text = "${filteredCompanions.size} available",
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = RhiviiColors.DashboardTextSecondary,
                        )
                    }

                    // Persistent List / Grid View Switcher
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFEAEAEA)),
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val listSelected = !isGridView
                            Surface(
                                onClick = {
                                    isGridView = false
                                    discoverPrefs.edit().putBoolean("use_grid_view", false).apply()
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (listSelected) Color(0xFFC96A2E) else Color.Transparent,
                                modifier = Modifier
                                    .size(38.dp)
                                    .semantics { contentDescription = "List View" },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ViewList,
                                        contentDescription = "List View",
                                        tint = if (listSelected) Color.White else Color(0xFF303030),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    isGridView = true
                                    discoverPrefs.edit().putBoolean("use_grid_view", true).apply()
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isGridView) Color(0xFFC96A2E) else Color.Transparent,
                                modifier = Modifier
                                    .size(38.dp)
                                    .semantics { contentDescription = "Grid View" },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.GridView,
                                        contentDescription = "Grid View",
                                        tint = if (isGridView) Color.White else Color(0xFF303030),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompanionExploreCategory.entries.forEach { category ->
                        val selected = selectedCategory == category
                        Surface(
                            onClick = { selectedCategory = category },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBorder,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else RhiviiColors.DashboardTextSecondary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = category.label,
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) Color.White else RhiviiColors.DashboardTextPrimary,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (filteredCompanions.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.Search,
                        title = "No companions match",
                        description = "Try another keyword or clear your category filter to see all companions.",
                        primaryActionLabel = "Reset Filters",
                        onPrimaryAction = {
                            searchQuery = ""
                            selectedCategory = CompanionExploreCategory.ALL
                        },
                        compact = true,
                    )
                } else {
                    AnimatedContent(
                        targetState = isGridView,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "companion_layout_switch",
                    ) { gridMode ->
                        if (gridMode && useTwoColumns) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                filteredCompanions.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        rowItems.forEach { companion ->
                                            ExploreCompanionGridCard(
                                                companion = companion,
                                                metadata = companionMetadata(companion),
                                                isFavorite = favoriteIds.contains(companion.id),
                                                onToggleFavorite = { onToggleFavorite(companion.id) },
                                                onViewDetails = { onOpenCharacterDetails(companion) },
                                                onStartChat = { onStartChat(companion) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else if (gridMode) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                filteredCompanions.forEach { companion ->
                                    ExploreCompanionGridCard(
                                        companion = companion,
                                        metadata = companionMetadata(companion),
                                        isFavorite = favoriteIds.contains(companion.id),
                                        onToggleFavorite = { onToggleFavorite(companion.id) },
                                        onViewDetails = { onOpenCharacterDetails(companion) },
                                        onStartChat = { onStartChat(companion) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                filteredCompanions.forEach { companion ->
                                    ExploreCompanionCard(
                                        companion = companion,
                                        metadata = companionMetadata(companion),
                                        isFavorite = favoriteIds.contains(companion.id),
                                        onToggleFavorite = { onToggleFavorite(companion.id) },
                                        onViewDetails = { onOpenCharacterDetails(companion) },
                                        onStartChat = { onStartChat(companion) },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ── Create Custom Companion CTA ─────────────────────────────────
                Surface(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(RhiviiColors.DashboardPrimary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = RhiviiColors.DashboardPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Create a Custom Companion",
                                fontFamily = RhiviiTypography.UiSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = RhiviiColors.DashboardTextPrimary,
                            )
                            Text(
                                text = "Personalise a companion for your own routine or study focus.",
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.sp,
                                color = RhiviiColors.DashboardTextSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = RhiviiColors.DashboardTextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }

    if (showCreateDialog) {
        CreateCustomCompanionDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { newCompanion ->
                val updated = customCharacters + newCompanion
                customCharacters = updated
                saveCustomCharacters(context, updated)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun CompanionSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = RhiviiColors.DashboardSurface,
        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = RhiviiColors.DashboardTextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search by name, category, or purpose...",
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 13.sp,
                        color = RhiviiColors.DashboardTextSecondary,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 14.sp,
                        color = RhiviiColors.DashboardTextPrimary,
                    ),
                    cursorBrush = SolidColor(RhiviiColors.DashboardPrimary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear search",
                    tint = RhiviiColors.DashboardTextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onClear),
                )
            }
        }
    }
}

@Composable
private fun FeaturedCompanionCard(
    companion: CompanionCharacter,
    metadata: CompanionMetadata,
    onStartChat: () -> Unit,
    onViewDetails: () -> Unit,
) {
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
                RhiviiCharacterSymbolIcon(
                    characterId = companion.id,
                    backdropColor = companion.cardBackdrop,
                    modifier = Modifier.size(64.dp),
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = companion.name,
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = RhiviiColors.DashboardTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF2D8A57).copy(alpha = 0.12f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2D8A57)),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = metadata.availabilityStatus,
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF236E45),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = companion.bio,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = RhiviiColors.DashboardTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = RhiviiColors.DashboardBorder, thickness = 1.dp)
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetaPill(
                    icon = Icons.Outlined.AutoAwesome,
                    label = metadata.primaryCategory.label,
                    modifier = Modifier.weight(1f),
                )
                MetaPill(
                    icon = Icons.Outlined.RecordVoiceOver,
                    label = metadata.voiceStyle,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onStartChat,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RhiviiColors.DashboardPrimary,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.weight(1.25f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Start Chat",
                        fontFamily = RhiviiTypography.UiSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }

                OutlinedButton(
                    onClick = onViewDetails,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "View Details",
                        fontFamily = RhiviiTypography.UiSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = RhiviiColors.DashboardTextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = RhiviiColors.DashboardBg,
        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = RhiviiColors.DashboardPrimary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = RhiviiColors.DashboardTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PersonalisedCompanionRowSection(
    title: String,
    companions: List<CompanionCharacter>,
    favoriteIds: Set<CompanionCharacterId>,
    onToggleFavorite: (CompanionCharacterId) -> Unit,
    onOpenDetails: (CompanionCharacter) -> Unit,
    onStartChat: (CompanionCharacter) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontFamily = RhiviiTypography.EditorialSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            color = RhiviiColors.DashboardTextPrimary,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            companions.forEach { companion ->
                val isFav = favoriteIds.contains(companion.id)
                val meta = companionMetadata(companion)
                Surface(
                    onClick = { onOpenDetails(companion) },
                    shape = RoundedCornerShape(16.dp),
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier.width(196.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            RhiviiCharacterSymbolIcon(
                                characterId = companion.id,
                                backdropColor = companion.cardBackdrop,
                                modifier = Modifier.size(44.dp),
                            )
                            IconButton(
                                onClick = { onToggleFavorite(companion.id) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (isFav) "Remove from favourites" else "Add to favourites",
                                    tint = if (isFav) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardTextSecondary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = companion.name,
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = RhiviiColors.DashboardTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = meta.primaryCategory.label,
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = RhiviiColors.DashboardPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = meta.conversationPurpose,
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = RhiviiColors.DashboardTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Start Chat →",
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RhiviiColors.DashboardPrimary,
                            modifier = Modifier.clickable(onClick = { onStartChat(companion) }),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreCompanionGridCard(
    companion: CompanionCharacter,
    metadata: CompanionMetadata,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onViewDetails: () -> Unit,
    onStartChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onViewDetails,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFEAEAEA)),
        modifier = modifier.height(236.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    RhiviiCharacterSymbolIcon(
                        characterId = companion.id,
                        backdropColor = companion.cardBackdrop,
                        modifier = Modifier.size(44.dp),
                    )
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favourites" else "Add to favourites",
                            tint = if (isFavorite) Color(0xFFC96A2E) else Color(0xFF6B6B6B),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = companion.name,
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Color(0xFF252525),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF258653)),
                    )
                    Text(
                        text = metadata.availabilityStatus,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF258653),
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "${metadata.primaryCategory.label} · ${metadata.voiceStyle}",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFC96A2E),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = metadata.conversationPurpose,
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = Color(0xFF6B6B6B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                onClick = onStartChat,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC96A2E)),
                contentPadding = PaddingValues(vertical = 0.dp, horizontal = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Start Chat",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ExploreCompanionCard(
    companion: CompanionCharacter,
    metadata: CompanionMetadata,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onViewDetails: () -> Unit,
    onStartChat: () -> Unit,
) {
    Surface(
        onClick = onViewDetails,
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.DashboardSurface,
        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "${companion.name}, ${metadata.primaryCategory.label}. ${companion.bio}"
            },
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                RhiviiCharacterSymbolIcon(
                    characterId = companion.id,
                    backdropColor = companion.cardBackdrop,
                    modifier = Modifier.size(52.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = companion.name,
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                color = RhiviiColors.DashboardTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${metadata.primaryCategory.label} · ${metadata.voiceStyle}",
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = RhiviiColors.DashboardPrimary,
                            )
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove ${companion.name} from favourites" else "Add ${companion.name} to favourites",
                                tint = if (isFavorite) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardTextSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = companion.bio,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = RhiviiColors.DashboardTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Purpose: ${metadata.conversationPurpose}",
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.sp,
                        color = RhiviiColors.DashboardTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = RhiviiColors.DashboardBorder, thickness = 1.dp)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onViewDetails,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "View Details",
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = RhiviiColors.DashboardTextSecondary,
                    )
                }

                Surface(
                    onClick = onStartChat,
                    shape = RoundedCornerShape(12.dp),
                    color = RhiviiColors.DashboardPrimary.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, RhiviiColors.DashboardPrimary.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = RhiviiColors.DashboardPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Start Chat",
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RhiviiColors.DashboardPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateCustomCompanionDialog(
    onDismiss: () -> Unit,
    onCreate: (CompanionCharacter) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CompanionCategory.FRIEND) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = {
            Text(
                text = "Create Companion",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.SemiBold,
                color = RhiviiColors.DashboardTextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RhiviiColors.DashboardPrimary,
                        unfocusedBorderColor = RhiviiColors.DashboardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = { Text("Conversation purpose") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RhiviiColors.DashboardPrimary,
                        unfocusedBorderColor = RhiviiColors.DashboardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Short personality description") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RhiviiColors.DashboardPrimary,
                        unfocusedBorderColor = RhiviiColors.DashboardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CompanionCategory.entries.forEach { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) {
                            Text(
                                text = cat.label,
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.sp,
                                color = if (active) Color.White else RhiviiColors.DashboardTextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val trimmed = name.trim()
                    onCreate(
                        CompanionCharacter(
                            id = CompanionCharacterId.CUSTOM,
                            name = trimmed,
                            tagline = purpose.trim().ifEmpty { "Personalised companion" },
                            bio = bio.trim().ifEmpty { "Custom AI companion tailored for your daily goals." },
                            category = selectedCategory,
                            sampleLastMessage = "Hi! I'm $trimmed.",
                            sampleTimestamp = "New",
                            cardBackdrop = Color(0xFFF6EBE0),
                            key = "CUSTOM_${System.currentTimeMillis()}",
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) {
                Text("Create", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RhiviiColors.DashboardTextSecondary)
            }
        },
    )
}
