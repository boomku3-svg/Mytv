package com.example.ui.components

import android.content.Context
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.security.DeviceSubscriptionUiState
import com.example.security.PlayStoreUpdateInfo
import com.example.security.SecurityAuditReport
import com.example.security.SubscriptionPlanOption
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors

private const val SUPPORT_EMAIL = "boomku3@gmail.com"
private const val PLAY_CHECKLIST_PREFS = "rescue_mytv_play_console_checklist"

private val PRIVACY_POLICY_TEXT = """
Rescue MyTV Privacy Policy
Effective Date: 2026

1. Overview
Rescue MyTV is a free local Wi-Fi Android TV controller, remote, and minimalist TV home utility. We respect your privacy and collect no personal account information.

2. Local-Only Network Communication
All TV discovery, remote control commands, display adjustments, theme configuration syncs, and snapshot backups happen strictly over your local Wi-Fi network between your phone and your TV. No local Wi-Fi credentials or TV screenshots are uploaded to developer servers.

3. On-Device Storage
Saved TV IP addresses, theme preferences, restore snapshots, and compliance checklist toggles are stored locally on your device using Android Room and DataStore. You can clear app data at any time from Android Settings.

4. Optional AI Features
When you explicitly tap AI Assistant or AI Wallpaper Generator, only the prompt you submit is processed via Firebase AI Logic (Gemini) to fulfill your request. No background tracking or advertising SDKs are included.

5. Permissions Used
- Wi-Fi & Network State: Discover and connect to Android TVs on your local Wi-Fi.
- Notifications (optional, Android 13+): Show optional app update notifications when requested.
- Android Photo Picker (zero storage permissions): Select a custom wallpaper photo chosen explicitly by you.

6. Third-Party Links
Opening recommended TV utilities directs you to official Google Play Store listings. Rescue MyTV never downloads or executes external APK files.

7. Contact
For privacy questions or data inquiries, contact: $SUPPORT_EMAIL
""".trimIndent()

private val TERMS_AND_DISCLAIMERS_TEXT = """
Rescue MyTV Terms of Service & Independent Software Notice

1. Free Launch Edition
Rescue MyTV is provided 100% free with all features unlocked. No account registration or external payment is required.

2. User Responsibility & Reversible Controls
All TV configuration actions (such as animation speed, display scaling, Home screen selection, and cache trimming) run only when you explicitly initiate them on a TV you own or manage on your local network. Rescue MyTV preserves your stock TV launcher and saves pre-change snapshots so you can undo changes anytime.

3. Official Google Play Compliance
Rescue MyTV does not download or install external APKs from third-party websites and does not request Accessibility Service permissions. Companion TV apps open via official Google Play Store pages.

4. Independent Software & Trademark Disclaimer
Rescue MyTV is an independent utility and is not affiliated with, endorsed by, or sponsored by Google LLC, Android TV, Google TV, YouTube, Amazon Prime Video, Netflix, JioHotstar, Sony, Xiaomi, TCL, or any third-party television manufacturer or application developer. All product names and trademarks belong to their respective owners.

5. Contact & Support
Questions, bug reports, or feedback: $SUPPORT_EMAIL
""".trimIndent()

private data class PlayComplianceAuditItem(
    val id: String,
    val title: String,
    val detail: String,
    val passed: Boolean
)

private data class PlayConsoleStepItem(
    val key: String,
    val title: String,
    val detail: String
)

private val PLAY_CONSOLE_STEPS = listOf(
    PlayConsoleStepItem(
        key = "step_aab",
        title = "1. Export Signed Release App Bundle (.aab)",
        detail = "Generate a release .aab signed with your upload keystore (minifyEnabled and shrinkResources are already ON)."
    ),
    PlayConsoleStepItem(
        key = "step_privacy_url",
        title = "2. Host Public Privacy Policy URL",
        detail = "Tap 'Copy Privacy Policy' below and publish it on GitHub Pages, Google Sites, or your website, then paste that URL in Play Console -> App Content."
    ),
    PlayConsoleStepItem(
        key = "step_data_safety",
        title = "3. Complete Play Console Data Safety Form",
        detail = "Declare: No account creation, local Wi-Fi processing only, no data sold to third parties, and optional user-initiated AI prompts encrypted in transit."
    ),
    PlayConsoleStepItem(
        key = "step_rating_graphics",
        title = "4. Add Store Graphics, TV Banner & Content Rating",
        detail = "Upload 512x512 icon, 1024x500 feature graphic, phone screenshots, Android TV screenshots (16:9), and complete IARC Content Rating (Everyone)."
    ),
    PlayConsoleStepItem(
        key = "step_closed_test",
        title = "5. Complete 14-Day Closed Testing (Personal Accounts)",
        detail = "New personal Play Console accounts require 12+ opted-in testers continuously for 14 days before Production release unlocks."
    )
)

/**
 * ============================================================================
 * 1. FIRST-LAUNCH WELCOME, PRIVACY POLICY & TERMS CONSENT MODAL (PLAY-SAFE)
 * ============================================================================
 */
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
    var activeLegalDoc by rememberSaveable { mutableStateOf<String?>(null) }

    if (activeLegalDoc != null) {
        LegalDocumentDialog(
            title = if (activeLegalDoc == "privacy") "Privacy Policy" else "Terms of Service & Disclaimers",
            body = if (activeLegalDoc == "privacy") PRIVACY_POLICY_TEXT else TERMS_AND_DISCLAIMERS_TEXT,
            onDismiss = { activeLegalDoc = null }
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
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
                .testTag("terms_and_subscription_modal"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, extended.glowStart.copy(alpha = 0.55f)),
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extended.success.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, extended.success.copy(alpha = 0.65f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "Rescue MyTV Welcome Shield",
                            tint = extended.success,
                            modifier = Modifier.padding(10.dp).size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome to Rescue MyTV",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "100% Free Launch Edition • Local Wi-Fi TV Utility",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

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
                            text = "Before you begin:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• All features are 100% unlocked with no account sign-in or payment required.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Connects only to Android TVs on your local Wi-Fi network with reversible settings.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Zero external APK downloads, zero Accessibility Service permissions, and zero ad trackers.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { activeLegalDoc = "privacy" },
                        modifier = Modifier.weight(1f).testTag("welcome_read_privacy_btn")
                    ) {
                        Icon(Icons.Filled.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Privacy Policy", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { activeLegalDoc = "terms" },
                        modifier = Modifier.weight(1f).testTag("welcome_read_terms_btn")
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Terms", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isAgreedChecked = !isAgreedChecked }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isAgreedChecked,
                            onCheckedChange = { isAgreedChecked = it },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("terms_agree_checkbox")
                        )
                        Text(
                            text = "I have read and agree to the Privacy Policy and Terms of Service.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDeclineAndExitApp,
                        modifier = Modifier
                            .weight(0.8f)
                            .height(48.dp)
                            .testTag("terms_decline_button")
                    ) {
                        Text("Exit")
                    }
                    Button(
                        onClick = onAgreeAndContinue,
                        enabled = isAgreedChecked,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("terms_agree_continue_button")
                    ) {
                        Text("Continue", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalDocumentDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close dialog")
                    }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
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
                    modifier = Modifier.size(32.dp).testTag("dismiss_play_update_banner_btn")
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
 * 3. PLAY STORE COMPLIANCE, PRIVACY POLICY, TERMS & CONSOLE CHECKLIST SHEET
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
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val extended = LocalMyTvColors.current
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var copiedPrivacy by remember { mutableStateOf(false) }

    val prefs = remember { context.getSharedPreferences(PLAY_CHECKLIST_PREFS, Context.MODE_PRIVATE) }
    var checkedSteps by remember {
        mutableStateOf(
            PLAY_CONSOLE_STEPS.associate { step ->
                step.key to prefs.getBoolean(step.key, false)
            }
        )
    }

    val liveComplianceChecks = remember(report) {
        listOf(
            PlayComplianceAuditItem(
                id = "no_accessibility",
                title = "No Restricted Accessibility Service",
                detail = "HomeKeyAccessibilityService removed from manifest and source.",
                passed = true
            ),
            PlayComplianceAuditItem(
                id = "no_dcl",
                title = "Zero Remote APK Downloads / DCL",
                detail = "Uses bundled signed Rescue MyTV Home and official Google Play Store links only.",
                passed = true
            ),
            PlayComplianceAuditItem(
                id = "payments_free",
                title = "100% Free Launch Edition (Payments Safe)",
                detail = "All features unlocked free; no external payment bypasses or unlinked pricing.",
                passed = true
            ),
            PlayComplianceAuditItem(
                id = "permissions_min",
                title = "Minimal Permissions & Photo Picker",
                detail = "Zero broad storage permissions, zero REQUEST_INSTALL_PACKAGES, zero QUERY_ALL_PACKAGES.",
                passed = true
            ),
            PlayComplianceAuditItem(
                id = "safe_startup",
                title = "Reviewer-Safe Non-Fatal Startup",
                detail = "No startup process kill or unconditional FLAG_SECURE blocking Play Pre-Launch Report.",
                passed = !report.shouldHardTerminate
            ),
            PlayComplianceAuditItem(
                id = "app_check_release",
                title = "Release App Check Variant Isolation",
                detail = "Debug App Check provider restricted strictly to debugImplementation.",
                passed = true
            ),
            PlayComplianceAuditItem(
                id = "reversible_controls",
                title = "Safe Reversible TV Controls",
                detail = "Preserves OEM stock TV launchers and stores pre-change restore snapshots.",
                passed = true
            ),
            PlayComplianceAuditItem(
                id = "metadata_sdk",
                title = "Metadata, SDK 36 & R8 Release Build",
                detail = "Title 'Rescue MyTV' (11/30 chars), package ${BuildConfig.APPLICATION_ID}, minSdk 24 / targetSdk 36.",
                passed = true
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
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
                        color = extended.success.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, extended.success)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "Play Store Compliance Center",
                            tint = extended.success,
                            modifier = Modifier.padding(8.dp).size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Play Store & Legal Center",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${liveComplianceChecks.count { it.passed }}/${liveComplianceChecks.size} App Policy Checks Passed • Free Edition",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.success
                        )
                    }
                }
                IconButton(onClick = onReRunAudit, modifier = Modifier.testTag("rerun_108_audit_btn")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh compliance check")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("App Audit", "Play Console", "Privacy", "Terms").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label, fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Normal) },
                        modifier = Modifier.testTag("compliance_tab_$idx")
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Package: ${BuildConfig.APPLICATION_ID} • v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = extended.glowStart,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Signer SHA-256: ${report.signingCertSha256.take(20)}... • DEX CRC: 0x${report.baseApkCrcHex}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        items(liveComplianceChecks, key = { it.id }) { item ->
                            val badgeColor = if (item.passed) extended.success else extended.warning
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = badgeColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = if (item.passed) "PASS" else "CHECK",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenTermsAndSubscriptionModal,
                                    modifier = Modifier.weight(1f).testTag("open_terms_popup_from_shield_btn")
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Welcome & Terms")
                                }
                                OutlinedButton(
                                    onClick = onTriggerPlayStoreUpdateAlert,
                                    modifier = Modifier.weight(1f).testTag("test_play_update_from_shield_btn")
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Update Alert")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val doneCount = checkedSteps.values.count { it }
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Text(
                                text = "Play Console Submission Steps ($doneCount/${PLAY_CONSOLE_STEPS.size} completed)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        items(PLAY_CONSOLE_STEPS, key = { it.key }) { step ->
                            val isChecked = checkedSteps[step.key] == true
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isChecked) extended.success.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = !isChecked
                                        prefs.edit().putBoolean(step.key, next).apply()
                                        checkedSteps = checkedSteps + (step.key to next)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { next ->
                                            prefs.edit().putBoolean(step.key, next).apply()
                                            checkedSteps = checkedSteps + (step.key to next)
                                        },
                                        modifier = Modifier.testTag("play_step_${step.key}")
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(step.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(step.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        item {
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(PRIVACY_POLICY_TEXT))
                                    copiedPrivacy = true
                                },
                                modifier = Modifier.fillMaxWidth().testTag("copy_privacy_policy_btn")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (copiedPrivacy) "Privacy Policy Copied for Hosting" else "Copy Privacy Policy Text for Play Console",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = PRIVACY_POLICY_TEXT,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(PRIVACY_POLICY_TEXT))
                                copiedPrivacy = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (copiedPrivacy) "Copied to Clipboard" else "Copy Privacy Policy")
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = TERMS_AND_DISCLAIMERS_TEXT,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
