package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.RestoreSnapshotEntity
import com.example.data.model.BoostSessionRecord
import com.example.data.model.TvHardwareTelemetry
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * TVCleanzer-inspired Before -> After Measured TV Boost Scorecard showing live TV free RAM gains.
 */
@Composable
fun BoostScorecardCard(
    latestBoost: BoostSessionRecord?,
    telemetry: TvHardwareTelemetry,
    isBusy: Boolean,
    onRunQuickBoost: () -> Unit,
    onRestoreAnimations: () -> Unit
) {
    val extended = LocalMyTvColors.current
    val strings = LocalAppStrings.current

    CartoonPopCard(borderColor = if (latestBoost != null) extended.success else extended.glowStart) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = extended.success)
                Text("TV Boost Scorecard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            if (latestBoost != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extended.success.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "+${latestBoost.freedRamMb} MB RAM",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = extended.success,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (latestBoost != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                extended.success.copy(alpha = 0.14f)
                            )
                        )
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.beforeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${latestBoost.beforeFreeRamMb} MB",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(Icons.Filled.ArrowForward, contentDescription = null, tint = extended.success)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.afterLabel, style = MaterialTheme.typography.labelSmall, color = extended.success)
                        Text(
                            "${latestBoost.afterFreeRamMb} MB",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.success
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            val ratio = (latestBoost.afterFreeRamMb.toFloat() / latestBoost.totalRamMb.coerceAtLeast(512).toFloat()).coerceIn(0.05f, 1f)
            LinearProgressIndicator(
                progress = { ratio },
                color = extended.success,
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                ScorePill(label = if (latestBoost.cacheTrimmed) "Cache Trimmed" else "RAM Checked", accent = extended.glowStart, modifier = Modifier.weight(1f))
                ScorePill(label = "Animations ${(1f / latestBoost.animationScale.coerceAtLeast(0.25f)).toInt()}x", accent = extended.success, modifier = Modifier.weight(1f))
                if (latestBoost.disabledCount > 0) {
                    ScorePill(label = "${latestBoost.disabledCount} Off", accent = extended.warning, modifier = Modifier.weight(0.75f))
                }
            }
        } else {
            val ramText = if (telemetry.totalRamMb > 0) "${telemetry.freeRamMb} / ${telemetry.totalRamMb} MB free" else "Connect TV to measure live RAM"
            Text(
                text = "Measures real TV free RAM before and after trimming caches & boosting animations 2x.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(ramText, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelLarge, color = extended.glowStart, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onRunQuickBoost,
                enabled = !isBusy,
                modifier = Modifier.weight(1.2f).testTag("quick_measured_boost_button")
            ) {
                Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Boost RAM & Cache")
            }
            OutlinedButton(
                onClick = onRestoreAnimations,
                enabled = !isBusy,
                modifier = Modifier.weight(0.95f).testTag("restore_animations_button")
            ) {
                Text(strings.restoreAnimations, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ScorePill(label: String, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/**
 * Combined Clean & Boost History with 1-tap "Undo everything", per-backup "Restore all", and "Restore animations".
 */
@Composable
fun UndoAndBoostHistoryCard(
    snapshots: List<RestoreSnapshotEntity>,
    boostHistory: List<BoostSessionRecord>,
    onUndoRestore: (RestoreSnapshotEntity) -> Unit,
    onRestoreAnimations: () -> Unit
) {
    val extended = LocalMyTvColors.current
    val strings = LocalAppStrings.current
    val fmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }

    CartoonPopCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.History, contentDescription = null, tint = extended.glowStart)
                Text("History & Undo (${snapshots.size + boostHistory.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            }
            snapshots.firstOrNull()?.let { latestSnap ->
                FilledTonalButton(
                    onClick = { onUndoRestore(latestSnap) },
                    modifier = Modifier.testTag("undo_everything_latest_button")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.undoEverything)
                }
            }
        }

        if (boostHistory.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            boostHistory.take(3).forEach { rec ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${rec.tvName} • ${rec.beforeFreeRamMb}→${rec.afterFreeRamMb} MB", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${rec.timestamp} • +${rec.freedRamMb}MB freed • ${rec.disabledCount} off", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("+${rec.freedRamMb}MB", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelLarge, color = extended.success, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (snapshots.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            snapshots.take(4).forEach { snap ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Backup #${snap.id} • ${snap.tvName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(fmt.format(Date(snap.createdAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { onUndoRestore(snap) }) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restore all")
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = onRestoreAnimations,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("${strings.restoreAnimations} (1.0x Stock)")
        }
    }
}
