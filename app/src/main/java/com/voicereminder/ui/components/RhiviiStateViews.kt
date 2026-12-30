package com.voicereminder.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    compact: Boolean = false,
    accessibilityDescription: String = "$title. $description",
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = accessibilityDescription },
        shape = RoundedCornerShape(20.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = if (compact) 20.dp else 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 48.dp else 60.dp)
                    .clip(CircleShape)
                    .background(RhiviiColors.SecondaryCream),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = RhiviiColors.PrimaryOrange,
                    modifier = Modifier.size(if (compact) 24.dp else 28.dp),
                )
            }

            Spacer(Modifier.height(if (compact) 10.dp else 14.dp))

            Text(
                text = title,
                fontFamily = RhiviiTypography.EditorialSerif,
                fontSize = if (compact) 16.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                color = RhiviiColors.DeepCharcoal,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = description,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = RhiviiColors.TextSecondary,
                textAlign = TextAlign.Center,
            )

            if (primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(Modifier.height(if (compact) 12.dp else 16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onPrimaryAction,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp),
                    ) {
                        Text(primaryActionLabel, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    if (secondaryActionLabel != null && onSecondaryAction != null) {
                        OutlinedButton(
                            onClick = onSecondaryAction,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                        ) {
                            Text(secondaryActionLabel, color = RhiviiColors.DeepCharcoal, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            } else if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onSecondaryAction) {
                    Text(secondaryActionLabel, color = RhiviiColors.PrimaryOrange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ErrorStateView(
    icon: ImageVector = Icons.Outlined.WarningAmber,
    title: String,
    description: String,
    primaryActionLabel: String = "Retry",
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    isRetrying: Boolean = false,
    compact: Boolean = false,
    accessibilityDescription: String = "$title. $description",
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = accessibilityDescription },
        shape = RoundedCornerShape(20.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, Color(0xFFE05246).copy(alpha = 0.28f)),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = if (compact) 18.dp else 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 46.dp else 56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFEDE8)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFFD93025),
                    modifier = Modifier.size(if (compact) 23.dp else 27.dp),
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = title,
                fontFamily = RhiviiTypography.EditorialSerif,
                fontSize = if (compact) 16.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                color = RhiviiColors.DeepCharcoal,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(5.dp))

            Text(
                text = description,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = RhiviiColors.TextSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { if (!isRetrying) onPrimaryAction() },
                    enabled = !isRetrying,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp),
                ) {
                    if (isRetrying) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(primaryActionLabel, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Text(secondaryActionLabel, color = RhiviiColors.DeepCharcoal, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineStateView(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onTryOfflineMode: (() -> Unit)? = null,
    isRetrying: Boolean = false,
    compact: Boolean = false,
) {
    ErrorStateView(
        icon = Icons.Outlined.WifiOff,
        title = "You're Offline",
        description = "Please check your internet connection and try again.",
        primaryActionLabel = "Retry",
        onPrimaryAction = onRetry,
        secondaryActionLabel = if (onTryOfflineMode != null) "Try Offline Mode" else null,
        onSecondaryAction = onTryOfflineMode,
        isRetrying = isRetrying,
        compact = compact,
        modifier = modifier,
    )
}

@Composable
fun PermissionRequiredView(
    icon: ImageVector = Icons.Outlined.Lock,
    title: String,
    description: String,
    primaryLabel: String = "Grant Permission",
    onGrantPermission: () -> Unit,
    secondaryLabel: String = "Not Now",
    onDismiss: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    EmptyStateView(
        icon = icon,
        title = title,
        description = description,
        primaryActionLabel = primaryLabel,
        onPrimaryAction = onGrantPermission,
        secondaryActionLabel = secondaryLabel,
        onSecondaryAction = onDismiss,
        compact = compact,
        modifier = modifier,
    )
}

@Composable
fun LoadingStateView(
    message: String = "Loading...",
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = if (compact) 18.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(
                color = RhiviiColors.PrimaryOrange,
                modifier = Modifier.size(if (compact) 24.dp else 30.dp),
                strokeWidth = 2.5.dp,
            )
            Text(
                text = message,
                fontSize = 13.5.sp,
                color = RhiviiColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun SkeletonLoader(
    itemCount: Int = 3,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(itemCount) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.SurfaceWhite,
                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(if (compact) 12.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(RhiviiColors.SecondaryCream.copy(alpha = alpha)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(13.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(RhiviiColors.SecondaryCream.copy(alpha = alpha)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(RhiviiColors.BorderSubtle.copy(alpha = alpha)),
                        )
                    }
                }
            }
        }
    }
}

// ── Domain-Specific Presets ─────────────────────────────────────────────────

@Composable
fun RhiviiSearchEmptyState(
    onTryAnotherSearch: (() -> Unit)? = null,
    onClearSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    EmptyStateView(
        icon = Icons.Outlined.FindInPage,
        title = "No Results Found",
        description = "We couldn't find anything matching your search.",
        primaryActionLabel = if (onTryAnotherSearch != null) "Try Another Search" else null,
        onPrimaryAction = onTryAnotherSearch,
        secondaryActionLabel = if (onClearSearch != null) "Clear Search" else null,
        onSecondaryAction = onClearSearch,
        modifier = modifier,
    )
}

@Composable
fun RhiviiNotificationsEmptyState(
    description: String = "No new notifications. We'll let you know when something important arrives.",
    modifier: Modifier = Modifier,
) {
    EmptyStateView(
        icon = Icons.Outlined.NotificationsNone,
        title = "You're All Caught Up!",
        description = description,
        modifier = modifier,
    )
}

@Composable
fun RhiviiTasksEmptyState(
    onAddTask: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    EmptyStateView(
        icon = Icons.Outlined.CheckBox,
        title = "No Tasks Yet",
        description = "Add your first task to stay organised and on track.",
        primaryActionLabel = if (onAddTask != null) "Add Task" else null,
        onPrimaryAction = onAddTask,
        modifier = modifier,
    )
}

@Composable
fun RhiviiNotesEmptyState(
    title: String = "No Notes Yet",
    description: String = "Capture ideas, learnings or important information here.",
    primaryLabel: String? = "Create Note",
    onCreateNote: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    EmptyStateView(
        icon = Icons.Outlined.Description,
        title = title,
        description = description,
        primaryActionLabel = if (onCreateNote != null) primaryLabel else null,
        onPrimaryAction = onCreateNote,
        secondaryActionLabel = secondaryLabel,
        onSecondaryAction = onSecondary,
        modifier = modifier,
    )
}

@Composable
fun RhiviiChatEmptyState(
    title: String = "No Conversations Yet",
    description: String = "Start a chat with RHIVII or one of your AI companions.",
    primaryLabel: String = "Start a New Chat",
    onStartNewChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyStateView(
        icon = Icons.Outlined.ChatBubbleOutline,
        title = title,
        description = description,
        primaryActionLabel = primaryLabel,
        onPrimaryAction = onStartNewChat,
        modifier = modifier,
    )
}

@Composable
fun RhiviiMicPermissionState(
    onGrantPermission: () -> Unit,
    onNotNow: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    PermissionRequiredView(
        icon = Icons.Outlined.MicOff,
        title = "Microphone Permission Required",
        description = "Allow microphone access to use voice chat and wake word.",
        primaryLabel = "Grant Permission",
        onGrantPermission = onGrantPermission,
        secondaryLabel = "Not Now",
        onDismiss = onNotNow,
        compact = compact,
        modifier = modifier,
    )
}

@Composable
fun RhiviiServerErrorState(
    errorMessage: String,
    onRetry: () -> Unit,
    onSecondary: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    isRetrying: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val lower = errorMessage.lowercase()
    when {
        lower.contains("offline") || lower.contains("reach") || lower.contains("wifi") || lower.contains("connection") -> {
            OfflineStateView(
                onRetry = onRetry,
                onTryOfflineMode = onSecondary,
                isRetrying = isRetrying,
                compact = compact,
                modifier = modifier,
            )
        }
        lower.contains("timeout") || lower.contains("too long") -> {
            ErrorStateView(
                icon = Icons.Outlined.Schedule,
                title = "Request Timed Out",
                description = "The response took too long. Please try again.",
                primaryActionLabel = "Retry",
                onPrimaryAction = onRetry,
                secondaryActionLabel = secondaryLabel ?: "Try a Simpler Request",
                onSecondaryAction = onSecondary,
                isRetrying = isRetrying,
                compact = compact,
                modifier = modifier,
            )
        }
        lower.contains("500") || lower.contains("unavailable") || lower.contains("404") || lower.contains("maintenance") -> {
            ErrorStateView(
                icon = Icons.Outlined.Dns,
                title = "Server Unavailable",
                description = "RHIVII is temporarily unavailable. Please try again in a few moments.",
                primaryActionLabel = "Retry",
                onPrimaryAction = onRetry,
                secondaryActionLabel = secondaryLabel,
                onSecondaryAction = onSecondary,
                isRetrying = isRetrying,
                compact = compact,
                modifier = modifier,
            )
        }
        lower.contains("401") || lower.contains("expired") || lower.contains("session") -> {
            ErrorStateView(
                icon = Icons.Outlined.Lock,
                title = "Session Expired",
                description = "Please sign in again to continue syncing with RHIVII.",
                primaryActionLabel = "Retry",
                onPrimaryAction = onRetry,
                secondaryActionLabel = secondaryLabel,
                onSecondaryAction = onSecondary,
                isRetrying = isRetrying,
                compact = compact,
                modifier = modifier,
            )
        }
        else -> {
            ErrorStateView(
                icon = Icons.Outlined.CloudOff,
                title = "Something Went Wrong",
                description = errorMessage.ifBlank { "We couldn't complete your request right now." },
                primaryActionLabel = "Retry",
                onPrimaryAction = onRetry,
                secondaryActionLabel = secondaryLabel,
                onSecondaryAction = onSecondary,
                isRetrying = isRetrying,
                compact = compact,
                modifier = modifier,
            )
        }
    }
}
