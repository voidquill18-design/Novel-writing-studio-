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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.MetricStatTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioEmptyState
import com.example.ui.viewmodel.IntelligenceViewModel

private val INTEL_TABS = listOf("Knowledge", "Literary", "Cross-Chapter")
private val KNOWLEDGE_FILTERS = listOf("All", "Characters", "World", "Power", "Outlines", "Timeline", "Relations", "Chapters")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntelligenceScreen(
    viewModel: IntelligenceViewModel,
    onBack: () -> Unit
) {
    val novels by viewModel.novels.collectAsStateWithLifecycle()
    val selectedNovelId by viewModel.selectedNovelId.collectAsStateWithLifecycle()
    val chapters by viewModel.chapters.collectAsStateWithLifecycle()
    val selectedChapterId by viewModel.selectedChapterId.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filterType.collectAsStateWithLifecycle()
    val knowledge by viewModel.knowledgeResults.collectAsStateWithLifecycle()
    val literary by viewModel.literaryReport.collectAsStateWithLifecycle()
    val cross by viewModel.crossChapterReport.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Intelligence Engine") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (novels.isEmpty()) {
                StudioEmptyState(title = "No novels found", message = "Create a novel to run deterministic knowledge lookup and literary analysis.")
                return@Column
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(novels, key = { it.id }) { n ->
                    FilterChip(selected = n.id == selectedNovelId, onClick = { viewModel.selectNovel(n.id) }, label = { Text(n.title) })
                }
            }
            TabRow(selectedTabIndex = tab) {
                INTEL_TABS.forEachIndexed { idx, label ->
                    Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        item {
                            Text(
                                "Deterministic, offline, novel-isolated lookup with exact evidence provenance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = query,
                                onValueChange = { viewModel.query.value = it },
                                placeholder = { Text("Search characters, locations, events, lore…") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(KNOWLEDGE_FILTERS) { f ->
                                    FilterChip(selected = filter == f, onClick = { viewModel.filterType.value = f }, label = { Text(f) })
                                }
                            }
                        }
                        if (knowledge.isEmpty()) {
                            item {
                                StudioEmptyState(title = "No matching canon entries", message = "Try a different keyword or add Story Vault records. Missing facts are never fabricated.")
                            }
                        } else {
                            items(knowledge) { res ->
                                StudioCard {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(res.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        StatusPill(res.canonStatus.replace("_", " "))
                                    }
                                    Text(res.entityType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    if (res.summary.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(res.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text("Sources:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                    res.evidenceSources.forEach { src ->
                                        Text("• $src", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(chapters, key = { it.id }) { ch ->
                                    val sel = if (selectedChapterId == 0L) ch.id == chapters.firstOrNull()?.id else ch.id == selectedChapterId
                                    FilterChip(selected = sel, onClick = { viewModel.selectChapter(ch.id) }, label = { Text(ch.title) })
                                }
                            }
                        }
                        val rep = literary
                        if (rep == null) {
                            item { StudioEmptyState(title = "No chapters to measure", message = "Add a chapter to view deterministic prose measurements.") }
                        } else {
                            item { SectionHeader(title = "1. Mechanical Measurements", subtitle = "Exact counts from local text") }
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricStatTile("Words", "${rep.wordCount}", Modifier.weight(1f))
                                    MetricStatTile("Dialogue", "${rep.dialogueRatioPercent}%", Modifier.weight(1f))
                                    MetricStatTile("FK Grade", "${"%.1f".format(rep.readabilityGrade)}", Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricStatTile("Avg Sent.", "${"%.1f".format(rep.avgSentenceLength)}w", Modifier.weight(1f))
                                    MetricStatTile("Unique", "${rep.uniqueWordRatioPercent}%", Modifier.weight(1f))
                                    MetricStatTile("Adverbs", "${rep.adverbCount}", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            item {
                                StudioCard {
                                    Text("Grammar & Surface Indicators", style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(4.dp))
                                    rep.grammarIndicators.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                    if (rep.repeatedWords.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text("Repeated Words", style = MaterialTheme.typography.titleSmall)
                                        rep.repeatedWords.forEach { rw ->
                                            Text("• \"${rw.term}\" (${rw.count}x) — ${rw.evidenceSnippet}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (rep.repeatedExpressions.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text("Repeated Expressions", style = MaterialTheme.typography.titleSmall)
                                        rep.repeatedExpressions.forEach { re ->
                                            Text("• \"${re.term}\" (${re.count}x)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            item { SectionHeader(title = "2. Heuristic Observations", subtitle = "Pattern indicators — never claims artistic judgment") }
                            item {
                                StudioCard {
                                    Text("Pacing Indicator: ${rep.pacingIndicator}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(rep.expositionDensityNote, style = MaterialTheme.typography.bodySmall)
                                    Text(rep.descriptionDensityNote, style = MaterialTheme.typography.bodySmall)
                                    rep.observations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                }
                            }
                            item { SectionHeader(title = "3. Editorial Suggestions", subtitle = "Author decides — app never auto-rewrites") }
                            item {
                                StudioCard {
                                    rep.suggestions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricStatTile("Total Words", "${cross.totalWords}", Modifier.weight(1f))
                                MetricStatTile("Chapters", "${cross.chapterCount}", Modifier.weight(1f))
                                MetricStatTile("Avg / Ch", "${cross.avgChapterWords}", Modifier.weight(1f))
                            }
                        }
                        item {
                            StudioCard {
                                Text("Shortest: ${cross.shortestChapter}", style = MaterialTheme.typography.bodySmall)
                                Text("Longest: ${cross.longestChapter}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (cross.findings.isEmpty()) {
                            item {
                                StudioEmptyState(title = "No cross-chapter flags", message = "Add chapters, characters, outlines, and timeline events to surface continuity anchors.")
                            }
                        } else {
                            items(cross.findings) { f ->
                                StudioCard {
                                    StatusPill(f.category)
                                    Spacer(Modifier.height(4.dp))
                                    Text(f.title, style = MaterialTheme.typography.titleSmall)
                                    Text(f.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    f.evidenceAnchors.forEach { a ->
                                        Text("• $a", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
