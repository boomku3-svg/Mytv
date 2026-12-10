package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Animated Vector Emoji Engine (`AnimatedCustomEmoji`).
 * Replaces all standard Unicode text emojis across the TV Launcher and Phone App
 * with smooth, hardware-accelerated Compose Canvas vector art & micro-animations.
 */
enum class CustomEmojiType {
    LIGHTNING,
    SPARKLE,
    GEAR,
    WIFI,
    TV,
    BROOM,
    CHECK,
    WARNING,
    SHIELD,
    CROWN,
    ROBOT,
    PALETTE,
    SOUND,
    INPUTS,
    LOCK,
    KIDS,
    MOON,
    REFRESH,
    ROCKET,
    FOLDER,
    ACCOUNT,
    REMOTE
}

@Composable
fun AnimatedCustomEmoji(
    type: CustomEmojiType,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    primaryColor: Color = Color(0xFF38BDF8),
    secondaryColor: Color = Color(0xFFFACC15),
    animate: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "custom_emoji_anim")
    val pulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emoji_pulse"
    )
    val spinAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "emoji_spin"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emoji_wave"
    )

    val activePulse = if (animate) pulse else 1f
    val activeSpin = if (animate) spinAngle else 0f
    val activeWave = if (animate) wavePhase else 0.5f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val strokeW = (w * 0.11f).coerceAtLeast(1.8f)

        // Subtle luminous halo
        drawCircle(
            color = primaryColor.copy(alpha = 0.16f * activePulse),
            radius = (w * 0.48f) * activePulse,
            center = Offset(cx, cy)
        )

        when (type) {
            CustomEmojiType.LIGHTNING -> {
                scale(activePulse, Offset(cx, cy)) {
                    val bolt = Path().apply {
                        moveTo(w * 0.56f, h * 0.10f)
                        lineTo(w * 0.24f, h * 0.54f)
                        lineTo(w * 0.48f, h * 0.54f)
                        lineTo(w * 0.40f, h * 0.90f)
                        lineTo(w * 0.76f, h * 0.44f)
                        lineTo(w * 0.52f, h * 0.44f)
                        close()
                    }
                    drawPath(bolt, color = secondaryColor)
                    drawPath(
                        bolt,
                        color = Color.White.copy(alpha = 0.7f),
                        style = Stroke(width = strokeW * 0.55f, join = StrokeJoin.Round)
                    )
                }
            }

            CustomEmojiType.SPARKLE -> {
                rotate(activeSpin * 0.25f, Offset(cx, cy)) {
                    scale(activePulse, Offset(cx, cy)) {
                        val star = Path().apply {
                            moveTo(cx, h * 0.10f)
                            quadraticTo(cx, cy, w * 0.90f, cy)
                            quadraticTo(cx, cy, cx, h * 0.90f)
                            quadraticTo(cx, cy, w * 0.10f, cy)
                            quadraticTo(cx, cy, cx, h * 0.10f)
                            close()
                        }
                        drawPath(star, color = secondaryColor)
                    }
                }
                drawCircle(
                    color = primaryColor,
                    radius = w * 0.10f * activePulse,
                    center = Offset(w * 0.78f, h * 0.22f)
                )
            }

            CustomEmojiType.GEAR -> {
                rotate(activeSpin, Offset(cx, cy)) {
                    val rOuter = w * 0.36f
                    val rInner = w * 0.25f
                    for (i in 0 until 8) {
                        val angleRad = Math.toRadians((i * 45).toDouble())
                        val x1 = cx + (rInner * cos(angleRad)).toFloat()
                        val y1 = cy + (rInner * sin(angleRad)).toFloat()
                        val x2 = cx + ((rOuter + w * 0.08f) * cos(angleRad)).toFloat()
                        val y2 = cy + ((rOuter + w * 0.08f) * sin(angleRad)).toFloat()
                        drawLine(
                            color = primaryColor,
                            start = Offset(x1, y1),
                            end = Offset(x2, y2),
                            strokeWidth = strokeW * 1.15f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(
                        color = primaryColor,
                        radius = rInner,
                        center = Offset(cx, cy),
                        style = Stroke(width = strokeW * 1.1f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.10f,
                        center = Offset(cx, cy)
                    )
                }
            }

            CustomEmojiType.WIFI -> {
                val base = Offset(cx, h * 0.78f)
                drawCircle(color = primaryColor, radius = w * 0.08f * activePulse, center = base)
                val arcs = listOf(0.24f, 0.42f, 0.60f)
                arcs.forEachIndexed { idx, radiusFactor ->
                    val alpha = (0.45f + ((activeWave + idx * 0.25f) % 1f) * 0.55f).coerceIn(0.3f, 1f)
                    val r = w * radiusFactor
                    drawArc(
                        color = primaryColor.copy(alpha = alpha),
                        startAngle = 220f,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = Offset(base.x - r, base.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
            }

            CustomEmojiType.TV -> {
                scale(activePulse, Offset(cx, cy)) {
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(w * 0.14f, h * 0.20f),
                        size = Size(w * 0.72f, h * 0.48f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                        style = Stroke(width = strokeW)
                    )
                    drawLine(
                        color = secondaryColor,
                        start = Offset(w * 0.34f, h * 0.80f),
                        end = Offset(w * 0.66f, h * 0.80f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }

            CustomEmojiType.BROOM -> {
                rotate((activeWave - 0.5f) * 18f, Offset(cx, cy)) {
                    drawLine(
                        color = secondaryColor,
                        start = Offset(w * 0.75f, h * 0.18f),
                        end = Offset(w * 0.42f, h * 0.56f),
                        strokeWidth = strokeW * 1.1f,
                        cap = StrokeCap.Round
                    )
                    val brushPath = Path().apply {
                        moveTo(w * 0.34f, h * 0.48f)
                        lineTo(w * 0.52f, h * 0.64f)
                        lineTo(w * 0.32f, h * 0.86f)
                        lineTo(w * 0.14f, h * 0.68f)
                        close()
                    }
                    drawPath(brushPath, color = primaryColor)
                }
            }

            CustomEmojiType.CHECK -> {
                scale(activePulse, Offset(cx, cy)) {
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = 0.25f),
                        radius = w * 0.42f,
                        center = Offset(cx, cy)
                    )
                    val checkPath = Path().apply {
                        moveTo(w * 0.26f, h * 0.52f)
                        lineTo(w * 0.44f, h * 0.70f)
                        lineTo(w * 0.76f, h * 0.32f)
                    }
                    drawPath(
                        checkPath,
                        color = Color(0xFF34D399),
                        style = Stroke(width = strokeW * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            CustomEmojiType.WARNING -> {
                scale(activePulse, Offset(cx, cy)) {
                    val tri = Path().apply {
                        moveTo(cx, h * 0.14f)
                        lineTo(w * 0.88f, h * 0.84f)
                        lineTo(w * 0.12f, h * 0.84f)
                        close()
                    }
                    drawPath(
                        tri,
                        color = secondaryColor,
                        style = Stroke(width = strokeW, join = StrokeJoin.Round)
                    )
                    drawLine(
                        color = secondaryColor,
                        start = Offset(cx, h * 0.38f),
                        end = Offset(cx, h * 0.60f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = secondaryColor, radius = strokeW * 0.65f, center = Offset(cx, h * 0.73f))
                }
            }

            CustomEmojiType.SHIELD -> {
                scale(activePulse, Offset(cx, cy)) {
                    val shield = Path().apply {
                        moveTo(cx, h * 0.12f)
                        lineTo(w * 0.82f, h * 0.26f)
                        lineTo(w * 0.82f, h * 0.54f)
                        quadraticTo(w * 0.82f, h * 0.78f, cx, h * 0.90f)
                        quadraticTo(w * 0.18f, h * 0.78f, w * 0.18f, h * 0.54f)
                        lineTo(w * 0.18f, h * 0.26f)
                        close()
                    }
                    drawPath(shield, color = primaryColor.copy(alpha = 0.28f))
                    drawPath(
                        shield,
                        color = primaryColor,
                        style = Stroke(width = strokeW, join = StrokeJoin.Round)
                    )
                }
            }

            CustomEmojiType.CROWN -> {
                scale(activePulse, Offset(cx, cy)) {
                    val crown = Path().apply {
                        moveTo(w * 0.16f, h * 0.76f)
                        lineTo(w * 0.16f, h * 0.34f)
                        lineTo(w * 0.36f, h * 0.52f)
                        lineTo(cx, h * 0.24f)
                        lineTo(w * 0.64f, h * 0.52f)
                        lineTo(w * 0.84f, h * 0.34f)
                        lineTo(w * 0.84f, h * 0.76f)
                        close()
                    }
                    drawPath(crown, color = secondaryColor)
                }
            }

            CustomEmojiType.ROBOT -> {
                scale(activePulse, Offset(cx, cy)) {
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(w * 0.20f, h * 0.28f),
                        size = Size(w * 0.60f, h * 0.52f),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                        style = Stroke(width = strokeW)
                    )
                    drawLine(
                        color = secondaryColor,
                        start = Offset(cx, h * 0.12f),
                        end = Offset(cx, h * 0.28f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = secondaryColor, radius = w * 0.07f, center = Offset(w * 0.38f, h * 0.50f))
                    drawCircle(color = secondaryColor, radius = w * 0.07f, center = Offset(w * 0.62f, h * 0.50f))
                }
            }

            CustomEmojiType.PALETTE -> {
                rotate((activeWave - 0.5f) * 12f, Offset(cx, cy)) {
                    drawCircle(
                        color = primaryColor,
                        radius = w * 0.38f,
                        center = Offset(cx, cy),
                        style = Stroke(width = strokeW)
                    )
                    drawCircle(color = Color(0xFFF43F5E), radius = w * 0.08f, center = Offset(w * 0.36f, h * 0.36f))
                    drawCircle(color = Color(0xFFFACC15), radius = w * 0.08f, center = Offset(w * 0.62f, h * 0.34f))
                    drawCircle(color = Color(0xFF10B981), radius = w * 0.08f, center = Offset(w * 0.66f, h * 0.60f))
                }
            }

            CustomEmojiType.SOUND -> {
                val speaker = Path().apply {
                    moveTo(w * 0.18f, h * 0.40f)
                    lineTo(w * 0.34f, h * 0.40f)
                    lineTo(w * 0.54f, h * 0.22f)
                    lineTo(w * 0.54f, h * 0.78f)
                    lineTo(w * 0.34f, h * 0.60f)
                    lineTo(w * 0.18f, h * 0.60f)
                    close()
                }
                drawPath(speaker, color = primaryColor)
                val r = w * (0.22f + activeWave * 0.10f)
                drawArc(
                    color = secondaryColor,
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.46f - r * 0.4f, cy - r),
                    size = Size(r * 1.4f, r * 2f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            CustomEmojiType.INPUTS -> {
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(w * 0.24f, h * 0.22f),
                    size = Size(w * 0.60f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = Stroke(width = strokeW)
                )
                val arrowX = w * (0.14f + activeWave * 0.12f)
                drawLine(
                    color = secondaryColor,
                    start = Offset(arrowX, cy),
                    end = Offset(arrowX + w * 0.36f, cy),
                    strokeWidth = strokeW * 1.15f,
                    cap = StrokeCap.Round
                )
            }

            CustomEmojiType.LOCK -> {
                scale(activePulse, Offset(cx, cy)) {
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(w * 0.24f, h * 0.46f),
                        size = Size(w * 0.52f, h * 0.40f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                    )
                    drawArc(
                        color = secondaryColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.32f, h * 0.20f),
                        size = Size(w * 0.36f, h * 0.42f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
            }

            CustomEmojiType.KIDS -> {
                scale(activePulse, Offset(cx, cy)) {
                    drawCircle(
                        color = secondaryColor,
                        radius = w * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = strokeW)
                    )
                    drawCircle(color = primaryColor, radius = w * 0.06f, center = Offset(w * 0.38f, h * 0.42f))
                    drawCircle(color = primaryColor, radius = w * 0.06f, center = Offset(w * 0.62f, h * 0.42f))
                    drawArc(
                        color = primaryColor,
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.34f, h * 0.42f),
                        size = Size(w * 0.32f, h * 0.26f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
            }

            CustomEmojiType.MOON -> {
                rotate((activeWave - 0.5f) * 14f, Offset(cx, cy)) {
                    drawArc(
                        color = secondaryColor,
                        startAngle = 45f,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = Offset(w * 0.22f, h * 0.22f),
                        size = Size(w * 0.56f, h * 0.56f),
                        style = Stroke(width = strokeW * 1.3f, cap = StrokeCap.Round)
                    )
                }
            }

            CustomEmojiType.REFRESH -> {
                rotate(activeSpin, Offset(cx, cy)) {
                    drawArc(
                        color = primaryColor,
                        startAngle = 30f,
                        sweepAngle = 285f,
                        useCenter = false,
                        topLeft = Offset(w * 0.20f, h * 0.20f),
                        size = Size(w * 0.60f, h * 0.60f),
                        style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round)
                    )
                }
            }

            CustomEmojiType.ROCKET -> {
                scale(activePulse, Offset(cx, cy)) {
                    val body = Path().apply {
                        moveTo(cx, h * 0.14f)
                        quadraticTo(w * 0.74f, h * 0.40f, w * 0.68f, h * 0.74f)
                        lineTo(w * 0.32f, h * 0.74f)
                        quadraticTo(w * 0.26f, h * 0.40f, cx, h * 0.14f)
                        close()
                    }
                    drawPath(body, color = primaryColor)
                    drawCircle(color = secondaryColor, radius = w * 0.10f * activePulse, center = Offset(cx, h * 0.84f))
                }
            }

            CustomEmojiType.FOLDER -> {
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(w * 0.16f, h * 0.26f),
                    size = Size(w * 0.68f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = Stroke(width = strokeW)
                )
                drawCircle(color = secondaryColor, radius = w * 0.09f * activePulse, center = Offset(cx, cy))
            }

            CustomEmojiType.ACCOUNT -> {
                drawCircle(
                    color = primaryColor,
                    radius = w * 0.16f,
                    center = Offset(cx, h * 0.34f),
                    style = Stroke(width = strokeW)
                )
                drawArc(
                    color = primaryColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.22f, h * 0.54f),
                    size = Size(w * 0.56f, h * 0.38f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            CustomEmojiType.REMOTE -> {
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(w * 0.30f, h * 0.14f),
                    size = Size(w * 0.40f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = Stroke(width = strokeW)
                )
                drawCircle(
                    color = secondaryColor,
                    radius = w * 0.09f * activePulse,
                    center = Offset(cx, h * 0.40f)
                )
            }
        }
    }
}
