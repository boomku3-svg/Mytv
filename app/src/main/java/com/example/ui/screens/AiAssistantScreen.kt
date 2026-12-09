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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.ui.components.CartoonPopCard
import com.example.ui.components.rememberFloatOffsetDp
import com.example.ui.theme.LocalMyTvColors
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.MainUiState

private val QUICK_AI_PROMPTS = listOf(
    "Mere phone me GitHub repo install karo aur TV me ADB se auto install kar do",
    "Install Cloud Kingdom wallpaper on my TV",
    "Switch to Cartoon Bubblegum theme",
    "Clean TV ads & enable AdGuard DNS",
    "Switch TV Home to Aurora look",
    "Speed up TV animations to 0.25x",
    "Mere TV me Aurora wallpaper lagao",
    "Open YouTube on TV"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    uiState: MainUiState,
    onNavigateBack: () -> Unit,
    onSendPrompt: (String) -> Unit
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
                            Text("AI TV Auto-Pilot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = if (uiState.connectionStatus == ConnectionStatus.CONNECTED) "Connected • ${uiState.connectedTvName}" else "Phone ready • Connect TV for auto-push",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.connectionStatus == ConnectionStatus.CONNECTED) extended.success else MaterialTheme.colorScheme.onSurfaceVariant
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
            // Quick 1-Tap AI Commands
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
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

            // Chat History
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
                            modifier = Modifier.fillMaxWidth(0.92f)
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
                                    text = if (msg.isUser) "You" else if (msg.isError) "AI Error" else "My TV AI",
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
                                text = uiState.aiStatusText.ifBlank { "AI is working on your TV..." },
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
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Tell My TV AI what to install or do...")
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
                        placeholder = { Text("Tell AI to install wallpaper, theme, clean TV...") },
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
