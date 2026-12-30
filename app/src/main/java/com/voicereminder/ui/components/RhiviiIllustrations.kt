package com.voicereminder.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.voicereminder.ui.theme.CompanionCharacterId
import com.voicereminder.ui.theme.RhiviiColors

/**
 * Custom vector illustration for the RHIVII hero companion card:
 * Young man with wavy dark hair, cream sweater with orange collar, smartwatch,
 * sitting at a wooden desk with laptop, coffee mug, books, potted plant, and warm window.
 */
@Composable
fun RhiviiHeroMascotIllustration(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Warm ambient sun glow behind character & plant
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF7B54A).copy(alpha = 0.55f),
                    Color(0xFFC96A2E).copy(alpha = 0.22f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.34f, h * 0.56f),
                radius = w * 0.44f,
            ),
            radius = w * 0.44f,
            center = Offset(w * 0.34f, h * 0.56f),
        )

        // Arched window on the right
        val winLeft = w * 0.62f
        val winTop = h * 0.08f
        val winW = w * 0.42f
        val winH = h * 0.68f
        val windowPath = Path().apply {
            moveTo(winLeft, winTop + winH)
            lineTo(winLeft, winTop + winW * 0.5f)
            cubicTo(
                winLeft, winTop,
                winLeft + winW, winTop,
                winLeft + winW, winTop + winW * 0.5f,
            )
            lineTo(winLeft + winW, winTop + winH)
            close()
        }
        drawPath(
            path = windowPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF915C33), Color(0xFFE79D55)),
                startY = winTop,
                endY = winTop + winH,
            ),
        )
        // Window frame & mullions
        drawPath(
            path = windowPath,
            color = Color(0xFF442F22),
            style = Stroke(width = w * 0.025f),
        )
        drawLine(
            color = Color(0xFF442F22),
            start = Offset(winLeft + winW * 0.45f, winTop + winW * 0.08f),
            end = Offset(winLeft + winW * 0.45f, winTop + winH),
            strokeWidth = w * 0.02f,
        )
        drawLine(
            color = Color(0xFF442F22),
            start = Offset(winLeft, winTop + winH * 0.48f),
            end = Offset(winLeft + winW, winTop + winH * 0.48f),
            strokeWidth = w * 0.02f,
        )

        // Small sparkle stars
        val starColor = Color(0xFFF7B54A)
        drawCircle(starColor, radius = w * 0.012f, center = Offset(w * 0.16f, h * 0.25f))
        drawCircle(starColor, radius = w * 0.008f, center = Offset(w * 0.23f, h * 0.30f))

        // Speech bubble above character
        val bubbleLeft = w * 0.28f
        val bubbleTop = h * 0.10f
        val bubbleW = w * 0.24f
        val bubbleH = h * 0.13f
        drawRoundRect(
            color = Color(0xFFFDF6EE),
            topLeft = Offset(bubbleLeft, bubbleTop),
            size = Size(bubbleW, bubbleH),
            cornerRadius = CornerRadius(bubbleH * 0.45f, bubbleH * 0.45f),
        )
        val tail = Path().apply {
            moveTo(bubbleLeft + bubbleW * 0.32f, bubbleTop + bubbleH)
            lineTo(bubbleLeft + bubbleW * 0.26f, bubbleTop + bubbleH + h * 0.035f)
            lineTo(bubbleLeft + bubbleW * 0.46f, bubbleTop + bubbleH)
            close()
        }
        drawPath(tail, color = Color(0xFFFDF6EE))
        for (i in 0..2) {
            drawCircle(
                color = RhiviiColors.PrimaryOrange,
                radius = w * 0.013f,
                center = Offset(bubbleLeft + bubbleW * (0.28f + i * 0.22f), bubbleTop + bubbleH * 0.5f),
            )
        }

        // Potted plant on left of desk
        val potLeft = w * 0.14f
        val potTop = h * 0.67f
        val potW = w * 0.12f
        val potH = h * 0.15f
        val potPath = Path().apply {
            moveTo(potLeft, potTop)
            lineTo(potLeft + potW, potTop)
            lineTo(potLeft + potW * 0.86f, potTop + potH)
            lineTo(potLeft + potW * 0.14f, potTop + potH)
            close()
        }
        drawPath(potPath, color = Color(0xFF9C5E3B))
        // Plant leaves
        val leafColor = Color(0xFF6B8E4E)
        val leafDark = Color(0xFF4F6F38)
        drawOval(leafDark, topLeft = Offset(w * 0.11f, h * 0.49f), size = Size(w * 0.08f, h * 0.17f))
        drawOval(leafColor, topLeft = Offset(w * 0.17f, h * 0.45f), size = Size(w * 0.08f, h * 0.20f))
        drawOval(leafDark, topLeft = Offset(w * 0.22f, h * 0.50f), size = Size(w * 0.08f, h * 0.15f))

        // Character torso (cream sweater with orange collar)
        val bodyCenterX = w * 0.57f
        val shoulderY = h * 0.54f
        val sweaterPath = Path().apply {
            moveTo(bodyCenterX - w * 0.21f, h * 0.83f)
            cubicTo(
                bodyCenterX - w * 0.22f, shoulderY,
                bodyCenterX - w * 0.10f, shoulderY - h * 0.03f,
                bodyCenterX, shoulderY - h * 0.03f,
            )
            cubicTo(
                bodyCenterX + w * 0.12f, shoulderY - h * 0.03f,
                bodyCenterX + w * 0.22f, shoulderY + h * 0.02f,
                bodyCenterX + w * 0.20f, h * 0.83f,
            )
            close()
        }
        drawPath(sweaterPath, color = Color(0xFFFDF3E7))
        drawPath(sweaterPath, color = Color(0xFF261D19), style = Stroke(width = w * 0.012f))

        // Orange crew-neck collar
        drawArc(
            color = RhiviiColors.PrimaryOrange,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(bodyCenterX - w * 0.065f, shoulderY - h * 0.045f),
            size = Size(w * 0.13f, h * 0.08f),
            style = Stroke(width = w * 0.024f, cap = StrokeCap.Round),
        )

        // Neck & head
        val skinColor = Color(0xFFF3C299)
        val outlineColor = Color(0xFF261D19)
        drawRect(
            color = skinColor,
            topLeft = Offset(bodyCenterX - w * 0.032f, h * 0.44f),
            size = Size(w * 0.064f, h * 0.09f),
        )
        // Face
        val headCenter = Offset(bodyCenterX - w * 0.01f, h * 0.34f)
        val headR = w * 0.105f
        drawCircle(color = skinColor, radius = headR, center = headCenter)
        drawCircle(color = outlineColor, radius = headR, center = headCenter, style = Stroke(width = w * 0.012f))

        // Right ear
        drawCircle(color = skinColor, radius = w * 0.024f, center = Offset(headCenter.x + headR * 0.96f, headCenter.y + headR * 0.1f))

        // Wavy dark hair
        val hairPath = Path().apply {
            moveTo(headCenter.x - headR * 1.02f, headCenter.y - headR * 0.05f)
            cubicTo(
                headCenter.x - headR * 1.25f, headCenter.y - headR * 1.20f,
                headCenter.x + headR * 0.2f, headCenter.y - headR * 1.45f,
                headCenter.x + headR * 1.15f, headCenter.y - headR * 0.72f,
            )
            cubicTo(
                headCenter.x + headR * 1.32f, headCenter.y - headR * 0.15f,
                headCenter.x + headR * 1.05f, headCenter.y + headR * 0.1f,
                headCenter.x + headR * 0.85f, headCenter.y - headR * 0.18f,
            )
            cubicTo(
                headCenter.x + headR * 0.45f, headCenter.y - headR * 0.55f,
                headCenter.x - headR * 0.55f, headCenter.y - headR * 0.58f,
                headCenter.x - headR * 0.92f, headCenter.y - headR * 0.05f,
            )
            close()
        }
        drawPath(hairPath, color = Color(0xFF2D211C))

        // Eyes & smile
        drawCircle(outlineColor, radius = w * 0.011f, center = Offset(headCenter.x - headR * 0.36f, headCenter.y + headR * 0.04f))
        drawCircle(outlineColor, radius = w * 0.011f, center = Offset(headCenter.x + headR * 0.24f, headCenter.y + headR * 0.04f))
        drawArc(
            color = outlineColor,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(headCenter.x - headR * 0.28f, headCenter.y + headR * 0.20f),
            size = Size(headR * 0.48f, headR * 0.30f),
            style = Stroke(width = w * 0.01f, cap = StrokeCap.Round),
        )

        // Left resting hand on chin + smartwatch on right wrist
        drawCircle(
            color = skinColor,
            radius = w * 0.032f,
            center = Offset(headCenter.x - headR * 0.88f, headCenter.y + headR * 0.70f),
        )
        drawRoundRect(
            color = Color(0xFF261D19),
            topLeft = Offset(w * 0.58f, h * 0.72f),
            size = Size(w * 0.045f, h * 0.025f),
            cornerRadius = CornerRadius(4f, 4f),
        )

        // Wooden desk surface
        drawRect(
            color = Color(0xFF6B4A35),
            topLeft = Offset(w * 0.02f, h * 0.82f),
            size = Size(w * 0.98f, h * 0.18f),
        )
        drawLine(
            color = Color(0xFF261D19),
            start = Offset(w * 0.02f, h * 0.82f),
            end = Offset(w, h * 0.82f),
            strokeWidth = w * 0.014f,
        )

        // Laptop on desk
        val laptopPath = Path().apply {
            moveTo(w * 0.24f, h * 0.65f)
            lineTo(w * 0.56f, h * 0.67f)
            lineTo(w * 0.52f, h * 0.87f)
            lineTo(w * 0.27f, h * 0.85f)
            close()
        }
        drawPath(laptopPath, color = Color(0xFF474446))
        drawPath(laptopPath, color = Color(0xFF261D19), style = Stroke(width = w * 0.012f, join = StrokeJoin.Round))
        // Mini RHIVII symbol on laptop back
        drawCircle(
            color = Color(0xFFFDF3E7),
            radius = w * 0.024f,
            center = Offset(w * 0.40f, h * 0.76f),
            style = Stroke(width = w * 0.014f),
        )
        drawCircle(
            color = RhiviiColors.PrimaryOrange,
            radius = w * 0.009f,
            center = Offset(w * 0.43f, h * 0.73f),
        )

        // Coffee mug with mini RHIVII dot
        val mugLeft = w * 0.60f
        val mugTop = h * 0.73f
        drawRoundRect(
            color = Color(0xFFFDF6EE),
            topLeft = Offset(mugLeft, mugTop),
            size = Size(w * 0.10f, h * 0.13f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        drawRoundRect(
            color = Color(0xFF261D19),
            topLeft = Offset(mugLeft, mugTop),
            size = Size(w * 0.10f, h * 0.13f),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = w * 0.01f),
        )
        drawCircle(
            color = RhiviiColors.PrimaryOrange,
            radius = w * 0.012f,
            center = Offset(mugLeft + w * 0.05f, mugTop + h * 0.06f),
        )

        // Stacked books on right
        drawRoundRect(
            color = RhiviiColors.PrimaryOrange,
            topLeft = Offset(w * 0.73f, h * 0.78f),
            size = Size(w * 0.19f, h * 0.048f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = Color(0xFF3E4B59),
            topLeft = Offset(w * 0.74f, h * 0.83f),
            size = Size(w * 0.18f, h * 0.048f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }
}

/**
 * Custom consistent vector character avatar for Aria, Kabir, and Meera.
 */
@Composable
fun RhiviiCharacterAvatar(
    characterId: CompanionCharacterId,
    backdropColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(backdropColor),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val outline = Color(0xFF2A1E19)
            val skin = when (characterId) {
                CompanionCharacterId.KABIR -> Color(0xFFF0BE96)
                CompanionCharacterId.MEERA -> Color(0xFFF3C59F)
                else -> Color(0xFFF5C9A4)
            }

            // Back hair for Aria / Meera
            when (characterId) {
                CompanionCharacterId.ARIA -> {
                    val backHair = Path().apply {
                        moveTo(cx - w * 0.25f, h * 0.30f)
                        cubicTo(cx - w * 0.36f, h * 0.55f, cx - w * 0.32f, h * 0.85f, cx - w * 0.20f, h * 0.94f)
                        lineTo(cx + w * 0.24f, h * 0.94f)
                        cubicTo(cx + w * 0.35f, h * 0.82f, cx + w * 0.36f, h * 0.55f, cx + w * 0.24f, h * 0.30f)
                        close()
                    }
                    drawPath(backHair, color = Color(0xFF472C20))
                }
                CompanionCharacterId.MEERA -> {
                    // High bun
                    drawCircle(color = Color(0xFF3D2820), radius = w * 0.13f, center = Offset(cx, h * 0.17f))
                }
                else -> Unit
            }

            // Shoulders / clothing
            val shoulderTop = h * 0.68f
            val clothColor = when (characterId) {
                CompanionCharacterId.KABIR -> Color(0xFF4B5548)
                CompanionCharacterId.MEERA -> Color(0xFFFAF1E8)
                else -> Color(0xFFFCF3EA)
            }
            val torso = Path().apply {
                moveTo(cx - w * 0.30f, h)
                cubicTo(cx - w * 0.28f, shoulderTop, cx + w * 0.28f, shoulderTop, cx + w * 0.30f, h)
                close()
            }
            drawPath(torso, color = clothColor)
            drawPath(torso, color = outline, style = Stroke(width = w * 0.015f))

            if (characterId == CompanionCharacterId.ARIA) {
                // Orange scarf accent
                drawLine(
                    color = RhiviiColors.PrimaryOrange,
                    start = Offset(cx + w * 0.10f, h * 0.72f),
                    end = Offset(cx + w * 0.22f, h * 0.98f),
                    strokeWidth = w * 0.07f,
                    cap = StrokeCap.Round,
                )
            }

            // Neck & head
            drawRect(
                color = skin,
                topLeft = Offset(cx - w * 0.055f, h * 0.54f),
                size = Size(w * 0.11f, h * 0.16f),
            )
            val headR = w * 0.175f
            val headCenter = Offset(cx, h * 0.41f)
            drawCircle(color = skin, radius = headR, center = headCenter)
            drawCircle(color = outline, radius = headR, center = headCenter, style = Stroke(width = w * 0.015f))

            // Front hair
            val frontHairColor = when (characterId) {
                CompanionCharacterId.KABIR -> Color(0xFF221D1B)
                CompanionCharacterId.MEERA -> Color(0xFF3D2820)
                else -> Color(0xFF472C20)
            }
            val hairArc = Path().apply {
                moveTo(cx - headR * 1.02f, headCenter.y - headR * 0.05f)
                cubicTo(
                    cx - headR * 1.05f, headCenter.y - headR * 1.20f,
                    cx + headR * 1.05f, headCenter.y - headR * 1.20f,
                    cx + headR * 1.02f, headCenter.y - headR * 0.05f,
                )
                cubicTo(
                    cx + headR * 0.55f, headCenter.y - headR * 0.55f,
                    cx - headR * 0.45f, headCenter.y - headR * 0.50f,
                    cx - headR * 1.02f, headCenter.y - headR * 0.05f,
                )
                close()
            }
            drawPath(hairArc, color = frontHairColor)

            // Kabir headphones around neck
            if (characterId == CompanionCharacterId.KABIR) {
                drawArc(
                    color = Color(0xFF2B2B2D),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.16f, h * 0.58f),
                    size = Size(w * 0.32f, h * 0.22f),
                    style = Stroke(width = w * 0.035f, cap = StrokeCap.Round),
                )
                drawCircle(Color(0xFF1E1E20), radius = w * 0.05f, center = Offset(cx - w * 0.14f, h * 0.72f))
                drawCircle(Color(0xFF1E1E20), radius = w * 0.05f, center = Offset(cx + w * 0.14f, h * 0.72f))
            }

            // Meera sunglasses on bun
            if (characterId == CompanionCharacterId.MEERA) {
                drawRoundRect(
                    color = Color(0xFF9C5E22),
                    topLeft = Offset(cx - w * 0.11f, h * 0.19f),
                    size = Size(w * 0.09f, h * 0.055f),
                    cornerRadius = CornerRadius(6f, 6f),
                )
                drawRoundRect(
                    color = Color(0xFF9C5E22),
                    topLeft = Offset(cx + w * 0.02f, h * 0.19f),
                    size = Size(w * 0.09f, h * 0.055f),
                    cornerRadius = CornerRadius(6f, 6f),
                )
            }

            // Eyes & warm smile
            drawCircle(outline, radius = w * 0.017f, center = Offset(cx - headR * 0.36f, headCenter.y + headR * 0.08f))
            drawCircle(outline, radius = w * 0.017f, center = Offset(cx + headR * 0.36f, headCenter.y + headR * 0.08f))
            drawArc(
                color = outline,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - headR * 0.25f, headCenter.y + headR * 0.25f),
                size = Size(headR * 0.50f, headR * 0.28f),
                style = Stroke(width = w * 0.014f, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * Distinct symbolic vector illustrations representing each character's personality
 * (no portraits or photographs).
 */
@Composable
fun RhiviiCharacterSymbolIcon(
    characterId: CompanionCharacterId,
    backdropColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(backdropColor),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val charcoal = RhiviiColors.DeepCharcoal
            val orange = RhiviiColors.PrimaryOrange
            val stroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)

            when (characterId) {
                CompanionCharacterId.ARIA -> {
                    // Warm overlapping chat bubble + heart spark
                    drawRoundRect(
                        color = orange.copy(alpha = 0.22f),
                        topLeft = Offset(w * 0.30f, h * 0.24f),
                        size = Size(w * 0.46f, h * 0.36f),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    )
                    drawRoundRect(
                        color = charcoal,
                        topLeft = Offset(w * 0.22f, h * 0.30f),
                        size = Size(w * 0.48f, h * 0.36f),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                        style = stroke,
                    )
                    val tail = Path().apply {
                        moveTo(w * 0.34f, h * 0.66f)
                        lineTo(w * 0.28f, h * 0.77f)
                        lineTo(w * 0.44f, h * 0.66f)
                    }
                    drawPath(tail, color = charcoal, style = stroke)
                    drawCircle(orange, radius = w * 0.065f, center = Offset(w * 0.68f, h * 0.30f))
                }

                CompanionCharacterId.KABIR -> {
                    // Headphones arch + ear cups + steady pulse dot
                    drawArc(
                        color = charcoal,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.24f, h * 0.24f),
                        size = Size(w * 0.52f, h * 0.46f),
                        style = stroke,
                    )
                    drawRoundRect(
                        color = orange,
                        topLeft = Offset(w * 0.18f, h * 0.46f),
                        size = Size(w * 0.14f, h * 0.24f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    )
                    drawRoundRect(
                        color = orange,
                        topLeft = Offset(w * 0.68f, h * 0.46f),
                        size = Size(w * 0.14f, h * 0.24f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    )
                    drawLine(
                        color = charcoal,
                        start = Offset(w * 0.39f, h * 0.62f),
                        end = Offset(w * 0.46f, h * 0.52f),
                        strokeWidth = w * 0.05f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = orange,
                        start = Offset(w * 0.46f, h * 0.52f),
                        end = Offset(w * 0.54f, h * 0.66f),
                        strokeWidth = w * 0.05f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = charcoal,
                        start = Offset(w * 0.54f, h * 0.66f),
                        end = Offset(w * 0.61f, h * 0.57f),
                        strokeWidth = w * 0.05f,
                        cap = StrokeCap.Round,
                    )
                }

                CompanionCharacterId.MEERA -> {
                    // Crescent moon + calm evening star
                    drawCircle(color = charcoal, radius = w * 0.24f, center = Offset(cx - w * 0.03f, cy))
                    drawCircle(color = backdropColor, radius = w * 0.20f, center = Offset(cx + w * 0.08f, cy - h * 0.05f))
                    drawCircle(color = orange, radius = w * 0.06f, center = Offset(w * 0.70f, h * 0.32f))
                    drawLine(
                        color = orange.copy(alpha = 0.55f),
                        start = Offset(w * 0.24f, h * 0.78f),
                        end = Offset(w * 0.76f, h * 0.78f),
                        strokeWidth = w * 0.045f,
                        cap = StrokeCap.Round,
                    )
                }

                CompanionCharacterId.PROF_RAO -> {
                    // Classic round spectacles + open book line
                    val r = w * 0.13f
                    drawCircle(color = charcoal, radius = r, center = Offset(w * 0.34f, h * 0.42f), style = stroke)
                    drawCircle(color = charcoal, radius = r, center = Offset(w * 0.66f, h * 0.42f), style = stroke)
                    drawLine(
                        color = orange,
                        start = Offset(w * 0.47f, h * 0.42f),
                        end = Offset(w * 0.53f, h * 0.42f),
                        strokeWidth = w * 0.055f,
                        cap = StrokeCap.Round,
                    )
                    val book = Path().apply {
                        moveTo(w * 0.24f, h * 0.72f)
                        quadraticTo(w * 0.37f, h * 0.65f, w * 0.50f, h * 0.72f)
                        quadraticTo(w * 0.63f, h * 0.65f, w * 0.76f, h * 0.72f)
                    }
                    drawPath(book, color = orange, style = stroke)
                }

                CompanionCharacterId.ZOYA -> {
                    // Compass / explorer star
                    drawCircle(color = charcoal, radius = w * 0.28f, center = Offset(cx, cy), style = stroke)
                    val needle = Path().apply {
                        moveTo(cx, cy - h * 0.17f)
                        lineTo(cx + w * 0.08f, cy)
                        lineTo(cx, cy + h * 0.17f)
                        lineTo(cx - w * 0.08f, cy)
                        close()
                    }
                    drawPath(needle, color = orange)
                    drawCircle(color = Color.White, radius = w * 0.035f, center = Offset(cx, cy))
                }

                CompanionCharacterId.CAPTAIN_VIKRAM -> {
                    // Aviator shield + double chevron wings
                    val shield = Path().apply {
                        moveTo(w * 0.26f, h * 0.26f)
                        lineTo(w * 0.74f, h * 0.26f)
                        lineTo(w * 0.74f, h * 0.52f)
                        quadraticTo(cx, h * 0.78f, w * 0.26f, h * 0.52f)
                        close()
                    }
                    drawPath(shield, color = charcoal, style = stroke)
                    val chevron = Path().apply {
                        moveTo(w * 0.37f, h * 0.46f)
                        lineTo(cx, h * 0.37f)
                        lineTo(w * 0.63f, h * 0.46f)
                    }
                    drawPath(chevron, color = orange, style = stroke)
                    drawCircle(color = orange, radius = w * 0.045f, center = Offset(cx, h * 0.56f))
                }

                CompanionCharacterId.CHEF_ANJALI -> {
                    // Chef toque hat + warm steam
                    drawCircle(color = Color.White, radius = w * 0.14f, center = Offset(w * 0.37f, h * 0.40f))
                    drawCircle(color = Color.White, radius = w * 0.16f, center = Offset(cx, h * 0.34f))
                    drawCircle(color = Color.White, radius = w * 0.14f, center = Offset(w * 0.63f, h * 0.40f))
                    drawArc(
                        color = charcoal,
                        startAngle = 160f,
                        sweepAngle = 220f,
                        useCenter = false,
                        topLeft = Offset(w * 0.26f, h * 0.22f),
                        size = Size(w * 0.48f, h * 0.34f),
                        style = stroke,
                    )
                    drawRoundRect(
                        color = orange,
                        topLeft = Offset(w * 0.30f, h * 0.54f),
                        size = Size(w * 0.40f, h * 0.18f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    )
                }

                CompanionCharacterId.DEV -> {
                    // Code brackets < /> with orange spark
                    val leftBracket = Path().apply {
                        moveTo(w * 0.36f, h * 0.34f)
                        lineTo(w * 0.21f, cy)
                        lineTo(w * 0.36f, h * 0.66f)
                    }
                    val rightBracket = Path().apply {
                        moveTo(w * 0.64f, h * 0.34f)
                        lineTo(w * 0.79f, cy)
                        lineTo(w * 0.64f, h * 0.66f)
                    }
                    drawPath(leftBracket, color = charcoal, style = stroke)
                    drawPath(rightBracket, color = charcoal, style = stroke)
                    drawLine(
                        color = orange,
                        start = Offset(w * 0.55f, h * 0.31f),
                        end = Offset(w * 0.45f, h * 0.69f),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round,
                    )
                }

                CompanionCharacterId.CUSTOM -> {
                    // 4-point sparkle star
                    val star = Path().apply {
                        moveTo(cx, h * 0.20f)
                        quadraticTo(cx, cy, w * 0.80f, cy)
                        quadraticTo(cx, cy, cx, h * 0.80f)
                        quadraticTo(cx, cy, w * 0.20f, cy)
                        quadraticTo(cx, cy, cx, h * 0.20f)
                        close()
                    }
                    drawPath(star, color = orange)
                    drawCircle(color = charcoal, radius = w * 0.055f, center = Offset(w * 0.72f, h * 0.28f))
                }
            }
        }
    }
}
