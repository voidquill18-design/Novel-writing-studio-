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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.example.data.db.ReferenceEntryEntity
import com.example.data.db.SeedData
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.viewmodel.AuthorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferenceScreen(
    viewModel: AuthorViewModel,
    onBack: () -> Unit
) {
    val allEntries by viewModel.references.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ReferenceEntryEntity?>(null) }

    val filtered = remember(allEntries, query, selectedCategory) {
        allEntries.filter { e ->
            val catOk = selectedCategory == "All" ||
                (selectedCategory == "Bookmarked" && e.isBookmarked) ||
                e.category.equals(selectedCategory, ignoreCase = true)
            val qOk = query.isBlank() || e.title.contains(query, true) || e.content.contains(query, true) || e.personalNotes.contains(query, true)
            catOk && qOk
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Craft Reference Library") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add custom craft note")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search craft notes…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(selected = selectedCategory == "All", onClick = { selectedCategory = "All" }, label = { Text("All") }) }
                item { FilterChip(selected = selectedCategory == "Bookmarked", onClick = { selectedCategory = "Bookmarked" }, label = { Text("Saved") }) }
                items(SeedData.referenceCategories) { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    StudioCard(onClick = { editing = entry }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                StatusPill(entry.category)
                                Spacer(Modifier.height(4.dp))
                                Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            }
                            Row {
                                IconButton(onClick = { viewModel.toggleBookmark(entry) }) {
                                    Icon(
                                        if (entry.isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Bookmark reference",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (entry.isCustom) {
                                    IconButton(onClick = { viewModel.deleteReference(entry.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete custom entry", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        Text(entry.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (entry.examplePrinciple.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Principle: ${entry.examplePrinciple}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (entry.personalNotes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Your Note: ${entry.personalNotes}", style = MaterialTheme.typography.bodySmall)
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
        var category by remember { mutableStateOf(ex?.category ?: "Prose") }
        var content by remember { mutableStateOf(ex?.content.orEmpty()) }
        var personalNotes by remember { mutableStateOf(ex?.personalNotes.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showAdd = false; editing = null },
            title = { Text(if (ex == null) "Custom Craft Entry" else "Edit Craft Notes") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Craft Principle") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = personalNotes, onValueChange = { personalNotes = it }, label = { Text("Personal Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveReference(
                        (ex ?: ReferenceEntryEntity(title = title, category = category, content = content, isCustom = true)).copy(
                            title = title.trim().ifBlank { "Craft Note" },
                            category = category.trim().ifBlank { "Prose" },
                            content = content.trim(),
                            personalNotes = personalNotes.trim()
                        )
                    )
                    showAdd = false; editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false; editing = null }) { Text("Cancel") } }
        )
    }
}
