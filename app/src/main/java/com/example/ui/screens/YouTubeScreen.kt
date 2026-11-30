package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SoftRose
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeScreen(
    onBack: () -> Unit,
    onSearchYouTube: (query: String, preferMusic: Boolean) -> Unit,
    onOpenYouTubeApp: (preferMusic: Boolean) -> Unit,
    onMediaCommand: (String) -> Unit,
    onVolumeAdjust: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var preferMusic by remember { mutableStateOf(false) }

    val quickMoods = listOf(
        "Arijit Singh Hits",
        "Purane Hindi Gane",
        "Romantic Hindi Songs",
        "Sad Bollywood Songs",
        "Lofi Hindi Chill",
        "Morning Bhakti Songs"
    )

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
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("youtube_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("YouTube & Music", style = MaterialTheme.typography.titleLarge, color = SoftRose)
                    Text("Search songs, artists & playlists", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassCard(borderColor = SoftRose.copy(alpha = 0.45f)) {
                        Text(
                            text = "Kaunsa gana ya video chalana hai?",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Song, artist ya playlist likho...", color = TextMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SoftRose,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("youtube_search_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = !preferMusic,
                                onClick = { preferMusic = false },
                                label = { Text("YouTube") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SoftRose.copy(alpha = 0.28f),
                                    selectedLabelColor = TextPrimary
                                )
                            )
                            FilterChip(
                                selected = preferMusic,
                                onClick = { preferMusic = true },
                                label = { Text("YouTube Music") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                                    selectedLabelColor = TextPrimary
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (query.isNotBlank()) onSearchYouTube(query, preferMusic)
                                    else onOpenYouTubeApp(preferMusic)
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("youtube_search_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SoftRose, contentColor = TextPrimary)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (query.isBlank()) "Open App" else "Search & Open")
                            }
                            OutlinedButton(
                                onClick = { onOpenYouTubeApp(preferMusic) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("youtube_launch_home_button"),
                                border = BorderStroke(1.dp, CyanBorder)
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Launch", color = NeonCyan)
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("QUICK MOODS & PLAYLISTS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickMoods.forEach { mood ->
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSearchYouTube(mood, preferMusic) },
                                    color = GlassSurfaceElevated,
                                    border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.4f)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(
                                        text = mood,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    GlassCard(borderColor = CyanBorder) {
                        Text("MEDIA & VOLUME CONTROLS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Note: Media buttons active player par kaam karte hain; YouTube ki apni app restrictions ke hisaab se playback control apply hota hai.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(
                                onClick = { onMediaCommand("previous") },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("media_prev_button")
                            ) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous track", tint = TextPrimary)
                            }
                            IconButton(
                                onClick = { onMediaCommand("pause") },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("media_pause_button")
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = "Pause", tint = SoftRose)
                            }
                            IconButton(
                                onClick = { onMediaCommand("resume") },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("media_resume_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = NeonCyan)
                            }
                            IconButton(
                                onClick = { onMediaCommand("next") },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("media_next_button")
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Next track", tint = TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onVolumeAdjust("down") },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("youtube_vol_down_button"),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = null, tint = TextPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Volume -", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { onVolumeAdjust("up") },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("youtube_vol_up_button"),
                                border = BorderStroke(1.dp, CyanBorder)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Volume +", color = NeonCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}
