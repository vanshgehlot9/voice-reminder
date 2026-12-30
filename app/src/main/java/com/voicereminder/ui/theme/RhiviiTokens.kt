package com.voicereminder.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/**
 * RHIVII Official Dashboard Design Tokens.
 */
object RhiviiColors {
    // Universal RHIVII pure white foundation
    val BaseBackground = Color(0xFFFFFFFF)
    val SecondarySurface = Color(0xFFF8F8F8)
    val InputBackground = Color(0xFFFAFAFA)
    val LightOrange = Color(0xFFFCEBDD)
    val SecondaryOrange = Color(0xFFE9B17E)
    val DefaultIcon = Color(0xFF303030)
    val DisabledText = Color(0xFFA0A0A0)
    val Success = Color(0xFF258653)
    val Error = Color(0xFFC84444)
    val Info = Color(0xFF3977A8)

    // Mapped legacy tokens so every screen shares the exact universal palette
    val WarmIvory = Color(0xFFFFFFFF)
    val PrimaryOrange = Color(0xFFC96A2E)
    val DeepCharcoal = Color(0xFF252525)
    val SecondaryCream = Color(0xFFFCEBDD)
    val SurfaceWhite = Color(0xFFFFFFFF)

    val TextPrimary = Color(0xFF252525)
    val TextSecondary = Color(0xFF6B6B6B)
    val TextMuted = Color(0xFFA0A0A0)

    val BorderSubtle = Color(0xFFEAEAEA)
    val HeroSurfaceGlow = Color(0xFF3A302A)
    val HeroSubtitle = Color(0xFFD9D5D2)

    // Subtle category icon tints (no cream/beige backgrounds)
    val TintChat = Color(0xFFFCEBDD)
    val TintCharacters = Color(0xFFF8F8F8)
    val TintCharactersIcon = Color(0xFF303030)
    val TintReminders = Color(0xFFFCEBDD)
    val TintRemindersIcon = Color(0xFFC96A2E)
    val TintTasks = Color(0xFFF8F8F8)
    val TintTasksIcon = Color(0xFF258653)
    val TintNotes = Color(0xFFF8F8F8)
    val TintNotesIcon = Color(0xFFC96A2E)

    // Universal Dashboard tokens (pure white identity)
    val DashboardBg = Color(0xFFFFFFFF)
    val DashboardSurface = Color(0xFFFFFFFF)
    val DashboardPrimary = Color(0xFFC96A2E)
    val DashboardSecondary = Color(0xFFE9B17E)
    val DashboardTextPrimary = Color(0xFF252525)
    val DashboardTextSecondary = Color(0xFF6B6B6B)
    val DashboardBorder = Color(0xFFEAEAEA)
}

object RhiviiTypography {
    // Unified clean sans-serif typography across every module
    val EditorialSerif = FontFamily.SansSerif
    val UiSans = FontFamily.SansSerif
}

enum class CompanionCategory(val label: String) {
    ALL("All"),
    FRIEND("Friend"),
    STUDY("Study"),
    FITNESS("Fitness"),
    WELLNESS("Wellness"),
}

enum class CompanionCharacterId {
    ARIA,
    KABIR,
    MEERA,
    PROF_RAO,
    ZOYA,
    CAPTAIN_VIKRAM,
    CHEF_ANJALI,
    DEV,
    CUSTOM,
}

data class CompanionCharacter(
    val id: CompanionCharacterId,
    val name: String,
    val tagline: String,
    val bio: String,
    val category: CompanionCategory,
    val sampleLastMessage: String,
    val sampleTimestamp: String,
    val cardBackdrop: Color,
    val key: String = id.name,
)

val DefaultCompanions = listOf(
    CompanionCharacter(
        id = CompanionCharacterId.ARIA,
        name = "Aria",
        tagline = "Your easygoing\nbest friend",
        bio = "Warm, witty, and always up for a quick brainstorm, pep talk, or daily catch-up.",
        category = CompanionCategory.FRIEND,
        sampleLastMessage = "Of course it did! You prepped for days. ...",
        sampleTimestamp = "8:24 AM",
        cardBackdrop = Color(0xFFFDE8D9),
    ),
    CompanionCharacter(
        id = CompanionCharacterId.KABIR,
        name = "Kabir",
        tagline = "Study & fitness\naccountability",
        bio = "Keeps your study sprints, workouts, and daily habits locked in with steady energy.",
        category = CompanionCategory.FITNESS,
        sampleLastMessage = "Ready for a focused 25-minute sprint?",
        sampleTimestamp = "Yesterday",
        cardBackdrop = Color(0xFFF4E9DE),
    ),
    CompanionCharacter(
        id = CompanionCharacterId.MEERA,
        name = "Meera",
        tagline = "A calm listener\nfor slow evenings",
        bio = "Gentle reflections, evening wind-downs, and mindful breathing when the day gets loud.",
        category = CompanionCategory.WELLNESS,
        sampleLastMessage = "Take a breath \u2014 how did today feel?",
        sampleTimestamp = "Mon",
        cardBackdrop = Color(0xFFF9E6E2),
    ),
    CompanionCharacter(
        id = CompanionCharacterId.PROF_RAO,
        name = "Prof. Rao",
        tagline = "Deep study &\nconcept mentor",
        bio = "Breaks down tough topics into clear steps, study notes, and sharp exam prep.",
        category = CompanionCategory.STUDY,
        sampleLastMessage = "Let's simplify that concept step by step.",
        sampleTimestamp = "Sun",
        cardBackdrop = Color(0xFFEFECE8),
    ),
    CompanionCharacter(
        id = CompanionCharacterId.ZOYA,
        name = "Zoya",
        tagline = "Creative muse &\ntravel companion",
        bio = "Sparks fresh ideas for writing, weekend plans, and spontaneous adventures.",
        category = CompanionCategory.FRIEND,
        sampleLastMessage = "Got a fresh idea for your weekend plan!",
        sampleTimestamp = "Sat",
        cardBackdrop = Color(0xFFFBE9DD),
    ),
    CompanionCharacter(
        id = CompanionCharacterId.CAPTAIN_VIKRAM,
        name = "Captain Vikram",
        tagline = "Discipline, focus\n& peak routine",
        bio = "Structured morning briefings, fitness discipline, and calm leadership under pressure.",
        category = CompanionCategory.FITNESS,
        sampleLastMessage = "0600 check-in: what's our top mission?",
        sampleTimestamp = "Fri",
        cardBackdrop = Color(0xFFEDEBE6),
    ),
    CompanionCharacter(
        id = CompanionCharacterId.CHEF_ANJALI,
        name = "Chef Anjali",
        tagline = "Nourishing meals\n& mindful kitchen",
        bio = "Quick comforting recipes, meal prep lists, and warm culinary inspiration.",
        category = CompanionCategory.WELLNESS,
        sampleLastMessage = "Want a 15-minute warm dinner idea?",
        sampleTimestamp = "Thu",
        cardBackdrop = Color(0xFFFCEDE1),
    ),
    CompanionCharacter(
        id = CompanionCharacterId.DEV,
        name = "Dev",
        tagline = "Code, systems &\nbuilder buddy",
        bio = "Debugs tricky architecture, sharpens technical notes, and helps you ship faster.",
        category = CompanionCategory.STUDY,
        sampleLastMessage = "Let's trace that edge case together.",
        sampleTimestamp = "Wed",
        cardBackdrop = Color(0xFFEBEAF2),
    ),
)
