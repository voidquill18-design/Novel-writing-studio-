package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.theme.EditorThemePreset
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightInk
import com.example.ui.theme.PaperBg
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.ReadingSerifFontFamily
import com.example.ui.theme.SepiaBg
import com.example.ui.theme.SepiaInk
import com.example.ui.theme.UiSansFontFamily
import com.example.ui.viewmodel.EditorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WritingScreen(
    viewModel: EditorViewModel,
    onNavigateLibrary: () -> Unit
) {
    LaunchedEffect(Unit) { viewModel.syncWithPreferences() }
    DisposableEffect(Unit) {
        onDispose { viewModel.flushPendingSave() }
    }

    val novels by viewModel.novels.collectAsStateWithLifecycle()
    val chapters by viewModel.chapters.collectAsStateWithLifecycle()
    val activeNovelId by viewModel.activeNovelId.collectAsStateWithLifecycle()
    val activeChapterId by viewModel.activeChapterId.collectAsStateWithLifecycle()
    val chapterTitle by viewModel.chapterTitle.collectAsStateWithLifecycle()
    val draftText by viewModel.draftText.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val focusMode by viewModel.focusMode.collectAsStateWithLifecycle()
    val readingMode by viewModel.readingMode.collectAsStateWithLifecycle()
    val undoCount by viewModel.undoCount.collectAsStateWithLifecycle()
    val redoCount by viewModel.redoCount.collectAsStateWithLifecycle()
    val snapshots by viewModel.snapshots.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()

    var showChapterMenu by remember { mutableStateOf(false) }
    var showReplaceDialog by remember { mutableStateOf(false) }
    var showTypographyDialog by remember { mutableStateOf(false) }
    var showSnapshotsDialog by remember { mutableStateOf(false) }
    var showTtsBar by remember { mutableStateOf(false) }
    var showNewChapterDialog by remember { mutableStateOf(false) }

    val editorBg = when (settings.editorThemePreset) {
        EditorThemePreset.OBSIDIAN.name -> NightBg
        EditorThemePreset.SEPIA.name -> SepiaBg
        EditorThemePreset.PARCHMENT.name -> PaperBg
        else -> MaterialTheme.colorScheme.background
    }
    val editorInk = when (settings.editorThemePreset) {
        EditorThemePreset.OBSIDIAN.name -> NightInk
        EditorThemePreset.SEPIA.name -> SepiaInk
        EditorThemePreset.PARCHMENT.name -> InkPrimary
        else -> MaterialTheme.colorScheme.onBackground
    }

    if (novels.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            StudioEmptyState(
                title = "No manuscript open",
                message = "Create your first novel in the Library to enter the distraction-free Writing Workshop.",
                actionLabel = "Go to Library",
                onAction = onNavigateLibrary
            )
        }
        return
    }

    val activeNovel = novels.firstOrNull { it.id == activeNovelId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(editorBg)
            .imePadding()
    ) {
        // Top Editor Toolbar (hidden in Focus Mode except exit button)
        if (!focusMode) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            TextButton(
                                onClick = { showChapterMenu = true },
                                modifier = Modifier.testTag("chapter_switcher_button")
                            ) {
                                Column {
                                    Text(
                                        text = activeNovel?.title ?: "Select Novel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = chapterTitle.ifBlank { "No Chapter" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            DropdownMenu(expanded = showChapterMenu, onDismissRequest = { showChapterMenu = false }) {
                                novels.forEach { n ->
                                    DropdownMenuItem(
                                        text = { Text("Novel: ${n.title}", color = MaterialTheme.colorScheme.primary) },
                                        onClick = {
                                            viewModel.loadNovel(n.id)
                                            showChapterMenu = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                chapters.forEachIndexed { idx, ch ->
                                    DropdownMenuItem(
                                        text = { Text("${idx + 1}. ${ch.title} (${ch.wordCount} w)") },
                                        onClick = {
                                            viewModel.selectChapter(ch.id)
                                            showChapterMenu = false
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("+ New Chapter") },
                                    leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                    onClick = {
                                        showChapterMenu = false
                                        showNewChapterDialog = true
                                    }
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.undo() }, enabled = undoCount > 0) {
                                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo", modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { viewModel.redo() }, enabled = redoCount > 0) {
                                Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo", modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { viewModel.saveManually() },
                                modifier = Modifier.testTag("editor_save_snapshot_btn")
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = "Save snapshot", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // Compact tool strip
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item { StatusPill(saveStatus) }
                        item {
                            AssistChip(
                                onClick = { viewModel.toggleReadingMode() },
                                label = { Text(if (readingMode) "Edit" else "Read") },
                                leadingIcon = { Icon(Icons.Outlined.ChromeReaderMode, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { showTtsBar = !showTtsBar },
                                label = { Text("TTS") },
                                leadingIcon = { Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("editor_tts_toggle")
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { showReplaceDialog = true },
                                label = { Text("Find") },
                                leadingIcon = { Icon(Icons.Outlined.FindReplace, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { showTypographyDialog = true },
                                label = { Text("Type") },
                                leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { showSnapshotsDialog = true },
                                label = { Text("History") },
                                leadingIcon = { Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { viewModel.toggleFocusMode() },
                                label = { Text("Focus") },
                                leadingIcon = { Icon(Icons.Outlined.Fullscreen, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${metrics.words} words • $saveStatus", style = MaterialTheme.typography.labelMedium, color = editorInk.copy(alpha = 0.65f))
                IconButton(onClick = { viewModel.toggleFocusMode() }) {
                    Icon(Icons.Outlined.FullscreenExit, contentDescription = "Exit focus mode", tint = editorInk)
                }
            }
        }

        // Optional Native Android TTS Bar
        AnimatedVisibility(visible = showTtsBar) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(ttsState.statusMessage, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        Row {
                            IconButton(onClick = {
                                if (ttsState.isSpeaking) viewModel.pauseTts()
                                else if (ttsState.isPaused) viewModel.resumeTts()
                                else viewModel.readAloud()
                            }) {
                                Icon(
                                    if (ttsState.isSpeaking) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = if (ttsState.isSpeaking) "Pause reading" else "Read chapter aloud"
                                )
                            }
                            IconButton(onClick = { viewModel.stopTts() }) {
                                Icon(Icons.Outlined.Stop, contentDescription = "Stop reading")
                            }
                            IconButton(onClick = { showTtsBar = false }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close audio controls")
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Speed ${"%.1f".format(settings.ttsSpeechRate)}x", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = settings.ttsSpeechRate,
                            onValueChange = { viewModel.setTtsRate(it) },
                            valueRange = 0.6f..2.0f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Main Writing / Reading Surface
        if (activeChapterId == 0L) {
            StudioEmptyState(
                title = "Add your first chapter",
                message = "Create a chapter inside ${activeNovel?.title ?: "this novel"} to start writing.",
                actionLabel = "Create Chapter",
                onAction = { showNewChapterDialog = true }
            )
        } else {
            val textStyle = TextStyle(
                fontFamily = if (settings.useReadingSerif) ReadingSerifFontFamily else UiSansFontFamily,
                fontSize = settings.editorFontSizeSp.sp,
                lineHeight = (settings.editorFontSizeSp * settings.editorLineSpacing).sp,
                color = editorInk
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    if (readingMode) {
                        Text(
                            text = chapterTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = editorInk
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = draftText.ifBlank { "This chapter is currently empty." },
                            style = textStyle
                        )
                    } else {
                        BasicTextField(
                            value = draftText,
                            onValueChange = { viewModel.onTextChanged(it) },
                            textStyle = textStyle,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(maxOf(420, (draftText.length / 26) * 26).dp)
                                .testTag("editor_text_field"),
                            decorationBox = { innerTextField ->
                                if (draftText.isEmpty()) {
                                    Text(
                                        "Begin writing… Autosave protects every word locally on your device.",
                                        style = textStyle.copy(color = editorInk.copy(alpha = 0.4f))
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                }
            }

            // Bottom Metrics + Quick Formatting Bar
            if (!focusMode) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                    Column {
                        if (!readingMode) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item { FormatChip("Em —") { viewModel.insertFormatting(" — ", "") } }
                                item { FormatChip("“Quotes”") { viewModel.insertFormatting("“", "”") } }
                                item { FormatChip("*Italic*") { viewModel.insertFormatting("*", "*") } }
                                item { FormatChip("**Bold**") { viewModel.insertFormatting("**", "**") } }
                                item { FormatChip("Break ***") { viewModel.insertFormatting("\n\n***\n\n", "") } }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${metrics.words} words • ${metrics.characters} chars",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${metrics.paragraphs} ¶ • ~${metrics.estimatedMinutes} min read",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReplaceDialog) {
        var find by remember { mutableStateOf("") }
        var replace by remember { mutableStateOf("") }
        var resultNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReplaceDialog = false },
            title = { Text("Search & Replace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = find, onValueChange = { find = it }, label = { Text("Find text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = replace, onValueChange = { replace = it }, label = { Text("Replace with") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (resultNote.isNotEmpty()) {
                        Text(resultNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        val c = viewModel.replaceText(find, replace, replaceAll = false)
                        resultNote = "Replaced $c occurrence."
                    }) { Text("Replace 1") }
                    Button(onClick = {
                        val c = viewModel.replaceText(find, replace, replaceAll = true)
                        resultNote = "Replaced $c occurrence(s)."
                    }) { Text("Replace All") }
                }
            },
            dismissButton = { TextButton(onClick = { showReplaceDialog = false }) { Text("Close") } }
        )
    }

    if (showTypographyDialog) {
        AlertDialog(
            onDismissRequest = { showTypographyDialog = false },
            title = { Text("Editor Typography & Theme") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Font Size: ${settings.editorFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium)
                    Slider(value = settings.editorFontSizeSp, onValueChange = { viewModel.setFontSize(it) }, valueRange = 13f..26f)
                    Text("Line Spacing: ${"%.1f".format(settings.editorLineSpacing)}x", style = MaterialTheme.typography.labelMedium)
                    Slider(value = settings.editorLineSpacing, onValueChange = { viewModel.setLineSpacing(it) }, valueRange = 1.2f..2.2f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Use Reading Serif (Lora)")
                        Switch(checked = settings.useReadingSerif, onCheckedChange = { viewModel.setUseSerif(it) })
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EditorThemePreset.entries) { preset ->
                            FilterChip(
                                selected = settings.editorThemePreset == preset.name,
                                onClick = { viewModel.setEditorTheme(preset.name) },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTypographyDialog = false }) { Text("Done") } }
        )
    }

    if (showSnapshotsDialog) {
        val fmt = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showSnapshotsDialog = false },
            title = { Text("Draft Recovery Snapshots") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (snapshots.isEmpty()) {
                        Text("No snapshots recorded yet. Tap the Save icon to create an explicit checkpoint.")
                    } else {
                        snapshots.forEach { snap ->
                            StudioCard {
                                Text("${snap.reason} • ${snap.wordCount} words", style = MaterialTheme.typography.titleSmall)
                                Text(fmt.format(Date(snap.createdAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(snap.content.take(90).replace('\n', ' '), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                TextButton(onClick = {
                                    viewModel.restoreSnapshot(snap)
                                    showSnapshotsDialog = false
                                }) {
                                    Text("Restore This Version")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSnapshotsDialog = false }) { Text("Close") } }
        )
    }

    if (showNewChapterDialog) {
        var title by remember { mutableStateOf("Chapter ${chapters.size + 1}") }
        AlertDialog(
            onDismissRequest = { showNewChapterDialog = false },
            title = { Text("New Chapter") },
            text = {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createAndOpenChapter(title.trim().ifBlank { "Chapter ${chapters.size + 1}" })
                    showNewChapterDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewChapterDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FormatChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
