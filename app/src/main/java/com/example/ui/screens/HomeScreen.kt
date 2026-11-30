package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatMessageEntity
import com.example.data.model.YesminStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.QuickActionTile
import com.example.ui.components.StatusPill
import com.example.ui.components.YesminOrb
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SoftRose
import com.example.ui.theme.StatusExecuting
import com.example.ui.theme.StatusReady
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    status: YesminStatus,
    rmsLevel: Float,
    partialTranscript: String,
    greetingText: String,
    recentMessages: List<ChatMessageEntity>,
    hasApiKey: Boolean,
    isWakeWordRunning: Boolean,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    onRepeatLast: () -> Unit,
    onSendText: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
        ) {
            // Top Futuristic Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "YESMIN AI",
                        style = MaterialTheme.typography.headlineMedium,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isWakeWordRunning) "Hey Yesmin Wake Word: ON" else "Personal Companion • JARVIS Mode",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isWakeWordRunning) StatusReady else TextMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(status = status)
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = { onNavigate("settings") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_settings_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Open Settings",
                            tint = TextPrimary
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // API Key Reminder Banner if missing
                if (!hasApiKey) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_api_key_banner")
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onNavigate("settings") },
                            color = ElectricPurple.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = "API Key Needed",
                                    tint = NeonCyan
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Gemini Brain Connect Karein",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Natural Hinglish AI baatein aur coding ke liye Settings mein apni Gemini API key dalein.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Glowing Animated AI Orb + Waveform
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        YesminOrb(
                            status = status,
                            rmsLevel = rmsLevel,
                            onClick = {
                                when (status) {
                                    YesminStatus.SPEAKING -> onStopSpeaking()
                                    YesminStatus.LISTENING -> onMicClick()
                                    else -> onMicClick()
                                }
                            },
                            orbSize = 204.dp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Live partial transcript or Yesmin's warm greeting
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (status == YesminStatus.LISTENING) CyanBorder else GlassBorder,
                            contentPadding = 14.dp
                        ) {
                            if (status == YesminStatus.LISTENING) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = "Listening waveform",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = partialTranscript.ifBlank { "Sun rahi hoon jaan... bolo na?" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = NeonCyan
                                    )
                                }
                            } else {
                                Text(
                                    text = greetingText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Start
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnimatedVisibility(visible = status == YesminStatus.SPEAKING) {
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_stop_speaking_button")
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(onClick = onStopSpeaking),
                                        color = SoftRose.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, SoftRose.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Stop, contentDescription = "Stop speaking", tint = SoftRose, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Chup ho jao", style = MaterialTheme.typography.labelLarge, color = SoftRose)
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_repeat_button")
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onRepeatLast),
                                    color = GlassSurfaceElevated,
                                    border = BorderStroke(1.dp, GlassBorder),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Replay, contentDescription = "Repeat last response", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Repeat", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Navigation Grid (Chat, YouTube, Apps, Coding, Phone Control, Memory, Tools, Settings)
                item {
                    Text(
                        text = "QUICK MODULES",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                label = "Chat",
                                icon = Icons.AutoMirrored.Filled.Chat,
                                accentColor = NeonCyan,
                                testTag = "quick_chat_button",
                                onClick = { onNavigate("chat") },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                label = "YouTube",
                                icon = Icons.Default.MusicNote,
                                accentColor = SoftRose,
                                testTag = "quick_youtube_button",
                                onClick = { onNavigate("youtube") },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                label = "Apps",
                                icon = Icons.Default.Apps,
                                accentColor = ElectricPurple,
                                testTag = "quick_apps_button",
                                onClick = { onNavigate("apps") },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                label = "Coding",
                                icon = Icons.Default.Code,
                                accentColor = StatusReady,
                                testTag = "quick_coding_button",
                                onClick = { onNavigate("coding") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                label = "Control",
                                icon = Icons.Default.PhoneAndroid,
                                accentColor = StatusExecuting,
                                testTag = "quick_phone_control_button",
                                onClick = { onNavigate("phone_control") },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                label = "Tools",
                                icon = Icons.Default.Build,
                                accentColor = NeonCyan,
                                testTag = "quick_tools_button",
                                onClick = { onNavigate("tools") },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                label = "Memory",
                                icon = Icons.Default.Psychology,
                                accentColor = SoftRose,
                                testTag = "quick_memory_button",
                                onClick = { onNavigate("memory") },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                label = "Settings",
                                icon = Icons.Default.Settings,
                                accentColor = ElectricPurple,
                                testTag = "quick_settings_button",
                                onClick = { onNavigate("settings") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Recent Chat History Preview
                if (recentMessages.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RECENT CONVERSATION",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = "View All",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onNavigate("chat") }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    items(recentMessages.takeLast(4), key = { it.id }) { msg ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (msg.isUser) ElectricPurple.copy(alpha = 0.35f) else CyanBorder,
                            backgroundColor = if (msg.isUser) GlassSurfaceElevated else GlassSurface,
                            contentPadding = 12.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (msg.isUser) ElectricPurple else NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (msg.isUser) "You" else "Yesmin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isUser) ElectricPurple else NeonCyan
                                )
                                if (!msg.actionBadge.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "• ${msg.actionBadge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusExecuting
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }

        // Bottom Voice + Text Input Dock
        Surface(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            shape = RoundedCornerShape(24.dp),
            color = GlassSurfaceElevated,
            border = BorderStroke(1.dp, CyanBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_mic_button")
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (status == YesminStatus.LISTENING) {
                                    listOf(SoftRose, ElectricPurple)
                                } else {
                                    listOf(NeonCyan, ElectricPurple)
                                }
                            )
                        )
                        .clickable(onClick = onMicClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (status == YesminStatus.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (status == YesminStatus.LISTENING) "Stop listening" else "Speak to Yesmin",
                        tint = ObsidianBlack,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Yesmin se kuch bolo ya likho...",
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSendText(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan.copy(alpha = 0.6f),
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = NeonCyan
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_text_input")
                )

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendText(inputText)
                            inputText = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_send_button")
                        .clip(CircleShape)
                        .background(NeonCyan.copy(alpha = 0.16f))
                        .border(1.dp, CyanBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = NeonCyan
                    )
                }
            }
        }
    }
}
