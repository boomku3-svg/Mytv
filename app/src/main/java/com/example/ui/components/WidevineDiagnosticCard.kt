package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.adb.StreamingCapabilityItem
import com.example.adb.WidevineDiagnosticReport
import com.example.adb.WidevineSecurityLevel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors

/**
 * Custom-drawn geometric Widevine DRM shield emblem with smooth idle pulse / scan animation.
 * Replaces generic Unicode icons with crisp vector lighting cohesive with Rescue MyTV's UI.
 */
@Composable
fun WidevineShieldBadge(
    level: WidevineSecurityLevel?,
    isScanning: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "widevine_shield_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 650 else 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val revealScale by animateFloatAsState(
        targetValue = if (isScanning) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
        label = "reveal_scale"
    )
    val description = when {
        isScanning -> "Scanning Widevine DRM security level"
        level == WidevineSecurityLevel.L1 -> "Widevine L1 hardware shield verified"
        level == WidevineSecurityLevel.L2 -> "Widevine L2 partial hardware shield"
        level == WidevineSecurityLevel.L3 -> "Widevine L3 software-only shield"
        level == WidevineSecurityLevel.UNAVAILABLE -> "Widevine DRM unavailable"
        else -> "Widevine DRM not scanned yet"
    }

    Box(
        modifier = modifier
            .size(56.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = revealScale
                    scaleY = revealScale
                }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Subtle ambient aura ring
            drawCircle(
                color = accentColor.copy(alpha = if (isScanning) 0.24f else 0.14f),
                radius = (w * 0.44f) * pulseScale,
                center = Offset(cx, cy)
            )

            // Shield silhouette path
            val shield = Path().apply {
                moveTo(cx, h * 0.11f)
                lineTo(w * 0.83f, h * 0.23f)
                lineTo(w * 0.80f, h * 0.56f)
                quadraticTo(w * 0.75f, h * 0.79f, cx, h * 0.91f)
                quadraticTo(w * 0.25f, h * 0.79f, w * 0.20f, h * 0.56f)
                lineTo(w * 0.17f, h * 0.23f)
                close()
            }

            drawPath(
                path = shield,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.28f),
                        accentColor.copy(alpha = 0.12f)
                    )
                )
            )
            drawPath(
                path = shield,
                color = accentColor,
                style = Stroke(width = w * 0.055f, join = StrokeJoin.Round)
            )

            // Inner geometric state mark
            val strokeW = w * 0.06f
            when (level) {
                WidevineSecurityLevel.L1 -> {
                    val check = Path().apply {
                        moveTo(w * 0.36f, h * 0.52f)
                        lineTo(w * 0.46f, h * 0.62f)
                        lineTo(w * 0.65f, h * 0.41f)
                    }
                    drawPath(
                        path = check,
                        color = accentColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                WidevineSecurityLevel.L3 -> {
                    // Clean lock silhouette representing software-only DRM cap
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(w * 0.36f, h * 0.50f),
                        size = Size(w * 0.28f, h * 0.21f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.41f, h * 0.36f),
                        size = Size(w * 0.18f, h * 0.22f),
                        style = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
                    )
                }
                WidevineSecurityLevel.L2 -> {
                    // Layered half-fill bars
                    drawLine(
                        color = accentColor,
                        start = Offset(w * 0.36f, h * 0.45f),
                        end = Offset(w * 0.64f, h * 0.45f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accentColor.copy(alpha = 0.65f),
                        start = Offset(w * 0.36f, h * 0.59f),
                        end = Offset(w * 0.56f, h * 0.59f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
                WidevineSecurityLevel.UNAVAILABLE -> {
                    drawLine(
                        color = accentColor,
                        start = Offset(w * 0.39f, h * 0.41f),
                        end = Offset(w * 0.61f, h * 0.63f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(w * 0.61f, h * 0.41f),
                        end = Offset(w * 0.39f, h * 0.63f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
                else -> {
                    // Clean horizontal scanner bar
                    val barY = if (isScanning) h * (0.38f + 0.24f * (pulseScale - 0.94f) / 0.14f) else h * 0.50f
                    drawLine(
                        color = accentColor,
                        start = Offset(w * 0.35f, barY),
                        end = Offset(w * 0.65f, barY),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidevineDiagnosticCard(
    report: WidevineDiagnosticReport?,
    isScanning: Boolean,
    isTvConnected: Boolean,
    onScanTvOverAdb: () -> Unit,
    onScanLocalDevice: () -> Unit,
    onReportCopied: () -> Unit
) {
    val extended = LocalMyTvColors.current
    val clipboard = LocalClipboardManager.current
    var showGuidance by rememberSaveable(report?.securityLevel) {
        mutableStateOf(report?.securityLevel == WidevineSecurityLevel.L3)
    }

    val accentColor = when (report?.securityLevel) {
        WidevineSecurityLevel.L1 -> extended.success
        WidevineSecurityLevel.L2, WidevineSecurityLevel.L3 -> extended.warning
        WidevineSecurityLevel.UNAVAILABLE -> extended.danger
        else -> extended.glowStart
    }

    CartoonPopCard(borderColor = accentColor) {
        // Header row with custom animated shield badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WidevineShieldBadge(
                level = report?.securityLevel,
                isScanning = isScanning,
                accentColor = accentColor
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Widevine DRM & Playback Diagnostic",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Checks real L1/L3 level, HDCP, System ID, TEE & bootloader state (read-only).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Dual scan actions: connected TV via ADB or local device via MediaDrm API
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onScanTvOverAdb,
                enabled = !isScanning,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("scan_hardware_drm_btn")
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text("Scan TV Spec", fontWeight = FontWeight.Bold)
            }

            FilledTonalButton(
                onClick = onScanLocalDevice,
                enabled = !isScanning,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("scan_local_widevine_btn")
            ) {
                Icon(Icons.Filled.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Scan This Device", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (report == null) {
            // Honest empty state before first scan
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Filled.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isTvConnected) {
                            "Not scanned yet. Tap Scan TV Spec to inspect your connected TV's real Widevine DRM certificate, or Scan This Device to check the current device."
                        } else {
                            "No TV connected yet. You can tap Scan This Device right now to check Widevine locally, or connect your TV over Wi-Fi ADB first."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Verdict banner with color-coded level & scan source
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = report.securityLevel.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = report.scanSource.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = when (report.securityLevel) {
                            WidevineSecurityLevel.L1 -> "Hardware TEE key verified. DRM apps can stream HD / 4K if certified by the provider."
                            WidevineSecurityLevel.L2 -> "Partial hardware DRM detected. Most streaming apps still restrict playback to SD."
                            WidevineSecurityLevel.L3 -> "Software-only DRM detected. Non-DRM apps like YouTube still play HD/4K, while DRM apps cap at SD."
                            WidevineSecurityLevel.UNAVAILABLE -> "Widevine DRM scheme is not available on this device."
                            WidevineSecurityLevel.UNKNOWN -> "TV returned restricted DRM details over ADB. Run Scan This Device directly on the TV for an exact MediaDrm check."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (report.deviceLabel.isNotBlank() || report.scannedAtLabel.isNotBlank()) {
                        Text(
                            text = listOfNotNull(
                                report.deviceLabel.takeIf { it.isNotBlank() },
                                report.scannedAtLabel.takeIf { it.isNotBlank() }?.let { "Scanned $it" }
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = JetBrainsMonoFamily
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Technical key-value grid
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "DRM & Security Properties",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    DrmPropertyRow("Vendor / Version", "${report.vendor} • ${report.version}")
                    DrmPropertyRow("System ID", report.systemId)
                    DrmPropertyRow("HDCP Max / Live", "${report.maxHdcpLevel} / ${report.currentHdcpLevel}")
                    DrmPropertyRow("Max Sessions", report.maxNumberOfSessions)
                    DrmPropertyRow("DRM Service", report.drmServiceStatus)
                    DrmPropertyRow("TEE / HAL Lib", report.drmHalAndLibStatus)
                    DrmPropertyRow("Verified Boot", report.verifiedBootState)
                    DrmPropertyRow("Bootloader Lock", report.bootloaderLockState)
                    DrmPropertyRow("Build Tags", report.buildTags)
                    DrmPropertyRow("First API Level", report.firstApiLevel)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Streaming resolution expectations matrix
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Streaming App Resolution Matrix",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    report.capabilities.forEach { item ->
                        StreamingCapabilityRow(item)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Expandable honest guidance panel tailored to detected level (factory L3 focus)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showGuidance = !showGuidance }
                    .testTag("widevine_guidance_toggle")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (report.securityLevel) {
                                    WidevineSecurityLevel.L3 -> "Why Factory L3 Cannot Become L1"
                                    WidevineSecurityLevel.L1 -> "L1 Certification & 4K Playback Tips"
                                    else -> "About Widevine L1 vs L3 Hardware"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Icon(
                            imageVector = if (showGuidance) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (showGuidance) "Collapse guidance" else "Expand guidance",
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = showGuidance,
                        enter = expandVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 350f)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring(dampingRatio = 0.9f, stiffness = 380f)) + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (report.securityLevel) {
                                WidevineSecurityLevel.L3 -> {
                                    GuidancePoint("No app, script, or ADB command can turn factory Widevine L3 into L1. L1 requires a Google-certified hardware keybox sealed inside the chipset TEE at the factory.")
                                    GuidancePoint("Avoid APKs or scripts claiming to unlock L1 — they cannot pass server-side DRM checks and can break streaming apps or harm your TV.")
                                    GuidancePoint("Best legal solution for Full HD / 4K Netflix & Prime Video: plug in an L1-certified streaming stick (e.g., Fire TV Stick 4K, Google TV Streamer / Chromecast, Xiaomi TV Box, or Apple TV) via HDMI.")
                                    GuidancePoint("Non-DRM apps like YouTube and local USB/media players still run at full 1080p/4K using the TV's own video decoder.")
                                }
                                WidevineSecurityLevel.L1 -> {
                                    GuidancePoint("Your device already reports Widevine L1. Keep the bootloader locked and install official firmware updates to preserve L1 certification.")
                                    GuidancePoint("For 4K HDR playback, ensure your HDMI cable and display port support HDCP 2.2 and your streaming plan includes Ultra HD.")
                                }
                                else -> {
                                    GuidancePoint("Widevine L1 depends on factory hardware TEE provisioning and a locked bootloader. Software alone cannot create L1 keys.")
                                    GuidancePoint("If ADB returned restricted details, sideload Rescue MyTV on the TV and tap Scan This Device for a direct Android MediaDrm readout.")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Copy plain-text diagnostic report
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(report.toPlainTextSummary()))
                    onReportCopied()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("copy_widevine_report_btn")
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy Diagnostic Report", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DrmPropertyRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f)
        )
    }
}

@Composable
private fun StreamingCapabilityRow(item: StreamingCapabilityItem) {
    val extended = LocalMyTvColors.current
    val badgeColor = if (item.isCappedByL3) extended.warning else extended.success

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = item.appName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${item.protectionType} • ${item.note}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            color = badgeColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
        ) {
            Text(
                text = item.maxResolution,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun GuidancePoint(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
