package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adb.CleanYourTvEngine
import com.example.data.local.SavedTvEntity
import com.example.data.model.TvBrand
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val CleanBg = Color(0xFF07080E)
private val CleanTopGlow = Color(0xFF131833)
private val CleanCardBg = Color(0xFF121319)
private val CleanCardBorder = Color(0xFF262834)
private val CleanPrimaryButtonBg = Color(0xFFF3F4F7)
private val CleanPrimaryButtonText = Color(0xFF0A0B0F)
private val CleanSecondaryButtonBg = Color(0xFF191B23)
private val CleanSecondaryButtonBorder = Color(0xFF313443)
private val CleanAccentLink = Color(0xFF7D8EFF)
private val CleanMutedText = Color(0xFF9EA3B5)
private val CleanSuccess = Color(0xFF2CD489)

private enum class CleanYourTvFlowPage {
    LANDING,
    GUIDED_STEPS,
    RETURNING_SETUP
}

private data class CleanTvModelGuide(
    val id: String,
    val label: String,
    val brand: TvBrand,
    val step1Text: String,
    val step2Text: String,
    val step3Text: String
)

private val CLEAN_TV_MODEL_GUIDES = listOf(
    CleanTvModelGuide(
        id = "android_google_tv",
        label = "Google TV / Android TV (Default)",
        brand = TvBrand.GOOGLE_TV,
        step1Text = "On the TV, open Settings (the gear, top right), then Device Preferences > About. Press OK on \"Build\" seven times until the TV says \"You are now a developer\".",
        step2Text = "Press Back once to open Device Preferences > Developer options. Scroll down and switch ON \"USB debugging\" (and \"Network debugging\" if shown).",
        step3Text = "Keep your phone and TV on the same Wi-Fi. When your TV displays \"Allow USB debugging?\", tick \"Always allow from this computer\" and press OK."
    ),
    CleanTvModelGuide(
        id = "google_tv_system",
        label = "Google TV (System > About)",
        brand = TvBrand.GOOGLE_TV,
        step1Text = "On your TV, open Settings (top right gear) > System > About. Highlight \"Android TV OS build\" and press OK seven times until Developer mode turns on.",
        step2Text = "Go back to System > Developer options and turn ON \"USB debugging\".",
        step3Text = "Select your TV below when it appears, then press \"Allow\" on the TV screen popup to start CleanYourTV."
    ),
    CleanTvModelGuide(
        id = "sony_bravia",
        label = "Sony Bravia TV",
        brand = TvBrand.SONY_BRAVIA,
        step1Text = "On your Sony TV, open Settings > System > About (or Device Preferences > About). Click \"Android TV OS build\" seven times.",
        step2Text = "Open System > Developer options and switch ON \"USB debugging\" and \"ADB debugging\".",
        step3Text = "Wait for your Sony Bravia to appear below, tap Connect, and approve the debugging dialog on the TV."
    ),
    CleanTvModelGuide(
        id = "xiaomi_mi_tv",
        label = "Xiaomi / Mi TV / Redmi / PatchWall",
        brand = TvBrand.XIAOMI,
        step1Text = "Open TV Settings > Device Preferences > About. Press OK seven times on \"Build\" until \"You are now a developer\" appears.",
        step2Text = "Go back to Device Preferences > Developer options and turn ON both \"USB debugging\" and \"ADB debugging\".",
        step3Text = "Tap your Xiaomi TV once detected below and confirm \"Always allow\" on your TV screen."
    ),
    CleanTvModelGuide(
        id = "tcl_hisense_philips",
        label = "TCL / Hisense / Philips / Sharp / Realme",
        brand = TvBrand.TCL,
        step1Text = "Open Settings > System or Device Preferences > About. Press OK on \"Build\" seven times to unlock Developer options.",
        step2Text = "Return to Developer options and enable \"USB debugging\" (or \"Network debugging\").",
        step3Text = "When your TV is detected on Wi-Fi, tap it and approve the RSA authorization prompt on your TV."
    ),
    CleanTvModelGuide(
        id = "fire_tv",
        label = "Amazon Fire TV / Fire Stick",
        brand = TvBrand.AMAZON_FIRE,
        step1Text = "On Fire TV, go to Settings > My Fire TV > About. Press Select on your Fire TV device name seven times until Developer options unlocks.",
        step2Text = "Press Back, open Developer Options, and switch ON \"ADB Debugging\" and \"Apps from Unknown Sources\".",
        step3Text = "Make sure phone and Fire TV share the same Wi-Fi, then tap your Fire TV below and approve the prompt."
    ),
    CleanTvModelGuide(
        id = "nvidia_shield",
        label = "NVIDIA Shield TV",
        brand = TvBrand.NVIDIA_SHIELD,
        step1Text = "Open Settings > Device Preferences > About. Scroll to \"Build\" and click OK seven times.",
        step2Text = "Go to Device Preferences > Developer options and switch ON \"Network debugging\".",
        step3Text = "Tap your Shield TV once it appears on Wi-Fi and accept the authorization prompt on screen."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanYourTvTabScreen(
    uiState: MainUiState,
    savedTvs: List<SavedTvEntity>,
    onRefreshWifiAndScan: () -> Unit,
    onConnectTv: (ip: String, port: Int, name: String) -> Unit,
    onSelectBrand: (TvBrand) -> Unit,
    onSelectLocalCleanYourTvApk: (Uri?) -> Unit,
    onInspectOfficialGitHub: () -> Unit,
    onRunOfficialCleanYourTvOnly: () -> Unit,
    onPutEverythingBack: () -> Unit
) {
    val context = LocalContext.current
    var currentPage by rememberSaveable { mutableStateOf(CleanYourTvFlowPage.LANDING) }
    var guidedStep by rememberSaveable { mutableIntStateOf(1) } // 1..3
    var selectedModelId by rememberSaveable { mutableStateOf(CLEAN_TV_MODEL_GUIDES.first().id) }
    var showModelPickerSheet by rememberSaveable { mutableStateOf(false) }
    var manualIp by rememberSaveable { mutableStateOf("") }
    var manualPort by rememberSaveable { mutableStateOf("5555") }

    val selectedModel = remember(selectedModelId) {
        CLEAN_TV_MODEL_GUIDES.firstOrNull { it.id == selectedModelId } ?: CLEAN_TV_MODEL_GUIDES.first()
    }

    val localApkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSelectLocalCleanYourTvApk(uri)
    }

    val isConnected = uiState.connectionStatus == ConnectionStatus.CONNECTED

    // Auto-check Wi-Fi & look for TVs when entering the CleanYourTV tab
    LaunchedEffect(Unit) {
        if (!isConnected && !uiState.isScanning) {
            onRefreshWifiAndScan()
        }
    }

    if (currentPage != CleanYourTvFlowPage.LANDING) {
        BackHandler {
            if (currentPage == CleanYourTvFlowPage.GUIDED_STEPS && guidedStep > 1) {
                guidedStep -= 1
            } else {
                currentPage = CleanYourTvFlowPage.LANDING
            }
        }
    }

    fun openAndroidWifiSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    if (showModelPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModelPickerSheet = false },
            containerColor = CleanCardBg,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Choose your TV model",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Instructions below update for your TV's Settings menu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanMutedText
                )
                Spacer(Modifier.height(4.dp))
                CLEAN_TV_MODEL_GUIDES.forEach { guide ->
                    val active = guide.id == selectedModel.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) CleanAccentLink.copy(alpha = 0.16f) else CleanSecondaryButtonBg,
                        border = BorderStroke(
                            1.dp,
                            if (active) CleanAccentLink else CleanCardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedModelId = guide.id
                                onSelectBrand(guide.brand)
                                showModelPickerSheet = false
                            }
                            .testTag("cleanyourtv_model_${guide.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = guide.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            if (active) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Selected model",
                                    tint = CleanAccentLink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CleanTopGlow, CleanBg, CleanBg)
                )
            )
    ) {
        AnimatedContent(
            targetState = currentPage,
            label = "cleanyourtv_tab_page"
        ) { page ->
            when (page) {
                CleanYourTvFlowPage.LANDING -> {
                    CleanYourTvLandingView(
                        uiState = uiState,
                        isConnected = isConnected,
                        onOpenWifiSettings = ::openAndroidWifiSettings,
                        onLookAgain = onRefreshWifiAndScan,
                        onConnectTv = onConnectTv,
                        onStartGuidedSetup = {
                            guidedStep = 1
                            currentPage = CleanYourTvFlowPage.GUIDED_STEPS
                        },
                        onAlreadySetUpBefore = {
                            currentPage = CleanYourTvFlowPage.RETURNING_SETUP
                        },
                        onPickLocalApk = {
                            localApkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                        },
                        onRunOfficialCleanYourTv = onRunOfficialCleanYourTvOnly,
                        onPutEverythingBack = onPutEverythingBack
                    )
                }

                CleanYourTvFlowPage.GUIDED_STEPS -> {
                    CleanYourTvGuidedStepsView(
                        uiState = uiState,
                        isConnected = isConnected,
                        step = guidedStep,
                        modelGuide = selectedModel,
                        onBack = {
                            if (guidedStep > 1) guidedStep -= 1 else currentPage = CleanYourTvFlowPage.LANDING
                        },
                        onNextStep = {
                            if (guidedStep < 3) {
                                guidedStep += 1
                            } else if (isConnected) {
                                onRunOfficialCleanYourTvOnly()
                            } else {
                                currentPage = CleanYourTvFlowPage.RETURNING_SETUP
                            }
                        },
                        onChangeModel = { showModelPickerSheet = true },
                        onOpenWifiSettings = ::openAndroidWifiSettings,
                        onLookAgain = onRefreshWifiAndScan,
                        onConnectTv = onConnectTv,
                        onRunOfficialCleanYourTv = onRunOfficialCleanYourTvOnly
                    )
                }

                CleanYourTvFlowPage.RETURNING_SETUP -> {
                    CleanYourTvReturningSetupView(
                        uiState = uiState,
                        savedTvs = savedTvs,
                        isConnected = isConnected,
                        manualIp = manualIp,
                        manualPort = manualPort,
                        onManualIpChange = { manualIp = it },
                        onManualPortChange = { manualPort = it },
                        onBack = { currentPage = CleanYourTvFlowPage.LANDING },
                        onLookAgain = onRefreshWifiAndScan,
                        onConnectTv = onConnectTv,
                        onPickLocalApk = {
                            localApkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                        },
                        onInspectOfficialGitHub = onInspectOfficialGitHub,
                        onRunOfficialCleanYourTv = onRunOfficialCleanYourTvOnly,
                        onPutEverythingBack = onPutEverythingBack
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanYourTvLandingView(
    uiState: MainUiState,
    isConnected: Boolean,
    onOpenWifiSettings: () -> Unit,
    onLookAgain: () -> Unit,
    onConnectTv: (String, Int, String) -> Unit,
    onStartGuidedSetup: () -> Unit,
    onAlreadySetUpBefore: () -> Unit,
    onPickLocalApk: () -> Unit,
    onRunOfficialCleanYourTv: () -> Unit,
    onPutEverythingBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Mini Apple-TV-style CleanYourTV Launcher Preview Mockup (matching screenshot 2)
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CleanYourTvMiniLauncherPreviewCard(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(1.42f)
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(alpha = 0.24f))
                )
            }
        }

        // Exact CleanYourTV Headline & Calm Subtitle
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Your TV, tidied up.",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-0.6).sp
                    ),
                    color = Color.White
                )
                Text(
                    text = "Switch off the clutter, keep the apps you use, and get a calm home screen. Five minutes. Everything can be put back.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    ),
                    color = CleanMutedText
                )
            }
        }

        // Live Wi-Fi / Connected TV Status Card
        item {
            if (!uiState.isWifiConnected) {
                DifferentNetworksCard(
                    onOpenWifiSettings = onOpenWifiSettings,
                    onLookAgain = onLookAgain
                )
            } else if (isConnected) {
                ConnectedCleanYourTvActionCard(
                    uiState = uiState,
                    onPickLocalApk = onPickLocalApk,
                    onRunOfficialCleanYourTv = onRunOfficialCleanYourTv,
                    onPutEverythingBack = onPutEverythingBack
                )
            } else if (uiState.discoveredTvs.isNotEmpty()) {
                DiscoveredTvsCard(
                    uiState = uiState,
                    onConnectTv = onConnectTv,
                    onLookAgain = onLookAgain
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CleanCardBg,
                    border = BorderStroke(1.dp, CleanCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Filled.Wifi,
                                contentDescription = "Wi-Fi ready",
                                tint = CleanSuccess,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Same Wi-Fi ready (${uiState.localWifiIp})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "Official CleanYourTV runs Gathin23/cleanyourtv (0.5.0-beta1 flow) over Wi-Fi ADB without touching Rescue MyTV.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanMutedText
                        )
                        OutlinedButton(
                            onClick = onLookAgain,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CleanSecondaryButtonBg,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cleanyourtv_scan_again_btn")
                        ) {
                            Text("Look for TVs again", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Looking for TVs status pill
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(CleanCardBg)
                    .border(1.dp, CleanCardBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                if (isConnected) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(CleanSuccess)
                    )
                    Text(
                        text = "Connected to ${uiState.connectedTvName.ifBlank { uiState.connectedTvIp }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = if (uiState.discoveredTvs.isNotEmpty()) {
                            "Found ${uiState.discoveredTvs.size} TV(s) on your Wi-Fi"
                        } else {
                            "Looking for TVs on your Wi-Fi..."
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Primary white "Start" CTA + "I've set up a TV before" link
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isConnected) onRunOfficialCleanYourTv() else onStartGuidedSetup()
                    },
                    enabled = !uiState.allCleanState.isRunning,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CleanPrimaryButtonBg,
                        contentColor = CleanPrimaryButtonText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("cleanyourtv_start_button")
                ) {
                    Text(
                        text = if (isConnected) "Start CleanYourTV" else "Start",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(
                    onClick = onAlreadySetUpBefore,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cleanyourtv_setup_before_btn")
                ) {
                    Text(
                        text = "I've set up a TV before",
                        style = MaterialTheme.typography.titleSmall,
                        color = CleanAccentLink,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun CleanYourTvGuidedStepsView(
    uiState: MainUiState,
    isConnected: Boolean,
    step: Int,
    modelGuide: CleanTvModelGuide,
    onBack: () -> Unit,
    onNextStep: () -> Unit,
    onChangeModel: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onLookAgain: () -> Unit,
    onConnectTv: (String, Int, String) -> Unit,
    onRunOfficialCleanYourTv: () -> Unit
) {
    val stepDescription = when (step) {
        1 -> modelGuide.step1Text
        2 -> modelGuide.step2Text
        else -> modelGuide.step3Text
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top back arrow + CleanYourTV version badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cleanyourtv_step_back_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CleanCardBg,
                    border = BorderStroke(1.dp, CleanCardBorder)
                ) {
                    Text(
                        text = "CleanYourTV • 0.5.0-beta1",
                        style = MaterialTheme.typography.labelSmall,
                        color = CleanMutedText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Main Step Card with minimal TV wireframe illustration (matching screenshot 1)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CleanYourTvStepIllustration(
                        step = step,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                    )
                    Text(
                        text = "Step $step of 3",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Normal,
                        color = Color.White
                    )
                    Text(
                        text = stepDescription,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = CleanMutedText
                    )
                }
            }
        }

        // Dot progress bar + Next link
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..3).forEach { idx ->
                        val active = idx == step
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 22.dp else 7.dp,
                            label = "step_dot_w_$idx"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (active) Color.White else Color.White.copy(alpha = 0.28f),
                            label = "step_dot_c_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .width(dotWidth)
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(dotColor)
                        )
                    }
                }
                TextButton(
                    onClick = onNextStep,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cleanyourtv_step_next_btn")
                ) {
                    Text(
                        text = when {
                            step < 3 -> "Next"
                            isConnected -> "Run CleanYourTV"
                            else -> "Connect TV"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = CleanAccentLink,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Waiting for the TV / Discovered TVs / Connected TV CTA
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    if (isConnected) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = "Connected",
                            tint = CleanSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "TV Connected: ${uiState.connectedTvName.ifBlank { uiState.connectedTvIp }}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "Waiting for the TV...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                    }
                }

                if (isConnected) {
                    Button(
                        onClick = onRunOfficialCleanYourTv,
                        enabled = !uiState.allCleanState.isRunning,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CleanPrimaryButtonBg,
                            contentColor = CleanPrimaryButtonText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("cleanyourtv_step_run_btn")
                    ) {
                        Text("Run Official CleanYourTV Now", fontWeight = FontWeight.SemiBold)
                    }
                } else if (uiState.discoveredTvs.isNotEmpty()) {
                    DiscoveredTvsCard(
                        uiState = uiState,
                        onConnectTv = onConnectTv,
                        onLookAgain = onLookAgain
                    )
                }

                Text(
                    text = "Menu names may differ a little on your TV.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CleanMutedText,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = "Phone and TV must be on the same Wi-Fi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CleanMutedText,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                TextButton(
                    onClick = onChangeModel,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cleanyourtv_change_model_btn")
                ) {
                    Text(
                        text = "Not this TV? Change model",
                        style = MaterialTheme.typography.titleSmall,
                        color = CleanAccentLink,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Network Warning Card below if Wi-Fi is off (matches screenshot 1)
        if (!uiState.isWifiConnected) {
            item {
                DifferentNetworksCard(
                    onOpenWifiSettings = onOpenWifiSettings,
                    onLookAgain = onLookAgain
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun CleanYourTvReturningSetupView(
    uiState: MainUiState,
    savedTvs: List<SavedTvEntity>,
    isConnected: Boolean,
    manualIp: String,
    manualPort: String,
    onManualIpChange: (String) -> Unit,
    onManualPortChange: (String) -> Unit,
    onBack: () -> Unit,
    onLookAgain: () -> Unit,
    onConnectTv: (String, Int, String) -> Unit,
    onPickLocalApk: () -> Unit,
    onInspectOfficialGitHub: () -> Unit,
    onRunOfficialCleanYourTv: () -> Unit,
    onPutEverythingBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "Official CleanYourTV Runner",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(40.dp))
            }
        }

        // Official CleanYourTV GitHub Engine Card (Strictly CleanYourTV ONLY)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CleanAccentLink.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.CleaningServices,
                                contentDescription = null,
                                tint = CleanAccentLink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CleanYourTV (Official GitHub)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = CleanYourTvEngine.DEFAULT_GITHUB_REPO_URL,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = CleanMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = "Runs ONLY official CleanYourTV (Gathin23/cleanyourtv & cleanyourtv-0.5.0-beta1 flow): safe reversible debloat, zero ads, Apple TV calm launcher, and full 1-tap restore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CleanMutedText
                    )

                    uiState.selectedLocalLauncherApkName?.let { apkName ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CleanSuccess.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CleanSuccess.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Selected CleanYourTV APK: $apkName",
                                style = MaterialTheme.typography.labelMedium,
                                color = CleanSuccess,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onPickLocalApk,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CleanSecondaryButtonBg,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cleanyourtv_pick_apk_btn")
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("0.5.0 APK", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onInspectOfficialGitHub,
                            enabled = !uiState.isInspectingRepo,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CleanSecondaryButtonBg,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cleanyourtv_inspect_github_btn")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (uiState.isInspectingRepo) "Checking..." else "Check GitHub", maxLines = 1)
                        }
                    }

                    uiState.repoInspection?.let { info ->
                        Text(
                            text = info.summary,
                            style = MaterialTheme.typography.labelSmall,
                            color = CleanMutedText
                        )
                    }

                    Button(
                        onClick = onRunOfficialCleanYourTv,
                        enabled = !uiState.allCleanState.isRunning,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CleanPrimaryButtonBg,
                            contentColor = CleanPrimaryButtonText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("cleanyourtv_run_official_btn")
                    ) {
                        Text(
                            text = if (uiState.allCleanState.isRunning) {
                                "Running CleanYourTV (${uiState.allCleanState.progressPercent}%)..."
                            } else {
                                "Run Official CleanYourTV"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = onPutEverythingBack,
                        enabled = !uiState.isBusy && !uiState.allCleanState.isRunning,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CleanSecondaryButtonBg,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("cleanyourtv_put_back_btn")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Put everything back", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Quick TV Connect Card (Saved TVs + Discovered TVs + Direct IP)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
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
                        Text(
                            text = if (isConnected) "Connected TV" else "Connect your TV over Wi-Fi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        TextButton(onClick = onLookAgain) {
                            Text("Scan Wi-Fi", color = CleanAccentLink)
                        }
                    }

                    if (isConnected) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = CleanSuccess, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${uiState.connectedTvName} (${uiState.connectedTvIp}:${uiState.connectedTvPort})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }

                    if (savedTvs.isNotEmpty()) {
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
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Filled.Tv, contentDescription = null, tint = CleanAccentLink, modifier = Modifier.size(18.dp))
                                        Column {
                                            Text(tv.friendlyName, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                            Text("${tv.ipAddress}:${tv.port}", color = CleanMutedText, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                                        }
                                    }
                                    Text("Connect", color = CleanAccentLink, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = manualIp,
                            onValueChange = onManualIpChange,
                            placeholder = { Text("TV IP (e.g. 192.168.1.42)", color = CleanMutedText) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = CleanAccentLink,
                                unfocusedBorderColor = CleanSecondaryButtonBorder
                            ),
                            modifier = Modifier
                                .weight(1.7f)
                                .testTag("cleanyourtv_manual_ip_input")
                        )
                        OutlinedTextField(
                            value = manualPort,
                            onValueChange = onManualPortChange,
                            placeholder = { Text("5555", color = CleanMutedText) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = CleanAccentLink,
                                unfocusedBorderColor = CleanSecondaryButtonBorder
                            ),
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val ip = manualIp.trim()
                            val port = manualPort.trim().toIntOrNull() ?: 5555
                            if (ip.isNotEmpty()) onConnectTv(ip, port, "Android TV ($ip)")
                        },
                        enabled = manualIp.isNotBlank(),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CleanSecondaryButtonBg,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cleanyourtv_connect_ip_btn")
                    ) {
                        Text("Connect to TV", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun DifferentNetworksCard(
    onOpenWifiSettings: () -> Unit,
    onLookAgain: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CleanCardBg,
        border = BorderStroke(1.dp, CleanCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Network warning",
                tint = CleanMutedText,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = "Phone and TV are on different networks",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = Color.White
            )
            Text(
                text = "Wi-Fi is off. The TV can only be reached over the same Wi-Fi.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = CleanMutedText
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onOpenWifiSettings,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CleanPrimaryButtonBg,
                    contentColor = CleanPrimaryButtonText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("cleanyourtv_open_wifi_settings_btn")
            ) {
                Text("Open Wi-Fi settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            }
            OutlinedButton(
                onClick = onLookAgain,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CleanSecondaryButtonBg,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("cleanyourtv_look_again_btn")
            ) {
                Text("I'm on the right one, look again", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ConnectedCleanYourTvActionCard(
    uiState: MainUiState,
    onPickLocalApk: () -> Unit,
    onRunOfficialCleanYourTv: () -> Unit,
    onPutEverythingBack: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CleanCardBg,
        border = BorderStroke(1.dp, CleanSuccess.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = CleanSuccess, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.connectedTvName.ifBlank { "Android TV Connected" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "${uiState.connectedTvIp}:${uiState.connectedTvPort} • Official Gathin23/cleanyourtv",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = CleanMutedText
                    )
                }
            }

            Text(
                text = "Ready to run official CleanYourTV on your TV. Your apps stay intact and everything can be put back anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = CleanMutedText
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onPickLocalApk,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CleanSecondaryButtonBg,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text(
                        text = if (uiState.selectedLocalLauncherApkName != null) "APK Ready" else "0.5.0 APK",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onPutEverythingBack,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CleanSecondaryButtonBg,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text("Put back", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DiscoveredTvsCard(
    uiState: MainUiState,
    onConnectTv: (String, Int, String) -> Unit,
    onLookAgain: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CleanCardBg,
        border = BorderStroke(1.dp, CleanCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TVs found on your Wi-Fi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                TextButton(onClick = onLookAgain) {
                    Text("Refresh", color = CleanAccentLink)
                }
            }
            uiState.discoveredTvs.forEach { tv ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CleanSecondaryButtonBg,
                    border = BorderStroke(1.dp, CleanSecondaryButtonBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onConnectTv(tv.ipAddress, tv.port, tv.name) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Tv, contentDescription = null, tint = CleanAccentLink, modifier = Modifier.size(20.dp))
                            Column {
                                Text(tv.name, color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text("${tv.ipAddress}:${tv.port}", color = CleanMutedText, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                            }
                        }
                        Text("Connect", color = CleanAccentLink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/**
 * Minimal Apple-TV-style CleanYourTV launcher preview card matching the user's screenshot.
 */
@Composable
private fun CleanYourTvMiniLauncherPreviewCard(modifier: Modifier = Modifier) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "GOOD MORNING"
            hour < 17 -> "GOOD AFTERNOON"
            else -> "GOOD EVENING"
        }
    }
    val timeText = remember { SimpleDateFormat("h:mm", Locale.US).format(Date()) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF1A1418))
            .border(1.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF47151A), Color(0xFF281014), Color(0xFF140D11))
                    )
                )
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header row: Greeting + Clock + 3 minimal glass pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = greeting,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 8.sp,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = timeText,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Light
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(0.75.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(99.dp))
                            )
                        }
                    }
                }

                // Focused app label + clean 4-tile Apple-TV-style dock
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "YouTube",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.34f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Focused YouTube red tile
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF99121B))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.92f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("YouTube", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            // Prime Video blue tile
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0E68C7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("prime video", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            // Neutral grey tile
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF474952))
                            )
                            // Teal tile
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF157B6E))
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom wireframe TV Settings illustration matching Screenshot 1 (Step 1, 2, 3 of 3).
 */
@Composable
private fun CleanYourTvStepIllustration(
    step: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outerW = w * 0.72f
        val outerH = h * 0.90f
        val left = (w - outerW) / 2f
        val top = (h - outerH) / 2f

        // Outer TV bezel
        drawRoundRect(
            color = Color(0xFF2B2D38),
            topLeft = Offset(left, top),
            size = Size(outerW, outerH),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(width = 2.5f)
        )
        // Inner TV frame
        val inset = 10f
        drawRoundRect(
            color = Color(0xFF1D1F28),
            topLeft = Offset(left + inset, top + inset),
            size = Size(outerW - inset * 2, outerH - inset * 2),
            cornerRadius = CornerRadius(18f, 18f),
            style = Stroke(width = 2f)
        )

        val menuLeft = left + outerW * 0.44f
        val menuW = outerW * 0.46f

        when (step) {
            1 -> {
                // Settings list lines + highlighted "Build" row with 7 tap dots
                val rowYs = listOf(0.18f, 0.30f, 0.42f, 0.54f, 0.80f)
                rowYs.forEachIndexed { idx, frac ->
                    val y = top + outerH * frac
                    val lineW = if (idx == 0) menuW * 0.36f else menuW * (0.65f - (idx % 2) * 0.1f)
                    drawLine(
                        color = Color(0xFF565A6B),
                        start = Offset(menuLeft, y),
                        end = Offset(menuLeft + lineW, y),
                        strokeWidth = 4.5f
                    )
                }
                val focusY = top + outerH * 0.62f
                val focusH = outerH * 0.16f
                drawRoundRect(
                    color = Color(0xFF232634),
                    topLeft = Offset(menuLeft - 10f, focusY),
                    size = Size(menuW + 14f, focusH),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.88f),
                    topLeft = Offset(menuLeft - 10f, focusY),
                    size = Size(menuW + 14f, focusH),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 2.5f)
                )
                // Build bar
                drawLine(
                    color = Color.White,
                    start = Offset(menuLeft + 4f, focusY + focusH / 2f),
                    end = Offset(menuLeft + menuW * 0.52f, focusY + focusH / 2f),
                    strokeWidth = 6f
                )
                // 7 indigo tap dots
                val startDotX = menuLeft + menuW * 0.66f
                for (d in 0 until 7) {
                    drawCircle(
                        color = CleanAccentLink,
                        radius = 3.2f,
                        center = Offset(startDotX + d * 8.5f, focusY + focusH / 2f)
                    )
                }
            }
            2 -> {
                // Developer options toggle ON
                val rowYs = listOf(0.22f, 0.36f, 0.72f)
                rowYs.forEach { frac ->
                    val y = top + outerH * frac
                    drawLine(
                        color = Color(0xFF565A6B),
                        start = Offset(menuLeft, y),
                        end = Offset(menuLeft + menuW * 0.6f, y),
                        strokeWidth = 4.5f
                    )
                }
                val focusY = top + outerH * 0.46f
                val focusH = outerH * 0.18f
                drawRoundRect(
                    color = Color(0xFF232634),
                    topLeft = Offset(menuLeft - 10f, focusY),
                    size = Size(menuW + 14f, focusH),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.88f),
                    topLeft = Offset(menuLeft - 10f, focusY),
                    size = Size(menuW + 14f, focusH),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 2.5f)
                )
                drawLine(
                    color = Color.White,
                    start = Offset(menuLeft + 4f, focusY + focusH / 2f),
                    end = Offset(menuLeft + menuW * 0.54f, focusY + focusH / 2f),
                    strokeWidth = 6f
                )
                // Toggle pill ON
                val pillW = 34f
                val pillH = 18f
                val pillX = menuLeft + menuW - pillW - 4f
                val pillY = focusY + (focusH - pillH) / 2f
                drawRoundRect(
                    color = CleanAccentLink,
                    topLeft = Offset(pillX, pillY),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawCircle(
                    color = Color.White,
                    radius = 7f,
                    center = Offset(pillX + pillW - 9f, pillY + pillH / 2f)
                )
            }
            else -> {
                // Centered TV RSA Authorization Popup ("Allow USB debugging?")
                val dlgW = outerW * 0.64f
                val dlgH = outerH * 0.58f
                val dlgLeft = left + (outerW - dlgW) / 2f
                val dlgTop = top + (outerH - dlgH) / 2f
                drawRoundRect(
                    color = Color(0xFF1B1E2B),
                    topLeft = Offset(dlgLeft, dlgTop),
                    size = Size(dlgW, dlgH),
                    cornerRadius = CornerRadius(16f, 16f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(dlgLeft, dlgTop),
                    size = Size(dlgW, dlgH),
                    cornerRadius = CornerRadius(16f, 16f),
                    style = Stroke(width = 2f)
                )
                drawLine(
                    color = Color.White,
                    start = Offset(dlgLeft + 18f, dlgTop + dlgH * 0.28f),
                    end = Offset(dlgLeft + dlgW * 0.72f, dlgTop + dlgH * 0.28f),
                    strokeWidth = 5.5f
                )
                drawLine(
                    color = Color(0xFF6B7085),
                    start = Offset(dlgLeft + 18f, dlgTop + dlgH * 0.46f),
                    end = Offset(dlgLeft + dlgW * 0.84f, dlgTop + dlgH * 0.46f),
                    strokeWidth = 4f
                )
                // Highlighted Allow pill button
                val btnW = dlgW * 0.38f
                val btnH = dlgH * 0.24f
                drawRoundRect(
                    color = CleanAccentLink,
                    topLeft = Offset(dlgLeft + dlgW - btnW - 16f, dlgTop + dlgH - btnH - 14f),
                    size = Size(btnW, btnH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
    }
}
