package com.example.ui.screens.cleanyourtv

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cleanyourtv.AdbUnifiedState
import com.example.cleanyourtv.CleanTvCommandEntry
import com.example.cleanyourtv.CleanTvCommandStatus
import com.example.cleanyourtv.CleanTvInstallPipelineState
import com.example.cleanyourtv.CleanTvStepStatus
import com.example.ui.theme.JetBrainsMonoFamily

/**
 * Dedicated "Making it clean" live 17-step installation tracker matching Screenshots 150746 & 150749.
 * Syncs overall percentage, active step checklist, "Live from the TV" mirror preview card,
 * and expandable 11-command ADB console from a single pipeline state (Bugs #2, #3, #6).
 */
@Composable
internal fun CleanYourTvMakingItCleanView(
    pipeline: CleanTvInstallPipelineState,
    unifiedState: AdbUnifiedState,
    hapticsEnabled: Boolean,
    liveMirrorBytes: ByteArray?,
    onStopAndUndo: () -> Unit,
    onRetrySetup: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var expandEarlierSteps by rememberSaveable { mutableStateOf(false) }
    var showCommandsConsole by rememberSaveable { mutableStateOf(false) }
    var copiedFeedback by rememberSaveable { mutableStateOf(false) }

    // Trigger haptic buzz when pipeline finishes cleanly
    LaunchedEffect(pipeline.completedBuzzEventId) {
        if (pipeline.completedBuzzEventId > 0L && hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    BackHandler(enabled = true) {
        if (!pipeline.isRunning && !pipeline.isRollingBack) {
            onDismiss()
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (pipeline.overallPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(320),
        label = "making_clean_overall_progress"
    )

    val completedSteps = remember(pipeline.steps) {
        pipeline.steps.filter { it.status == CleanTvStepStatus.DONE || it.status == CleanTvStepStatus.AUTO_FIXED }
    }
    val remainingOrActiveSteps = remember(pipeline.steps) {
        pipeline.steps.filterNot { it.status == CleanTvStepStatus.DONE || it.status == CleanTvStepStatus.AUTO_FIXED }
    }

    val pillState = when {
        pipeline.isRunning || pipeline.isRollingBack -> AdbUnifiedState.WORKING_INSTALLING
        else -> unifiedState
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CleanBg)
            .testTag("cleantv_making_it_clean_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top centered status pill: "<Device> • Working"
        item {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CleanCardBg,
                    border = BorderStroke(1.dp, CleanCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        if (pillState == AdbUnifiedState.WORKING_INSTALLING) {
                            CleanTvSpinningRing(color = Color.White, size = 14.dp, strokeWidth = 1.8.dp)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (pipeline.isComplete) CleanSuccess else CleanAmber)
                            )
                        }
                        Text(
                            text = "${pipeline.deviceName}  •  ${if (pipeline.isRollingBack) "Restoring" else pillState.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Header: "Making it clean" + synced percentage + progress bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = when {
                            pipeline.isRollingBack -> "Putting it back"
                            pipeline.isComplete -> "All clean"
                            pipeline.isAborted -> "Undone safely"
                            else -> "Making it clean"
                        },
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "${pipeline.overallPercent}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = CleanMutedText,
                        modifier = Modifier.testTag("cleantv_overall_percent")
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(CleanCardBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (pipeline.isComplete) CleanSuccess else CleanAccentLink)
                    )
                }
            }
        }

        // Collapsible completed steps summary ("✓ N earlier steps")
        if (completedSteps.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { expandEarlierSteps = !expandEarlierSteps }
                            .padding(vertical = 4.dp)
                            .testTag("cleantv_earlier_steps_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Completed steps",
                                tint = CleanSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${completedSteps.size} earlier ${if (completedSteps.size == 1) "step" else "steps"}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Icon(
                            imageVector = if (expandEarlierSteps) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle earlier steps",
                            tint = CleanMutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(visible = expandEarlierSteps) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CleanCardBg)
                                .border(1.dp, CleanCardBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            completedSteps.forEach { st ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = CleanSuccess,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.title, style = MaterialTheme.typography.bodySmall, color = Color.White)
                                        if (st.detail.isNotBlank()) {
                                            Text(st.detail, style = MaterialTheme.typography.labelSmall, color = CleanMutedText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sequential active & upcoming steps (matching Screenshot 150746/150749)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                remainingOrActiveSteps.forEach { st ->
                    val isRunning = st.status == CleanTvStepStatus.RUNNING
                    val isFailed = st.status == CleanTvStepStatus.FAILED
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when {
                            isRunning -> CleanTvSpinningRing(color = Color.White, size = 16.dp, strokeWidth = 1.9.dp)
                            isFailed -> Icon(Icons.Filled.ErrorOutline, contentDescription = "Failed", tint = CleanDanger, modifier = Modifier.size(16.dp))
                            else -> Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(9.dp)
                                    .border(1.3.dp, CleanMutedText.copy(alpha = 0.5f), CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = st.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isRunning) FontWeight.SemiBold else FontWeight.Normal,
                                color = when {
                                    isRunning -> Color.White
                                    isFailed -> CleanDanger
                                    else -> CleanMutedText.copy(alpha = 0.72f)
                                }
                            )
                            if (st.detail.isNotBlank() && (isRunning || isFailed)) {
                                Text(
                                    text = st.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFailed) CleanDanger.copy(alpha = 0.9f) else CleanMutedText
                                )
                            }
                        }
                    }
                }
            }
        }

        // "Live from the TV" Mirror Preview Card (Ambient Golden-Orb Curtain + synced sub-progress)
        item {
            LiveFromTvMirrorCard(
                headline = pipeline.tvCurtainHeadline,
                syncedPercent = pipeline.tvCurtainPercent,
                restorePointReady = pipeline.restorePointCreated,
                liveMirrorBytes = liveMirrorBytes
            )
        }

        // Error or completion status box
        pipeline.errorMessage?.let { err ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CleanDanger.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CleanDanger.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Setup paused safely", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CleanDanger)
                        Text(err, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        Button(
                            onClick = onRetrySetup,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CleanPrimaryButtonBg, contentColor = CleanPrimaryButtonText),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Try again", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Expandable "SHOW COMMANDS" + "Copy as commands" ADB Pipeline Console
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showCommandsConsole = !showCommandsConsole },
                        modifier = Modifier.testTag("cleantv_show_commands_btn")
                    ) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = CleanAccentLink, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (showCommandsConsole) "HIDE COMMANDS" else "SHOW COMMANDS",
                            style = MaterialTheme.typography.labelLarge,
                            color = CleanAccentLink
                        )
                    }
                    TextButton(
                        onClick = {
                            val script = pipeline.commands.joinToString("\n") { it.command }
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("CleanYourTV ADB Commands", script))
                            copiedFeedback = true
                        },
                        modifier = Modifier.testTag("cleantv_copy_commands_btn")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = CleanMutedText, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (copiedFeedback) "Copied" else "Copy as commands",
                            style = MaterialTheme.typography.labelMedium,
                            color = CleanMutedText
                        )
                    }
                }

                AnimatedVisibility(visible = showCommandsConsole) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF0A0B10),
                        border = BorderStroke(1.dp, CleanCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pipeline.commands.forEach { entry ->
                                CommandConsoleRow(entry)
                            }
                        }
                    }
                }
            }
        }

        // Reassurance text & Stop and undo / Done controls
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (pipeline.isComplete) {
                        "Your clean home screen is ready on the TV."
                    } else {
                        "Keep the TV on. You can put the phone down; we'll buzz when it's time to look at the TV."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CleanMutedText,
                    textAlign = TextAlign.Center
                )

                if (pipeline.isComplete || pipeline.isAborted) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CleanPrimaryButtonBg,
                            contentColor = CleanPrimaryButtonText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("cleantv_making_done_btn")
                    ) {
                        Text("Back to Overview", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (pipeline.isRunning || (!pipeline.isAborted && pipeline.restorePointCreated)) {
                    TextButton(
                        onClick = onStopAndUndo,
                        enabled = !pipeline.isRollingBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cleantv_stop_and_undo_btn")
                    ) {
                        Text(
                            text = if (pipeline.isRollingBack) "Restoring from RESTORE POINT..." else "Stop and undo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun LiveFromTvMirrorCard(
    headline: String,
    syncedPercent: Int,
    restorePointReady: Boolean,
    liveMirrorBytes: ByteArray?
) {
    val transition = rememberInfiniteTransition(label = "tv_curtain_orb")
    val orbShift by transition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tv_curtain_orb_shift"
    )
    val animatedSub by animateFloatAsState(
        targetValue = (syncedPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(320),
        label = "tv_curtain_sub_pct"
    )
    val mirrorBitmap = remember(liveMirrorBytes) {
        liveMirrorBytes?.takeIf { it.isNotEmpty() }?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(214.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF040507))
            .border(1.dp, CleanCardBorder, RoundedCornerShape(22.dp))
            .testTag("cleantv_live_from_tv_card")
    ) {
        if (mirrorBitmap != null) {
            Image(
                bitmap = mirrorBitmap,
                contentDescription = "Live TV screen capture",
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Custom Canvas: floating dark TV UI cards + warm golden ambient orb glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val orbCenter = Offset(w * 0.70f + orbShift, h * 0.44f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CleanAmber.copy(alpha = 0.44f),
                        Color(0xFF8C5A1E).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = orbCenter,
                    radius = w * 0.34f
                ),
                radius = w * 0.34f,
                center = orbCenter
            )

            // Floating dark stylized TV cards
            val cardStroke = Stroke(width = 1.dp.toPx())
            rotate(degrees = -2.8f, pivot = Offset(w * 0.22f, h * 0.36f)) {
                drawRoundRect(
                    color = Color(0xFF12100E),
                    topLeft = Offset(w * 0.08f, h * 0.23f),
                    size = Size(w * 0.23f, h * 0.27f),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                drawRoundRect(
                    color = CleanAmber.copy(alpha = 0.35f),
                    topLeft = Offset(w * 0.08f, h * 0.23f),
                    size = Size(w * 0.23f, h * 0.27f),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = cardStroke
                )
            }
            rotate(degrees = 2.4f, pivot = Offset(w * 0.44f, h * 0.26f)) {
                drawRoundRect(
                    color = Color(0xFF151311),
                    topLeft = Offset(w * 0.35f, h * 0.18f),
                    size = Size(w * 0.14f, h * 0.17f),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                )
                drawRoundRect(
                    color = CleanAmber.copy(alpha = 0.28f),
                    topLeft = Offset(w * 0.35f, h * 0.18f),
                    size = Size(w * 0.14f, h * 0.17f),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = cardStroke
                )
            }
            rotate(degrees = -1.5f, pivot = Offset(w * 0.61f, h * 0.35f)) {
                drawRoundRect(
                    color = Color(0xFF1A1611),
                    topLeft = Offset(w * 0.52f, h * 0.24f),
                    size = Size(w * 0.18f, h * 0.22f),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                )
                drawRoundRect(
                    color = CleanAmber.copy(alpha = 0.42f),
                    topLeft = Offset(w * 0.52f, h * 0.24f),
                    size = Size(w * 0.18f, h * 0.22f),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = cardStroke
                )
            }
            drawCircle(
                color = Color(0xFFFFF2C6),
                radius = 3.2.dp.toPx(),
                center = orbCenter
            )
        }

        // Top overlay row: CLEAN YOUR TV label + "Live from the TV" badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CLEAN YOUR TV",
                fontSize = 9.sp,
                letterSpacing = 1.4.sp,
                color = Color.White.copy(alpha = 0.45f)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Text(
                    text = "Live from the TV",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Bottom overlay: RESTORE POINT pill + synchronized sub-progress bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (restorePointReady) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CleanAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CleanAmber.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = "Restore point ready",
                            tint = CleanAmber,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "RESTORE POINT",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = CleanAmber
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$syncedPercent%",
                    style = MaterialTheme.typography.labelSmall,
                    color = CleanMutedText
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedSub)
                        .height(3.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFA97028), CleanAmber, Color(0xFFFFE4A3))
                            )
                        )
                )
            }

            Text(
                text = "Keep the TV on. Your phone shows the details.",
                fontSize = 9.sp,
                color = CleanMutedText.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun CommandConsoleRow(entry: CleanTvCommandEntry) {
    val badgeColor = when (entry.status) {
        CleanTvCommandStatus.SUCCESS -> CleanSuccess
        CleanTvCommandStatus.FALLBACK_OK -> CleanAmber
        CleanTvCommandStatus.RUNNING -> CleanAccentLink
        CleanTvCommandStatus.ERROR -> CleanDanger
        CleanTvCommandStatus.PENDING -> CleanMutedText
    }
    val statusText = when (entry.status) {
        CleanTvCommandStatus.SUCCESS -> "ok"
        CleanTvCommandStatus.FALLBACK_OK -> "safe"
        CleanTvCommandStatus.RUNNING -> "run"
        CleanTvCommandStatus.ERROR -> "err"
        CleanTvCommandStatus.PENDING -> "wait"
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${entry.index + 1}.",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = CleanMutedText
            )
            Text(
                text = entry.command,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (entry.exitCode != null) "$statusText(${entry.exitCode})" else statusText,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = badgeColor
            )
        }
        if (entry.output.isNotBlank()) {
            Text(
                text = entry.output.take(120),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = CleanMutedText.copy(alpha = 0.78f),
                modifier = Modifier.padding(start = 18.dp)
            )
        }
    }
}
