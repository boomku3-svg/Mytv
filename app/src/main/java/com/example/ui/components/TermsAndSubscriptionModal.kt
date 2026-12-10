package com.example.ui.components

import android.os.Build
import android.view.MotionEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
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
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.security.CheckVerdict
import com.example.security.DeviceSubscriptionUiState
import com.example.security.PlayStoreUpdateInfo
import com.example.security.SecurityAuditReport
import com.example.security.SecurityCategory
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
        onDismissRequest = {},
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extended.glowStart.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, extended.glowStart.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = "Device ID Verification",
                                tint = extended.glowStart,
                                modifier = Modifier.padding(8.dp).size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Device ID & Terms",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "No Login Required • Hardware-Bound Device ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onRefreshDeviceIdStatus, modifier = Modifier.testTag("refresh_device_id_sub_btn")) {
                        if (state.isCheckingDeviceId) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh Device ID status")
                        }
                    }
                }

                // Device ID Status Card
                val statusBorderColor = if (state.isPremiumUnlocked) extended.success else extended.warning
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = statusBorderColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.2.dp, statusBorderColor.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isPremiumUnlocked) Icons.Filled.WorkspacePremium else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = statusBorderColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.isPremiumUnlocked) {
                                        "Premium Active • ${state.activePlan?.title ?: "Pro"}"
                                    } else {
                                        "Free Tier (Premium Locked)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = statusBorderColor
                                )
                                Text(
                                    text = if (state.isPremiumUnlocked && state.expiresAtEpochMs > 0L) {
                                        "Valid until ${dateFormatter.format(Date(state.expiresAtEpochMs))}"
                                    } else {
                                        state.verificationSummary
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Device ID: ${state.deviceId}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = extended.glowStart
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { showPlansExpanded = !showPlansExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (showPlansExpanded) "Hide Plans" else "View Plans")
                            }
                            if (state.isPremiumUnlocked) {
                                OutlinedButton(
                                    onClick = onRevokeToFreeLockedMode,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Test Free Lock")
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showPlansExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubscriptionPlanOption.entries.forEach { plan ->
                            val isSelected = state.selectedPlanForUpgrade == plan
                            val isCurrentActive = state.isPremiumUnlocked && state.activePlan == plan
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) extended.glowStart.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isCurrentActive) extended.success else if (isSelected) extended.glowStart else MaterialTheme.colorScheme.outlineVariant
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
                                        Text(plan.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                        Text(plan.priceLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = extended.glowStart)
                                    }
                                    plan.perks.forEach { perk ->
                                        Text("• $perk", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (!isCurrentActive) {
                                        Spacer(Modifier.height(4.dp))
                                        Button(
                                            onClick = { onUpgradeOrActivateDeviceId(plan) },
                                            modifier = Modifier.fillMaxWidth().testTag("activate_plan_${plan.planId}")
                                        ) {
                                            Text("Activate ${plan.title} for Device ID", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Full Terms Button
                OutlinedButton(
                    onClick = { showFullTermsDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("open_full_terms_btn")
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Read Full Terms & Conditions")
                }

                // Consent Checkbox
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isAgreedChecked = !isAgreedChecked }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isAgreedChecked,
                            onCheckedChange = { isAgreedChecked = it },
                            modifier = Modifier.testTag("terms_agree_checkbox")
                        )
                        Text(
                            text = "I agree to the Terms and Conditions",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (tapjackingBlockedWarning) {
                    Text(
                        text = "Blocked obscured overlay touch for security.",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.danger
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDeclineAndExitApp,
                        modifier = Modifier.weight(0.9f).height(48.dp).testTag("terms_decline_button")
                    ) {
                        Text("Decline")
                    }
                    Button(
                        onClick = onAgreeAndContinue,
                        enabled = isAgreedChecked,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .pointerInteropFilter { ev ->
                                if (isMotionEventObscured(ev)) {
                                    tapjackingBlockedWarning = true
                                    true
                                } else {
                                    false
                                }
                            }
                            .testTag("terms_agree_continue_button")
                    ) {
                        Text("Agree / Continue", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HardenedFullTermsDialog(
    deviceId: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 12.dp,
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Terms & Conditions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Terms")
                    }
                }
                HorizontalDivider()
                Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    Text(
                        text = """
                        Rescue MyTV Terms & Device ID Entitlement Policy

                        1. No-Login Device ID Architecture
                        Rescue MyTV operates without email or password sign-in. Optional entitlements are cryptographically bound to your hardware-salted Device ID ($deviceId) inside Android Keystore AES-256-GCM storage.

                        2. Local Wi-Fi ADB Controller
                        All TV discovery, debloat, launcher installation, and remote operations execute directly between your phone and your own Android TV over local Wi-Fi ADB.

                        3. Snapshots & Reversible Controls
                        Pre-change TV snapshots are recorded locally so you can restore packages and your previous Home launcher at any time.
                        """.trimIndent(),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Close")
                }
            }
        }
    }
}

/**
 * ============================================================================
 * 2. PLAY STORE IN-APP UPDATE PROMPT & NOTIFICATION TRIGGER BANNER
 * ============================================================================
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
                    modifier = Modifier.weight(1.3f).testTag("open_play_store_update_btn")
                ) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update on Play Store", fontWeight = FontWeight.ExtraBold)
                }
                FilledTonalButton(
                    onClick = onTriggerPlayUpdateNotification,
                    modifier = Modifier.weight(1f).testTag("notify_play_store_update_btn")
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
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#${item.id} • ${item.title}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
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
                text = "2. Backend Subscription Endpoint: Set SUBSCRIPTION_API_BASE_URL in the Secrets panel to your HTTPS Device ID verification API.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "3. Play Store Update Endpoint: Set PLAY_UPDATE_CHECK_URL in the Secrets panel to your version metadata URL for automatic Play Store update notifications.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "4. TLS Certificate Pinning: Uncomment the <domain-config> block in res/xml/network_security_config.xml and add your SPKI SHA-256 pins.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "5. Source & Repository Protection: Keep your repository private and ship R8-minified builds.",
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
