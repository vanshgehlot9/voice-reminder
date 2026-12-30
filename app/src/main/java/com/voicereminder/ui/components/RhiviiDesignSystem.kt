package com.voicereminder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.ui.theme.RhiviiTypography

/**
 * 4dp-increment spacing tokens for consistent layout rhythm across RHIVII.
 */
object RhiviiSpace {
    val Tight = 4.dp
    val Compact = 8.dp
    val Small = 12.dp
    val Standard = 16.dp
    val Section = 20.dp
    val Major = 24.dp
    val Screen = 32.dp
}

/**
 * Shared component dimension tokens for consistent touch targets, cards, and inputs.
 */
object RhiviiDimens {
    val MinTouchTarget = 48.dp
    val HeaderButtonSize = 44.dp
    val PrimaryButtonHeight = 48.dp
    val CardRadius = 16.dp
    val InputRadius = 12.dp
    val SheetTopRadius = 24.dp
    val StandardIconSize = 24.dp
    val HorizontalPadding = 20.dp
}

/**
 * Universal RHIVII screen header with consistent back button dimensions,
 * title baseline, overflow protection, and optional trailing actions.
 */
@Composable
fun RhiviiScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailingActions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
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
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFEAEAEA)),
                modifier = Modifier.size(RhiviiDimens.HeaderButtonSize),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF303030),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(RhiviiSpace.Small))
            Text(
                text = title,
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                color = Color(0xFF252525),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(RhiviiSpace.Compact),
            verticalAlignment = Alignment.CenterVertically,
            content = trailingActions,
        )
    }
}
