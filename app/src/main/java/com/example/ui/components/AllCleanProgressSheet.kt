package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.adb.AllCleanStepStatus
import com.example.adb.AllCleanUiState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors

@Composable
fun AllCleanProgressDialog(
    state: AllCleanUiState,
    liveMirrorBytes: ByteArray?,
    onConfirmLauncherVisible: () -> Unit,
    onStopAndUndo: () -> Unit,
    onRefreshPreview: () -> Unit,
    onConfirmSignatureReinstall: () -> Unit = {},
    onDismissSignatureConflict: () -> Unit = {},
    onRetryWithAutoFix: () -> Unit = {},
    onVerifyAfterReboot: () -> Unit = {},
    onDismiss: () -> Unit
) {
    if (!state.isVisible) return
    val extended = LocalMyTvColors.current
    val clipboardManager = LocalClipboardManager.current
    var showLogsDrawer by rememberSaveable { mutableStateOf(false) }
    var copiedLogs by remember { mutableStateOf(false) }
    val stepListState = rememberLazyListState()
    val logListState = rememberLazyListState()

    val hasErrorOrAutoFix = state.failedReason != null ||
        state.autoFixCount > 0 ||
        state.signatureConflictPackage != null ||
        state.autoRollbackPerformed ||
        state.logs.any { it.isError || it.isAutoFix }

    // User-confirmed policy: auto-expand Live ADB & Auto-Fix Logs whenever an error or Auto-Fix occurs
    LaunchedEffect(hasErrorOrAutoFix) {
        if (hasErrorOrAutoFix) {
            showLogsDrawer = true
        }
    }

    val previewBitmap = remember(liveMirrorBytes) {
        liveMirrorBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (state.progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "phone_clean_progress"
    )

    // Auto-scroll active step into view
    val activeIdx = state.steps.indexOfFirst { it.status == AllCleanStepStatus.RUNNING }
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            runCatching { stepListState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
        }
    }
    LaunchedEffect(state.logs.size, showLogsDrawer) {
        if (showLogsDrawer && state.logs.isNotEmpty()) {
            runCatching { logListState.animateScrollToItem(state.logs.lastIndex) }
        }
    }

    Dialog(
        onDismissRequest = { if (!state.isRunning && !state.awaitingLauncherConfirmation) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("all_clean_progress_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF07080B),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Centered Pill ("Bedroom TV · Working") matching CleanYourTV Phone UI
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF14171F),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when {
                                state.isRunning -> CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.8.dp,
                                    color = Color(0xFFE7C77E)
                                )
                                state.awaitingLauncherConfirmation -> Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE7C77E))
                                )
                                state.failedReason != null -> Icon(
                                    Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = extended.danger,
                                    modifier = Modifier.size(14.dp)
                                )
                                else -> Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF4ADE80),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            val statusWord = when {
                                state.isRunning -> "Working"
                                state.awaitingLauncherConfirmation -> "Verify TV"
                                state.signatureConflictPackage != null -> "Confirm"
                                state.autoRollbackPerformed -> "Restored"
                                state.failedReason != null -> "Failed"
                                else -> "Clean"
                            }
                            Text(
                                text = "${state.tvDisplayName}  ·  $statusWord",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD8DEE9),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!state.isRunning && !state.awaitingLauncherConfirmation) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.align(Alignment.CenterEnd).size(34.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFF8C93A4))
                        }
                    }
                }

                // Headline Row: "Making it clean" + "XX%" + Hairline Warm-Gold Progress Bar
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = when {
                                state.awaitingLauncherConfirmation -> "Can you see it?"
                                state.signatureConflictPackage != null -> "Signature conflict"
                                state.autoRollbackPerformed -> "Safely restored"
                                state.failedReason != null -> "Action failed"
                                state.isComplete -> "Your TV is clean"
                                else -> "Making it clean"
                            },
                            color = when {
                                state.signatureConflictPackage != null -> Color(0xFFE7C77E)
                                state.failedReason != null -> extended.danger
                                else -> Color.White
                            },
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Light,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.progressPercent}%",
                            color = Color(0xFFA7B0C0),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceIn(0.01f, 1f))
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFC5963F), Color(0xFFFFE29A))
                                    )
                                )
                        )
                    }
                }

                // GitHub Repo Badge + Quick Counters Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF12151C),
                        border = BorderStroke(1.dp, Color(0xFFE7C77E).copy(alpha = 0.28f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = null, tint = Color(0xFFE7C77E), modifier = Modifier.size(14.dp))
                            Text(
                                text = state.repoSourceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE7C77E),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (state.autoFixCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFE7C77E).copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = Color(0xFFE7C77E), modifier = Modifier.size(13.dp))
                                Text(
                                    text = "${state.autoFixCount} Fixed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE7C77E),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Resolved Launcher Source + Package Chip (real APK identity, never placeholder)
                if (state.resolvedLauncherPackage.isNotBlank() || state.launcherSourceLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF101722),
                        border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.launcherSourceLabel.ifBlank { "Launcher APK" },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF93C5FD),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = state.resolvedLauncherPackage,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = Color(0xFFD8DEE9),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Signature Mismatch Confirmation Card (INSTALL_FAILED_UPDATE_INCOMPATIBLE)
                state.signatureConflictPackage?.let { conflictPkg ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1A1610),
                        border = BorderStroke(1.dp, Color(0xFFE7C77E).copy(alpha = 0.72f)),
                        modifier = Modifier.fillMaxWidth().testTag("all_clean_signature_conflict_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = Color(0xFFE7C77E),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Signature mismatch on $conflictPkg",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFFFFE29A),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "An existing version of $conflictPkg on your TV was signed with a different key (INSTALL_FAILED_UPDATE_INCOMPATIBLE). Your pre-change Restore Point is saved — confirm to safely uninstall and reinstall only this launcher package.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD8DEE9)
                            )
                            state.signatureConflictDetail?.takeIf { it.isNotBlank() }?.let { rawDetail ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0B0D12),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                                ) {
                                    Text(
                                        text = rawDetail.take(360),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = Color(0xFFE7C77E),
                                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onConfirmSignatureReinstall,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE7C77E),
                                        contentColor = Color(0xFF07080B)
                                    ),
                                    modifier = Modifier.weight(1.25f).testTag("all_clean_confirm_sig_reinstall_btn")
                                ) {
                                    Text("Uninstall & Reinstall", fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onDismissSignatureConflict,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier.weight(0.75f).testTag("all_clean_dismiss_sig_conflict_btn")
                                ) {
                                    Text("Cancel", color = Color(0xFFD8DEE9), maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Honest Error Banner (never fake success!)
                if (state.signatureConflictPackage == null) {
                    state.failedReason?.let { errText ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = extended.danger.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, extended.danger.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth().testTag("all_clean_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = extended.danger, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (state.autoRollbackPerformed) {
                                            "Auto-restored stock TV Home safely"
                                        } else {
                                            "Pipeline stopped safely (stock TV unchanged)"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extended.danger,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(errText, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFD6D6))
                                }
                            }
                        }
                    }
                }

                // 150-Second Safety Watchdog & Live TV Preview Verification Card
                if (state.awaitingLauncherConfirmation) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF12161F),
                        border = BorderStroke(1.dp, Color(0xFFE7C77E).copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, tint = Color(0xFFE7C77E), modifier = Modifier.size(18.dp))
                                    Text(
                                        "Look at your TV screen",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Auto-undo in ${state.watchdogSecondsRemaining}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFE7C77E),
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = onRefreshPreview,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("all_clean_refresh_preview_btn")
                                    ) {
                                        Icon(
                                            Icons.Filled.Refresh,
                                            contentDescription = "Refresh TV Preview",
                                            tint = Color(0xFFE7C77E),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (previewBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black)
                                ) {
                                    Image(
                                        bitmap = previewBitmap,
                                        contentDescription = "Live TV Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                TextButton(onClick = onRefreshPreview) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Capture Live TV Preview", color = Color(0xFFE7C77E))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onConfirmLauncherVisible,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4ADE80), contentColor = Color.Black),
                                    modifier = Modifier.weight(1f).testTag("all_clean_confirm_yes_btn")
                                ) {
                                    Text("Yes, I see it", fontWeight = FontWeight.ExtraBold)
                                }
                                OutlinedButton(
                                    onClick = onStopAndUndo,
                                    border = BorderStroke(1.dp, extended.danger.copy(alpha = 0.7f)),
                                    modifier = Modifier.weight(1f).testTag("all_clean_undo_no_btn")
                                ) {
                                    Text("No, put it back", color = extended.danger, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // CleanYourTV-Style Vertical Step Checklist (exact visual rhythm of the screenshot!)
                LazyColumn(
                    state = stepListState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.steps, key = { it.index }) { step ->
                        val isDone = step.status == AllCleanStepStatus.DONE || step.status == AllCleanStepStatus.AUTO_FIXED
                        val isRunning = step.status == AllCleanStepStatus.RUNNING
                        val isFailed = step.status == AllCleanStepStatus.FAILED

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(top = 2.dp).size(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                when (step.status) {
                                    AllCleanStepStatus.DONE -> Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Done",
                                        tint = Color(0xFF4ADE80),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    AllCleanStepStatus.AUTO_FIXED -> Icon(
                                        Icons.Filled.AutoFixHigh,
                                        contentDescription = "Auto-Fixed",
                                        tint = Color(0xFFE7C77E),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    AllCleanStepStatus.RUNNING -> CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFFE7C77E)
                                    )
                                    AllCleanStepStatus.FAILED -> Icon(
                                        Icons.Filled.ErrorOutline,
                                        contentDescription = "Failed",
                                        tint = extended.danger,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    else -> Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .border(1.4.dp, Color(0xFF565E70), CircleShape)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when {
                                            isRunning -> Color.White
                                            isDone -> Color(0xFFCBD2DF)
                                            isFailed -> extended.danger
                                            else -> Color(0xFF7B8394)
                                        },
                                        fontWeight = if (isRunning) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (step.status == AllCleanStepStatus.AUTO_FIXED) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFE7C77E).copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "Auto-Fix",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFE7C77E),
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (step.detail.isNotBlank() && (isRunning || isFailed || step.status == AllCleanStepStatus.AUTO_FIXED)) {
                                    Text(
                                        text = step.autoFixNote ?: step.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isFailed) extended.danger else Color(0xFF8E97A8),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Expandable Live ADB & Auto-Fix Terminal Log Drawer
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0E1117),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLogsDrawer = !showLogsDrawer }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("all_clean_toggle_logs_btn"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Terminal, contentDescription = null, tint = Color(0xFFE7C77E), modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Live ADB & Auto-Fix Logs (${state.logs.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFCBD2DF),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (state.logs.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            val dump = state.logs.joinToString("\n") { line ->
                                                val exitSuffix = line.exitCode?.let { " [exit=$it]" } ?: ""
                                                "[${line.timestamp}] ${line.tag}$exitSuffix: ${line.message}"
                                            }
                                            clipboardManager.setText(AnnotatedString(dump))
                                            copiedLogs = true
                                        },
                                        modifier = Modifier.testTag("all_clean_copy_logs_btn")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy logs", tint = Color(0xFFE7C77E), modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (copiedLogs) "Copied" else "Copy", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE7C77E))
                                    }
                                }
                                Icon(
                                    imageVector = if (showLogsDrawer) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                    contentDescription = "Toggle logs",
                                    tint = Color(0xFF8C93A4),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = showLogsDrawer) {
                            LazyColumn(
                                state = logListState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(state.logs, key = { it.id }) { line ->
                                    val color = when {
                                        line.isAutoFix -> Color(0xFFE7C77E)
                                        line.isError -> extended.danger
                                        else -> Color(0xFF6EE7B7)
                                    }
                                    val exitTag = line.exitCode?.let { " [exit=$it]" } ?: ""
                                    Text(
                                        text = "[${line.timestamp}] ${line.tag}$exitTag: ${line.message}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = color
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Footer Action: "Stop and undo" (matching exact CleanYourTV screenshot) or "Done"
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isRunning || state.awaitingLauncherConfirmation) {
                        TextButton(
                            onClick = onStopAndUndo,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("all_clean_stop_undo_btn")
                        ) {
                            Text(
                                text = "Stop and undo",
                                color = Color(0xFFD8DEE9),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else if (state.failedReason != null && state.signatureConflictPackage == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(0.7f).height(48.dp).testTag("all_clean_done_btn")
                            ) {
                                Text("Close", color = Color(0xFFD8DEE9), fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = onRetryWithAutoFix,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE7C77E),
                                    contentColor = Color(0xFF07080B)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1.3f).height(48.dp).testTag("all_clean_autofix_retry_btn")
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Auto-Fix & Retry", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (state.isComplete && state.failedReason == null) {
                                OutlinedButton(
                                    onClick = onVerifyAfterReboot,
                                    border = BorderStroke(1.dp, Color(0xFFE7C77E).copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1.1f).height(48.dp).testTag("all_clean_verify_reboot_btn")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color(0xFFE7C77E), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Reboot Check", color = Color(0xFFE7C77E), fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE7C77E),
                                    contentColor = Color(0xFF07080B)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("all_clean_done_btn")
                            ) {
                                Text("Done", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
