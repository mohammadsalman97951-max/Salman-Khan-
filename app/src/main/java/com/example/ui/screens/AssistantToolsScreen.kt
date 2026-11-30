package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.assistant.DeviceAssistantController
import com.example.data.local.AssistantNoteEntity
import com.example.data.local.ReminderTaskEntity
import com.example.data.model.FutureFeatureModule
import com.example.data.model.WeatherReport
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

@Composable
fun AssistantToolsScreen(
    deviceController: DeviceAssistantController,
    notes: List<AssistantNoteEntity>,
    reminders: List<ReminderTaskEntity>,
    weatherReport: WeatherReport?,
    weatherError: String?,
    flashlightOn: Boolean,
    futureModules: List<FutureFeatureModule>,
    onBack: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onAdjustVolume: (String) -> Unit,
    onFetchWeather: (String) -> Unit,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onAddReminder: (String, String) -> Unit,
    onToggleReminder: (ReminderTaskEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onSummarizeDocUri: (android.net.Uri) -> Unit,
    onOpenDialerConfirmed: (String) -> Unit,
    onDraftSmsConfirmed: (String, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var calcInput by remember { mutableStateOf("") }
    var calcResult by remember { mutableStateOf("") }
    var cityInput by remember { mutableStateOf("Delhi") }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var reminderTitle by remember { mutableStateOf("") }
    var reminderTime by remember { mutableStateOf("7:00 PM") }
    var phoneOrDest by remember { mutableStateOf("") }

    val docLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onSummarizeDocUri(uri)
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
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("tools_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Assistant Tools", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                    Text("Utilities, Notes, Reminders, Weather & Device Controls", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Device Telemetry & Hardware Controls
                item {
                    GlassCard(borderColor = CyanBorder) {
                        Text("DEVICE TELEMETRY & CONTROLS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(deviceController.getFormattedDateTime(), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = StatusReady)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(deviceController.getBatterySummary(), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onToggleFlashlight,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("tools_flashlight_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (flashlightOn) StatusExecuting else GlassBorder,
                                    contentColor = if (flashlightOn) ObsidianBlack else TextPrimary
                                )
                            ) {
                                Icon(Icons.Default.FlashlightOn, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (flashlightOn) "Torch ON" else "Torch OFF")
                            }
                            OutlinedButton(
                                onClick = { onAdjustVolume("down") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume down", tint = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = { onAdjustVolume("up") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, CyanBorder)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume up", tint = NeonCyan)
                            }
                        }
                    }
                }

                // Live Weather (Open-Meteo Real API)
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, tint = StatusExecuting)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("LIVE WEATHER", style = MaterialTheme.typography.labelSmall, color = StatusExecuting)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = cityInput,
                                onValueChange = { cityInput = it },
                                label = { Text("City") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onFetchWeather(cityInput) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("tools_weather_button")
                            ) {
                                Text("Check")
                            }
                        }
                        if (weatherReport != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${weatherReport.cityName}: ${weatherReport.temperatureC}°C (Feels ${weatherReport.apparentTempC}°C) • ${weatherReport.conditionHindi} • Wind ${weatherReport.windKmh} km/h",
                                style = MaterialTheme.typography.bodyLarge,
                                color = NeonCyan
                            )
                        }
                        if (!weatherError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(weatherError, style = MaterialTheme.typography.bodyMedium, color = SoftRose)
                        }
                    }
                }

                // Real Calculator
                item {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Calculate, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("CALCULATOR", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = calcInput,
                                onValueChange = { calcInput = it },
                                placeholder = { Text("e.g. (250 * 4) / 5 + 12", color = TextMuted) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f).testTag("tools_calc_input")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    deviceController.evaluateMathExpression(calcInput)
                                        .onSuccess { calcResult = "= $it" }
                                        .onFailure { calcResult = "Invalid expression" }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("tools_calc_button")
                            ) {
                                Text("=")
                            }
                        }
                        if (calcResult.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(calcResult, style = MaterialTheme.typography.titleLarge, color = StatusReady)
                        }
                    }
                }

                // Quick Intents: Alarm, Calendar, Dialer, SMS Draft, Maps, Document Summarizer
                item {
                    GlassCard {
                        Text("QUICK ASSISTANT ACTIONS", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = phoneOrDest,
                            onValueChange = { phoneOrDest = it },
                            placeholder = { Text("Phone number / Place / Event title...", color = TextMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricPurple,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    deviceController.setAlarm(7, 0, phoneOrDest.ifBlank { "YESMIN Wake Up" })
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.Default.Alarm, contentDescription = null, tint = StatusExecuting)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("7AM Alarm", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    deviceController.openCalendarEventDraft(phoneOrDest.ifBlank { "YESMIN Event" })
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Calendar", color = TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (phoneOrDest.isBlank()) onShowMessage("Pehle phone number likho.")
                                    else onOpenDialerConfirmed(phoneOrDest)
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = StatusReady)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Dialer", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (phoneOrDest.isBlank()) onShowMessage("Pehle number likho.")
                                    else onDraftSmsConfirmed(phoneOrDest, "Namaste!")
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.Default.Sms, contentDescription = null, tint = SoftRose)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SMS Draft", color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    deviceController.openMapsNavigation(phoneOrDest.ifBlank { "India Gate" })
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Maps", color = TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { docLauncher.launch(arrayOf("text/*", "application/pdf")) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                            border = BorderStroke(1.dp, CyanBorder)
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Document / Text File to Summarize", color = NeonCyan)
                        }
                    }
                }

                // Reminders & To-Do List
                item {
                    GlassCard {
                        Text("REMINDERS & TO-DO", style = MaterialTheme.typography.labelSmall, color = SoftRose)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = reminderTitle,
                                onValueChange = { reminderTitle = it },
                                placeholder = { Text("Kaam ya reminder...", color = TextMuted) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SoftRose,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = reminderTime,
                                onValueChange = { reminderTime = it },
                                placeholder = { Text("Time", color = TextMuted) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SoftRose,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.width(105.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (reminderTitle.isNotBlank()) {
                                    onAddReminder(reminderTitle, reminderTime)
                                    reminderTitle = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("tools_add_reminder_button")
                        ) {
                            Text("Add To-Do / Reminder")
                        }
                    }
                }
                items(reminders, key = { "rem_${it.id}" }) { task ->
                    GlassCard(contentPadding = 10.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = task.isDone, onCheckedChange = { onToggleReminder(task) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (task.isDone) TextMuted else TextPrimary,
                                    textDecoration = if (task.isDone) TextDecoration.LineThrough else null
                                )
                                Text(task.timeLabel, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                            IconButton(onClick = { onDeleteReminder(task.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete reminder", tint = SoftRose)
                            }
                        }
                    }
                }

                // Notes
                item {
                    GlassCard {
                        Text("NOTES", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = noteTitle,
                            onValueChange = { noteTitle = it },
                            placeholder = { Text("Note title...", color = TextMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = noteBody,
                            onValueChange = { noteBody = it },
                            placeholder = { Text("Note details...", color = TextMuted) },
                            minLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (noteTitle.isNotBlank() || noteBody.isNotBlank()) {
                                    onAddNote(noteTitle, noteBody)
                                    noteTitle = ""
                                    noteBody = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("tools_save_note_button")
                        ) {
                            Text("Save Note")
                        }
                    }
                }
                items(notes, key = { "note_${it.id}" }) { note ->
                    GlassCard(contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                                Text(note.body, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = SoftRose)
                            }
                        }
                    }
                }

                // Future Roadmap (Honest Architecture Placeholders)
                item {
                    GlassCard(borderColor = ElectricPurple.copy(alpha = 0.45f)) {
                        Text("FUTURE ARCHITECTURE ROADMAP (PLANNED)", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Yeh modules future updates ke liye modular interfaces ke roop mein taiyaar hain (abhi active nahi hain):",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        futureModules.forEach { mod ->
                            Text(
                                text = "• ${mod.title} [${mod.architectureInterface}] — ${mod.descriptionHindi}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
