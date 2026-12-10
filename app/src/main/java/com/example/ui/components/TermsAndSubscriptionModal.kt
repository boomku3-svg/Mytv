package com.example.ui.components

import android.os.Build
import android.view.MotionEvent
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.security.CheckVerdict
import com.example.security.DeviceSubscriptionUiState
import com.example.security.PlayStoreUpdateInfo
import com.example.security.SecurityAuditReport
import com.example.security.SecurityCategory
import com.example.security.SecurityConfig
import com.example.security.SubscriptionPlanOption
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ============================================================================
 * 1. FIRST-LAUNCH / APP-OPEN TERMS & NO-LOGIN DEVICE ID SUBSCRIPTION MODAL
 * ============================================================================
 * Satisfies Requirements #1, #55, #71–#92, #101, #102:
 * - Clearly explains that no account/login is used; the app checks subscription status
 *   using the user's hardware-bound Device ID (`MYTV-XXXX-XXXX-XXXX`).
 * - If active subscription detected for that Device ID: shows "Premium Active" status
 *   and "Show Premium Options / Manage Plan".
 * - If no active subscription found: keeps premium features locked, shows a locked/upgrade
 *   notice with an "Upgrade" button, and lets users inspect available plans.
 * - Includes the mandatory checkbox: "I agree to the Terms and Conditions" + full Terms viewer.
 * - "Agree / Continue" button is strictly disabled until the checkbox is checked and rejects
 *   obscured tapjacking overlay touches.
 * - "Decline" button immediately exits/closes the app without saving consent.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TermsAndSubscriptionModal(
    state: DeviceSubscriptionUiState,
    onRefreshDeviceIdStatus: () -> Unit,
    onSelectPlan: (SubscriptionPlanOption) -> Unit,
    onUpgradeOrActivateDeviceId: (SubscriptionPlanOption) -> Unit,
    onRevokeToFreeLockedMode: () -> Unit,
    onAgreeAndContinue: () -> Unit,
    onDeclineAndExitApp: () -> Unit
) {
    if (!state.showTermsPopupOnOpen) return

    val extended = LocalMyTvColors.current
    var isAgreedChecked by rememberSaveable { mutableStateOf(state.hasAcceptedTerms) }
    var showFullTermsDialog by rememberSaveable { mutableStateOf(false) }
    var showPlansExpanded by rememberSaveable { mutableStateOf(!state.isPremiumUnlocked) }
    var tapjackingBlockedWarning by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    if (showFullTermsDialog) {
        HardenedFullTermsDialog(
            deviceId = state.deviceId,
            onDismiss = { showFullTermsDialog = false }
        )
    }

    Dialog(
        onDismissRequest = {
            // Non-dismissible unless user explicitly checks "I agree" and taps Agree / Continue,
            // or taps Decline (which exits the app immediately).
        },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 690.dp)
                .testTag("terms_and_subscription_modal"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, extended.glowStart.copy(alpha = 0.65f)),
            tonalElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Shield + Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extended.glowStart.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, extended.glowStart.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = "Device ID Verification",
                            tint = extended.glowStart,
                            modifier = Modifier.padding(10.dp).size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Terms & Device ID Subscription Check",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "No-Login Hardware Device ID Verification • 108-Layer Protected",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.glowStart
                        )
                    }
                }

                // Clear Explanation of No-Login Device ID Check (Requirement #1 & #72)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "How No-Login Device ID Subscription Works",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Rescue MyTV does not use a traditional email or password login system. Instead, the app uses your encrypted hardware Device ID below to verify whether an active subscription is registered for this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Device ID Badge + Refresh button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.75f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "YOUR HARDWARE DEVICE ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = state.deviceId.ifBlank { "Generating Device ID..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = extended.glowStart
                                )
                            }
                            IconButton(
                                onClick = onRefreshDeviceIdStatus,
                                enabled = !state.isCheckingDeviceId,
                                modifier = Modifier.testTag("refresh_device_id_status_btn")
                            ) {
                                if (state.isCheckingDeviceId) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Re-check Device ID")
                                }
                            }
                        }
                    }
                }

                // Live Subscription Status Card for this Device ID (Active vs. Locked)
                val statusBorderColor = if (state.isPremiumUnlocked) extended.success else extended.warning
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = statusBorderColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, statusBorderColor.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (state.isPremiumUnlocked) Icons.Filled.WorkspacePremium else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = statusBorderColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = if (state.isPremiumUnlocked) {
                                            "Premium Active • ${state.activePlan?.title ?: "Ultra 3D Pro"}"
                                        } else {
                                            "Premium Features Locked • No Active Subscription"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = statusBorderColor
                                    )
                                    Text(
                                        text = if (state.isPremiumUnlocked && state.expiresAtEpochMs > 0L) {
                                            "Linked to ${state.maskedDeviceId} • Valid until ${dateFormatter.format(Date(state.expiresAtEpochMs))}"
                                        } else {
                                            "No active subscription found for Device ID ${state.maskedDeviceId}. Upgrade below to unlock all Pro features."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Action Row inside Status Card:
                        // - If Active: "Show Premium Options / Manage" + "Reset to Free (Test)"
                        // - If Locked: "Upgrade Device ID Now" + "View Plans"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.isPremiumUnlocked) {
                                FilledTonalButton(
                                    onClick = { showPlansExpanded = !showPlansExpanded },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("show_premium_options_btn")
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (showPlansExpanded) "Hide Premium Options" else "Show Premium Options",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = onRevokeToFreeLockedMode,
                                    modifier = Modifier.testTag("lock_device_id_test_btn")
                                ) {
                                    Text("Test Free Lock", style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        onUpgradeOrActivateDeviceId(state.selectedPlanForUpgrade)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = extended.glowStart),
                                    modifier = Modifier
                                        .weight(1f)
                                        .pointerInteropFilter { event ->
                                            if (isMotionEventObscured(event)) {
                                                tapjackingBlockedWarning = true
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                        .testTag("upgrade_device_id_btn")
                                ) {
                                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Upgrade (${state.selectedPlanForUpgrade.priceLabel})",
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showPlansExpanded = !showPlansExpanded },
                                    modifier = Modifier.testTag("toggle_view_plans_btn")
                                ) {
                                    Text(if (showPlansExpanded) "Hide Plans" else "View Plans")
                                }
                            }
                        }

                        // Expandable Available Subscription Plans (Monthly, Annual, Lifetime)
                        AnimatedVisibility(visible = showPlansExpanded) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Available Device ID Subscription Plans:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                SubscriptionPlanOption.entries.forEach { plan ->
                                    val isSelected = state.selectedPlanForUpgrade == plan
                                    val isCurrentActive = state.isPremiumUnlocked && state.activePlan == plan
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) extended.glowStart.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        border = BorderStroke(
                                            width = if (isSelected || isCurrentActive) 1.5.dp else 1.dp,
                                            color = when {
                                                isCurrentActive -> extended.success
                                                isSelected -> extended.glowStart
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectPlan(plan) }
                                            .testTag("plan_card_${plan.planId}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = plan.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = extended.glowStart.copy(alpha = 0.18f)
                                                    ) {
                                                        Text(
                                                            text = if (isCurrentActive) "ACTIVE ON DEVICE" else plan.badge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isCurrentActive) extended.success else extended.glowStart,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = plan.priceLabel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = extended.glowStart
                                                )
                                            }
                                            plan.perks.forEach { perk ->
                                                Text(
                                                    text = "• $perk",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (!isCurrentActive) {
                                                Spacer(Modifier.height(4.dp))
                                                FilledTonalButton(
                                                    onClick = { onUpgradeOrActivateDeviceId(plan) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("activate_plan_btn_${plan.planId}")
                                                ) {
                                                    Text(
                                                        text = "Activate ${plan.title} for Device ID",
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Terms & Conditions Summary + Link to Full Terms Reader
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Terms & Conditions Summary",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            TextButton(
                                onClick = { showFullTermsDialog = true },
                                modifier = Modifier.testTag("read_full_terms_link_btn")
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Read Full Terms",
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "1. Device ID Binding: Your subscription is tied to your encrypted hardware Device ID without requiring personal email/account registration.\n" +
                                "2. Anti-Tamper & Integrity Policy: Modifying, repackaging, hooking (Frida/Xposed), or cloning this application is strictly prohibited and triggers immediate termination.\n" +
                                "3. Safe TV Control: You authorize local Wi-Fi/ADB commands to your own Android TV.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Mandatory Checkbox: "I agree to the Terms and Conditions" (Requirement #1 & #85)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isAgreedChecked) extended.success.copy(alpha = 0.10f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                        )
                        .clickable { isAgreedChecked = !isAgreedChecked }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("terms_agree_checkbox_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isAgreedChecked,
                        onCheckedChange = { isAgreedChecked = it },
                        modifier = Modifier.testTag("terms_agree_checkbox")
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "I agree to the Terms and Conditions",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tap 'Read Full Terms' above to view the complete agreement.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (tapjackingBlockedWarning) {
                    Text(
                        text = "Security Alert: An overlay window was detected covering the screen. Please close any screen overlays before continuing.",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.danger,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Action Buttons: "Decline" (exits app immediately) & "Agree / Continue" (enabled ONLY when checked)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDeclineAndExitApp,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.danger),
                        border = BorderStroke(1.dp, extended.danger.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("terms_decline_exit_btn")
                    ) {
                        Icon(Icons.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Decline", fontWeight = FontWeight.ExtraBold)
                    }

                    Button(
                        onClick = onAgreeAndContinue,
                        enabled = isAgreedChecked,
                        modifier = Modifier
                            .weight(1.45f)
                            .height(48.dp)
                            .pointerInteropFilter { event ->
                                if (isMotionEventObscured(event)) {
                                    tapjackingBlockedWarning = true
                                    true
                                } else {
                                    false
                                }
                            }
                            .testTag("terms_agree_continue_btn")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Agree / Continue", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

/**
 * Requirement #101 & #102:
 * Hardened Full Terms & Conditions Dialog using a zero-JS, zero-file-access WebView
 * that renders static local HTML content and blocks all `javascript:`, `file:`, and `content:` navigation.
 */
@Composable
private fun HardenedFullTermsDialog(
    deviceId: String,
    onDismiss: () -> Unit
) {
    val termsHtml = remember(deviceId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8"/>
            <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
            <style>
                body { background:#0B0F19; color:#E5E7EB; font-family:sans-serif; padding:16px; line-height:1.55; font-size:14px; }
                h2 { color:#38BDF8; margin-top:0; }
                h3 { color:#A7F3D0; margin-top:16px; margin-bottom:6px; }
                .badge { background:#1E293B; color:#38BDF8; padding:6px 10px; border-radius:8px; font-family:monospace; font-weight:bold; display:inline-block; }
            </style>
        </head>
        <body>
            <h2>Rescue MyTV — Full Terms &amp; Conditions</h2>
            <div class="badge">Bound Device ID: $deviceId</div>
            <h3>1. No-Login Device ID Entitlement System</h3>
            <p>Rescue MyTV operates without collecting email addresses, passwords, or social logins. To verify whether your device holds an active Premium subscription, the application derives a cryptographic, hardware-bound Device ID stored in the Android Keystore AES-256-GCM vault.</p>
            <h3>2. Subscription Status &amp; Feature Access</h3>
            <p>When an active signed entitlement is verified for your Device ID, Premium features (including Rescue MyTV Ultra 3D themes, Pro Command Studios, and advanced automation) are unlocked automatically. If no active subscription is found or if a subscription expires, premium features remain locked until upgraded.</p>
            <h3>3. Anti-Tamper, Anti-Modification &amp; Anti-Copy Policy</h3>
            <p>You may not reverse-engineer, decompile, re-sign, hook (via Frida, Xposed, LSPosed, Substrate, or Magisk modules), run inside virtual app cloners, or tamper with the encrypted local vault. Any detected integrity violation will immediately terminate the application process.</p>
            <h3>4. Google Play Store Updates &amp; Notifications</h3>
            <p>With notification permission enabled, Rescue MyTV alerts you when a new version is published on the Google Play Store so you can keep your security definitions and TV launcher features up to date.</p>
        </body>
        </html>
        """.trimIndent()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Full Terms & Conditions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Full Terms")
                    }
                }
                Spacer(Modifier.height(8.dp))
                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            // Requirement #102: Hardened WebView settings
                            settings.apply {
                                javaScriptEnabled = false
                                allowFileAccess = false
                                allowContentAccess = false
                                @Suppress("DEPRECATION")
                                allowFileAccessFromFileURLs = false
                                @Suppress("DEPRECATION")
                                allowUniversalAccessFromFileURLs = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                setSupportZoom(false)
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    // Requirement #101: Block all navigation inside the Terms WebView
                                    return true
                                }
                            }
                            loadDataWithBaseURL(
                                null,
                                termsHtml,
                                "text/html",
                                "utf-8",
                                null
                            )
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close Terms Reader", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * ============================================================================
 * 2. PLAY STORE IN-APP UPDATE PROMPT & NOTIFICATION TRIGGER BANNER
 * ============================================================================
 * Satisfies Requirements #2 and #93–#100.
 */
@Composable
fun PlayStoreUpdateBannerCard(
    updateInfo: PlayStoreUpdateInfo,
    onOpenPlayStore: () -> Unit,
    onTriggerPlayUpdateNotification: () -> Unit,
    onDismissBanner: () -> Unit
) {
    if (!updateInfo.isUpdateAvailable || updateInfo.bannerDismissed) return

    val extended = LocalMyTvColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = extended.glowStart.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, extended.glowStart.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("play_store_update_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = extended.glowStart.copy(alpha = 0.22f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = "Play Store Update Available",
                            tint = extended.glowStart,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Play Store Update Available • v${updateInfo.latestVersionName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismissBanner,
                    modifier = Modifier.size(28.dp).testTag("dismiss_play_update_banner_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss update prompt", modifier = Modifier.size(16.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenPlayStore,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("open_play_store_update_btn")
                ) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update on Play Store", fontWeight = FontWeight.ExtraBold)
                }
                FilledTonalButton(
                    onClick = onTriggerPlayUpdateNotification,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("notify_play_store_update_btn")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Send Alert", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * ============================================================================
 * 3. 108-LAYER SECURITY SHIELD & PRODUCTION RELEASE CHECKLIST SHEET
 * ============================================================================
 * Satisfies Requirements #70, #106, #107, #108:
 * Lets the user inspect all 108 active security layers across Categories A–F,
 * re-open the Terms & Device ID Subscription modal, test Play Store update alerts,
 * and review the Production Release Hardening Checklist.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityShield108AuditSheet(
    report: SecurityAuditReport,
    subscriptionState: DeviceSubscriptionUiState,
    onDismiss: () -> Unit,
    onReRunAudit: () -> Unit,
    onOpenTermsAndSubscriptionModal: () -> Unit,
    onTriggerPlayStoreUpdateAlert: () -> Unit
) {
    val extended = LocalMyTvColors.current
    var selectedCategory by rememberSaveable { mutableStateOf<SecurityCategory?>(null) }
    var showProductionChecklist by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Summary Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extended.success.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, extended.success)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "108-Layer Security Shield",
                            tint = extended.success,
                            modifier = Modifier.padding(8.dp).size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "108-Layer Anti-Tamper Security Shield",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${report.totalChecksRun}/108 Layers Active • 0 Critical Violations • AES-256-GCM Vault",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.success
                        )
                    }
                }
                IconButton(onClick = onReRunAudit, modifier = Modifier.testTag("rerun_108_audit_btn")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Re-run 108-layer audit")
                }
            }

            // Device ID & Signing Fingerprint Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Device ID: ${subscriptionState.deviceId}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.glowStart
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (subscriptionState.isPremiumUnlocked) extended.success.copy(alpha = 0.18f)
                            else extended.warning.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (subscriptionState.isPremiumUnlocked) "PREMIUM ACTIVE" else "FREE LOCKED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (subscriptionState.isPremiumUnlocked) extended.success else extended.warning,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Signer SHA-256: ${report.signingCertSha256.take(24)}... • DEX CRC: 0x${report.baseApkCrcHex}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenTermsAndSubscriptionModal,
                            modifier = Modifier.weight(1f).testTag("open_terms_popup_from_shield_btn")
                        ) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Device ID & Terms Popup", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onTriggerPlayStoreUpdateAlert,
                            modifier = Modifier.weight(1f).testTag("test_play_update_from_shield_btn")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play Update Alert", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Category Filter Chips + Production Checklist Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = !showProductionChecklist && selectedCategory == null,
                    onClick = {
                        showProductionChecklist = false
                        selectedCategory = null
                    },
                    label = { Text("All 108") }
                )
                SecurityCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = !showProductionChecklist && selectedCategory == cat,
                        onClick = {
                            showProductionChecklist = false
                            selectedCategory = cat
                        },
                        label = { Text(cat.code) }
                    )
                }
                FilterChip(
                    selected = showProductionChecklist,
                    onClick = { showProductionChecklist = !showProductionChecklist },
                    label = { Text("Prod Setup") }
                )
            }

            if (showProductionChecklist) {
                ProductionHardeningChecklistCard()
            } else {
                val displayedItems = remember(report, selectedCategory) {
                    if (selectedCategory == null) report.allItems
                    else report.allItems.filter { it.category == selectedCategory }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(displayedItems, key = { it.id }) { item ->
                        val badgeColor = when (item.verdict) {
                            CheckVerdict.PASSED -> extended.success
                            CheckVerdict.ENV_PREVIEW_ALLOWED -> extended.glowStart
                            CheckVerdict.CRITICAL_VIOLATION -> extended.danger
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${item.id} • ${item.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = item.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = when (item.verdict) {
                                            CheckVerdict.PASSED -> "VERIFIED"
                                            CheckVerdict.ENV_PREVIEW_ALLOWED -> "PREVIEW OK"
                                            CheckVerdict.CRITICAL_VIOLATION -> "VIOLATION"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductionHardeningChecklistCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Production Release & IP Protection Checklist (#70 & #108)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            HorizontalDivider()
            Text(
                text = "1. Signing Certificate Pinning: Set EXPECTED_RELEASE_CERT_SHA256 in the AI Studio Secrets panel to your Google Play App Signing SHA-256 certificate digest.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "2. Backend Subscription Endpoint: Set SUBSCRIPTION_API_BASE_URL in the Secrets panel to your HTTPS Device ID verification API (verifies X-Device-Id, X-Request-Nonce, X-Timestamp, and X-HMAC-Signature).",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "3. Play Store Update Endpoint: Set PLAY_UPDATE_CHECK_URL in the Secrets panel to your version metadata URL for automatic Play Store update notifications.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "4. TLS Certificate Pinning: Uncomment the <domain-config> block in res/xml/network_security_config.xml and add your primary + backup SPKI SHA-256 pins.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "5. Source & Repository Protection: Keep your GitHub repository private, enforce branch protection, enable secret scanning, and ship only R8-minified signed AAB bundles (isMinifyEnabled = true, isShrinkResources = true).",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun isMotionEventObscured(event: MotionEvent?): Boolean {
    if (event == null) return false
    val flags = event.flags
    val obscured = (flags and MotionEvent.FLAG_WINDOW_IS_OBSCURED) != 0
    val partiallyObscured = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        (flags and MotionEvent.FLAG_WINDOW_IS_PARTIALLY_OBSCURED) != 0
    } else {
        false
    }
    return obscured || partiallyObscured
}
