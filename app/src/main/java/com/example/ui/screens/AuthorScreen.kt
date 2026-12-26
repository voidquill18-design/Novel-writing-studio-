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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.AuthorProfileEntity
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.viewmodel.AuthorViewModel

@Composable
fun AuthorScreen(
    viewModel: AuthorViewModel,
    onNavigateIntelligence: () -> Unit,
    onNavigateProductivity: () -> Unit,
    onNavigateReference: () -> Unit,
    onNavigateResearch: () -> Unit,
    onNavigateAi: () -> Unit,
    onNavigateBackup: () -> Unit
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val samples by viewModel.writingSamples.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showProfileDialog by remember { mutableStateOf(false) }
    var showSampleDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Author Hub", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Identity, tools, intelligence, privacy & backup sovereignty",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Author Identity Card
        item {
            StudioCard(onClick = { showProfileDialog = true }, modifier = Modifier.testTag("author_profile_card")) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.penName?.ifBlank { "Set Your Pen Name" } ?: "Set Your Pen Name", style = MaterialTheme.typography.titleLarge)
                        Text(
                            profile?.preferredGenres?.ifBlank { "Tap to configure genres, craft goals & prose style" } ?: "Tap to configure genres, craft goals & prose style",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("Edit", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Theme Toggle
        item {
            StudioCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dark Obsidian Workshop Theme", style = MaterialTheme.typography.titleSmall)
                        Text("Disable for Warm Parchment light reading mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.darkTheme, onCheckedChange = { viewModel.toggleDarkTheme(it) })
                }
            }
        }

        // Organized Author Tools Navigation
        item { SectionHeader(title = "Workshop Tools") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolRow("Knowledge & Literary Intelligence", "Deterministic canon search, metrics & continuity checks", Icons.Outlined.Psychology, "nav_intel", onNavigateIntelligence)
                ToolRow("Productivity & Focus Timer", "Streaks, daily/weekly/monthly charts & milestones", Icons.Outlined.TrendingUp, "nav_productivity", onNavigateProductivity)
                ToolRow("Writing-Craft Reference Library", "18+ offline craft guides, bookmarks & personal notes", Icons.AutoMirrored.Outlined.LibraryBooks, "nav_reference", onNavigateReference)
                ToolRow("Research Workspace", "Offline collections, URLs, summaries & tags", Icons.Outlined.Science, "nav_research", onNavigateResearch)
                ToolRow("AI Assistant Studio", if (settings.cloudAiEnabled) "Optional Cloud AI active (consent per request)" else "Cloud AI OFF • 8 specialized roles ready", Icons.Outlined.AutoAwesome, "nav_ai", onNavigateAi)
                ToolRow("Backup, Restore & Security", "SAF ZIP export, SHA-256 verification & APK info", Icons.Outlined.Backup, "nav_backup", onNavigateBackup)
            }
        }

        // Personal Writing Samples & Style Observations
        item {
            Spacer(Modifier.height(6.dp))
            SectionHeader(title = "Writing Samples & Voice Notes", subtitle = "Your own prose observations — never trained automatically", actionLabel = "+ Sample", onAction = { showSampleDialog = true })
        }

        if (samples.isEmpty()) {
            item {
                StudioCard {
                    Text("Save excerpts of your own writing to record observations on cadence, imagery, and voice.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { showSampleDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Add Sample")
                    }
                }
            }
        } else {
            items(samples, key = { it.id }) { sample ->
                StudioCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(sample.title, style = MaterialTheme.typography.titleSmall)
                            Text("${sample.wordCount} words • ${sample.styleTags}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { viewModel.deleteSample(sample) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete writing sample", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(sample.excerpt.take(160), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (sample.observation.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Observation: ${sample.observation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showProfileDialog) {
        val current = profile ?: AuthorProfileEntity()
        var penName by remember { mutableStateOf(current.penName) }
        var bio by remember { mutableStateOf(current.bio) }
        var genres by remember { mutableStateOf(current.preferredGenres) }
        var goals by remember { mutableStateOf(current.writingGoals) }
        var prosePrefs by remember { mutableStateOf(current.prosePreferences) }
        var craftNotes by remember { mutableStateOf(current.craftNotes) }
        var dailyTarget by remember { mutableStateOf(current.dailyWordTarget.toString()) }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Author Identity") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = penName, onValueChange = { penName = it }, label = { Text("Pen Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Author Biography") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = genres, onValueChange = { genres = it }, label = { Text("Preferred Genres") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dailyTarget, onValueChange = { dailyTarget = it.filter(Char::isDigit) }, label = { Text("Daily Word Target") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = goals, onValueChange = { goals = it }, label = { Text("Writing Goals") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = prosePrefs, onValueChange = { prosePrefs = it }, label = { Text("Prose Preferences (Atmospheric, Suspense…)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = craftNotes, onValueChange = { craftNotes = it }, label = { Text("Personal Craft Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveProfile(current.copy(
                        penName = penName.trim(), bio = bio.trim(), preferredGenres = genres.trim(),
                        writingGoals = goals.trim(), prosePreferences = prosePrefs.trim(),
                        craftNotes = craftNotes.trim(), dailyWordTarget = dailyTarget.toIntOrNull() ?: 1000
                    ))
                    showProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSampleDialog) {
        var title by remember { mutableStateOf("") }
        var excerpt by remember { mutableStateOf("") }
        var obs by remember { mutableStateOf("") }
        var tags by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSampleDialog = false },
            title = { Text("Add Writing Sample") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = excerpt, onValueChange = { excerpt = it }, label = { Text("Your Original Excerpt") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = obs, onValueChange = { obs = it }, label = { Text("Craft Observation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Style Tags (e.g. atmospheric, terse)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (excerpt.isNotBlank()) viewModel.saveSample(title, excerpt, obs, tags)
                    showSampleDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSampleDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ToolRow(title: String, subtitle: String, icon: ImageVector, tag: String, onClick: () -> Unit) {
    StudioCard(onClick = onClick, modifier = Modifier.testTag(tag)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
