package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMyTvColors

/**
 * CleanYourTV-style 3-step guided header: 1 Connect -> 2 Analyse -> 3 Clean.
 */
@Composable
fun GuidedThreeStepStepper(
    currentStep: Int,
    onStepTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMyTvColors.current
    val steps = listOf(1 to "Connect", 2 to "Analyse", 3 to "Clean")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        steps.forEachIndexed { idx, (stepNum, label) ->
            val isDone = stepNum < currentStep
            val isActive = stepNum == currentStep
            val pillColor = when {
                isActive -> extended.glowStart.copy(alpha = 0.18f)
                isDone -> extended.success.copy(alpha = 0.14f)
                else -> Color.Transparent
            }
            val borderColor = when {
                isActive -> extended.glowStart
                isDone -> extended.success.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
            val badgeBg = when {
                isActive -> extended.glowStart
                isDone -> extended.success
                else -> MaterialTheme.colorScheme.surfaceVariant
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = pillColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onStepTap(stepNum) }
                    .testTag("wizard_step_$stepNum")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color(0xFF04100B),
                                modifier = Modifier.size(13.dp)
                            )
                        } else {
                            Text(
                                text = "$stepNum",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isActive) Color(0xFF04100B) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isActive || isDone) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (idx < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .height(1.5.dp)
                        .background(
                            if (stepNum < currentStep) extended.success.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                )
            }
        }
    }
}

/**
 * Smart Wi-Fi Guard card when phone is off Wi-Fi or on cellular data.
 */
@Composable
fun SmartWifiGuardCard(
    onOpenWifiSettings: () -> Unit,
    onCheckAgain: () -> Unit
) {
    val extended = LocalMyTvColors.current
    CartoonPopCard(borderColor = extended.warning) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extended.warning.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WifiOff,
                    contentDescription = "Wi-Fi disconnected",
                    tint = extended.warning,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Phone and TV must be on the same Wi-Fi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Connect this phone to the exact same home Wi-Fi router as your Android TV to auto-detect it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onOpenWifiSettings,
                modifier = Modifier.weight(1f).testTag("open_wifi_settings_button")
            ) {
                Text("Open Wi-Fi settings")
            }
            OutlinedButton(
                onClick = onCheckAgain,
                modifier = Modifier.weight(1f).testTag("wifi_recheck_button")
            ) {
                Text("Look again")
            }
        }
    }
}

/**
 * CleanYourTV-style visual 3-slide TV pairing guide with animated schematic diagram.
 */
@Composable
fun VisualTvOnboardingCard(
    brandName: String,
    isScanning: Boolean,
    onOpenWirelessPairing: () -> Unit,
    onOpenFullGuide: () -> Unit
) {
    val extended = LocalMyTvColors.current
    var slideIndex by rememberSaveable { mutableIntStateOf(0) }

    val slides = listOf(
        Triple(
            "Step 1 of 3",
            "On your TV, open Settings > Device Preferences > About. Press OK on \"Build\" 7 times until it says \"You are now a developer\".",
            "Build • • • • • • •"
        ),
        Triple(
            "Step 2 of 3",
            "Go back one screen to Developer Options and turn ON \"USB Debugging\" (or \"Network / Wireless Debugging\" on Android 11–14 TVs).",
            "Network Debugging  [ ON ]"
        ),
        Triple(
            "Step 3 of 3",
            "Tap Auto-Scan TV (or 6-Digit Pairing below). On your TV screen, tick \"Always allow from this computer\" and press OK.",
            "Always allow  [ OK ]"
        )
    )
    val (stepLabel, detailText, diagramHighlight) = slides[slideIndex]

    CartoonPopCard(borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)) {
        Text(
            text = "Let the phone in",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Pick up your $brandName remote — takes about a minute once.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        // Schematic TV Screen Diagram
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0A0D14))
                .border(1.5.dp, Color(0xFF232C3D), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth(0.45f).height(6.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF273142)))
                Box(modifier = Modifier.fillMaxWidth(0.55f).height(6.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1F2736)))
                Box(modifier = Modifier.fillMaxWidth(0.40f).height(6.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1F2736)))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extended.glowStart.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, extended.glowStart)
                ) {
                    Text(
                        text = diagramHighlight,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = extended.glowStart,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(stepLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        Text(detailText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { i ->
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (i == slideIndex) 22.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (i == slideIndex) extended.glowStart else MaterialTheme.colorScheme.outlineVariant)
                            .clickable { slideIndex = i }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (slideIndex > 0) {
                    TextButton(onClick = { slideIndex-- }) { Text("Back") }
                }
                TextButton(
                    onClick = { slideIndex = (slideIndex + 1) % 3 },
                    modifier = Modifier.testTag("onboarding_next_slide_button")
                ) {
                    Text(if (slideIndex < 2) "Next" else "Restart")
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isScanning) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = extended.glowStart)
                    Text("Waiting for the TV...", style = MaterialTheme.typography.labelMedium, color = extended.glowStart)
                } else {
                    TextButton(onClick = onOpenFullGuide) {
                        Text("Brand-specific guide")
                    }
                }
            }
            FilledTonalButton(
                onClick = onOpenWirelessPairing,
                modifier = Modifier.testTag("open_wireless_pairing_button")
            ) {
                Icon(Icons.Filled.Pin, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("6-Digit Pair")
            }
        }
    }
}

/**
 * Android 11-14 Wireless Debugging 6-Digit Pairing & Custom Port dialog.
 */
@Composable
fun WirelessPairingDialog(
    initialIp: String,
    onDismiss: () -> Unit,
    onConnectWireless: (ip: String, connectPort: Int, pairingCode: String) -> Unit
) {
    var ip by rememberSaveable { mutableStateOf(initialIp) }
    var portText by rememberSaveable { mutableStateOf("") }
    var pairingCode by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Android 11–14 Wireless Pairing", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "On your TV: Settings > Developer Options > Wireless Debugging. Enter the IP address, dynamic port shown on TV, and optional 6-digit pairing code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = ip,
                    onValueChange = { ip = it },
                    label = { Text("TV IP Address") },
                    placeholder = { Text("192.168.1.42") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wireless_pair_ip_input")
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Wireless Port (from TV screen)") },
                    placeholder = { Text("e.g. 37421 or 5555") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("wireless_pair_port_input")
                )
                OutlinedTextField(
                    value = pairingCode,
                    onValueChange = { pairingCode = it.filter(Char::isDigit).take(6) },
                    label = { Text("6-Digit Pairing Code (optional)") },
                    placeholder = { Text("123456") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("wireless_pair_code_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPort = portText.toIntOrNull() ?: 5555
                    onConnectWireless(ip, parsedPort, pairingCode)
                    onDismiss()
                },
                modifier = Modifier.testTag("wireless_pair_confirm_button")
            ) {
                Text("Pair & Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
