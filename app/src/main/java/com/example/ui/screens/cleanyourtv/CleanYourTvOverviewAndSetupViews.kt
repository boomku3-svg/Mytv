package com.example.ui.screens.cleanyourtv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cleanyourtv.AdbUnifiedState
import com.example.cleanyourtv.CleanTvActiveHomeMode
import com.example.cleanyourtv.CleanTvDraftConfig
import com.example.data.local.RestoreSnapshotEntity
import com.example.data.local.SavedTvEntity
import com.example.data.model.TvBrand
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.MainUiState

private data class BrandChipOption(
    val id: String,
    val label: String,
    val brand: TvBrand,
    val step1: String,
    val step2: String,
    val step3: String
)

private val SETUP_BRAND_CHIPS = listOf(
    BrandChipOption(
        id = "xiaomi",
        label = "Xiaomi",
        brand = TvBrand.XIAOMI,
        step1 = "Open TV Settings > Device Preferences > About. Press OK on \"Build\" seven times until \"You are now a developer\" appears.",
        step2 = "Go back to Device Preferences > Developer options and turn ON \"USB debugging\" and \"ADB debugging\".",
        step3 = "Keep Phone and TV on the same Wi-Fi, tap your TV below, and approve \"Always allow from this computer\"."
    ),
    BrandChipOption(
        id = "tcl",
        label = "TCL",
        brand = TvBrand.TCL,
        step1 = "Open Settings > System or Device Preferences > About. Press OK on \"Build\" seven times to unlock Developer options.",
        step2 = "Return to Developer options and switch ON \"USB debugging\" (or \"Network debugging\").",
        step3 = "Wait for your TCL TV to appear below, tap Connect, and press Allow on the TV popup."
    ),
    BrandChipOption(
        id = "sony",
        label = "Sony",
        brand = TvBrand.SONY_BRAVIA,
        step1 = "On your Sony Bravia, open Settings > System > About and press OK on \"Android TV OS build\" seven times.",
        step2 = "Open System > Developer options and turn ON \"USB debugging\" and \"ADB debugging\".",
        step3 = "Tap your Sony TV below and confirm the authorization prompt on screen."
    ),
    BrandChipOption(
        id = "hisense",
        label = "Hisense",
        brand = TvBrand.HISENSE,
        step1 = "Open Settings > Device Preferences > About. Click \"Build\" seven times until Developer mode turns on.",
        step2 = "Open Developer options and switch ON \"USB debugging\" and \"Network debugging\".",
        step3 = "Keep both devices on the same Wi-Fi and accept the debugging prompt on your Hisense TV."
    ),
    BrandChipOption(
        id = "philips",
        label = "Philips",
        brand = TvBrand.PHILIPS,
        step1 = "Open Settings > Device Preferences > About > Build and press OK seven times.",
        step2 = "Open Developer options and enable \"USB debugging\".",
        step3 = "Tap your Philips TV once discovered below and approve the TV prompt."
    ),
    BrandChipOption(
        id = "google",
        label = "Google",
        brand = TvBrand.GOOGLE_TV,
        step1 = "On the TV, open Settings (the gear, top right), then System > About. Press OK on \"Android TV OS build\" seven times.",
        step2 = "Press Back once to open System > Developer options and turn ON \"USB debugging\".",
        step3 = "Select your Google TV below when detected and tap \"Always allow\" on the TV screen."
    ),
    BrandChipOption(
        id = "amazon",
        label = "Amazon",
        brand = TvBrand.AMAZON_FIRE,
        step1 = "On Fire TV, open Settings > My Fire TV > About. Press Select on your Fire TV device name seven times.",
        step2 = "Go back to Developer Options and turn ON \"ADB Debugging\" and \"Apps from Unknown Sources\".",
        step3 = "Make sure Phone and Fire TV share Wi-Fi, tap Connect, and approve the TV dialog."
    ),
    BrandChipOption(
        id = "other",
        label = "Other",
        brand = TvBrand.GOOGLE_TV,
        step1 = "On the TV, open Settings (the gear, top right), then Device Preferences > About. Press OK on \"Build\" seven times until the TV says \"You are now a developer\".",
        step2 = "Press Back to open Developer options and switch ON \"USB debugging\" (and \"Network debugging\" if shown).",
        step3 = "Keep Phone and TV on the same Wi-Fi, connect below, and approve \"Always allow from this computer\" on your TV."
    )
)

/**
 * Module 1: Overview (Device Dashboard) matching Screenshots 144430 & 144432.
 */
@Composable
internal fun CleanYourTvOverviewView(
    uiState: MainUiState,
    savedTvs: List<SavedTvEntity>,
    snapshots: List<RestoreSnapshotEntity>,
    onRunSetupAgain: () -> Unit,
    onHelpAddThisTv: () -> Unit,
    onOpenMakeItYours: () -> Unit,
    onOpenCardsAndModules: () -> Unit,
    onOpenSwitchedOff: () -> Unit,
    onOpenCheckLeftovers: () -> Unit,
    onOpenRestorePoint: () -> Unit,
    onOpenTvSettings: () -> Unit,
    onSetupAnotherTv: () -> Unit
) {
    val hub = uiState.cleanYourTvState
    val draft = hub.draft
    val primaryTvName = uiState.connectedTvName.ifBlank {
        savedTvs.firstOrNull()?.friendlyName ?: "Android TV"
    }
    val dockSummary = remember(draft.dockPackages, draft.customAppNames) {
        draft.dockPackages.ifEmpty { CleanTvDraftConfig.DEFAULT_DOCK_PACKAGES }
            .joinToString(", ") { draft.displayNameFor(it) }
    }
    val switchedOffCount = hub.switchedOffApps.size
    val latestSnapshot = snapshots.firstOrNull()
    val restoreSubtitle = if (latestSnapshot != null) {
        "${formatRestorePointTimestamp(latestSnapshot.createdAt)}. Undo everything from here."
    } else {
        "Save a snapshot before making changes. Undo anything from here."
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cleantv_overview_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Clean Your TV",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = (-0.5).sp
                ),
                color = Color.White
            )
        }

        if (hub.isReadingTvState) {
            item {
                CleanTvLoadingSkeletonCard("Reading what's on the TV...")
            }
        }

        // Device Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (uiState.unifiedConnectionState == AdbUnifiedState.CONNECTED_READY || draft.lastSyncedEpochMs > 0L) {
                        CleanTvLivePreviewCard(
                            draft = draft,
                            compact = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.75f)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0A0B0F))
                                .border(1.dp, CleanCardBorder, RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tv,
                                contentDescription = "TV preview",
                                tint = CleanMutedText,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = primaryTvName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatCheckedDateLabel(draft.lastCheckedEpochMs),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CleanMutedText
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = CleanSecondaryButtonBg,
                            border = BorderStroke(1.dp, CleanSecondaryButtonBorder)
                        ) {
                            Text(
                                text = if (draft.activeHomeMode == CleanTvActiveHomeMode.CUSTOM_LAUNCHER) "Custom" else "Stock",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Primary "Run Setup again" button
        item {
            OutlinedButton(
                onClick = onRunSetupAgain,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CleanCardElevated,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("cleantv_run_setup_again_btn")
            ) {
                Text(
                    text = "Run Setup again",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Compatibility Notice Banner
        if (!hub.isKnownTvProfile) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CleanCardBg,
                    border = BorderStroke(1.dp, CleanCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Compatibility info",
                            tint = CleanMutedText,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "We haven't met this exact TV before, so we were careful with it. A short report from you helps us add it.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CleanMutedText
                            )
                            Text(
                                text = "Help add this TV",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = CleanAccentLink,
                                modifier = Modifier
                                    .clickable(onClick = onHelpAddThisTv)
                                    .padding(vertical = 4.dp)
                                    .testTag("cleantv_help_add_tv_btn")
                            )
                        }
                    }
                }
            }
        }

        // Grouped Quick Summary Cards (matching Screenshot 144432)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OverviewMenuRow(
                        title = "Make it yours",
                        subtitle = dockSummary,
                        tag = "cleantv_row_make_it_yours",
                        onClick = onOpenMakeItYours
                    )
                    HorizontalDivider(color = CleanDivider)
                    OverviewMenuRow(
                        title = "Cards and modules",
                        subtitle = "${draft.enabledModules.count { it.value }} active",
                        tag = "cleantv_row_cards_modules",
                        onClick = onOpenCardsAndModules
                    )
                    HorizontalDivider(color = CleanDivider)
                    OverviewMenuRow(
                        title = "Switched off ($switchedOffCount)",
                        subtitle = "Put any of them back",
                        tag = "cleantv_row_switched_off",
                        onClick = onOpenSwitchedOff
                    )
                    HorizontalDivider(color = CleanDivider)
                    OverviewMenuRow(
                        title = "Check for leftovers",
                        subtitle = "After a TV software update",
                        tag = "cleantv_row_leftovers",
                        onClick = onOpenCheckLeftovers
                    )
                    HorizontalDivider(color = CleanDivider)
                    OverviewMenuRow(
                        title = "Restore point",
                        subtitle = restoreSubtitle,
                        tag = "cleantv_row_restore_point",
                        onClick = onOpenRestorePoint
                    )
                    HorizontalDivider(color = CleanDivider)
                    OverviewMenuRow(
                        title = "TV settings",
                        subtitle = null,
                        tag = "cleantv_row_tv_settings",
                        onClick = onOpenTvSettings
                    )
                }
            }
        }

        // "+ Set up another TV" card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onSetupAnotherTv)
                    .testTag("cleantv_setup_another_tv_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = CleanAccentLink, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Set up another TV",
                        style = MaterialTheme.typography.titleMedium,
                        color = CleanAccentLink,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
internal fun OverviewMenuRow(
    title: String,
    subtitle: String?,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanMutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = CleanMutedText,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Module 2: Setup, Brand Pairing, Guided 3-Step Walkthrough & Launch "Making it clean".
 */
@Composable
internal fun CleanYourTvSetupView(
    uiState: MainUiState,
    savedTvs: List<SavedTvEntity>,
    onOpenWifiSettings: () -> Unit,
    onLookAgain: () -> Unit,
    onSelectBrand: (TvBrand) -> Unit,
    onConnectTv: (ip: String, port: Int, name: String) -> Unit,
    onPickLocalApk: () -> Unit,
    onInspectGitHub: () -> Unit,
    onToggleShowProgressOnTv: (Boolean) -> Unit,
    onToggleHomeButtonHelper: (Boolean) -> Unit,
    onToggleKeepDebuggingOn: (Boolean) -> Unit,
    onSwitchHomeScreen: () -> Unit,
    onOpenCustomise: () -> Unit
) {
    val draft = uiState.cleanYourTvState.draft
    var selectedBrandChipId by rememberSaveable { mutableStateOf("other") }
    var guidedStep by rememberSaveable { mutableIntStateOf(1) }
    var manualIp by rememberSaveable { mutableStateOf(uiState.connectedTvIp) }
    var manualPort by rememberSaveable { mutableStateOf("5555") }

    val activeBrandChip = remember(selectedBrandChipId) {
        SETUP_BRAND_CHIPS.firstOrNull { it.id == selectedBrandChipId } ?: SETUP_BRAND_CHIPS.last()
    }
    val stepText = when (guidedStep) {
        1 -> activeBrandChip.step1
        2 -> activeBrandChip.step2
        else -> activeBrandChip.step3
    }
    val isConnected = uiState.unifiedConnectionState == AdbUnifiedState.CONNECTED_READY

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cleantv_setup_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Calm Hero Preview + Headline (matching Screenshot 142708)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CleanTvLivePreviewCard(
                    draft = draft,
                    compact = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.72f)
                )
                Text(
                    text = "Your TV, tidied up.",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Color.White
                )
                Text(
                    text = "Switch off the clutter, keep the apps you use, and get a calm home screen. Five minutes. Everything can be put back.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CleanMutedText
                )
            }
        }

        // Brand Selector Chips (Xiaomi, TCL, Sony, Hisense, Philips, Google, Amazon, Other)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TV BRAND",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.sp,
                    color = CleanMutedText
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SETUP_BRAND_CHIPS.forEach { chip ->
                        val active = chip.id == activeBrandChip.id
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) CleanPrimaryButtonBg else CleanCardBg,
                            border = BorderStroke(1.dp, if (active) CleanPrimaryButtonBg else CleanCardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    selectedBrandChipId = chip.id
                                    onSelectBrand(chip.brand)
                                }
                                .testTag("cleantv_brand_${chip.id}")
                        ) {
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) CleanPrimaryButtonText else Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3-Step Guided Developer Options Card (matching Screenshot 142710)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SetupStepWireframeCanvas(
                        step = guidedStep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                    )
                    Text(
                        text = "Step $guidedStep of 3",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Normal,
                        color = Color.White
                    )
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CleanMutedText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            (1..3).forEach { idx ->
                                val active = idx == guidedStep
                                val w by animateDpAsState(if (active) 22.dp else 7.dp, label = "dot_w_$idx")
                                val c by animateColorAsState(if (active) Color.White else Color.White.copy(alpha = 0.25f), label = "dot_c_$idx")
                                Box(
                                    modifier = Modifier
                                        .width(w)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .clickable { guidedStep = idx }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (guidedStep > 1) {
                                TextButton(onClick = { guidedStep -= 1 }) {
                                    Text("Back", color = CleanMutedText)
                                }
                            }
                            TextButton(
                                onClick = { if (guidedStep < 3) guidedStep += 1 else onLookAgain() },
                                modifier = Modifier.testTag("cleantv_guided_next_btn")
                            ) {
                                Text(
                                    text = if (guidedStep < 3) "Next" else "Look again",
                                    color = CleanAccentLink,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Network Warning Card when Wi-Fi is off
        if (!uiState.isWifiConnected) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CleanCardBg,
                    border = BorderStroke(1.dp, CleanCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CleanMutedText, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Phone and TV are on different networks",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Wi-Fi is off. The TV can only be reached over the same Wi-Fi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CleanMutedText
                        )
                        Button(
                            onClick = onOpenWifiSettings,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CleanPrimaryButtonBg, contentColor = CleanPrimaryButtonText),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text("Open Wi-Fi settings", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onLookAgain,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanSecondaryButtonBg, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text("I'm on the right one, look again", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // Discovered TVs + Saved TVs + Manual IP Connect
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isConnected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = CleanSuccess, modifier = Modifier.size(18.dp))
                            } else {
                                CleanTvSpinningRing(color = Color.White, size = 15.dp)
                            }
                            Text(
                                text = when {
                                    isConnected -> "Connected: ${uiState.connectedTvName}"
                                    uiState.unifiedConnectionState == AdbUnifiedState.CONNECTING -> "Connecting..."
                                    uiState.cleanYourTvState.isReadingTvState -> "Reading what's on the TV..."
                                    uiState.discoveredTvs.isNotEmpty() -> "Found ${uiState.discoveredTvs.size} TV(s) on Wi-Fi"
                                    else -> "Looking for TVs on your Wi-Fi..."
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                        TextButton(onClick = onLookAgain) {
                            Text("Scan", color = CleanAccentLink)
                        }
                    }

                    uiState.discoveredTvs.forEach { tv ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CleanSecondaryButtonBg,
                            border = BorderStroke(1.dp, CleanCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onConnectTv(tv.ipAddress, tv.port, tv.name) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(tv.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text("${tv.ipAddress}:${tv.port}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily, color = CleanMutedText)
                                }
                                Text("Connect", style = MaterialTheme.typography.labelLarge, color = CleanAccentLink)
                            }
                        }
                    }

                    if (savedTvs.isNotEmpty() && !isConnected) {
                        savedTvs.take(3).forEach { tv ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CleanSecondaryButtonBg,
                                border = BorderStroke(1.dp, CleanCardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onConnectTv(tv.ipAddress, tv.port, tv.friendlyName) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(tv.friendlyName, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                        Text("${tv.ipAddress}:${tv.port}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily, color = CleanMutedText)
                                    }
                                    Text("Reconnect", style = MaterialTheme.typography.labelLarge, color = CleanAccentLink)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = manualIp,
                            onValueChange = { manualIp = it },
                            label = { Text("TV IP Address") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = CleanAccentLink,
                                unfocusedBorderColor = CleanCardBorder
                            ),
                            modifier = Modifier.weight(1.7f)
                        )
                        OutlinedTextField(
                            value = manualPort,
                            onValueChange = { manualPort = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Port") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = CleanAccentLink,
                                unfocusedBorderColor = CleanCardBorder
                            ),
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    OutlinedButton(
                        onClick = { onConnectTv(manualIp.trim(), manualPort.toIntOrNull() ?: 5555, "Android TV") },
                        enabled = manualIp.isNotBlank(),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanSecondaryButtonBg, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("Connect by IP", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Setup Action Controls + Toggles + Optional 0.5.0 APK Picker
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Setup controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)

                    CleanToggleRow(
                        title = "Show the progress on the TV",
                        subtitle = "Displays the calm progress curtain while setting up",
                        checked = draft.showProgressOnTv,
                        onCheckedChange = onToggleShowProgressOnTv
                    )
                    HorizontalDivider(color = CleanDivider)
                    CleanToggleRow(
                        title = "Home button helper",
                        subtitle = "Maps TV Home button to your clean launcher",
                        checked = draft.homeButtonHelper,
                        onCheckedChange = onToggleHomeButtonHelper
                    )
                    HorizontalDivider(color = CleanDivider)
                    CleanToggleRow(
                        title = "Keep debugging on",
                        subtitle = "Lets you tweak looks and dock anytime from your phone",
                        checked = draft.keepDebuggingOn,
                        onCheckedChange = onToggleKeepDebuggingOn
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onPickLocalApk,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanSecondaryButtonBg, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(uiState.selectedLocalLauncherApkName?.take(12) ?: "0.5.0 APK", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onInspectGitHub,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanSecondaryButtonBg, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Check GitHub", maxLines = 1)
                        }
                    }

                    Button(
                        onClick = onSwitchHomeScreen,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CleanPrimaryButtonBg, contentColor = CleanPrimaryButtonText),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("cleantv_switch_home_screen_btn")
                    ) {
                        Text("Switch the home screen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onOpenCustomise,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = CleanSecondaryButtonBg, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cleantv_setup_customise_btn")
                    ) {
                        Text("Customise", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
internal fun CleanToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Color.White, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = CleanAccentLink,
                uncheckedThumbColor = CleanMutedText,
                uncheckedTrackColor = CleanSecondaryButtonBg
            )
        )
    }
}

@Composable
private fun SetupStepWireframeCanvas(step: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tvW = w * 0.68f
        val tvH = h * 0.88f
        val left = (w - tvW) / 2f
        val top = (h - tvH) / 2f

        drawRoundRect(
            color = Color(0xFF0A0B0F),
            topLeft = Offset(left, top),
            size = Size(tvW, tvH),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        drawRoundRect(
            color = CleanCardBorder,
            topLeft = Offset(left, top),
            size = Size(tvW, tvH),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx())
        )

        val rowX = left + tvW * 0.45f
        val rowW = tvW * 0.44f
        for (i in 0..4) {
            val y = top + tvH * (0.18f + i * 0.16f)
            val highlighted = (step == 1 && i == 3) || (step == 2 && i == 2) || (step == 3 && i == 4)
            if (highlighted) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.08f),
                    topLeft = Offset(rowX - 6.dp.toPx(), y - 6.dp.toPx()),
                    size = Size(rowW + 12.dp.toPx(), 18.dp.toPx()),
                    cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.75f),
                    topLeft = Offset(rowX - 6.dp.toPx(), y - 6.dp.toPx()),
                    size = Size(rowW + 12.dp.toPx(), 18.dp.toPx()),
                    cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawLine(
                    color = Color.White,
                    start = Offset(rowX + 2.dp.toPx(), y + 3.dp.toPx()),
                    end = Offset(rowX + rowW * 0.56f, y + 3.dp.toPx()),
                    strokeWidth = 2.5.dp.toPx()
                )
                if (step == 1) {
                    for (d in 0..6) {
                        drawCircle(
                            color = CleanAccentLink,
                            radius = 1.6.dp.toPx(),
                            center = Offset(rowX + rowW * 0.66f + d * 4.5.dp.toPx(), y + 3.dp.toPx())
                        )
                    }
                } else {
                    drawCircle(
                        color = CleanSuccess,
                        radius = 4.dp.toPx(),
                        center = Offset(rowX + rowW - 4.dp.toPx(), y + 3.dp.toPx())
                    )
                }
            } else {
                drawLine(
                    color = Color.White.copy(alpha = 0.24f),
                    start = Offset(rowX, y + 3.dp.toPx()),
                    end = Offset(rowX + rowW * 0.78f, y + 3.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}
