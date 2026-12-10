package com.example.ui.screens.cleanyourtv

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cleanyourtv.CleanTvActiveHomeMode
import com.example.cleanyourtv.CleanTvDraftConfig
import com.example.cleanyourtv.CleanTvGreetingMode
import com.example.cleanyourtv.CleanTvScreensaverMode
import com.example.cleanyourtv.CleanTvStartMode
import com.example.cleanyourtv.CleanTvStylePreset
import com.example.cleanyourtv.CleanTvTimeFormat
import com.example.cleanyourtv.CleanTvWallpaperPreset
import com.example.data.model.InstalledTvApp

private enum class LookSubPage {
    HUB,
    LOOK_EDITOR,
    WIDGETS_CLOCK,
    INPUTS_SCREENSAVER
}

/**
 * Module 3: "Make it yours" Hub, Look Customizer, Widgets/Clock & Inputs/Screensaver
 * matching Screenshots 144435, 144439 & 144445.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CleanYourTvMakeItYoursView(
    deviceName: String,
    draft: CleanTvDraftConfig,
    hasEarlierLookBackup: Boolean,
    isSendingLook: Boolean,
    onUpdateDraft: ((CleanTvDraftConfig) -> CleanTvDraftConfig) -> Unit,
    onOpenAppsAndDock: () -> Unit,
    onSendLookToTv: () -> Unit,
    onPutBackEarlierLook: () -> Unit
) {
    var subPage by rememberSaveable { mutableStateOf(LookSubPage.HUB) }
    var showMoreOptionsSheet by rememberSaveable { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Google Play Policy Compliant)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            onUpdateDraft {
                it.copy(
                    wallpaperPreset = CleanTvWallpaperPreset.CHOOSE_PHOTO,
                    customPhotoUri = uri.toString()
                )
            }
        }
    }

    if (showMoreOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreOptionsSheet = false },
            containerColor = CleanCardBg,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("More options", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("Lively movement, plus glow, dock and buttons", style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
                CleanToggleRow(
                    title = "Lively movement",
                    subtitle = "Smooth focus glide and subtle card lift",
                    checked = draft.livelyMovement,
                    onCheckedChange = { v -> onUpdateDraft { it.copy(livelyMovement = v) } }
                )
                HorizontalDivider(color = CleanDivider)
                CleanToggleRow(
                    title = "Plus glow",
                    subtitle = "Ambient atmospheric halo behind focused apps",
                    checked = draft.plusGlow,
                    onCheckedChange = { v -> onUpdateDraft { it.copy(plusGlow = v) } }
                )
                HorizontalDivider(color = CleanDivider)
                CleanToggleRow(
                    title = "Dock and top buttons",
                    subtitle = "Show Inputs, Wi-Fi, and Settings shortcuts",
                    checked = draft.showDockAndButtons,
                    onCheckedChange = { v -> onUpdateDraft { it.copy(showDockAndButtons = v) } }
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    when (subPage) {
        LookSubPage.HUB -> {
            val dockNames = remember(draft.dockPackages, draft.customAppNames) {
                draft.dockPackages.ifEmpty { CleanTvDraftConfig.DEFAULT_DOCK_PACKAGES }
                    .joinToString(", ") { draft.displayNameFor(it) }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("cleantv_make_it_yours_hub"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Make it yours",
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, fontWeight = FontWeight.Normal),
                            color = Color.White
                        )
                        Text(
                            text = deviceName.ifBlank { "Android TV" },
                            style = MaterialTheme.typography.bodyLarge,
                            color = CleanMutedText
                        )
                    }
                }

                item {
                    CleanTvLivePreviewCard(
                        draft = draft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.66f)
                    )
                }

                item {
                    Text(
                        text = "This is how the TV will look. Everything below shows here together.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CleanMutedText
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CleanCardBg,
                        border = BorderStroke(1.dp, CleanCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OverviewMenuRow(
                                title = "Look",
                                subtitle = "${draft.stylePreset.label}, ${draft.wallpaperPreset.label.lowercase()}\n${draft.appsInRow} apps in a row",
                                tag = "cleantv_hub_look",
                                onClick = { subPage = LookSubPage.LOOK_EDITOR }
                            )
                            HorizontalDivider(color = CleanDivider)
                            OverviewMenuRow(
                                title = "Wallpaper",
                                subtitle = draft.wallpaperPreset.label,
                                tag = "cleantv_hub_wallpaper",
                                onClick = { subPage = LookSubPage.LOOK_EDITOR }
                            )
                            HorizontalDivider(color = CleanDivider)
                            OverviewMenuRow(
                                title = "Apps",
                                subtitle = "Dock: $dockNames",
                                tag = "cleantv_hub_apps",
                                onClick = onOpenAppsAndDock
                            )
                            HorizontalDivider(color = CleanDivider)
                            OverviewMenuRow(
                                title = "Widgets",
                                subtitle = "Clock, ${if (draft.showDockAndButtons) "3 buttons" else "clean top"}",
                                tag = "cleantv_hub_widgets",
                                onClick = { subPage = LookSubPage.WIDGETS_CLOCK }
                            )
                            HorizontalDivider(color = CleanDivider)
                            OverviewMenuRow(
                                title = "Inputs and Live TV",
                                subtitle = if (draft.startMode == CleanTvStartMode.HOME) "Starts on Home" else "Starts on an app",
                                tag = "cleantv_hub_inputs",
                                onClick = { subPage = LookSubPage.INPUTS_SCREENSAVER }
                            )
                            HorizontalDivider(color = CleanDivider)
                            OverviewMenuRow(
                                title = "Screensaver",
                                subtitle = draft.screensaverMode.label,
                                tag = "cleantv_hub_screensaver",
                                onClick = { subPage = LookSubPage.INPUTS_SCREENSAVER }
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Settings changed on the TV itself are replaced when you send from here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CleanMutedText
                    )
                }

                item { Spacer(Modifier.height(14.dp)) }
            }
        }

        LookSubPage.LOOK_EDITOR -> {
            val dockCount = draft.dockPackages.size
            val emptySpaces = (draft.appsInRow - dockCount).coerceAtLeast(0)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("cleantv_look_editor"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { subPage = LookSubPage.HUB }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Text("Look", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        }
                        TextButton(onClick = { showMoreOptionsSheet = true }) {
                            Text("More", color = CleanAccentLink)
                        }
                    }
                }

                item {
                    CleanTvLivePreviewCard(
                        draft = draft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.68f)
                    )
                }

                item {
                    Text(
                        text = draft.stylePreset.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CleanMutedText
                    )
                }

                // PICTURE presets
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("PICTURE", style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp, color = CleanMutedText)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CleanTvWallpaperPreset.entries.forEach { preset ->
                                val selected = draft.wallpaperPreset == preset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .width(108.dp)
                                        .clickable {
                                            if (preset == CleanTvWallpaperPreset.CHOOSE_PHOTO) {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            } else {
                                                onUpdateDraft { it.copy(wallpaperPreset = preset) }
                                            }
                                        }
                                        .testTag("cleantv_wp_${preset.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .then(
                                                if (preset == CleanTvWallpaperPreset.NO_PICTURE) {
                                                    Modifier.background(Color.Black)
                                                } else if (preset == CleanTvWallpaperPreset.CHOOSE_PHOTO) {
                                                    Modifier.background(CleanSecondaryButtonBg)
                                                } else {
                                                    Modifier.background(wallpaperBrushFor(preset, true))
                                                }
                                            )
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) Color.White else CleanCardBorder,
                                                shape = RoundedCornerShape(14.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (preset == CleanTvWallpaperPreset.CHOOSE_PHOTO) {
                                            Icon(Icons.Filled.Add, contentDescription = "Choose a photo", tint = Color.White)
                                        } else if (selected) {
                                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White)
                                        }
                                    }
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color.White else CleanMutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // STYLE presets
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("STYLE", style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp, color = CleanMutedText)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CleanTvStylePreset.entries.forEach { preset ->
                                val selected = draft.stylePreset == preset
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .width(136.dp)
                                        .clickable { onUpdateDraft { it.copy(stylePreset = preset) } }
                                        .testTag("cleantv_style_${preset.id}")
                                ) {
                                    CleanTvLivePreviewCard(
                                        draft = draft.copy(stylePreset = preset),
                                        compact = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(82.dp)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) Color.White else CleanCardBorder,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                    )
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) Color.White else CleanMutedText
                                    )
                                }
                            }
                        }
                    }
                }

                // APPS IN A ROW (4..8 segmented selector matching Screenshot 144445)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("APPS IN A ROW", style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp, color = CleanMutedText)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = CleanCardBg,
                            border = BorderStroke(1.dp, CleanCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                (4..8).forEach { cols ->
                                    val active = draft.appsInRow == cols
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (active) CleanSecondaryButtonBg else Color.Transparent)
                                            .border(
                                                width = if (active) 1.6.dp else 0.dp,
                                                color = if (active) Color.White else Color.Transparent,
                                                shape = RoundedCornerShape(999.dp)
                                            )
                                            .clickable { onUpdateDraft { it.copy(appsInRow = cols) } }
                                            .testTag("cleantv_cols_$cols"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$cols",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            color = if (active) Color.White else CleanMutedText
                                        )
                                    }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Bigger", style = MaterialTheme.typography.labelMedium, color = CleanMutedText)
                            Text("More apps", style = MaterialTheme.typography.labelMedium, color = CleanMutedText)
                        }
                        Text(
                            text = buildString {
                                append(if (draft.appsInRow == 4) "4 gives the biggest tiles the TV can show." else "${draft.appsInRow} fits more apps side by side per row.")
                                if (emptySpaces > 0) {
                                    append("\nYour dock has $dockCount apps, so $emptySpaces ${if (emptySpaces == 1) "space stays" else "spaces stay"} empty. You can add apps in Dock.")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanMutedText
                        )
                    }
                }

                // Layout toggles + More options + Send / Put back earlier look
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CleanCardBg,
                            border = BorderStroke(1.dp, CleanCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                CleanToggleRow(
                                    title = "Every app in one row",
                                    subtitle = "Your dock apps first, then all the others. The row slides sideways as you move along it.",
                                    checked = draft.everyAppInOneRow,
                                    onCheckedChange = { v -> onUpdateDraft { it.copy(everyAppInOneRow = v) } }
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CleanCardBg,
                            border = BorderStroke(1.dp, CleanCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                CleanToggleRow(
                                    title = "Names under every app",
                                    subtitle = "Easier to read from the sofa.",
                                    checked = draft.namesUnderEveryApp,
                                    onCheckedChange = { v -> onUpdateDraft { it.copy(namesUnderEveryApp = v) } }
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CleanCardBg,
                            border = BorderStroke(1.dp, CleanCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMoreOptionsSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("More options", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("Lively movement, plus glow, dock and buttons", style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = CleanMutedText)
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSendLookToTv,
                            enabled = !isSendingLook,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CleanPrimaryButtonBg, contentColor = CleanPrimaryButtonText),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("cleantv_look_send_btn")
                        ) {
                            Text(if (isSendingLook) "Sending to TV..." else "Send this look to the TV", fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = if (draft.hasUnsavedChanges) "You have changes ready to send." else "The TV has this look.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanMutedText
                        )
                        if (hasEarlierLookBackup) {
                            TextButton(onClick = onPutBackEarlierLook) {
                                Text("Put back the earlier look", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(14.dp)) }
            }
        }

        LookSubPage.WIDGETS_CLOCK -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { subPage = LookSubPage.HUB }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text("Widgets & Clock", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    }
                }
                item {
                    CleanTvLivePreviewCard(draft = draft, modifier = Modifier.fillMaxWidth().aspectRatio(1.7f))
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CleanCardBg,
                        border = BorderStroke(1.dp, CleanCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CleanToggleRow(
                                title = "Greeting above clock",
                                subtitle = "Updates automatically for morning, afternoon, and evening",
                                checked = draft.showGreeting,
                                onCheckedChange = { v -> onUpdateDraft { it.copy(showGreeting = v) } }
                            )
                            if (draft.showGreeting) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CleanTvGreetingMode.entries.forEach { mode ->
                                        val selected = draft.greetingMode == mode
                                        SelectablePillChip(
                                            label = mode.label,
                                            selected = selected,
                                            onClick = { onUpdateDraft { it.copy(greetingMode = mode) } }
                                        )
                                    }
                                }
                                if (draft.greetingMode == CleanTvGreetingMode.WITH_NAME) {
                                    OutlinedTextField(
                                        value = draft.greetingUserName,
                                        onValueChange = { name -> onUpdateDraft { it.copy(greetingUserName = name) } },
                                        label = { Text("Your name") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = CleanAccentLink,
                                            unfocusedBorderColor = CleanCardBorder
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            HorizontalDivider(color = CleanDivider)
                            CleanToggleRow(
                                title = "Date under the clock",
                                checked = draft.dateUnderClock,
                                onCheckedChange = { v -> onUpdateDraft { it.copy(dateUnderClock = v) } }
                            )
                            CleanToggleRow(
                                title = "Brighter date",
                                checked = draft.brighterDate,
                                onCheckedChange = { v -> onUpdateDraft { it.copy(brighterDate = v) } }
                            )
                            HorizontalDivider(color = CleanDivider)
                            Text("Time format", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanTvTimeFormat.entries.forEach { fmt ->
                                    SelectablePillChip(
                                        label = fmt.label,
                                        selected = draft.timeFormat == fmt,
                                        onClick = { onUpdateDraft { it.copy(timeFormat = fmt) } }
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(14.dp)) }
            }
        }

        LookSubPage.INPUTS_SCREENSAVER -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { subPage = LookSubPage.HUB }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text("Inputs & Screensaver", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CleanCardBg,
                        border = BorderStroke(1.dp, CleanCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("When the TV starts", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanTvStartMode.entries.forEach { mode ->
                                    SelectablePillChip(
                                        label = mode.label,
                                        selected = draft.startMode == mode,
                                        onClick = { onUpdateDraft { it.copy(startMode = mode) } }
                                    )
                                }
                            }
                            HorizontalDivider(color = CleanDivider)
                            CleanToggleRow(
                                title = "Live TV tile",
                                subtitle = "Keep a dedicated Live TV / HDMI inputs tile in Home",
                                checked = draft.liveTvTileEnabled,
                                onCheckedChange = { v -> onUpdateDraft { it.copy(liveTvTileEnabled = v) } }
                            )
                            HorizontalDivider(color = CleanDivider)
                            Text("Screensaver", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CleanTvScreensaverMode.entries.forEach { mode ->
                                    SelectablePillChip(
                                        label = mode.label,
                                        selected = draft.screensaverMode == mode,
                                        onClick = { onUpdateDraft { it.copy(screensaverMode = mode) } }
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(14.dp)) }
            }
        }
    }
}

/**
 * Module 4: Apps & Dock Manager (Strict max-4 dock cap, duplicate filtering, reorder, hidden apps,
 * custom app renames, and Active Home Screen switcher — Bug #7 Fix).
 */
@Composable
internal fun CleanYourTvAppsAndDockView(
    draft: CleanTvDraftConfig,
    installedTvApps: List<InstalledTvApp>,
    onAddDockApp: (String) -> Unit,
    onRemoveDockApp: (String) -> Unit,
    onMoveDockApp: (String, Boolean) -> Unit,
    onToggleMoveWithRemote: (Boolean) -> Unit,
    onToggleAppLibrary: (Boolean) -> Unit,
    onToggleHiddenApp: (String) -> Unit,
    onRenameApp: (String, String) -> Unit,
    onSetActiveHomeMode: (CleanTvActiveHomeMode) -> Unit,
    onDoneSave: () -> Unit
) {
    val allKnownApps = remember(installedTvApps) {
        val merged = linkedMapOf<String, String>()
        CleanTvDraftConfig.DEFAULT_KNOWN_APP_LABELS.forEach { (pkg, lbl) -> merged[pkg] = lbl }
        installedTvApps.forEach { app ->
            merged[app.packageName] = app.label.ifBlank { app.packageName.substringAfterLast('.') }
        }
        merged.toList()
    }
    val dockIsFull = draft.dockPackages.size >= CleanTvDraftConfig.MAX_DOCK_APPS
    val availableForDock = remember(allKnownApps, draft.dockPackages) {
        allKnownApps.filterNot { (pkg, _) -> pkg in draft.dockPackages }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cleantv_apps_dock_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Your dock", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        text = if (dockIsFull) "Dock is full (4/4)" else "${draft.dockPackages.size} of 4 pinned apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (dockIsFull) CleanAmber else CleanMutedText
                    )
                }
                Button(
                    onClick = onDoneSave,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CleanPrimaryButtonBg, contentColor = CleanPrimaryButtonText),
                    modifier = Modifier.testTag("cleantv_dock_done_btn")
                ) {
                    Text("Done", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Pinned dock apps with up/down reorder & remove
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (draft.dockPackages.isEmpty()) {
                        Text(
                            text = "No dock apps selected yet. Add up to 4 apps below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanMutedText,
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        draft.dockPackages.forEachIndexed { idx, pkg ->
                            val label = draft.displayNameFor(pkg, allKnownApps.firstOrNull { it.first == pkg }?.second.orEmpty())
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CleanSecondaryButtonBg)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${idx + 1}. $label",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onMoveDockApp(pkg, true) },
                                        enabled = idx > 0,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) Color.White else CleanMutedText.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onMoveDockApp(pkg, false) },
                                        enabled = idx < draft.dockPackages.lastIndex,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = if (idx < draft.dockPackages.lastIndex) Color.White else CleanMutedText.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onRemoveDockApp(pkg) },
                                        modifier = Modifier.size(36.dp).testTag("cleantv_dock_remove_$idx")
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Remove from dock", tint = CleanDanger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = CleanDivider, modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = if (dockIsFull) "Dock is full (4/4) — remove an app to add another" else "Add to dock",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (dockIsFull) CleanAmber else CleanMutedText
                    )
                    availableForDock.take(8).forEach { (pkg, fallbackLabel) ->
                        val title = draft.displayNameFor(pkg, fallbackLabel)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { onAddDockApp(pkg) },
                                enabled = !dockIsFull,
                                modifier = Modifier.size(38.dp).testTag("cleantv_dock_add_$pkg")
                            ) {
                                Icon(
                                    Icons.Filled.Add,
                                    contentDescription = "Add $title to dock",
                                    tint = if (dockIsFull) CleanMutedText.copy(alpha = 0.35f) else CleanAccentLink
                                )
                            }
                        }
                    }
                }
            }
        }

        // Behavior toggles
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    CleanToggleRow(
                        title = "Move apps with the remote",
                        subtitle = "Hold OK on any app to move",
                        checked = draft.moveAppsWithRemote,
                        onCheckedChange = onToggleMoveWithRemote
                    )
                    HorizontalDivider(color = CleanDivider)
                    CleanToggleRow(
                        title = "App library",
                        subtitle = "Library button after last row",
                        checked = draft.appLibraryEnabled,
                        onCheckedChange = onToggleAppLibrary
                    )
                }
            }
        }

        // HIDDEN APPS
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("HIDDEN APPS", style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp, color = CleanMutedText)
                    allKnownApps.filter { it.first !in draft.dockPackages }.take(8).forEach { (pkg, fallbackLabel) ->
                        val isHidden = pkg in draft.hiddenPackages
                        CleanToggleRow(
                            title = draft.displayNameFor(pkg, fallbackLabel),
                            subtitle = if (isHidden) "Hidden from TV home screen" else "Visible",
                            checked = isHidden,
                            onCheckedChange = { onToggleHiddenApp(pkg) }
                        )
                    }
                }
            }
        }

        // Custom App Renaming (NAMES)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("NAMES", style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp, color = CleanMutedText)
                    Text("Leave empty to use the original app name.", style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
                    val renameTargets = (draft.dockPackages + CleanTvDraftConfig.DEFAULT_DOCK_PACKAGES).distinct().take(4)
                    renameTargets.forEach { pkg ->
                        val orig = CleanTvDraftConfig.DEFAULT_KNOWN_APP_LABELS[pkg] ?: pkg.substringAfterLast('.')
                        val currentCustom = draft.customAppNames[pkg].orEmpty()
                        OutlinedTextField(
                            value = currentCustom,
                            onValueChange = { onRenameApp(pkg, it) },
                            label = { Text("$orig shows as") },
                            placeholder = { Text(orig, color = CleanMutedText) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = CleanAccentLink,
                                unfocusedBorderColor = CleanCardBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Active Home Screen Switcher
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CleanCardBg,
                border = BorderStroke(1.dp, CleanCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Active home screen", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Switching back keeps CleanYourTV installed so you can return anytime.", style = MaterialTheme.typography.bodySmall, color = CleanMutedText)
                    CleanTvActiveHomeMode.entries.forEach { mode ->
                        val selected = draft.activeHomeMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSetActiveHomeMode(mode) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSetActiveHomeMode(mode) },
                                colors = RadioButtonDefaults.colors(selectedColor = CleanAccentLink, unselectedColor = CleanMutedText)
                            )
                            Text(mode.label, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun SelectablePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) CleanPrimaryButtonBg else CleanSecondaryButtonBg,
        border = BorderStroke(1.dp, if (selected) CleanPrimaryButtonBg else CleanCardBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) CleanPrimaryButtonText else Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}
