package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiTvAutoPilot
import com.example.data.model.AdbCommandRiskLevel
import com.example.data.model.ExecutedAdbCommandCard
import com.example.ui.components.CartoonPopCard
import com.example.ui.components.rememberFloatOffsetDp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.MainUiState

private val QUICK_AI_PROMPTS = listOf(
    "Open Rescue MyTV Home (keep Default Home safe)",
    "Switch back to Default Stock TV Home",
    "Run adb shell dumpsys meminfo",
    "Clean TV ads & enable AdGuard DNS",
    "Force stop YouTube",
    "Mere TV me CleanOS Walnut 3D theme lagao",
    "Netflix band karo aur TV fast karo (0.25x)",
    "Check Wi-Fi signal, IP & speed diagnostics",
    "List installed TV apps via ADB",
    "Open YouTube on TV"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    uiState: MainUiState,
    onNavigateBack: () -> Unit,
    onSendPrompt: (String) -> Unit,
    selectedAiModel: String = AiTvAutoPilot.GEMINI_MODEL_FALLBACK_ORDER.first(),
    onSelectAiModel: (String) -> Unit = {},
    onApproveGuardedAdbCommand: (Long, Long, String) -> Unit = { _, _, _ -> },
    onUndoAdbCommand: (Long, Long, String) -> Unit = { _, _, _ -> }
) {
    val extended = LocalMyTvColors.current
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val floatY = rememberFloatOffsetDp(amplitudeDp = 3f, durationMs = 1500)

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onSendPrompt(spoken)
            }
        }
    }

    LaunchedEffect(uiState.aiMessages.size) {
        if (uiState.aiMessages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.aiMessages.lastIndex)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .offset(y = floatY.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(extended.glowStart, extended.glowEnd))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF06080F), modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("AI ADB Agent (EN / HI / Hinglish)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = if (uiState.connectionStatus == ConnectionStatus.CONNECTED) {
                                    "Connected • ${uiState.connectedTvName} • $selectedAiModel"
                                } else {
                                    "Phone ready • $selectedAiModel"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.connectionStatus == ConnectionStatus.CONNECTED) extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("ai_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Exact 5-Model Selector Bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(AiTvAutoPilot.GEMINI_MODEL_FALLBACK_ORDER, key = { it }) { modelName ->
                    FilterChip(
                        selected = selectedAiModel == modelName,
                        onClick = { onSelectAiModel(modelName) },
                        label = {
                            Text(
                                text = modelName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selectedAiModel == modelName) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("ai_model_chip_$modelName")
                    )
                }
            }

            // Quick 1-Tap AI Commands (English, Hindi & Hinglish + ADB + Safe Launcher Switcher)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(QUICK_AI_PROMPTS) { prompt ->
                    AssistChip(
                        onClick = { onSendPrompt(prompt) },
                        label = { Text(prompt, maxLines = 1) },
                        enabled = !uiState.isAiThinking
                    )
                }
            }

            // Chat History with Live ADB Command Execution Cards
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.aiMessages, key = { it.id }) { msg ->
                    val align = if (msg.isUser) Alignment.End else Alignment.Start
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = align) {
                        CartoonPopCard(
                            borderColor = when {
                                msg.isError -> extended.danger
                                msg.isUser -> extended.glowStart
                                else -> extended.glowEnd
                            },
                            contentPadding = 12.dp,
                            modifier = Modifier.fillMaxWidth(0.94f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (msg.isError) {
                                    Icon(Icons.Filled.ErrorOutline, contentDescription = "Error", tint = extended.danger, modifier = Modifier.size(16.dp))
                                } else if (!msg.isUser) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = extended.glowEnd, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = if (msg.isUser) "You" else if (msg.isError) "AI Error" else "Rescue AI ADB Agent",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (msg.isError) extended.danger else MaterialTheme.colorScheme.primary
                                )
                                if (!msg.isUser && msg.providerLabel.isNotBlank()) {
                                    Spacer(Modifier.weight(1f))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = extended.glowStart.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = msg.providerLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.glowStart,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)

                            // Live ADB Command Execution Cards with Safety Guardrails & 1-Tap Undo
                            if (msg.adbCommands.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    msg.adbCommands.forEach { card ->
                                        LiveAdbCommandCardView(
                                            card = card,
                                            onApprove = { onApproveGuardedAdbCommand(msg.id, card.id, card.commandString) },
                                            onUndo = {
                                                val undoCmd = card.undoCommand
                                                if (!undoCmd.isNullOrBlank()) {
                                                    onUndoAdbCommand(msg.id, card.id, undoCmd)
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            if (msg.executedActions.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    msg.executedActions.forEach { badge ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = extended.success.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, extended.success)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = extended.success, modifier = Modifier.size(14.dp))
                                                Text(badge, style = MaterialTheme.typography.labelSmall, color = extended.success, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.isAiThinking) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = uiState.aiStatusText.ifBlank { "AI ADB Agent is working on your TV..." },
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.glowStart,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Input Bar with Voice & Send
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extended.cardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in English, Hindi, or Hinglish...")
                            }
                            runCatching { voiceLauncher.launch(intent) }
                        },
                        enabled = !uiState.isAiThinking,
                        modifier = Modifier.size(48.dp).testTag("ai_voice_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Voice command for AI")
                    }
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Ask AI or run ADB command (EN / HI / Hinglish)...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("ai_prompt_input")
                    )
                    Button(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                onSendPrompt(inputText)
                                inputText = ""
                            }
                        },
                        enabled = !uiState.isAiThinking && inputText.isNotBlank(),
                        modifier = Modifier.height(48.dp).testTag("ai_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send AI command")
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveAdbCommandCardView(
    card: ExecutedAdbCommandCard,
    onApprove: () -> Unit,
    onUndo: () -> Unit
) {
    val extended = LocalMyTvColors.current
    val riskColor = when (card.riskLevel) {
        AdbCommandRiskLevel.SAFE -> extended.success
        AdbCommandRiskLevel.REVERSIBLE -> Color(0xFF38BDF8)
        AdbCommandRiskLevel.GUARDED -> Color(0xFFFFB703)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A0E17),
        border = BorderStroke(1.dp, riskColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("adb_cmd_card_${card.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (card.riskLevel == AdbCommandRiskLevel.GUARDED) Icons.Filled.WarningAmber else Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = riskColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = card.title,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = riskColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = card.riskLevel.badge,
                        color = riskColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "$ adb shell ${card.commandString.removePrefix("adb shell ").trim()}",
                color = Color(0xFF7DD3FC),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Status: ${card.statusText}",
                    color = if (card.exitCode == 0) extended.success else extended.danger,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!card.isPendingApproval) {
                    Text(
                        text = "Exit ${card.exitCode}",
                        color = Color(0xFF94A3B8),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp
                    )
                }
            }

            if (card.outputPreview.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = card.outputPreview.take(360),
                    color = Color(0xFFCBD5E1),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp
                )
            }

            if (card.isPendingApproval) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB703), contentColor = Color(0xFF0A0D12)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("approve_guarded_adb_${card.id}")
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Approve & Execute Guarded ADB", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            } else if (!card.undoCommand.isNullOrBlank() && !card.isUndone) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onUndo,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("undo_adb_cmd_${card.id}")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("1-Tap Undo / Restore", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
