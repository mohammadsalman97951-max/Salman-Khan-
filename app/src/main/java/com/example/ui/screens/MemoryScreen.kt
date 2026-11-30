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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MemoryItemEntity
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SoftRose
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MemoryScreen(
    memoryEnabled: Boolean,
    memories: List<MemoryItemEntity>,
    onBack: () -> Unit,
    onToggleMemoryEnabled: (Boolean) -> Unit,
    onAddMemory: (category: String, fact: String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearAllMemories: () -> Unit,
    onClearChatHistory: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Preference") }
    var factInput by remember { mutableStateOf("") }
    val categories = listOf("Name", "Preference", "Song", "App", "Personal")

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
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("memory_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Yesmin Memory Vault", style = MaterialTheme.typography.titleLarge, color = SoftRose)
                    Text("${memories.size} saved memories", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(borderColor = SoftRose.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Memory System", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (memoryEnabled) "Yesmin tumhari pasand aur naam yaad rakhegi." else "Memory paused hai.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = memoryEnabled,
                                onCheckedChange = onToggleMemoryEnabled,
                                modifier = Modifier.testTag("memory_enable_switch")
                            )
                        }
                    }
                }

                item {
                    GlassCard(borderColor = CyanBorder) {
                        Text("ADD MEMORY MANUALLY", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            categories.take(4).forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = factInput,
                                onValueChange = { factInput = it },
                                placeholder = { Text("e.g., Mujhe Arijit Singh ke gane pasand hain", color = TextMuted) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f).testTag("memory_fact_input")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (factInput.isNotBlank()) {
                                        onAddMemory(selectedCategory, factInput)
                                        factInput = ""
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("memory_add_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add memory")
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onClearAllMemories,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("memory_clear_all_button"),
                            border = BorderStroke(1.dp, SoftRose.copy(alpha = 0.6f))
                        ) {
                            Text("Clear Memories", color = SoftRose)
                        }
                        OutlinedButton(
                            onClick = onClearChatHistory,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("memory_clear_chat_button"),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Text("Clear Chat", color = TextPrimary)
                        }
                    }
                }

                if (memories.isEmpty()) {
                    item {
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Psychology, contentDescription = null, tint = TextMuted)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Abhi koi memory save nahi hai. Chat mein kuch share karo ya upar manually add karo!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                items(memories, key = { it.id }) { mem ->
                    GlassCard(contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mem.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(mem.content, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            }
                            IconButton(
                                onClick = { onDeleteMemory(mem.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete memory", tint = SoftRose)
                            }
                        }
                    }
                }
            }
        }
    }
}
