package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.ResearchEntryEntity
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.viewmodel.AuthorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResearchScreen(
    viewModel: AuthorViewModel,
    onBack: () -> Unit
) {
    val entries by viewModel.research.collectAsStateWithLifecycle()
    val novels by viewModel.novels.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ResearchEntryEntity?>(null) }

    val filtered = remember(entries, query) {
        if (query.isBlank()) entries else entries.filter {
            it.title.contains(query, true) || it.collection.contains(query, true) || it.summary.contains(query, true) || it.tags.contains(query, true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Research Library") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add research source")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search sources, collections, tags…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        StudioEmptyState(
                            title = "No research saved yet",
                            message = "Store offline summaries, reference URLs, tags, and snapshots. Sources are marked unverified until you verify them yourself.",
                            actionLabel = "Add Source",
                            onAction = { showAdd = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { res ->
                        val novelName = novels.firstOrNull { it.id == res.novelId }?.title ?: "Library-wide"
                        StudioCard(onClick = { editing = res }) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(res.collection)
                                        StatusPill(if (res.isVerified) "Author Verified" else "Unverified")
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(res.title, style = MaterialTheme.typography.titleMedium)
                                    Text(novelName + if (res.tags.isNotBlank()) " • ${res.tags}" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { viewModel.deleteResearch(res.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete research", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (res.summary.isNotBlank()) Text(res.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (res.sourceUrl.isNotBlank()) Text(res.sourceUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showAdd || editing != null) {
        val ex = editing
        var title by remember { mutableStateOf(ex?.title.orEmpty()) }
        var collection by remember { mutableStateOf(ex?.collection ?: "General") }
        var url by remember { mutableStateOf(ex?.sourceUrl.orEmpty()) }
        var summary by remember { mutableStateOf(ex?.summary.orEmpty()) }
        var tags by remember { mutableStateOf(ex?.tags.orEmpty()) }
        var notes by remember { mutableStateOf(ex?.notes.orEmpty()) }
        var snapshot by remember { mutableStateOf(ex?.snapshotText.orEmpty()) }
        var verified by remember { mutableStateOf(ex?.isVerified ?: false) }

        AlertDialog(
            onDismissRequest = { showAdd = false; editing = null },
            title = { Text(if (ex == null) "Add Research Source" else "Edit Research") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Source Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = collection, onValueChange = { collection = it }, label = { Text("Collection") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Source URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Your Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = snapshot, onValueChange = { snapshot = it }, label = { Text("Offline Excerpt / Snapshot") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = verified, onCheckedChange = { verified = it })
                        Text("I have personally verified this source", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveResearch(
                        (ex ?: ResearchEntryEntity(title = title)).copy(
                            title = title.trim().ifBlank { "Untitled Source" },
                            collection = collection.trim().ifBlank { "General" },
                            sourceUrl = url.trim(), summary = summary.trim(), tags = tags.trim(),
                            notes = notes.trim(), snapshotText = snapshot.trim(), isVerified = verified
                        )
                    )
                    showAdd = false; editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false; editing = null }) { Text("Cancel") } }
        )
    }
}
