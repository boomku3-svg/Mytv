package com.example.tv

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

data class TvCleanProgressPayload(
    val header: String = "CLEAN YOUR TV",
    val repoLabel: String = "Gathin23/cleanyourtv",
    val headline: String = "Preparing your TV...",
    val subtitle: String = "Keep the TV on. Your phone shows the details.",
    val percent: Int = 0,
    val restorePointReady: Boolean = false,
    val finished: Boolean = false
)

/**
 * Full-screen TV progress canvas launched over ADB while the phone runs the GitHub Repo Runner.
 * Displays the CleanYourTV golden orb dissolving floating ad/bloat cards, Restore Point badge,
 * live step headline, and real-time progress bar synced via zero-permission clean_progress.json.
 */
class TvCleanProgressActivity : ComponentActivity() {

    private var initialPayload by mutableStateOf(TvCleanProgressPayload())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyIntentExtras(intent)

        setContent {
            TvCleanProgressScreen(
                initialPayload = initialPayload,
                onFinished = { finish() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntentExtras(intent)
    }

    private fun applyIntentExtras(intent: Intent?) {
        if (intent == null) return
        val finishNow = intent.getBooleanExtra("finish_progress", false)
        if (finishNow) {
            finish()
            return
        }
        initialPayload = initialPayload.copy(
            header = intent.getStringExtra("header") ?: initialPayload.header,
            repoLabel = intent.getStringExtra("repo") ?: initialPayload.repoLabel,
            headline = intent.getStringExtra("headline") ?: initialPayload.headline,
            subtitle = intent.getStringExtra("subtitle") ?: initialPayload.subtitle,
            percent = intent.getIntExtra("percent", initialPayload.percent).coerceIn(0, 100),
            restorePointReady = intent.getBooleanExtra("restore_ready", initialPayload.restorePointReady)
        )
    }
}

private data class FloatingBloatCardSpec(
    val baseXFrac: Float,
    val baseYFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val tiltDeg: Float,
    val phaseOffset: Float,
    val absorbThreshold: Float
)

private val FLOATING_BLOAT_CARDS = listOf(
    FloatingBloatCardSpec(0.32f, 0.24f, 0.16f, 0.14f, 16f, 0.0f, 0.12f),
    FloatingBloatCardSpec(0.45f, 0.26f, 0.12f, 0.10f, 7f, 1.1f, 0.22f),
    FloatingBloatCardSpec(0.58f, 0.30f, 0.15f, 0.13f, -4f, 2.2f, 0.32f),
    FloatingBloatCardSpec(0.76f, 0.26f, 0.12f, 0.10f, 6f, 3.3f, 0.42f),
    FloatingBloatCardSpec(0.34f, 0.47f, 0.15f, 0.13f, 3f, 0.7f, 0.52f),
    FloatingBloatCardSpec(0.50f, 0.45f, 0.16f, 0.13f, -6f, 1.9f, 0.62f),
    FloatingBloatCardSpec(0.64f, 0.49f, 0.11f, 0.09f, 5f, 2.8f, 0.72f),
    FloatingBloatCardSpec(0.76f, 0.49f, 0.16f, 0.13f, -3f, 4.1f, 0.80f),
    FloatingBloatCardSpec(0.28f, 0.65f, 0.15f, 0.12f, 5f, 1.4f, 0.88f),
    FloatingBloatCardSpec(0.44f, 0.61f, 0.11f, 0.09f, -4f, 3.6f, 0.95f)
)

@Composable
private fun TvCleanProgressScreen(
    initialPayload: TvCleanProgressPayload,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    var payload by remember(initialPayload) { mutableStateOf(initialPayload) }

    // Live 350ms file watcher syncing progress from phone-pushed clean_progress.json
    LaunchedEffect(Unit) {
        var lastMtime = 0L
        while (true) {
            val loaded = withContext(Dispatchers.IO) {
                val candidates = listOfNotNull(
                    context.getExternalFilesDir(null)?.let { File(it, "clean_progress.json") },
                    File("/sdcard/Download/MyTV/clean_progress.json")
                ).filter { it.exists() && it.canRead() && it.length() > 2L }
                val newest = candidates.maxByOrNull { it.lastModified() }
                if (newest != null && newest.lastModified() != lastMtime) {
                    lastMtime = newest.lastModified()
                    runCatching {
                        val obj = JSONObject(newest.readText())
                        TvCleanProgressPayload(
                            header = obj.optString("header", "CLEAN YOUR TV"),
                            repoLabel = obj.optString("repo", "Gathin23/cleanyourtv"),
                            headline = obj.optString("headline", "Making it clean..."),
                            subtitle = obj.optString("subtitle", "Keep the TV on. Your phone shows the details."),
                            percent = obj.optInt("percent", 0).coerceIn(0, 100),
                            restorePointReady = obj.optBoolean("restorePointReady", false),
                            finished = obj.optBoolean("finished", false)
                        )
                    }.getOrNull()
                } else null
            }
            if (loaded != null) {
                payload = loaded
                if (loaded.finished) {
                    delay(1200L)
                    onFinished()
                    break
                }
            }
            delay(350L)
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (payload.percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 480),
        label = "tv_clean_progress"
    )
    val infinite = rememberInfiniteTransition(label = "tv_orb_anim")
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
        label = "drift_phase"
    )
    val orbPulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "orb_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050608))
            .testTag("tv_clean_progress_root")
    ) {
        // Full-bleed Canvas: Golden Vortex Orb + Floating Dark Glass Ad/Bloat Cards Getting Absorbed
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val orbCenter = Offset(w * 0.69f, h * 0.36f)
            val baseOrbRadius = minOf(w, h) * 0.055f

            // Subtle ambient radial glow across the dark canvas
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE8C67D).copy(alpha = 0.16f + animatedProgress * 0.12f),
                        Color(0xFF8C6B2E).copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = orbCenter,
                    radius = maxOf(w, h) * 0.42f * orbPulse
                )
            )

            // Floating dark-glass ad/bloat cards getting pulled toward the orb as progress climbs
            FLOATING_BLOAT_CARDS.forEach { card ->
                val startX = w * card.baseXFrac
                val startY = h * card.baseYFrac
                val driftX = cos(driftPhase + card.phaseOffset) * 14f
                val driftY = sin(driftPhase + card.phaseOffset) * 10f

                // Pull factor: cards start drifting into the orb right before their threshold
                val pullWindowStart = (card.absorbThreshold - 0.18f).coerceAtLeast(0f)
                val pullT = ((animatedProgress - pullWindowStart) / 0.22f).coerceIn(0f, 1f)
                val easedPull = pullT * pullT

                if (easedPull < 0.98f) {
                    val cx = startX + driftX + (orbCenter.x - (startX + driftX)) * easedPull
                    val cy = startY + driftY + (orbCenter.y - (startY + driftY)) * easedPull
                    val scale = (1f - easedPull * 0.85f).coerceAtLeast(0.1f)
                    val cardW = w * card.widthFrac * scale
                    val cardH = h * card.heightFrac * scale
                    val alpha = (1f - easedPull).coerceIn(0f, 1f)

                    rotate(degrees = card.tiltDeg + easedPull * 24f, pivot = Offset(cx, cy)) {
                        val topLeft = Offset(cx - cardW / 2f, cy - cardH / 2f)
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1D222E).copy(alpha = 0.72f * alpha),
                                    Color(0xFF0C0E14).copy(alpha = 0.88f * alpha)
                                ),
                                start = topLeft,
                                end = Offset(topLeft.x + cardW, topLeft.y + cardH)
                            ),
                            topLeft = topLeft,
                            size = Size(cardW, cardH),
                            cornerRadius = CornerRadius(18f * scale, 18f * scale)
                        )
                        drawRoundRect(
                            color = Color(0xFF7D8BA6).copy(alpha = 0.38f * alpha),
                            topLeft = topLeft,
                            size = Size(cardW, cardH),
                            cornerRadius = CornerRadius(18f * scale, 18f * scale),
                            style = Stroke(width = 1.6f)
                        )
                        // Subtle ad-card skeleton pill inside the card (matching screenshot)
                        drawRoundRect(
                            color = Color(0xFF4B6A9B).copy(alpha = 0.55f * alpha),
                            topLeft = Offset(topLeft.x + cardW * 0.12f, topLeft.y + cardH * 0.76f),
                            size = Size(cardW * 0.34f, cardH * 0.08f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawCircle(
                            color = Color(0xFF9EB3D4).copy(alpha = 0.45f * alpha),
                            radius = (cardH * 0.045f).coerceAtLeast(2f),
                            center = Offset(topLeft.x + cardW * 0.86f, topLeft.y + cardH * 0.22f)
                        )
                    }
                }
            }

            // Golden Glowing Halo + Dark Eclipse Core (CleanYourTV Signature Centerpiece)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFE4A3).copy(alpha = 0.88f),
                        Color(0xFFD6A84E).copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = orbCenter,
                    radius = baseOrbRadius * 3.1f * orbPulse
                ),
                radius = baseOrbRadius * 3.1f * orbPulse,
                center = orbCenter
            )
            drawCircle(
                color = Color(0xFF07080B),
                radius = baseOrbRadius,
                center = orbCenter
            )
            drawCircle(
                color = Color(0xFFFFE8B0).copy(alpha = 0.9f),
                radius = baseOrbRadius,
                center = orbCenter,
                style = Stroke(width = 3.2f)
            )
        }

        // Foreground HUD matching the exact CleanYourTV TV screen layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 42.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = payload.header.uppercase(),
                    color = Color(0xFF9EA5B5),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.4.sp
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = payload.repoLabel,
                        color = Color(0xFFE7C77E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Bottom Progress HUD
            Column(modifier = Modifier.fillMaxWidth()) {
                if (payload.restorePointReady) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF141820).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, Color(0xFF475063))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = Color(0xFFE7C77E),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "RESTORE POINT",
                                color = Color(0xFFD6DCE8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = payload.headline,
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = payload.subtitle,
                            color = Color(0xFF8C93A4),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(
                        text = "${payload.percent}%",
                        color = Color(0xFFE9ECF2),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.height(12.dp))
                // Sleek warm-gold progress bar along the bottom
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress.coerceIn(0.02f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFC5963F), Color(0xFFFFE096))
                                )
                            )
                    )
                }
            }
        }
    }
}
