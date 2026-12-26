package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.ChapterEntity
import com.example.data.db.ChapterStatus
import com.example.data.db.NovelEntity
import com.example.data.db.NovelStatus
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.viewmodel.LibraryViewModel
import java.io.File

private val GENRE_OPTIONS = listOf("All", "Fantasy", "Sci-Fi", "Mystery", "Thriller", "Literary", "Romance", "Historical", "Horror", "Cultivation")

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenEditor: () -> Unit
) {
    val novels by viewModel.filteredNovels.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenreFilter.collectAsStateWithLifecycle()
    val showArchived by viewModel.showArchived.collectAsStateWithLifecycle()
    val selectedNovelId by viewModel.selectedNovelId.collectAsStateWithLifecycle()
    val chapters by viewModel.selectedNovelChapters.collectAsStateWithLifecycle()
    val deletedItems by viewModel.deletedItems.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingNovel by remember { mutableStateOf<NovelEntity?>(null) }
    var novelToDelete by remember { mutableStateOf<NovelEntity?>(null) }
    var chapterToDelete by remember { mutableStateOf<ChapterEntity?>(null) }
    var showAddChapterDialog by remember { mutableStateOf(false) }
    var editingChapter by remember { mutableStateOf<ChapterEntity?>(null) }
    var showRecoveryBin by remember { mutableStateOf(false) }

    val selectedNovel = novels.firstOrNull { it.novel.id == selectedNovelId }?.novel
    val coverPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_cover_default) else null

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_novel_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Create new novel")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Library", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "Multi-novel manuscripts & chapter control",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { showRecoveryBin = true },
                            modifier = Modifier.testTag("open_recovery_bin_btn")
                        ) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "Recovery Bin (${deletedItems.size})")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.searchQuery.value = it },
                    placeholder = { Text("Search titles, synopses, or tags…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = showArchived,
                            onClick = { viewModel.showArchived.value = !showArchived },
                            label = { Text(if (showArchived) "Archived" else "Active") },
                            modifier = Modifier.testTag("toggle_archived_filter")
                        )
                    }
                    items(GENRE_OPTIONS) { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = { viewModel.selectedGenreFilter.value = genre },
                            label = { Text(genre) }
                        )
                    }
                }
            }

            if (novels.isEmpty()) {
                item {
                    StudioEmptyState(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = if (showArchived) "No archived novels" else "Your library awaits",
                        message = if (showArchived) "Archived manuscripts remain safe here until restored." else "Create a novel to start writing chapters and building its Story Vault.",
                        actionLabel = if (!showArchived) "Create Novel" else null,
                        onAction = if (!showArchived) ({ showCreateDialog = true }) else null
                    )
                }
            } else {
                items(novels, key = { it.novel.id }) { item ->
                    val n = item.novel
                    val isSelected = n.id == selectedNovelId
                    val coverModel: Any = if (n.coverUri.isNotBlank() && File(n.coverUri).exists()) File(n.coverUri) else R.drawable.img_cover_default
                    StudioCard(
                        onClick = { viewModel.selectNovel(n.id) },
                        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.testTag("novel_card_${n.id}")
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                            AsyncImage(
                                model = coverModel,
                                contentDescription = "${n.title} cover",
                                placeholder = coverPreview,
                                error = coverPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(64.dp)
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(n.genre)
                                    if (n.status == NovelStatus.ARCHIVED) {
                                        StatusPill("ARCHIVED", MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(n.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (n.synopsis.isNotBlank()) {
                                    Text(n.synopsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    "${item.chapterCount} ch • ${item.totalWords} / ${n.targetWordCount} words",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = {
                                    viewModel.openChapterInEditor(n.id, 0L)
                                    onOpenEditor()
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Write")
                            }
                            IconButton(onClick = { editingNovel = n }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit novel metadata")
                            }
                            IconButton(onClick = { viewModel.setArchived(n.id, n.status != NovelStatus.ARCHIVED) }) {
                                Icon(
                                    if (n.status == NovelStatus.ARCHIVED) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                    contentDescription = if (n.status == NovelStatus.ARCHIVED) "Restore novel" else "Archive novel"
                                )
                            }
                            IconButton(onClick = { novelToDelete = n }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete novel", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Chapter Management for selected novel
            if (selectedNovel != null) {
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader(
                        title = "Chapters • ${selectedNovel.title}",
                        subtitle = "${chapters.size} chapter(s) — tap to write or reorder",
                        actionLabel = "+ Chapter",
                        onAction = { showAddChapterDialog = true }
                    )
                }
                itemsIndexed(chapters, key = { _, ch -> ch.id }) { index, ch ->
                    StudioCard(
                        onClick = {
                            viewModel.openChapterInEditor(selectedNovel.id, ch.id)
                            onOpenEditor()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${index + 1}. ${ch.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${ch.wordCount} words • ${ch.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { viewModel.moveChapter(selectedNovel.id, chapters, index, index - 1) },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move chapter up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { viewModel.moveChapter(selectedNovel.id, chapters, index, index + 1) },
                                    enabled = index < chapters.lastIndex
                                ) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move chapter down", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { editingChapter = ch }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit chapter details", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { chapterToDelete = ch }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete chapter", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog || editingNovel != null) {
        NovelEditorDialog(
            existing = editingNovel,
            onDismiss = {
                showCreateDialog = false
                editingNovel = null
            },
            onSave = { title, subtitle, genre, synopsis, targetWords, tags, coverUri ->
                val ex = editingNovel
                if (ex == null) {
                    viewModel.createNovel(title, subtitle, genre, synopsis, targetWords, tags, coverUri)
                } else {
                    viewModel.updateNovel(
                        ex.copy(
                            title = title,
                            subtitle = subtitle,
                            genre = genre,
                            synopsis = synopsis,
                            targetWordCount = targetWords,
                            tags = tags
                        ),
                        newCoverUri = coverUri
                    )
                }
                showCreateDialog = false
                editingNovel = null
            }
        )
    }

    if (showAddChapterDialog && selectedNovel != null) {
        ChapterDialog(
            existing = null,
            defaultTitle = "Chapter ${chapters.size + 1}",
            onDismiss = { showAddChapterDialog = false },
            onSave = { title, summary, _ ->
                viewModel.createChapter(selectedNovel.id, title, summary)
                showAddChapterDialog = false
            }
        )
    }

    editingChapter?.let { ch ->
        ChapterDialog(
            existing = ch,
            defaultTitle = ch.title,
            onDismiss = { editingChapter = null },
            onSave = { title, summary, status ->
                viewModel.updateChapterMeta(ch.id, title, summary, status)
                editingChapter = null
            }
        )
    }

    novelToDelete?.let { n ->
        ConfirmDestructiveDialog(
            title = "Delete \"${n.title}\"?",
            message = "This permanently deletes the novel and all its chapters, characters, outlines, and Story Vault entries. Consider exporting a SAF ZIP backup first.",
            confirmLabel = "Delete Forever",
            onConfirm = {
                viewModel.deleteNovel(n.id)
                novelToDelete = null
            },
            onDismiss = { novelToDelete = null }
        )
    }

    chapterToDelete?.let { ch ->
        ConfirmDestructiveDialog(
            title = "Move \"${ch.title}\" to Recovery Bin?",
            message = "The chapter (${ch.wordCount} words) will be preserved in the Recovery Bin so you can restore it if needed.",
            confirmLabel = "Move to Bin",
            onConfirm = {
                viewModel.deleteChapterWithRecovery(ch.id)
                chapterToDelete = null
            },
            onDismiss = { chapterToDelete = null }
        )
    }

    if (showRecoveryBin) {
        AlertDialog(
            onDismissRequest = { showRecoveryBin = false },
            title = { Text("Recovery Bin (${deletedItems.size})") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (deletedItems.isEmpty()) {
                        Text("No deleted chapters awaiting recovery.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        deletedItems.forEach { item ->
                            StudioCard {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text("${item.wordCount} words • ${item.entityType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { viewModel.restoreDeletedChapter(item) }) {
                                        Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Restore")
                                    }
                                    TextButton(onClick = { viewModel.discardRecoveryItem(item.id) }) {
                                        Text("Discard", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecoveryBin = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun NovelEditorDialog(
    existing: NovelEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Int, String, Uri?) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var subtitle by remember { mutableStateOf(existing?.subtitle.orEmpty()) }
    var genre by remember { mutableStateOf(existing?.genre ?: "Fantasy") }
    var synopsis by remember { mutableStateOf(existing?.synopsis.orEmpty()) }
    var target by remember { mutableStateOf((existing?.targetWordCount ?: 80000).toString()) }
    var tags by remember { mutableStateOf(existing?.tags.orEmpty()) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Novel" else "Edit Novel") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("novel_title_input"))
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit) }, label = { Text("Target Word Count") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = synopsis, onValueChange = { synopsis = it }, label = { Text("Synopsis") }, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedUri != null) "Cover Selected" else "Choose Cover Image")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title.trim().ifBlank { "Untitled Novel" }, subtitle, genre, synopsis, target.toIntOrNull() ?: 80000, tags, pickedUri)
                },
                modifier = Modifier.testTag("save_novel_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ChapterDialog(
    existing: ChapterEntity?,
    defaultTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: defaultTitle) }
    var summary by remember { mutableStateOf(existing?.summary.orEmpty()) }
    var status by remember { mutableStateOf(existing?.status ?: ChapterStatus.DRAFT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Chapter" else "Chapter Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Chapter Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary / Beat Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (existing != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ChapterStatus.all) { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title.trim().ifBlank { defaultTitle }, summary, status) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
