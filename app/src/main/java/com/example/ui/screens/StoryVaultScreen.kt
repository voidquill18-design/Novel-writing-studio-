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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.CanonStatus
import com.example.data.db.CharacterEntity
import com.example.data.db.OutlineItemEntity
import com.example.data.db.PowerSystemEntity
import com.example.data.db.StoryRelationshipEntity
import com.example.data.db.TimelineEventEntity
import com.example.data.db.WorldEntryEntity
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.viewmodel.StoryVaultViewModel

private val VAULT_TABS = listOf("Characters", "World", "Power Systems", "Outlines", "Timeline", "Relations")

@Composable
fun StoryVaultScreen(
    viewModel: StoryVaultViewModel,
    onNavigateLibrary: () -> Unit
) {
    val novels by viewModel.novels.collectAsStateWithLifecycle()
    val selectedNovelId by viewModel.selectedNovelId.collectAsStateWithLifecycle()
    val characters by viewModel.characters.collectAsStateWithLifecycle()
    val worldEntries by viewModel.worldEntries.collectAsStateWithLifecycle()
    val powerSystems by viewModel.powerSystems.collectAsStateWithLifecycle()
    val outlines by viewModel.outlines.collectAsStateWithLifecycle()
    val timeline by viewModel.timelineEvents.collectAsStateWithLifecycle()
    val relations by viewModel.relationships.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editChar by remember { mutableStateOf<CharacterEntity?>(null) }
    var editWorld by remember { mutableStateOf<WorldEntryEntity?>(null) }
    var editPower by remember { mutableStateOf<PowerSystemEntity?>(null) }
    var editOutline by remember { mutableStateOf<OutlineItemEntity?>(null) }
    var editEvent by remember { mutableStateOf<TimelineEventEntity?>(null) }
    var editRel by remember { mutableStateOf<StoryRelationshipEntity?>(null) }
    var deleteAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    if (novels.isEmpty()) {
        StudioEmptyState(
            title = "Create a novel first",
            message = "All Story Vault entries are strictly isolated by novel so your worlds and canons never collide.",
            actionLabel = "Go to Library",
            onAction = onNavigateLibrary
        )
        return
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("vault_add_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add ${VAULT_TABS[activeTab]} entry")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Story Vault", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(novels, key = { it.id }) { novel ->
                        FilterChip(
                            selected = novel.id == selectedNovelId,
                            onClick = { viewModel.selectNovel(novel.id) },
                            label = { Text(novel.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                VAULT_TABS.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    0 -> if (characters.isEmpty()) item {
                        StudioEmptyState(title = "No characters yet", message = "Record biographies, motivations, abilities, flaws, and canon status.", actionLabel = "Add Character", onAction = { showAddDialog = true })
                    } else items(characters, key = { it.id }) { ch ->
                        StudioCard(onClick = { editChar = ch }) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(ch.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${ch.role}${if (ch.aliases.isNotBlank()) " • ${ch.aliases}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                StatusPill(ch.canonStatus.replace("_", " "))
                            }
                            if (ch.description.isNotBlank() || ch.motivation.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(ch.description.ifBlank { ch.motivation }, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { editChar = ch }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit character", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { deleteAction = "Delete ${ch.name}?" to { viewModel.deleteCharacter(ch.id) } }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete character", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }

                    1 -> if (worldEntries.isEmpty()) item {
                        StudioEmptyState(title = "No worldbuilding entries", message = "Log realms, locations, civilizations, factions, cultures, geography, history, and laws.", actionLabel = "Add Entry", onAction = { showAddDialog = true })
                    } else items(worldEntries, key = { it.id }) { w ->
                        StudioCard(onClick = { editWorld = w }) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(w.name, style = MaterialTheme.typography.titleMedium)
                                    Text(w.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                StatusPill(w.canonStatus.replace("_", " "))
                            }
                            if (w.summary.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(w.summary, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { editWorld = w }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit world entry", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { deleteAction = "Delete ${w.name}?" to { viewModel.deleteWorldEntry(w.id) } }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete world entry", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }

                    2 -> if (powerSystems.isEmpty()) item {
                        StudioEmptyState(title = "No custom power systems", message = "Define tiers, realms, cultivation paths, abilities, restrictions, and advancement costs per novel.", actionLabel = "Add System", onAction = { showAddDialog = true })
                    } else items(powerSystems, key = { it.id }) { ps ->
                        StudioCard(onClick = { editPower = ps }) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(ps.name, style = MaterialTheme.typography.titleMedium)
                                    Text(ps.systemType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                StatusPill(ps.canonStatus.replace("_", " "))
                            }
                            if (ps.tiersAndRealms.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Tiers: ${ps.tiersAndRealms}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (ps.restrictions.isNotBlank()) {
                                Text("Limits: ${ps.restrictions}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.secondary)
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { editPower = ps }) { Icon(Icons.Outlined.Edit, contentDescription = "Edit power system", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { deleteAction = "Delete ${ps.name}?" to { viewModel.deletePowerSystem(ps.id) } }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete power system", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }

                    3 -> if (outlines.isEmpty()) item {
                        StudioEmptyState(title = "No outline or plot threads", message = "Track main plots, subplots, arcs, foreshadowing, mysteries, revelations, and payoffs.", actionLabel = "Add Thread", onAction = { showAddDialog = true })
                    } else items(outlines, key = { it.id }) { out ->
                        StudioCard(onClick = { editOutline = out }) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.toggleOutlineResolved(out.id, !out.isResolved) }) {
                                    Icon(
                                        if (out.isResolved) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = if (out.isResolved) "Mark unresolved" else "Mark resolved",
                                        tint = if (out.isResolved) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(out.title, style = MaterialTheme.typography.titleMedium)
                                    Text(out.category + if (out.linkedChapterHint.isNotBlank()) " • ${out.linkedChapterHint}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { deleteAction = "Delete ${out.title}?" to { viewModel.deleteOutline(out.id) } }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete outline", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (out.description.isNotBlank()) {
                                Text(out.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp))
                            }
                        }
                    }

                    4 -> if (timeline.isEmpty()) item {
                        StudioEmptyState(title = "No timeline events", message = "Sequence chronological story events with date labels, participants, and locations for continuity checks.", actionLabel = "Add Event", onAction = { showAddDialog = true })
                    } else items(timeline, key = { it.id }) { ev ->
                        StudioCard(onClick = { editEvent = ev }) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("#${ev.sequenceIndex + 1} ${ev.title}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                if (ev.storyDateLabel.isNotBlank()) StatusPill(ev.storyDateLabel)
                            }
                            if (ev.participants.isNotBlank() || ev.location.isNotBlank()) {
                                Text("${ev.location} • ${ev.participants}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (ev.description.isNotBlank()) {
                                Text(ev.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { deleteAction = "Delete ${ev.title}?" to { viewModel.deleteTimelineEvent(ev.id) } }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    5 -> if (relations.isEmpty()) item {
                        StudioEmptyState(title = "No relationships mapped", message = "Link characters, locations, organizations, events, objects, chapters, and plotlines.", actionLabel = "Add Connection", onAction = { showAddDialog = true })
                    } else items(relations, key = { it.id }) { rel ->
                        StudioCard(onClick = { editRel = rel }) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("${rel.sourceName}  —[${rel.relationLabel}]→  ${rel.targetName}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { deleteAction = "Delete connection?" to { viewModel.deleteRelationship(rel.id) } }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete relationship", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text("${rel.sourceType} → ${rel.targetType}${if (rel.description.isNotBlank()) " • ${rel.description}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    // Dialog Routing
    if (showAddDialog || editChar != null) {
        if (activeTab == 0 || editChar != null) {
            CharacterDialog(editChar, selectedNovelId, onDismiss = { showAddDialog = false; editChar = null }) {
                viewModel.saveCharacter(it); showAddDialog = false; editChar = null
            }
        }
    }
    if ((showAddDialog && activeTab == 1) || editWorld != null) {
        WorldDialog(editWorld, selectedNovelId, onDismiss = { showAddDialog = false; editWorld = null }) {
            viewModel.saveWorldEntry(it); showAddDialog = false; editWorld = null
        }
    }
    if ((showAddDialog && activeTab == 2) || editPower != null) {
        PowerDialog(editPower, selectedNovelId, onDismiss = { showAddDialog = false; editPower = null }) {
            viewModel.savePowerSystem(it); showAddDialog = false; editPower = null
        }
    }
    if ((showAddDialog && activeTab == 3) || editOutline != null) {
        OutlineDialog(editOutline, selectedNovelId, outlines.size, onDismiss = { showAddDialog = false; editOutline = null }) {
            viewModel.saveOutline(it); showAddDialog = false; editOutline = null
        }
    }
    if ((showAddDialog && activeTab == 4) || editEvent != null) {
        TimelineDialog(editEvent, selectedNovelId, timeline.size, onDismiss = { showAddDialog = false; editEvent = null }) {
            viewModel.saveTimelineEvent(it); showAddDialog = false; editEvent = null
        }
    }
    if ((showAddDialog && activeTab == 5) || editRel != null) {
        RelationshipDialog(editRel, selectedNovelId, onDismiss = { showAddDialog = false; editRel = null }) {
            viewModel.saveRelationship(it); showAddDialog = false; editRel = null
        }
    }

    deleteAction?.let { (label, action) ->
        ConfirmDestructiveDialog(
            title = label,
            message = "This Story Vault record will be removed from this novel.",
            onConfirm = { action(); deleteAction = null },
            onDismiss = { deleteAction = null }
        )
    }
}

@Composable
private fun CanonChips(selected: String, onSelect: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(CanonStatus.all) { st ->
            FilterChip(selected = selected == st, onClick = { onSelect(st) }, label = { Text(st.replace("_", " ")) })
        }
    }
}

@Composable
private fun CharacterDialog(existing: CharacterEntity?, novelId: Long, onDismiss: () -> Unit, onSave: (CharacterEntity) -> Unit) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var aliases by remember { mutableStateOf(existing?.aliases.orEmpty()) }
    var role by remember { mutableStateOf(existing?.role ?: "Protagonist") }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var appearance by remember { mutableStateOf(existing?.appearance.orEmpty()) }
    var motivation by remember { mutableStateOf(existing?.motivation.orEmpty()) }
    var abilities by remember { mutableStateOf(existing?.abilities.orEmpty()) }
    var strengths by remember { mutableStateOf(existing?.strengths.orEmpty()) }
    var weaknesses by remember { mutableStateOf(existing?.weaknesses.orEmpty()) }
    var arc by remember { mutableStateOf(existing?.developmentArc.orEmpty()) }
    var firstApp by remember { mutableStateOf(existing?.firstAppearance.orEmpty()) }
    var canon by remember { mutableStateOf(existing?.canonStatus ?: CanonStatus.CONFIRMED_CANON) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Character" else "Edit Character") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("character_name_input"))
                OutlinedTextField(value = aliases, onValueChange = { aliases = it }, label = { Text("Aliases (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Personality") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = appearance, onValueChange = { appearance = it }, label = { Text("Appearance") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = motivation, onValueChange = { motivation = it }, label = { Text("Motivation / Background") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = abilities, onValueChange = { abilities = it }, label = { Text("Abilities") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = strengths, onValueChange = { strengths = it }, label = { Text("Strengths") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = weaknesses, onValueChange = { weaknesses = it }, label = { Text("Weaknesses") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = arc, onValueChange = { arc = it }, label = { Text("Character Development Arc") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = firstApp, onValueChange = { firstApp = it }, label = { Text("First Appearance") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                CanonChips(canon) { canon = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave((existing ?: CharacterEntity(novelId = novelId, name = name)).copy(
                        name = name.trim().ifBlank { "Unnamed Character" },
                        aliases = aliases, role = role, description = desc, appearance = appearance,
                        motivation = motivation, abilities = abilities, strengths = strengths,
                        weaknesses = weaknesses, developmentArc = arc, firstAppearance = firstApp,
                        canonStatus = canon
                    ))
                },
                modifier = Modifier.testTag("save_character_btn")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun WorldDialog(existing: WorldEntryEntity?, novelId: Long, onDismiss: () -> Unit, onSave: (WorldEntryEntity) -> Unit) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "Location") }
    var summary by remember { mutableStateOf(existing?.summary.orEmpty()) }
    var details by remember { mutableStateOf(existing?.details.orEmpty()) }
    var history by remember { mutableStateOf(existing?.history.orEmpty()) }
    var laws by remember { mutableStateOf(existing?.lawsAndCustoms.orEmpty()) }
    var canon by remember { mutableStateOf(existing?.canonStatus ?: CanonStatus.CONFIRMED_CANON) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New World Entry" else "Edit World Entry") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (Location, Faction, Realm…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Geography & Details") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = history, onValueChange = { history = it }, label = { Text("History") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = laws, onValueChange = { laws = it }, label = { Text("Laws & Customs") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                CanonChips(canon) { canon = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave((existing ?: WorldEntryEntity(novelId = novelId, name = name)).copy(
                    name = name.trim().ifBlank { "Unnamed Entry" }, category = category.trim().ifBlank { "Location" },
                    summary = summary, details = details, history = history, lawsAndCustoms = laws, canonStatus = canon
                ))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PowerDialog(existing: PowerSystemEntity?, novelId: Long, onDismiss: () -> Unit, onSave: (PowerSystemEntity) -> Unit) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember { mutableStateOf(existing?.systemType ?: "Custom") }
    var overview by remember { mutableStateOf(existing?.overview.orEmpty()) }
    var tiers by remember { mutableStateOf(existing?.tiersAndRealms.orEmpty()) }
    var abilities by remember { mutableStateOf(existing?.abilitiesAndTechniques.orEmpty()) }
    var restrictions by remember { mutableStateOf(existing?.restrictions.orEmpty()) }
    var requirements by remember { mutableStateOf(existing?.advancementRequirements.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Power System" else "Edit Power System") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("System Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("Type (Cultivation, Magic, Tech, Custom)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = overview, onValueChange = { overview = it }, label = { Text("Overview") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tiers, onValueChange = { tiers = it }, label = { Text("Tiers / Realms / Stages") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = abilities, onValueChange = { abilities = it }, label = { Text("Abilities & Techniques") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = restrictions, onValueChange = { restrictions = it }, label = { Text("Restrictions & Costs") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = requirements, onValueChange = { requirements = it }, label = { Text("Advancement Requirements") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave((existing ?: PowerSystemEntity(novelId = novelId, name = name)).copy(
                    name = name.trim().ifBlank { "Custom System" }, systemType = type, overview = overview,
                    tiersAndRealms = tiers, abilitiesAndTechniques = abilities, restrictions = restrictions,
                    advancementRequirements = requirements
                ))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun OutlineDialog(existing: OutlineItemEntity?, novelId: Long, nextOrder: Int, onDismiss: () -> Unit, onSave: (OutlineItemEntity) -> Unit) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "Main Plot") }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var hint by remember { mutableStateOf(existing?.linkedChapterHint.orEmpty()) }
    var payoff by remember { mutableStateOf(existing?.payoffTarget.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Outline / Thread" else "Edit Outline") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Type (Main Plot, Subplot, Foreshadowing, Mystery…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hint, onValueChange = { hint = it }, label = { Text("Chapter Reference Hint") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = payoff, onValueChange = { payoff = it }, label = { Text("Payoff Target") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave((existing ?: OutlineItemEntity(novelId = novelId, title = title, sortOrder = nextOrder)).copy(
                    title = title.trim().ifBlank { "Plot Beat" }, category = category, description = desc,
                    linkedChapterHint = hint, payoffTarget = payoff
                ))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun TimelineDialog(existing: TimelineEventEntity?, novelId: Long, nextSeq: Int, onDismiss: () -> Unit, onSave: (TimelineEventEntity) -> Unit) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var dateLabel by remember { mutableStateOf(existing?.storyDateLabel.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var participants by remember { mutableStateOf(existing?.participants.orEmpty()) }
    var location by remember { mutableStateOf(existing?.location.orEmpty()) }
    var chapterRef by remember { mutableStateOf(existing?.chapterReference.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Timeline Event" else "Edit Timeline Event") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("In-Story Date Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = participants, onValueChange = { participants = it }, label = { Text("Participants (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = chapterRef, onValueChange = { chapterRef = it }, label = { Text("Chapter Reference") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave((existing ?: TimelineEventEntity(novelId = novelId, title = title, sequenceIndex = nextSeq)).copy(
                    title = title.trim().ifBlank { "Event" }, storyDateLabel = dateLabel,
                    description = desc, participants = participants, location = location, chapterReference = chapterRef
                ))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun RelationshipDialog(existing: StoryRelationshipEntity?, novelId: Long, onDismiss: () -> Unit, onSave: (StoryRelationshipEntity) -> Unit) {
    var srcType by remember { mutableStateOf(existing?.sourceType ?: "Character") }
    var srcName by remember { mutableStateOf(existing?.sourceName.orEmpty()) }
    var label by remember { mutableStateOf(existing?.relationLabel.orEmpty()) }
    var tgtType by remember { mutableStateOf(existing?.targetType ?: "Character") }
    var tgtName by remember { mutableStateOf(existing?.targetName.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Connection" else "Edit Connection") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = srcName, onValueChange = { srcName = it }, label = { Text("Source Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = srcType, onValueChange = { srcType = it }, label = { Text("Source Type (Character, Location…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Relationship Label * (rival of, born in…)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tgtName, onValueChange = { tgtName = it }, label = { Text("Target Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tgtType, onValueChange = { tgtType = it }, label = { Text("Target Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave((existing ?: StoryRelationshipEntity(novelId = novelId, sourceType = srcType, sourceName = srcName, relationLabel = label, targetType = tgtType, targetName = tgtName)).copy(
                    sourceType = srcType, sourceName = srcName.trim().ifBlank { "Entity A" },
                    relationLabel = label.trim().ifBlank { "connected to" },
                    targetType = tgtType, targetName = tgtName.trim().ifBlank { "Entity B" }, description = desc
                ))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
