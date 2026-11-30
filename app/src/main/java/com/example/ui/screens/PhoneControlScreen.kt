package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import com.example.accessibility.YesminAccessibilityService
import com.example.data.model.ScreenNodeInfo
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SoftRose
import com.example.ui.theme.StatusExecuting
import com.example.ui.theme.StatusReady
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PhoneControlScreen(
    isAccessibilityConnected: Boolean,
    lastNodes: List<ScreenNodeInfo>,
    onBack: () -> Unit,
    onRunControl: (command: String, argument: String) -> Unit
) {
    val context = LocalContext.current
    var targetLabel by remember { mutableStateOf("") }
    var textToType by remember { mutableStateOf("") }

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
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("control_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Phone Screen Control", style = MaterialTheme.typography.titleLarge, color = StatusExecuting)
                    Text(
                        text = if (isAccessibilityConnected) "Accessibility Service: CONNECTED" else "Accessibility Service: OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAccessibilityConnected) StatusReady else SoftRose
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Permission & Security Shield Explanation
                item {
                    GlassCard(
                        borderColor = if (isAccessibilityConnected) StatusReady.copy(alpha = 0.5f) else SoftRose.copy(alpha = 0.55f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Security,
                                contentDescription = "Security Shield",
                                tint = if (isAccessibilityConnected) StatusReady else SoftRose
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Accessibility Permission & Privacy",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Yesmin sirf tabhi screen control karti hai jab aap bolte ya tap karte ho (tap, scroll, back, home, type). Password, OTP, banking aur biometric screens par Yesmin ka Security Shield automatically block rehta hai.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { YesminAccessibilityService.openAccessibilitySettings(context) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("open_accessibility_settings_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isAccessibilityConnected) StatusReady else NeonCyan,
                                contentColor = ObsidianBlack
                            )
                        ) {
                            Text(if (isAccessibilityConnected) "Accessibility Active (Settings Kholein)" else "Enable YESMIN Accessibility Service")
                        }
                    }
                }

                // Navigation & Scroll Gestures
                item {
                    GlassCard(borderColor = CyanBorder) {
                        Text("GLOBAL & GESTURE CONTROLS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onRunControl("go_back", "") },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("control_back_gesture_button"),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Text("Back", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { onRunControl("go_home", "") },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("control_home_gesture_button"),
                                border = BorderStroke(1.dp, CyanBorder)
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Home", color = NeonCyan)
                            }
                            OutlinedButton(
                                onClick = { onRunControl("open_recents", "") },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("control_recents_button"),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.Default.ViewCarousel, contentDescription = null, tint = TextPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Recents", color = TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onRunControl("scroll_up", "") },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("control_scroll_up_button"),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = TextPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Scroll Up", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { onRunControl("scroll_down", "") },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("control_scroll_down_button"),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = TextPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Scroll Down", color = TextPrimary)
                            }
                        }
                    }
                }

                // Tap by Label & Type Text
                item {
                    GlassCard {
                        Text("TAP ELEMENT & TYPE TEXT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = targetLabel,
                                onValueChange = { targetLabel = it },
                                placeholder = { Text("Button label to tap...", color = TextMuted) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onRunControl("tap_text", targetLabel) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("control_tap_label_button")
                            ) {
                                Icon(Icons.Default.TouchApp, contentDescription = "Tap element")
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = textToType,
                                onValueChange = { textToType = it },
                                placeholder = { Text("Text to type into active field...", color = TextMuted) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onRunControl("type_text", textToType) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("control_type_text_button")
                            ) {
                                Icon(Icons.Default.Keyboard, contentDescription = "Type text")
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onRunControl("read_screen", "") },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("control_read_screen_button"),
                            border = BorderStroke(1.dp, CyanBorder)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Read Current Screen Elements", color = NeonCyan)
                        }
                    }
                }

                if (lastNodes.isNotEmpty()) {
                    item {
                        Text("VISIBLE SCREEN NODES", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    items(lastNodes.take(15)) { node ->
                        GlassCard(contentPadding = 10.dp) {
                            Text(
                                text = node.text.ifBlank { node.contentDescription },
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "${node.className} • (${node.boundsCenterX}, ${node.boundsCenterY})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
