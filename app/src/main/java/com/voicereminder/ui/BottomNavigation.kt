package com.voicereminder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.ui.theme.RhiviiColors

@Composable
fun AppBottomNavigation(
    currentRoute: String?,
    onNavigateToHome: () -> Unit,
    onNavigateToTrack: () -> Unit,
    onNavigateToWellbeing: () -> Unit,
    onNavigateToCompanions: () -> Unit,
    onNavigateToProfile: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = Color(0xFFEAEAEA), thickness = 0.75.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp, start = 8.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isDiscover = currentRoute == "characters" || currentRoute?.startsWith("character_details") == true
            val isWellbeing = currentRoute in listOf("wellbeing", "devotion", "emotional_support") || currentRoute?.startsWith("health") == true
            val isTrack = currentRoute == "track"
            val isProfile = currentRoute in listOf(
                "settings",
                "edit_profile",
                "voice_settings",
                "ai_behaviour",
                "notification_settings",
                "memory",
                "privacy_security",
                "app_settings",
            )
            val isHome = !isDiscover && !isWellbeing && !isTrack && !isProfile && currentRoute != "history"

            BottomNavItem(
                icon = if (isHome) Icons.Filled.Home else Icons.Outlined.Home,
                label = "Home",
                isSelected = isHome,
                onClick = onNavigateToHome,
            )
            BottomNavItem(
                icon = if (isTrack) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                label = "Track",
                isSelected = isTrack,
                onClick = onNavigateToTrack,
            )
            BottomNavItem(
                icon = if (isWellbeing) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                label = "Wellbeing",
                isSelected = isWellbeing,
                onClick = onNavigateToWellbeing,
            )
            BottomNavItem(
                icon = if (isDiscover) Icons.Filled.Group else Icons.Outlined.Group,
                label = "Discover",
                isSelected = isDiscover,
                onClick = onNavigateToCompanions,
            )
            BottomNavItem(
                icon = if (isProfile) Icons.Filled.Person else Icons.Outlined.Person,
                label = "Profile",
                isSelected = isProfile,
                onClick = onNavigateToProfile,
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val activeColor = Color(0xFFC96A2E)
    val inactiveIconColor = Color(0xFF303030)
    val inactiveLabelColor = Color(0xFF6B6B6B)

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) activeColor else inactiveIconColor,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = if (isSelected) activeColor else inactiveLabelColor,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}
