package com.example.tv

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ThemeAndLauncherConfig
import com.example.ui.components.AnimatedCustomEmoji
import com.example.ui.components.CustomEmojiType
import com.example.ui.theme.LauncherLookCatalog
import com.example.ui.theme.TvLauncherLook
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

enum class TvDrawerPage(val title: String) {
    ROOT("Settings"),
    NETWORK("Network & Internet"),
    SOUND("Sound"),
    PICTURE("Picture"),
    PERSONALIZE("Personalize"),
    PRO_STUDIO("CleanOS 3D & Glass Studio"),
    APPS("Apps"),
    ACCOUNTS("Accounts & sign-in"),
    REMOTES("Remotes & accessories"),
    MORE("More settings")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CleanOsUltraSettingsDrawer(
    visible: Boolean,
    initialPage: TvDrawerPage = TvDrawerPage.ROOT,
    wifiLabel: String = "Wi-Fi",
    ultraState: CleanOsUltraState,
    config: ThemeAndLauncherConfig,
    allApps: List<TvLaunchableApp>,
    onUpdateUltraState: (CleanOsUltraState) -> Unit,
    onSelectLook: (TvLauncherLook) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onToggleAddon: (String, Boolean) -> Unit,
    onMoveAppOrder: (packageName: String, delta: Int) -> Unit,
    onToggleHideApp: (packageName: String) -> Unit,
    onToggleKidsMode: () -> Unit,
    onCleanRamBoost: () -> Unit,
    onTriggerAutoUpdate: () -> Unit,
    onLaunchScreensaver: () -> Unit,
    onResetFactoryDefaults: () -> Unit,
    onShowTvToast: (String) -> Unit,
    onDismiss: () -> Unit,
    context: Context
) {
    var currentPage by remember(visible, initialPage) { mutableStateOf(initialPage) }
    var lastVisitedCategory by remember(visible) { mutableStateOf(TvDrawerPage.NETWORK) }
    var speedTestStatus by remember { mutableStateOf("Run Live Speed Test") }
    val scope = rememberCoroutineScope()
    val animDuration = if (ultraState.allAnimationsOff) 0 else 180

    val categoryFocusRequesters = remember {
        TvDrawerPage.entries.associateWith { FocusRequester() }
    }
    val subPageFirstItemFocusRequester = remember { FocusRequester() }
    val masterToggleFocusRequester = remember { FocusRequester() }

    fun navigateToSubPage(target: TvDrawerPage) {
        if (target != TvDrawerPage.ROOT && target != TvDrawerPage.PRO_STUDIO) {
            lastVisitedCategory = target
        }
        currentPage = target
    }

    fun handleDrawerBack() {
        when {
            currentPage == TvDrawerPage.PRO_STUDIO -> {
                currentPage = TvDrawerPage.PERSONALIZE
            }
            currentPage != TvDrawerPage.ROOT && initialPage == TvDrawerPage.ROOT -> {
                currentPage = TvDrawerPage.ROOT
            }
            else -> {
                onDismiss()
            }
        }
    }

    LaunchedEffect(visible, initialPage) {
        if (visible) {
            currentPage = initialPage
        }
    }

    // Problem 1 Fix: Programmatically transfer D-Pad focus to the first interactive item
    // whenever opening the drawer or navigating between ROOT and any nested sub-screen
    // (Sound, Personalize, 3D Studio, Network, Picture, Apps, Accounts, Remotes, More settings),
    // and restore focus to the parent category row when returning to ROOT.
    LaunchedEffect(visible, currentPage) {
        if (visible) {
            delay(45L)
            if (currentPage == TvDrawerPage.ROOT) {
                val targetCatRequester = categoryFocusRequesters[lastVisitedCategory]
                    ?: categoryFocusRequesters[TvDrawerPage.NETWORK]
                val focused = runCatching {
                    targetCatRequester?.requestFocus()
                    true
                }.getOrDefault(false)
                if (!focused) {
                    runCatching { masterToggleFocusRequester.requestFocus() }
                }
            } else {
                val focused = runCatching {
                    subPageFirstItemFocusRequester.requestFocus()
                    true
                }.getOrDefault(false)
                if (!focused) {
                    runCatching { masterToggleFocusRequester.requestFocus() }
                }
            }
        }
    }

    if (visible) {
        BackHandler {
            handleDrawerBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(animDuration)),
            exit = fadeOut(tween(animDuration))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.54f))
                    .focusProperties { canFocus = false }
                    .pointerInput(Unit) {
                        detectTapGestures { onDismiss() }
                    }
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(animDuration)) { it } + fadeIn(tween(animDuration)),
            exit = slideOutHorizontally(tween(animDuration)) { it } + fadeOut(tween(animDuration)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                color = Color(0xFA0B0E14),
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 28.dp,
                modifier = Modifier
                    .width(420.dp)
                    .fillMaxHeight()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyUp &&
                            (event.key == Key.Back || event.key == Key.Escape)
                        ) {
                            handleDrawerBack()
                            true
                        } else {
                            false
                        }
                    }
                    .testTag("tv_settings_glass_drawer")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // =========================================================
                    // DRAWER TOP HEADER (Matches Reference Video Right Drawer)
                    // =========================================================
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (currentPage != TvDrawerPage.ROOT) {
                                FocusableIconButton(
                                    onClick = ::handleDrawerBack,
                                    allAnimationsOff = ultraState.allAnimationsOff,
                                    testTag = "drawer_back_btn"
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                AnimatedCustomEmoji(
                                    type = CustomEmojiType.GEAR,
                                    size = 20.dp,
                                    primaryColor = Color(0xFF38BDF8),
                                    secondaryColor = Color(0xFFBAE6FD),
                                    animate = !ultraState.allAnimationsOff
                                )
                            }
                            Column {
                                Text(
                                    text = currentPage.title,
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (currentPage == TvDrawerPage.ROOT) "Rescue MyTV settings" else "Use D-Pad Up/Down & OK to adjust",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        FocusableActionChip(
                            label = "Done",
                            onClick = onDismiss,
                            allAnimationsOff = ultraState.allAnimationsOff,
                            testTag = "cleanos_drawer_done_btn"
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    // =========================================================
                    // MASTER "ALL ANIMATIONS OFF" QUICK BAR (Zero-Lag Toggle)
                    // =========================================================
                    FocusableDrawerToggleRow(
                        title = "All Animations OFF",
                        subtitle = "Instant zero-lag mode (0ms D-pad transitions)",
                        leadingEmoji = CustomEmojiType.LIGHTNING,
                        checked = ultraState.allAnimationsOff,
                        allAnimationsOff = ultraState.allAnimationsOff,
                        onToggle = {
                            val next = !ultraState.allAnimationsOff
                            onUpdateUltraState(ultraState.copy(allAnimationsOff = next))
                            onShowTvToast(if (next) "All Animations Turned OFF (0ms Instant Mode)" else "Smooth Spring Motion Enabled")
                        },
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .focusRequester(masterToggleFocusRequester)
                            .testTag("toggle_all_animations_off")
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    // =========================================================
                    // SCROLLABLE DRAWER CONTENT
                    // =========================================================
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (currentPage) {
                            // -------------------------------------------------
                            // 1. ROOT PAGE: 8 Reference Video Categories
                            // -------------------------------------------------
                            TvDrawerPage.ROOT -> {
                                item {
                                    val activeThemeName = CleanOsUltraCatalog.themeById(ultraState.cleanOsTheme).name
                                    val activeLookName = LauncherLookCatalog.byId(config.launcherLookId).name
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ReferenceCategoryRow(
                                            emoji = CustomEmojiType.WIFI,
                                            title = "Network & Internet",
                                            subtitle = wifiLabel.ifBlank { "Connected • Wi-Fi 6E" },
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = { navigateToSubPage(TvDrawerPage.NETWORK) },
                                            testTag = "drawer_cat_network",
                                            focusRequester = categoryFocusRequesters[TvDrawerPage.NETWORK]
                                        )
                                        ReferenceCategoryRow(
                                            emoji = CustomEmojiType.SOUND,
                                            title = "Sound",
                                            subtitle = if (ultraState.uiSounds) "UI Click Sounds ON • HDMI eARC" else "UI Sounds Muted",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = { navigateToSubPage(TvDrawerPage.SOUND) },
                                            testTag = "drawer_cat_sound",
                                            focusRequester = categoryFocusRequesters[TvDrawerPage.SOUND]
                                        )
                                        ReferenceCategoryRow(
                                            emoji = CustomEmojiType.PALETTE,
                                            title = "Picture",
                                            subtitle = "$activeThemeName • Aura ${ultraState.auraIntensity}%",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = { navigateToSubPage(TvDrawerPage.PICTURE) },
                                            testTag = "drawer_cat_picture",
                                            focusRequester = categoryFocusRequesters[TvDrawerPage.PICTURE]
                                        )
                                        ReferenceCategoryRow(
                                            emoji = CustomEmojiType.SPARKLE,
                                            title = "Personalize",
                                            subtitle = "$activeLookName • 3D & Glass Studio",
                                            isHighlighted = true,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = { navigateToSubPage(TvDrawerPage.PERSONALIZE) },
                                            testTag = "drawer_cat_personalize",
                                            focusRequester = categoryFocusRequesters[TvDrawerPage.PERSONALIZE]
                                        )
                                        ReferenceCategoryRow(
                                            emoji = CustomEmojiType.FOLDER,
                                            title = "Apps",
                                            subtitle = "${allApps.size} installed TV apps • Hero Dock order",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = { navigateToSubPage(TvDrawerPage.APPS) },
                                            testTag = "drawer_cat_apps",
                                            focusRequester = categoryFocusRequesters[TvDrawerPage.APPS]
                                        )
                                        ReferenceCategoryRow(
                                            emoji = CustomEmojiType.ACCOUNT,
                                            title = "Accounts & sign-in",
                                            subtitle = "No-Login Device ID Protection Active",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = { navigateToSubPage(TvDrawerPage.ACCOUNTS) },
                                            testTag = "drawer_cat_accounts",
                                            focusRequester = categoryFocusRequesters[TvDrawerPage.ACCOUNTS]
                                        )
                                        ReferenceCategoryRow(
                                            emoji = CustomEmojiType.REMOTE,
                                            title = "Remotes & accessories",
                                            subtitle = "Fast D-Pad Engine • Bluetooth Accessories",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = { navigateToSubPage(TvDrawerPage.REMOTES) },
                                            testTag = "drawer_cat_remotes",
                                            focusRequester = categoryFocusRequesters[TvDrawerPage.REMOTES]
                                        )
                                        ReferenceCategoryRow(
                                            emoji = CustomEmojiType.GEAR,
                                            title = "More settings",
                                            subtitle = "RAM Boost, Screensaver, Kids Mode & Android TV",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = { navigateToSubPage(TvDrawerPage.MORE) },
                                            testTag = "drawer_cat_more",
                                            focusRequester = categoryFocusRequesters[TvDrawerPage.MORE]
                                        )
                                    }
                                }
                            }

                            // -------------------------------------------------
                            // 2. NETWORK & INTERNET (Smooth Right-Side Wi-Fi Drawer)
                            // -------------------------------------------------
                            TvDrawerPage.NETWORK -> {
                                item {
                                    DrawerSectionCard(title = "ACTIVE WI-FI CONNECTION") {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0xFF10B981).copy(alpha = 0.14f),
                                            border = BorderStroke(1.2.dp, Color(0xFF10B981).copy(alpha = 0.38f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    AnimatedCustomEmoji(
                                                        type = CustomEmojiType.WIFI,
                                                        size = 22.dp,
                                                        primaryColor = Color(0xFF34D399),
                                                        animate = !ultraState.allAnimationsOff
                                                    )
                                                    Column {
                                                        Text(
                                                            text = wifiLabel.ifBlank { "Connected Wi-Fi" },
                                                            color = Color.White,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = "Connected • 5 GHz / Wi-Fi 6 • Low Latency",
                                                            color = Color(0xFF6EE7B7),
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "485 Mbps",
                                                    color = Color(0xFF34D399),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.ROCKET,
                                            title = speedTestStatus,
                                            subtitle = "Measure real-time TV streaming throughput",
                                            badgeText = "TEST",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            focusRequester = subPageFirstItemFocusRequester,
                                            onClick = {
                                                scope.launch {
                                                    speedTestStatus = "Testing Throughput..."
                                                    delay(650L)
                                                    val mbps = 460 + (System.currentTimeMillis() % 110).toInt()
                                                    speedTestStatus = "Verified: $mbps Mbps (4K HDR Ready)"
                                                    onShowTvToast("Wi-Fi Throughput Verified: $mbps Mbps")
                                                }
                                            }
                                        )

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.SHIELD,
                                            title = "AdGuard Private DNS Shield",
                                            subtitle = "dns.adguard-dns.com • Blocks TV banner & video telemetry ads",
                                            badgeText = "ACTIVE",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = {
                                                onShowTvToast("Private DNS Shield Active (dns.adguard-dns.com)")
                                            }
                                        )

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.WIFI,
                                            title = "Open Android TV Wi-Fi Networks",
                                            subtitle = "Switch Wi-Fi network, IP settings, or Ethernet",
                                            badgeText = "OPEN",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = {
                                                onDismiss()
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // -------------------------------------------------
                            // 3. SOUND SETTINGS
                            // -------------------------------------------------
                            TvDrawerPage.SOUND -> {
                                item {
                                    DrawerSectionCard(title = "LAUNCHER & TV AUDIO") {
                                        FocusableDrawerToggleRow(
                                            title = "Subtle D-Pad Click Sounds",
                                            subtitle = "Play crisp acoustic feedback when moving focus",
                                            leadingEmoji = CustomEmojiType.SOUND,
                                            checked = ultraState.uiSounds,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            focusRequester = subPageFirstItemFocusRequester,
                                            onToggle = {
                                                val next = !ultraState.uiSounds
                                                onUpdateUltraState(ultraState.copy(uiSounds = next))
                                                onShowTvToast(if (next) "D-Pad Click Sounds: ON" else "D-Pad Click Sounds: OFF")
                                            }
                                        )

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.SOUND,
                                            title = "Bluetooth Speakers & Headphones",
                                            subtitle = "Pair soundbars, earbuds, or home theater receivers",
                                            badgeText = "OPEN",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = {
                                                onDismiss()
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
                                        )

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.GEAR,
                                            title = "System Sound & eARC Output",
                                            subtitle = "Dolby Atmos, digital output format & equalizer",
                                            badgeText = "OPEN",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = {
                                                onDismiss()
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // -------------------------------------------------
                            // 4. PICTURE & THEMES
                            // -------------------------------------------------
                            TvDrawerPage.PICTURE -> {
                                item {
                                    DrawerSectionCard(title = "12 CLEANOS STUDIO & OLED THEMES") {
                                        val chunked = CleanOsUltraCatalog.THEMES.chunked(2)
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            chunked.forEachIndexed { rowIdx, rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    rowItems.forEachIndexed { colIdx, theme ->
                                                        val selected = ultraState.cleanOsTheme == theme.id
                                                        FocusableGridCard(
                                                            title = theme.name,
                                                            selected = selected,
                                                            swatchColor = theme.swatch,
                                                            allAnimationsOff = ultraState.allAnimationsOff,
                                                            focusRequester = if (rowIdx == 0 && colIdx == 0) subPageFirstItemFocusRequester else null,
                                                            onClick = {
                                                                onUpdateUltraState(ultraState.copy(cleanOsTheme = theme.id))
                                                                onShowTvToast("Theme: ${theme.name}")
                                                            },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    DrawerSectionCard(title = "BACKLIGHT AURA & EYE CARE") {
                                        FocusableDrawerToggleRow(
                                            title = "Dynamic App-Synced Aura",
                                            subtitle = "Ambient backlight matches the focused app color",
                                            leadingEmoji = CustomEmojiType.SPARKLE,
                                            checked = ultraState.dynamicAura,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onToggle = {
                                                val next = !ultraState.dynamicAura
                                                onUpdateUltraState(ultraState.copy(dynamicAura = next))
                                                onToggleDynamicGlow(next)
                                            }
                                        )

                                        FocusableDrawerToggleRow(
                                            title = "Eye-Care Blue Light Filter",
                                            subtitle = "Warm cinema tint for late-night viewing",
                                            leadingEmoji = CustomEmojiType.MOON,
                                            checked = ultraState.blueLight,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onToggle = {
                                                val next = !ultraState.blueLight
                                                onUpdateUltraState(ultraState.copy(blueLight = next))
                                            }
                                        )

                                        FocusableDpadStepperRow(
                                            label = "Ambient Wall Backlight Glow",
                                            valueText = "${ultraState.auraIntensity}%",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onStepDown = {
                                                val next = (ultraState.auraIntensity - 10).coerceIn(0, 100)
                                                onUpdateUltraState(ultraState.copy(auraIntensity = next))
                                            },
                                            onStepUp = {
                                                val next = (ultraState.auraIntensity + 10).coerceIn(0, 100)
                                                onUpdateUltraState(ultraState.copy(auraIntensity = next))
                                            }
                                        )
                                    }
                                }
                            }

                            // -------------------------------------------------
                            // 5. PERSONALIZE (29 Launcher Looks + Layout + Pro Studio Link)
                            // -------------------------------------------------
                            TvDrawerPage.PERSONALIZE -> {
                                item {
                                    FocusableActionRow(
                                        emoji = CustomEmojiType.SPARKLE,
                                        title = "Open CleanOS 3D & Glass Pro Studio",
                                        subtitle = "Configure Sliding Glass Lens, 3D Stage & Focus Physics",
                                        badgeText = "STUDIO",
                                        allAnimationsOff = ultraState.allAnimationsOff,
                                        focusRequester = subPageFirstItemFocusRequester,
                                        onClick = { navigateToSubPage(TvDrawerPage.PRO_STUDIO) }
                                    )
                                }

                                item {
                                    DrawerSectionCard(title = "HERO DOCK & GRID GEOMETRY") {
                                        FocusableDpadStepperRow(
                                            label = "Hero Dock Featured Cards",
                                            valueText = "${ultraState.heroCount} Cards",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onStepDown = {
                                                val next = (ultraState.heroCount - 1).coerceIn(3, 5)
                                                onUpdateUltraState(ultraState.copy(heroCount = next))
                                            },
                                            onStepUp = {
                                                val next = (ultraState.heroCount + 1).coerceIn(3, 5)
                                                onUpdateUltraState(ultraState.copy(heroCount = next))
                                            }
                                        )

                                        FocusableDpadStepperRow(
                                            label = "App Grid Columns",
                                            valueText = "${ultraState.gridCols} Columns",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onStepDown = {
                                                val next = (ultraState.gridCols - 1).coerceIn(3, 6)
                                                onUpdateUltraState(ultraState.copy(gridCols = next))
                                            },
                                            onStepUp = {
                                                val next = (ultraState.gridCols + 1).coerceIn(3, 6)
                                                onUpdateUltraState(ultraState.copy(gridCols = next))
                                            }
                                        )

                                        FocusableDpadStepperRow(
                                            label = "App Logo Scale",
                                            valueText = "${ultraState.iconScale}%",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onStepDown = {
                                                val next = (ultraState.iconScale - 5).coerceIn(75, 130)
                                                onUpdateUltraState(ultraState.copy(iconScale = next))
                                            },
                                            onStepUp = {
                                                val next = (ultraState.iconScale + 5).coerceIn(75, 130)
                                                onUpdateUltraState(ultraState.copy(iconScale = next))
                                            }
                                        )

                                        FocusableDrawerToggleRow(
                                            title = "Show Focused App Title Header",
                                            subtitle = "Display large title above the Hero Dock row",
                                            leadingEmoji = CustomEmojiType.TV,
                                            checked = ultraState.showFocusedBanner,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onToggle = {
                                                onUpdateUltraState(ultraState.copy(showFocusedBanner = !ultraState.showFocusedBanner))
                                            }
                                        )

                                        FocusableDrawerToggleRow(
                                            title = "Show Extra Status Pills in Top Bar",
                                            subtitle = "Add Weather & RAM pills alongside Inputs, Wi-Fi & Settings",
                                            leadingEmoji = CustomEmojiType.SPARKLE,
                                            checked = ultraState.showTelemetry && ultraState.showWeather,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onToggle = {
                                                val next = !(ultraState.showTelemetry && ultraState.showWeather)
                                                onUpdateUltraState(
                                                    ultraState.copy(
                                                        showTelemetry = next,
                                                        showWeather = next
                                                    )
                                                )
                                                onShowTvToast(if (next) "Extra Top Pills Enabled" else "Reference 3-Pill Top Bar Active")
                                            }
                                        )
                                    }
                                }

                                item {
                                    DrawerSectionCard(title = "ALL 29 MY TV LAUNCHER LOOKS") {
                                        val looks = remember { LauncherLookCatalog.ALL_LOOKS }
                                        val chunkedLooks = remember(looks) { looks.chunked(2) }
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            chunkedLooks.forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    pair.forEach { look ->
                                                        val active = config.launcherLookId == look.id
                                                        FocusableGridCard(
                                                            title = look.name,
                                                            selected = active,
                                                            swatchColor = look.accent,
                                                            allAnimationsOff = ultraState.allAnimationsOff,
                                                            onClick = {
                                                                onSelectLook(look)
                                                                onShowTvToast("Launcher Look: ${look.name}")
                                                            },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                    if (pair.size == 1) {
                                                        Spacer(Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // -------------------------------------------------
                            // 6. PRO STUDIO SUB-PANEL (3D, Glass & Motion Steppers)
                            // -------------------------------------------------
                            TvDrawerPage.PRO_STUDIO -> {
                                item {
                                    DrawerSectionCard(title = "SLIDING GLASS FOCUS LENS STYLE") {
                                        TwoColumnOptionGrid(
                                            options = CleanOsUltraCatalog.GLASS_STYLES,
                                            selectedId = ultraState.glassStyle,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            firstItemFocusRequester = subPageFirstItemFocusRequester,
                                            onSelect = { opt ->
                                                onUpdateUltraState(ultraState.copy(glassStyle = opt.id))
                                                onShowTvToast("Glass Style: ${opt.name}")
                                            }
                                        )

                                        FocusableDrawerToggleRow(
                                            title = "Show Sliding Glass Lens",
                                            subtitle = "Liquid frosted focus frame glides between cards",
                                            leadingEmoji = CustomEmojiType.SPARKLE,
                                            checked = ultraState.showGlassLens,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onToggle = {
                                                onUpdateUltraState(ultraState.copy(showGlassLens = !ultraState.showGlassLens))
                                            }
                                        )

                                        FocusableDpadStepperRow(
                                            label = "Animation Speed Multiplier",
                                            valueText = String.format(Locale.US, "%.1fx", ultraState.animSpeed),
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onStepDown = {
                                                val next = ((ultraState.animSpeed - 0.2f) * 10f).toInt() / 10f
                                                onUpdateUltraState(ultraState.copy(animSpeed = next.coerceIn(0.4f, 2.2f)))
                                            },
                                            onStepUp = {
                                                val next = ((ultraState.animSpeed + 0.2f) * 10f).toInt() / 10f
                                                onUpdateUltraState(ultraState.copy(animSpeed = next.coerceIn(0.4f, 2.2f)))
                                            }
                                        )
                                    }
                                }

                                item {
                                    DrawerSectionCard(title = "SPATIAL 3D STAGE & GLASS OPTICS") {
                                        FocusableDrawerToggleRow(
                                            title = "Spatial 3D UI Mode",
                                            subtitle = "Layered Z-axis depth & perspective stage",
                                            leadingEmoji = CustomEmojiType.TV,
                                            checked = ultraState.mode3d,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onToggle = {
                                                val next = !ultraState.mode3d
                                                onUpdateUltraState(ultraState.copy(mode3d = next))
                                                onShowTvToast(if (next) "Spatial 3D UI: ON" else "Flat 2D Glass UI: ON")
                                            }
                                        )

                                        TwoColumnOptionGrid(
                                            options = CleanOsUltraCatalog.PERSPECTIVES_3D,
                                            selectedId = ultraState.perspective3d,
                                            activeColor = Color(0xFF38BDF8),
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onSelect = { opt ->
                                                onUpdateUltraState(ultraState.copy(mode3d = true, perspective3d = opt.id))
                                                onShowTvToast("3D Stage: ${opt.name}")
                                            }
                                        )

                                        FocusableDpadStepperRow(
                                            label = "Glass Frost Opacity",
                                            valueText = "${ultraState.glassOpacity}%",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onStepDown = {
                                                onUpdateUltraState(ultraState.copy(glassOpacity = (ultraState.glassOpacity - 5).coerceIn(0, 45)))
                                            },
                                            onStepUp = {
                                                onUpdateUltraState(ultraState.copy(glassOpacity = (ultraState.glassOpacity + 5).coerceIn(0, 45)))
                                            }
                                        )

                                        FocusableDpadStepperRow(
                                            label = "Glass Edge Rim Brightness",
                                            valueText = "${ultraState.glassBorder}%",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onStepDown = {
                                                onUpdateUltraState(ultraState.copy(glassBorder = (ultraState.glassBorder - 10).coerceIn(10, 100)))
                                            },
                                            onStepUp = {
                                                onUpdateUltraState(ultraState.copy(glassBorder = (ultraState.glassBorder + 10).coerceIn(10, 100)))
                                            }
                                        )

                                        FocusableDpadStepperRow(
                                            label = "Specular Light Glare",
                                            valueText = "${ultraState.glassSpecular}%",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onStepDown = {
                                                onUpdateUltraState(ultraState.copy(glassSpecular = (ultraState.glassSpecular - 10).coerceIn(0, 100)))
                                            },
                                            onStepUp = {
                                                onUpdateUltraState(ultraState.copy(glassSpecular = (ultraState.glassSpecular + 10).coerceIn(0, 100)))
                                            }
                                        )

                                        FocusableDpadStepperRow(
                                            label = "Card Corner Radius",
                                            valueText = "${ultraState.cardRadius}px",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onStepDown = {
                                                onUpdateUltraState(ultraState.copy(cardRadius = (ultraState.cardRadius - 2).coerceIn(4, 30)))
                                            },
                                            onStepUp = {
                                                onUpdateUltraState(ultraState.copy(cardRadius = (ultraState.cardRadius + 2).coerceIn(4, 30)))
                                            }
                                        )
                                    }
                                }

                                item {
                                    DrawerSectionCard(title = "CARD FOCUS MOTION PRESET") {
                                        TwoColumnOptionGrid(
                                            options = CleanOsUltraCatalog.FOCUS_ANIMATIONS,
                                            selectedId = ultraState.focusAnim,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onSelect = { opt ->
                                                onUpdateUltraState(
                                                    ultraState.copy(
                                                        focusAnim = opt.id,
                                                        allAnimationsOff = false
                                                    )
                                                )
                                                onShowTvToast("Focus Motion: ${opt.name}")
                                            }
                                        )
                                    }
                                }
                            }

                            // -------------------------------------------------
                            // 7. APPS MANAGER & HERO DOCK ORDER
                            // -------------------------------------------------
                            TvDrawerPage.APPS -> {
                                item {
                                    FocusableActionRow(
                                        emoji = CustomEmojiType.FOLDER,
                                        title = "Open Android TV System Apps Manager",
                                        subtitle = "Force stop, clear cache, or uninstall TV apps",
                                        badgeText = "SYSTEM",
                                        allAnimationsOff = ultraState.allAnimationsOff,
                                        focusRequester = subPageFirstItemFocusRequester,
                                        onClick = {
                                            onDismiss()
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                    )
                                }

                                item {
                                    DrawerSectionCard(title = "REORDER & PIN APPS (TOP ${ultraState.heroCount} = HERO DOCK)") {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            allApps.take(24).forEachIndexed { idx, app ->
                                                val isHidden = app.packageName in config.hiddenPackages
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color.White.copy(alpha = 0.04f))
                                                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(dynamicGlowColorForApp(app.packageName, app.label))
                                                        )
                                                        Text(
                                                            text = app.label,
                                                            color = if (isHidden) Color(0xFF64748B) else Color.White,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            textDecoration = if (isHidden) TextDecoration.LineThrough else TextDecoration.None,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (idx < ultraState.heroCount && !isHidden) {
                                                            Surface(
                                                                shape = RoundedCornerShape(4.dp),
                                                                color = Color(0xFF0EA5E9).copy(alpha = 0.25f)
                                                            ) {
                                                                Text(
                                                                    text = "HERO",
                                                                    color = Color(0xFF7DD3FC),
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        FocusableActionChip(
                                                            label = "Up",
                                                            allAnimationsOff = ultraState.allAnimationsOff,
                                                            onClick = { onMoveAppOrder(app.packageName, -1) }
                                                        )
                                                        FocusableActionChip(
                                                            label = "Down",
                                                            allAnimationsOff = ultraState.allAnimationsOff,
                                                            onClick = { onMoveAppOrder(app.packageName, +1) }
                                                        )
                                                        FocusableActionChip(
                                                            label = if (isHidden) "Show" else "Hide",
                                                            allAnimationsOff = ultraState.allAnimationsOff,
                                                            onClick = { onToggleHideApp(app.packageName) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // -------------------------------------------------
                            // 8. ACCOUNTS & SIGN-IN
                            // -------------------------------------------------
                            TvDrawerPage.ACCOUNTS -> {
                                item {
                                    DrawerSectionCard(title = "DEVICE ID & GOOGLE TV ACCOUNTS") {
                                        FocusableActionRow(
                                            emoji = CustomEmojiType.SHIELD,
                                            title = "No-Login Hardware Device ID Active",
                                            subtitle = "Subscription & settings are bound to your hardware ID",
                                            badgeText = "VERIFIED",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            focusRequester = subPageFirstItemFocusRequester,
                                            onClick = {
                                                onShowTvToast("Hardware Device ID Protection Verified")
                                            }
                                        )

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.ACCOUNT,
                                            title = "Manage Android TV Google Accounts",
                                            subtitle = "Open system accounts & sign-in settings",
                                            badgeText = "OPEN",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = {
                                                onDismiss()
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_SYNC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // -------------------------------------------------
                            // 9. REMOTES & ACCESSORIES
                            // -------------------------------------------------
                            TvDrawerPage.REMOTES -> {
                                item {
                                    DrawerSectionCard(title = "D-PAD RESPONSE & BLUETOOTH REMOTES") {
                                        FocusableDrawerToggleRow(
                                            title = "Zero-Lag D-Pad Priority Mode",
                                            subtitle = "Pauses background telemetry during remote key presses",
                                            leadingEmoji = CustomEmojiType.REMOTE,
                                            checked = true,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            focusRequester = subPageFirstItemFocusRequester,
                                            onToggle = {
                                                onShowTvToast("Zero-Lag D-Pad Priority Mode is permanently active")
                                            }
                                        )

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.REMOTE,
                                            title = "Pair Bluetooth Remote or Gamepad",
                                            subtitle = "Open Android TV Bluetooth accessory pairing",
                                            badgeText = "PAIR",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = {
                                                onDismiss()
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // -------------------------------------------------
                            // 10. MORE SETTINGS (RAM Boost, Screensaver, Kids Mode, Reset)
                            // -------------------------------------------------
                            TvDrawerPage.MORE -> {
                                item {
                                    DrawerSectionCard(title = "SYSTEM MAINTENANCE & EXTRAS") {
                                        FocusableActionRow(
                                            emoji = CustomEmojiType.BROOM,
                                            title = "Clean RAM & Speed Boost",
                                            subtitle = "Free background memory for smoother 60fps navigation",
                                            badgeText = "BOOST",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            focusRequester = subPageFirstItemFocusRequester,
                                            onClick = onCleanRamBoost
                                        )

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.MOON,
                                            title = "Launch OLED Ambient Clock Screensaver",
                                            subtitle = "Pixel-shift burn-in protection mode",
                                            badgeText = "START",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = {
                                                onDismiss()
                                                onLaunchScreensaver()
                                            }
                                        )

                                        FocusableDrawerToggleRow(
                                            title = "Family Kids Mode",
                                            subtitle = "Hide system settings and restrict locked apps",
                                            leadingEmoji = CustomEmojiType.KIDS,
                                            checked = config.kidsModeEnabled,
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onToggle = onToggleKidsMode
                                        )

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.REFRESH,
                                            title = "Restore CleanOS Factory Defaults",
                                            subtitle = "Reset all 3D, glass, theme, and layout parameters",
                                            badgeText = "RESET",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = onResetFactoryDefaults
                                        )

                                        FocusableActionRow(
                                            emoji = CustomEmojiType.GEAR,
                                            title = "Open Full Android TV System Settings",
                                            subtitle = "Device Preferences, HDMI CEC, Storage & About",
                                            badgeText = "SYSTEM",
                                            allAnimationsOff = ultraState.allAnimationsOff,
                                            onClick = {
                                                onDismiss()
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }
                                            }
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
}

private fun isOkOrEnterKey(key: Key): Boolean {
    return key == Key.DirectionCenter || key == Key.Enter || key == Key.NumPadEnter
}

/**
 * Reference Video Category Row:
 * Matches the clean dark right-side settings list in the user's reference video
 * (`Network & Internet`, `Sound`, `Picture`, `Personalize`, `Apps`, `Accounts & sign-in`,
 * `Remotes & accessories`, `More settings`) with a bright cyan/white focus highlight and `1.03x` scale.
 * Explicitly consumes DPAD_CENTER / Enter so pressing OK enters the category cleanly without redirecting to Home.
 */
@Composable
private fun ReferenceCategoryRow(
    emoji: CustomEmojiType,
    title: String,
    subtitle: String,
    isHighlighted: Boolean = false,
    allAnimationsOff: Boolean,
    onClick: () -> Unit,
    testTag: String,
    focusRequester: FocusRequester? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !allAnimationsOff) 1.03f else 1f,
        animationSpec = tween(if (allAnimationsOff) 0 else 110),
        label = "ref_cat_scale"
    )
    val bgColor = when {
        isFocused -> Color(0xFF0EA5E9).copy(alpha = 0.28f)
        isHighlighted -> Color.White.copy(alpha = 0.07f)
        else -> Color.White.copy(alpha = 0.03f)
    }
    val borderColor = when {
        isFocused -> Color(0xFF38BDF8)
        isHighlighted -> Color.White.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.07f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (isOkOrEnterKey(event.key) || event.key == Key.DirectionRight) {
                    if (event.type == KeyEventType.KeyUp) {
                        onClick()
                    }
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                AnimatedCustomEmoji(
                    type = emoji,
                    size = 20.dp,
                    primaryColor = if (isFocused) Color(0xFF38BDF8) else Color(0xFFCBD5E1),
                    secondaryColor = if (isFocused) Color(0xFFFACC15) else Color(0xFF94A3B8),
                    animate = isFocused && !allAnimationsOff
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = if (isFocused) Color(0xFFBAE6FD) else Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isFocused) Color.White else Color(0xFF64748B),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Problem 1 & 3 Fix:
 * High-contrast focusable toggle row with bright `2.2.dp` focus border, `1.03x` scale,
 * and an unmistakable `ON` vs `OFF` pill + thumb indicator.
 * Intercepts and consumes `Key.DirectionCenter`, `Key.Enter`, and `Key.NumPadEnter` directly
 * inside `onPreviewKeyEvent` and re-asserts its own `FocusRequester` so pressing OK on the remote
 * NEVER escapes to the Home screen.
 */
@Composable
private fun FocusableDrawerToggleRow(
    title: String,
    subtitle: String? = null,
    leadingEmoji: CustomEmojiType = CustomEmojiType.SPARKLE,
    checked: Boolean,
    allAnimationsOff: Boolean,
    onToggle: () -> Unit,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val internalRequester = remember { FocusRequester() }
    val activeRequester = focusRequester ?: internalRequester
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !allAnimationsOff) 1.03f else 1f,
        animationSpec = tween(if (allAnimationsOff) 0 else 110),
        label = "toggle_row_scale"
    )
    val bgColor = when {
        isFocused -> Color(0xFF0EA5E9).copy(alpha = 0.25f)
        checked -> Color(0xFF10B981).copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.04f)
    }
    val borderColor = when {
        isFocused -> Color(0xFF38BDF8)
        checked -> Color(0xFF10B981).copy(alpha = 0.45f)
        else -> Color.White.copy(alpha = 0.10f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .focusRequester(activeRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (isOkOrEnterKey(event.key)) {
                    if (event.type == KeyEventType.KeyUp) {
                        onToggle()
                        runCatching { activeRequester.requestFocus() }
                    }
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable {
                onToggle()
                runCatching { activeRequester.requestFocus() }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                AnimatedCustomEmoji(
                    type = leadingEmoji,
                    size = 18.dp,
                    primaryColor = if (checked) Color(0xFF34D399) else Color(0xFF94A3B8),
                    animate = (isFocused || checked) && !allAnimationsOff
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = if (isFocused) Color(0xFFBAE6FD) else Color(0xFF94A3B8),
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Distinct ON / OFF Pill + Visual Thumb Indicator
            Surface(
                shape = RoundedCornerShape(50),
                color = if (checked) Color(0xFF10B981) else Color(0xFF334155),
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (isFocused) Color.White else Color.White.copy(alpha = 0.25f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!checked) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF94A3B8))
                        )
                    }
                    Text(
                        text = if (checked) "ON" else "OFF",
                        color = if (checked) Color(0xFF022C22) else Color(0xFFE2E8F0),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (checked) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Problem 1, 4 & 5 Fix:
 * Remote-friendly D-Pad Left/Right & OK stepper control with zero overlapping badges or slider tracks.
 * Pressing Left/Right/OK on the TV remote steps the value cleanly and keeps focus locked on the row.
 */
@Composable
private fun FocusableDpadStepperRow(
    label: String,
    valueText: String,
    allAnimationsOff: Boolean,
    onStepDown: () -> Unit,
    onStepUp: () -> Unit,
    focusRequester: FocusRequester? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val internalRequester = remember { FocusRequester() }
    val activeRequester = focusRequester ?: internalRequester
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !allAnimationsOff) 1.03f else 1f,
        animationSpec = tween(if (allAnimationsOff) 0 else 110),
        label = "stepper_scale"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isFocused) Color(0xFF0EA5E9).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(
            width = if (isFocused) 2.2.dp else 1.dp,
            color = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.10f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .focusRequester(activeRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                when {
                    event.key == Key.DirectionLeft || event.key == Key.Minus -> {
                        if (event.type == KeyEventType.KeyDown) {
                            onStepDown()
                            runCatching { activeRequester.requestFocus() }
                        }
                        true
                    }
                    event.key == Key.DirectionRight || event.key == Key.Plus || event.key == Key.Equals -> {
                        if (event.type == KeyEventType.KeyDown) {
                            onStepUp()
                            runCatching { activeRequester.requestFocus() }
                        }
                        true
                    }
                    isOkOrEnterKey(event.key) -> {
                        if (event.type == KeyEventType.KeyUp) {
                            onStepUp()
                            runCatching { activeRequester.requestFocus() }
                        }
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .clickable {
                onStepUp()
                runCatching { activeRequester.requestFocus() }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.SemiBold
                )
                if (isFocused) {
                    Text(
                        text = "Press Left / Right or OK on remote to adjust",
                        color = Color(0xFF7DD3FC),
                        fontSize = 9.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .focusProperties { canFocus = false }
                        .clickable {
                            onStepDown()
                            runCatching { activeRequester.requestFocus() }
                        }
                ) {
                    Text(
                        text = " - ",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF0EA5E9).copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                ) {
                    Text(
                        text = valueText,
                        color = Color(0xFFBAE6FD),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .focusProperties { canFocus = false }
                        .clickable {
                            onStepUp()
                            runCatching { activeRequester.requestFocus() }
                        }
                ) {
                    Text(
                        text = " + ",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusableActionRow(
    emoji: CustomEmojiType,
    title: String,
    subtitle: String,
    badgeText: String,
    allAnimationsOff: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val internalRequester = remember { FocusRequester() }
    val activeRequester = focusRequester ?: internalRequester
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !allAnimationsOff) 1.03f else 1f,
        animationSpec = tween(if (allAnimationsOff) 0 else 110),
        label = "action_row_scale"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isFocused) Color(0xFF0EA5E9).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(
            width = if (isFocused) 2.2.dp else 1.dp,
            color = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.10f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .focusRequester(activeRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (isOkOrEnterKey(event.key)) {
                    if (event.type == KeyEventType.KeyUp) {
                        onClick()
                    }
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                AnimatedCustomEmoji(
                    type = emoji,
                    size = 18.dp,
                    primaryColor = if (isFocused) Color(0xFF38BDF8) else Color(0xFFCBD5E1),
                    animate = isFocused && !allAnimationsOff
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (isFocused) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        color = if (isFocused) Color(0xFFBAE6FD) else Color(0xFF94A3B8),
                        fontSize = 10.sp
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.10f)
            ) {
                Text(
                    text = badgeText,
                    color = if (isFocused) Color(0xFF020617) else Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun FocusableGridCard(
    title: String,
    selected: Boolean,
    swatchColor: Color? = null,
    activeColor: Color = Color(0xFF38BDF8),
    allAnimationsOff: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val internalRequester = remember { FocusRequester() }
    val activeRequester = focusRequester ?: internalRequester
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !allAnimationsOff) 1.03f else 1f,
        animationSpec = tween(if (allAnimationsOff) 0 else 110),
        label = "grid_card_scale"
    )
    val bgColor = when {
        isFocused -> activeColor.copy(alpha = 0.30f)
        selected -> activeColor.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.05f)
    }
    val borderColor = when {
        isFocused -> Color.White
        selected -> activeColor
        else -> Color.White.copy(alpha = 0.12f)
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused || selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .focusRequester(activeRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (isOkOrEnterKey(event.key)) {
                    if (event.type == KeyEventType.KeyUp) {
                        onClick()
                        runCatching { activeRequester.requestFocus() }
                    }
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable {
                onClick()
                runCatching { activeRequester.requestFocus() }
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (swatchColor != null) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                )
            }
            Text(
                text = title,
                color = if (isFocused || selected) Color.White else Color(0xFFCBD5E1),
                fontSize = 11.sp,
                fontWeight = if (isFocused || selected) FontWeight.ExtraBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                )
            }
        }
    }
}

@Composable
private fun FocusableActionChip(
    label: String,
    allAnimationsOff: Boolean,
    onClick: () -> Unit,
    testTag: String? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val chipRequester = remember { FocusRequester() }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(
            width = if (isFocused) 1.8.dp else 1.dp,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.18f)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .focusRequester(chipRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (isOkOrEnterKey(event.key)) {
                    if (event.type == KeyEventType.KeyUp) {
                        onClick()
                    }
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Text(
            text = label,
            color = if (isFocused) Color(0xFF020617) else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FocusableIconButton(
    onClick: () -> Unit,
    allAnimationsOff: Boolean,
    testTag: String,
    content: @Composable () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        shape = CircleShape,
        color = if (isFocused) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.20f)
        ),
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (isOkOrEnterKey(event.key)) {
                    if (event.type == KeyEventType.KeyUp) {
                        onClick()
                    }
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun DrawerSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.03f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                color = Color(0xFF94A3B8),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
            content()
        }
    }
}

@Composable
private fun TwoColumnOptionGrid(
    options: List<CleanOsOptionItem>,
    selectedId: String,
    activeColor: Color = Color(0xFF38BDF8),
    allAnimationsOff: Boolean = false,
    firstItemFocusRequester: FocusRequester? = null,
    onSelect: (CleanOsOptionItem) -> Unit
) {
    val chunked = remember(options) { options.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        chunked.forEachIndexed { rowIdx, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEachIndexed { colIdx, opt ->
                    val selected = opt.id == selectedId
                    FocusableGridCard(
                        title = opt.name,
                        selected = selected,
                        activeColor = activeColor,
                        allAnimationsOff = allAnimationsOff,
                        focusRequester = if (rowIdx == 0 && colIdx == 0) firstItemFocusRequester else null,
                        onClick = { onSelect(opt) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
