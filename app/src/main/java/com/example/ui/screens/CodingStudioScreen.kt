package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SavedCodeSnippetEntity
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SoftRose
import com.example.ui.theme.StatusExecuting
import com.example.ui.theme.StatusReady
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.CodingStudioState

@Composable
fun CodingStudioScreen(
    state: CodingStudioState,
    savedSnippets: List<SavedCodeSnippetEntity>,
    onBack: () -> Unit,
    onUpdateEditor: (language: String?, fileName: String?, code: String?) -> Unit,
    onRunAiTask: (taskType: String, prompt: String) -> Unit,
    onSaveSnippet: () -> Unit,
    onLoadSnippet: (SavedCodeSnippetEntity) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onShareCode: () -> Unit,
    onRunLocalCheck: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var aiPrompt by remember { mutableStateOf("") }
    var showHighlightedPreview by remember { mutableStateOf(false) }

    val languages = listOf(
        "Kotlin", "Java", "Python", "JavaScript", "HTML", "CSS", "C++", "Termux Bash", "Math Eval"
    )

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
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("coding_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Coding AI Studio", style = MaterialTheme.typography.titleLarge, color = StatusReady)
                    Text("Write • Debug • Hindi Explanation • Termux Scripts", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                if (state.isGenerating) {
                    CircularProgressIndicator(color = NeonCyan, modifier = Modifier.padding(end = 12.dp))
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Language Selector
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        languages.forEach { lang ->
                            FilterChip(
                                selected = state.selectedLanguage == lang,
                                onClick = {
                                    val ext = when (lang) {
                                        "Kotlin" -> "kt"
                                        "Java" -> "java"
                                        "Python" -> "py"
                                        "JavaScript" -> "js"
                                        "HTML" -> "html"
                                        "CSS" -> "css"
                                        "C++" -> "cpp"
                                        "Termux Bash" -> "sh"
                                        else -> "txt"
                                    }
                                    onUpdateEditor(lang, "YesminCode.$ext", null)
                                },
                                label = { Text(lang) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StatusReady.copy(alpha = 0.25f),
                                    selectedLabelColor = TextPrimary
                                )
                            )
                        }
                    }
                }

                // AI Task Prompt Card
                item {
                    GlassCard(borderColor = CyanBorder) {
                        Text("ASK YESMIN CODING AI", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            placeholder = { Text("e.g., Termux APK build script likho ya Python calculator...", color = TextMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("coding_ai_prompt_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onRunAiTask("GENERATE", aiPrompt) },
                                enabled = !state.isGenerating,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("coding_generate_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                            ) {
                                Icon(Icons.Default.Terminal, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Generate")
                            }
                            OutlinedButton(
                                onClick = { onRunAiTask("EXPLAIN", aiPrompt) },
                                enabled = !state.isGenerating,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("coding_explain_button"),
                                border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.Psychology, contentDescription = null, tint = ElectricPurple)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Hindi Explain", color = TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onRunAiTask("FIX", aiPrompt) },
                            enabled = !state.isGenerating,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("coding_fix_button"),
                            border = BorderStroke(1.dp, SoftRose.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = SoftRose)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Debug & Fix Errors", color = SoftRose)
                        }
                    }
                }

                // Code Editor Card
                item {
                    GlassCard(borderColor = StatusReady.copy(alpha = 0.4f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.fileName,
                                onValueChange = { onUpdateEditor(null, it, null) },
                                label = { Text("File Name") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StatusReady,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FilterChip(
                                selected = showHighlightedPreview,
                                onClick = { showHighlightedPreview = !showHighlightedPreview },
                                label = { Text(if (showHighlightedPreview) "Edit" else "Highlight") }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        if (showHighlightedPreview) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianBlack)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = highlightCodeSyntax(state.code),
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = state.code,
                                onValueChange = { onUpdateEditor(null, null, it) },
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = TextPrimary
                                ),
                                minLines = 7,
                                maxLines = 16,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StatusReady,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedContainerColor = ObsidianBlack,
                                    unfocusedContainerColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("coding_editor_field")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Copy / Save / Share / Check Output row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(state.code))
                                    onShowMessage("Code copy ho gaya!")
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("coding_copy_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy code", tint = NeonCyan)
                            }
                            IconButton(
                                onClick = onSaveSnippet,
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("coding_save_button")
                            ) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save snippet", tint = StatusReady)
                            }
                            IconButton(
                                onClick = onShareCode,
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("coding_share_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share code file", tint = ElectricPurple)
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Button(
                                onClick = onRunLocalCheck,
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("coding_run_check_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusExecuting, contentColor = ObsidianBlack)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run / Check")
                            }
                        }
                    }
                }

                // Output Console + Hindi Explanation
                item {
                    GlassCard {
                        Text("OUTPUT & STATUS", style = MaterialTheme.typography.labelSmall, color = StatusExecuting)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.outputLog,
                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.5.sp, color = TextPrimary)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("HINDI EXPLANATION", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.explanationHindi,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                    }
                }

                if (savedSnippets.isNotEmpty()) {
                    item {
                        Text("SAVED SNIPPETS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    items(savedSnippets, key = { it.id }) { snippet ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth().clickable { onLoadSnippet(snippet) },
                            contentPadding = 12.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(snippet.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(snippet.language, style = MaterialTheme.typography.labelSmall, color = StatusReady)
                                }
                                IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete snippet", tint = SoftRose)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun highlightCodeSyntax(code: String): AnnotatedString {
    val keywords = setOf(
        "fun", "val", "var", "class", "object", "if", "else", "for", "while", "return", "import",
        "package", "def", "function", "const", "let", "public", "private", "void", "int", "String"
    )
    return buildAnnotatedString {
        val lines = code.split("\n")
        lines.forEachIndexed { idx, line ->
            val trimmed = line.trimStart()
            if (trimmed.startsWith("//") || trimmed.startsWith("#")) {
                withStyle(SpanStyle(color = TextMuted)) { append(line) }
            } else {
                val tokens = line.split(Regex("(?<=\\W)|(?=\\W)"))
                tokens.forEach { tok ->
                    when {
                        tok in keywords -> withStyle(SpanStyle(color = ElectricPurple)) { append(tok) }
                        tok.startsWith("\"") || tok.endsWith("\"") -> withStyle(SpanStyle(color = StatusReady)) { append(tok) }
                        tok.all { it.isDigit() } && tok.isNotEmpty() -> withStyle(SpanStyle(color = StatusExecuting)) { append(tok) }
                        else -> withStyle(SpanStyle(color = NeonCyan.copy(alpha = 0.92f))) { append(tok) }
                    }
                }
            }
            if (idx < lines.lastIndex) append("\n")
        }
    }
}
