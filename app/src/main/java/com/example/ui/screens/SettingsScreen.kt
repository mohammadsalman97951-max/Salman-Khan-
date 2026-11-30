package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AiBrainConfig
import com.example.data.model.AiProviderType
import com.example.data.model.LanguageMode
import com.example.data.model.PersonalityTone
import com.example.data.model.SupportedGeminiModels
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SoftRose
import com.example.ui.theme.StatusExecuting
import com.example.ui.theme.StatusReady
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    config: AiBrainConfig,
    hasApiKey: Boolean,
    maskedApiKey: String,
    connectionTestMessage: String?,
    isTestingConnection: Boolean,
    voiceDiagnostics: String,
    isWakeWordRunning: Boolean,
    wakeWordStatusNote: String,
    onBack: () -> Unit,
    onSaveApiKey: (String) -> Unit,
    onDeleteApiKey: () -> Unit,
    onTestConnection: (String) -> Unit,
    onUpdateConfig: ((AiBrainConfig) -> AiBrainConfig) -> Unit,
    onTestVoice: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onOpenMemory: () -> Unit,
    onClearChat: () -> Unit
) {
    val context = LocalContext.current
    var apiKeyDraft by remember { mutableStateOf("") }
    var showApiKey by remember { mutableStateOf(false) }
    var showTermuxGuide by remember { mutableStateOf(false) }

    val wakeWordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] == true
        if (micGranted) {
            onToggleWakeWord(true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Settings & AI Brain", style = MaterialTheme.typography.titleLarge, color = ElectricPurple)
                    Text("Gemini API Key • Voice • Personality • Termux Guide", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Dedicated AI BRAIN Section
                item {
                    GlassCard(borderColor = CyanBorder) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI BRAIN & GEMINI KEY", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("AI Provider", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AiProviderType.entries.forEach { provider ->
                                FilterChip(
                                    selected = config.provider == provider,
                                    onClick = { onUpdateConfig { it.copy(provider = provider) } },
                                    label = { Text(provider.displayName) }
                                )
                            }
                        }

                        if (config.provider == AiProviderType.CUSTOM_PLUGIN_SLOT) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Modular AiProvider interface ready hai. Abhi Google Gemini active brain hai.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusExecuting
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (hasApiKey) "Stored Securely (Android Keystore): $maskedApiKey" else "Koi Gemini API key save nahi hai.",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasApiKey) StatusReady else SoftRose
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = apiKeyDraft,
                            onValueChange = { apiKeyDraft = it },
                            label = { Text("Enter Gemini API Key") },
                            placeholder = { Text("AIza...", color = TextMuted) },
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle key visibility",
                                        tint = NeonCyan
                                    )
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_api_key_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSaveApiKey(apiKeyDraft)
                                    apiKeyDraft = ""
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("settings_save_key_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                            ) {
                                Text("Save Key")
                            }
                            OutlinedButton(
                                onClick = { onTestConnection(apiKeyDraft) },
                                enabled = !isTestingConnection,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("settings_test_connection_button"),
                                border = BorderStroke(1.dp, CyanBorder)
                            ) {
                                if (isTestingConnection) {
                                    CircularProgressIndicator(color = NeonCyan)
                                } else {
                                    Text("Test Connection", color = NeonCyan)
                                }
                            }
                        }
                        if (hasApiKey) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onDeleteApiKey,
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, SoftRose.copy(alpha = 0.5f))
                            ) {
                                Text("Delete Saved API Key", color = SoftRose)
                            }
                        }
                        if (!connectionTestMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(connectionTestMessage, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Gemini Model Selection", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        SupportedGeminiModels.models.forEach { (id, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateConfig { it.copy(selectedModel = id, customModelOverride = "") } }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = config.activeModelId == id,
                                    onClick = { onUpdateConfig { it.copy(selectedModel = id, customModelOverride = "") } },
                                    label = { Text(label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = config.customModelOverride,
                            onValueChange = { v -> onUpdateConfig { it.copy(customModelOverride = v) } },
                            label = { Text("Custom Model ID (optional)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricPurple,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("AI Temperature: ${"%.2f".format(config.temperature)}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Slider(
                            value = config.temperature,
                            onValueChange = { v -> onUpdateConfig { it.copy(temperature = v) } },
                            valueRange = 0.1f..1.5f,
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )

                        Text("Max Response Length: ${config.maxOutputTokens} tokens", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Slider(
                            value = config.maxOutputTokens.toFloat(),
                            onValueChange = { v -> onUpdateConfig { it.copy(maxOutputTokens = v.roundToInt()) } },
                            valueRange = 256f..4096f,
                            colors = SliderDefaults.colors(thumbColor = ElectricPurple, activeTrackColor = ElectricPurple)
                        )
                    }
                }

                // Language & Personality
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = SoftRose)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("LANGUAGE & PERSONALITY", style = MaterialTheme.typography.titleMedium, color = SoftRose)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = config.preferredUserName,
                            onValueChange = { name -> onUpdateConfig { it.copy(preferredUserName = name) } },
                            label = { Text("Yesmin aapko kis naam se bulaye?") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SoftRose,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Language", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LanguageMode.entries.forEach { lang ->
                                FilterChip(
                                    selected = config.languageMode == lang,
                                    onClick = { onUpdateConfig { it.copy(languageMode = lang) } },
                                    label = { Text(lang.name) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Personality Tone", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        PersonalityTone.entries.forEach { tone ->
                            FilterChip(
                                selected = config.personalityTone == tone,
                                onClick = { onUpdateConfig { it.copy(personalityTone = tone) } },
                                label = { Text("${tone.displayName} — ${tone.subtitle}") }
                            )
                        }
                    }
                }

                // Voice Configuration & Wake Word
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("VOICE & WAKE WORD", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(voiceDiagnostics, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-Speak Replies", color = TextPrimary)
                            Switch(
                                checked = config.autoSpeakResponses,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(autoSpeakResponses = v) } }
                            )
                        }
                        Text("Voice Speed: ${"%.2f".format(config.voiceSpeed)}x", color = TextPrimary)
                        Slider(
                            value = config.voiceSpeed,
                            onValueChange = { v -> onUpdateConfig { it.copy(voiceSpeed = v) } },
                            valueRange = 0.65f..1.45f
                        )
                        Text("Voice Pitch: ${"%.2f".format(config.voicePitch)}", color = TextPrimary)
                        Slider(
                            value = config.voicePitch,
                            onValueChange = { v -> onUpdateConfig { it.copy(voicePitch = v) } },
                            valueRange = 0.8f..1.35f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onTestVoice,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("settings_test_voice_button")
                            ) {
                                Text("Test Yesmin Voice")
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }.onFailure {
                                        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Text("TTS Voices", color = TextPrimary)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("\"Hey Yesmin\" Wake Word", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "Default OFF. ON karne par foreground notification ke saath microphone active rehta hai.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "Status: ${if (isWakeWordRunning) "RUNNING" else "STOPPED"} • $wakeWordStatusNote",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isWakeWordRunning) StatusReady else TextMuted
                                )
                            }
                            Switch(
                                checked = config.wakeWordEnabled && isWakeWordRunning,
                                onCheckedChange = { wantEnable ->
                                    if (!wantEnable) {
                                        onToggleWakeWord(false)
                                    } else {
                                        val hasMic = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasMic) {
                                            onToggleWakeWord(true)
                                        } else {
                                            val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                perms.add(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            wakeWordPermissionLauncher.launch(perms.toTypedArray())
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("settings_wake_word_switch")
                            )
                        }
                    }
                }

                // Memory & History Shortcuts
                item {
                    GlassCard {
                        Text("MEMORY & HISTORY", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenMemory,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, CyanBorder)
                            ) {
                                Text("Manage Memory", color = NeonCyan)
                            }
                            OutlinedButton(
                                onClick = onClearChat,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, SoftRose.copy(alpha = 0.5f))
                            ) {
                                Text("Clear History", color = SoftRose)
                            }
                        }
                    }
                }

                // Termux & GitHub Actions Build Guide in Simple Hindi
                item {
                    GlassCard(borderColor = StatusReady.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTermuxGuide = !showTermuxGuide },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Build, contentDescription = null, tint = StatusReady)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Termux & Cloud APK Build Guide (Hindi)", style = MaterialTheme.typography.titleMedium, color = StatusReady)
                            }
                            Text(if (showTermuxGuide) "Hide" else "Open", color = NeonCyan)
                        }
                        AnimatedVisibility(visible = showTermuxGuide) {
                            Text(
                                text = """
                                    1. Termux install karein (F-Droid se latest).
                                    2. Packages install karein:
                                       pkg update && pkg upgrade -y
                                       pkg install openjdk-17 git gradle wget unzip -y
                                    3. Android SDK Command-line tools setup karein ya sabse aasan tareeka: GitHub par repo push karein aur GitHub Actions workflow (.github/workflows/android.yml) se cloud mein APK build karke seedha phone par download karein.
                                    4. Local build ke liye project folder mein chalayein:
                                       gradle assembleDebug
                                    5. APK path: app/build/outputs/apk/debug/app-debug.apk
                                    6. Install: Files app se APK par tap karke install karein.
                                """.trimIndent(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
