package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.getFirebaseInitStatus
import com.example.data.local.SavedTvEntity
import com.example.data.model.ThemeAndLauncherConfig
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalMyTvColors

data class PillNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * ClearTV-inspired floating pill bottom navigation bar with glowing warm-gold active indicator
 * and explicit navigationBarsPadding() so it never overlaps system gesture bars.
 */
@Composable
fun FloatingPillBottomNav(
    tabs: List<PillNavTab>,
    currentRoute: String,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMyTvColors.current
    val compactSix = tabs.size >= 6
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = if (compactSix) 10.dp else 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = if (extended.isDark) Color(0xF2151923) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (extended.isCartoon) 2.dp else 1.dp,
                color = if (extended.isCartoon) extended.glowStart.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f)
            ),
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(max = if (compactSix) 520.dp else 460.dp).fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compactSix) 4.dp else 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.06f else 1.0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "pill_scale_${tab.route}"
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent,
                        label = "pill_bg_${tab.route}"
                    )
                    val tintColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "pill_tint_${tab.route}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .scale(scale)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(26.dp))
                            .background(bgColor)
                            .clickable { onSelectTab(tab.route) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_tab_${tab.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 28.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = tintColor,
                                    modifier = Modifier.size(if (compactSix) 18.dp else 20.dp)
                                )
                            }
                            Text(
                                text = tab.label,
                                style = if (compactSix) MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp) else MaterialTheme.typography.labelSmall,
                                color = tintColor,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSettingsBottomSheet(
    config: ThemeAndLauncherConfig,
    savedTvs: List<SavedTvEntity>,
    connectedIp: String,
    onDismiss: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    onToggleLiveMirrorAuto: (Boolean) -> Unit,
    onConnectSavedTv: (SavedTvEntity) -> Unit,
    onSaveCustomGeminiConfig: (apiKey: String, endpoint: String) -> Unit = { _, _ -> },
    onOpenPlayComplianceCenter: () -> Unit = {},
    onOpenSetupGuide: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val extended = LocalMyTvColors.current
    val (firebaseReady, firebaseStatusLabel) = remember { getFirebaseInitStatus(context) }
    var apiKeyDraft by remember(config.customGeminiApiKey) { mutableStateOf(config.customGeminiApiKey) }
    var endpointDraft by remember(config.customGeminiEndpoint) { mutableStateOf(config.customGeminiEndpoint) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            // 1-Tap English / Hindi Switcher
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = extended.glowStart)
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = config.appLanguage != "hi",
                            onClick = { onSelectLanguage("en") },
                            label = { Text("English", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f).testTag("lang_chip_en")
                        )
                        FilterChip(
                            selected = config.appLanguage == "hi",
                            onClick = { onSelectLanguage("hi") },
                            label = { Text("हिंदी (Hindi)", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f).testTag("lang_chip_hi")
                        )
                    }
                }
            }

            // Auto Live TV Screen View Toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = extended.glowEnd)
                        Column {
                            Text("Auto Live TV Screen View", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Show live TV home screen on phone automatically", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = config.liveMirrorAutoEnabled,
                        onCheckedChange = onToggleLiveMirrorAuto,
                        modifier = Modifier.testTag("settings_live_mirror_switch")
                    )
                }
            }

            // AI Provider Priority & Optional Gemini API Key Fallback
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, extended.glowStart.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = extended.glowStart)
                            Text("AI Engine & Optional API Key", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = (if (firebaseReady) extended.success else extended.warning).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (firebaseReady) "Firebase Ready" else "Fallback Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (firebaseReady) extended.success else extended.warning,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Priority: Firebase AI ($firebaseStatusLabel) → Optional Gemini API Key → Local Hinglish/English TV Engine.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text("Optional Gemini API Key") },
                        placeholder = { Text("Leave blank to use Firebase AI") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_gemini_api_key_input")
                    )
                    OutlinedTextField(
                        value = endpointDraft,
                        onValueChange = { endpointDraft = it },
                        label = { Text("Custom Gemini Endpoint (optional)") },
                        placeholder = { Text("Default Google Gemini API endpoint") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_gemini_endpoint_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onSaveCustomGeminiConfig(apiKeyDraft, endpointDraft) },
                            modifier = Modifier.weight(1f).testTag("settings_save_ai_key_btn")
                        ) {
                            Text("Save AI Settings", fontWeight = FontWeight.Bold)
                        }
                        if (config.customGeminiApiKey.isNotBlank() || apiKeyDraft.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    apiKeyDraft = ""
                                    endpointDraft = ""
                                    onSaveCustomGeminiConfig("", "")
                                },
                                modifier = Modifier.testTag("settings_clear_ai_key_btn")
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }

            // Saved TVs quick list
            if (savedTvs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.savedTvsLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    savedTvs.take(3).forEach { tv ->
                        val active = tv.ipAddress == connectedIp
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onConnectSavedTv(tv)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Tv, contentDescription = null, tint = if (active) extended.success else extended.glowStart, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tv.friendlyName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text("${tv.ipAddress}:${tv.port}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = if (active) "Connected" else "Connect",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) extended.success else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = {
                    onDismiss()
                    onOpenPlayComplianceCenter()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_play_compliance_button")
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Privacy Policy, Terms & Play Checklist", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenSetupGuide()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_setup_guide_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.setupGuideLabel, fontWeight = FontWeight.Bold)
            }

            Text(
                text = "Rescue MyTV • 100% Free Launch Edition • Local Wi-Fi & Play Store Ready",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}
