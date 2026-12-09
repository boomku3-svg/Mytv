package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onDismiss: () -> Unit
) {
    if (!state.isVisible) return
    val extended = LocalMyTvColors.current
    val previewBitmap = remember(liveMirrorBytes) {
        liveMirrorBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

    Dialog(
        onDismissRequest = { if (!state.isRunning && !state.awaitingLauncherConfirmation) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, extended.glowStart.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.awaitingLauncherConfirmation) "Can you see your new TV Home?"
                            else if (state.isComplete) "All Clean Complete!"
                            else "All Clean • CleanYourTV Engine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = state.repoSourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!state.isRunning && !state.awaitingLauncherConfirmation) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close All Clean")
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.currentStepTitle.ifBlank { "Preparing..." },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${state.progressPercent}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.glowStart
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusCounterBadge("Bloat Off: ${state.disabledCount}", extended.success)
                        StatusCounterBadge("Auto-Fixed: ${state.autoFixCount}", extended.glowStart)
                        if (state.beforeRamMb > 0) {
                            StatusCounterBadge("RAM: ${state.beforeRamMb}→${state.afterRamMb.coerceAtLeast(state.beforeRamMb)}MB", extended.glowEnd)
                        }
                    }
                }

                if (state.awaitingLauncherConfirmation) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.glowStart.copy(alpha = 0.12f),
                        border = BorderStroke(1.5.dp, extended.glowStart),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Safety Watchdog: ${state.watchdogSecondsRemaining}s left",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = extended.warning
                                )
                                IconButton(onClick = onRefreshPreview, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh TV preview", modifier = Modifier.size(18.dp))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF070B12)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewBitmap != null) {
                                    Image(
                                        bitmap = previewBitmap,
                                        contentDescription = "Live TV Screen Verification",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text("Capturing live TV screen...", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                                }
                            }
                            Text(
                                text = "Look at your TV. If you don't confirm before the timer hits 0, My TV automatically restores your original home screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onConfirmLauncherVisible,
                                    modifier = Modifier.weight(1.2f).testTag("all_clean_confirm_yes")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Yes, I see it", fontWeight = FontWeight.ExtraBold)
                                }
                                OutlinedButton(
                                    onClick = onStopAndUndo,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.danger),
                                    modifier = Modifier.weight(1f).testTag("all_clean_undo_no")
                                ) {
                                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("No, put it back")
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(min = 180.dp, max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.steps, key = { it.index }) { step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (step.status) {
                                AllCleanStepStatus.RUNNING -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                AllCleanStepStatus.DONE -> Icon(Icons.Filled.CheckCircle, contentDescription = "Done", tint = extended.success, modifier = Modifier.size(18.dp))
                                AllCleanStepStatus.AUTO_FIXED -> Icon(Icons.Filled.AutoFixHigh, contentDescription = "Auto-fixed", tint = extended.glowStart, modifier = Modifier.size(18.dp))
                                AllCleanStepStatus.FAILED -> Icon(Icons.Filled.ErrorOutline, contentDescription = "Failed", tint = extended.danger, modifier = Modifier.size(18.dp))
                                else -> Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = "Pending", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${step.index + 1}. ${step.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (step.detail.isNotBlank()) {
                                    Text(
                                        text = step.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                step.autoFixNote?.let { fixNote ->
                                    Text(
                                        text = "Auto-Fix: $fixNote",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extended.glowStart,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (state.logs.isNotEmpty()) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Icon(Icons.Filled.Terminal, contentDescription = null, tint = extended.glowStart, modifier = Modifier.size(16.dp))
                                Text("Live Process Logs (${state.logs.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF070B12))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                state.logs.take(28).forEach { log ->
                                    val color = when {
                                        log.isAutoFix -> extended.glowStart
                                        log.isError -> extended.danger
                                        else -> extended.success
                                    }
                                    Text(
                                        text = "[${log.timestamp}] ${log.tag}: ${log.message}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = color
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (state.isRunning) {
                        OutlinedButton(
                            onClick = onStopAndUndo,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.danger),
                            modifier = Modifier.fillMaxWidth().testTag("all_clean_stop_undo")
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stop and Undo", fontWeight = FontWeight.Bold)
                        }
                    } else if (!state.awaitingLauncherConfirmation) {
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().testTag("all_clean_done_close")
                        ) {
                            Text("Done", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCounterBadge(text: String, color: Color) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
