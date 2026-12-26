package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.MetricStatTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.viewmodel.HomeViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateLibrary: () -> Unit,
    onNavigateWriting: () -> Unit,
    onNavigateVault: () -> Unit,
    onNavigateIntelligence: () -> Unit,
    onNavigateProductivity: () -> Unit,
    onNavigateBackup: () -> Unit,
    onNavigateAi: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val inspection = LocalInspectionMode.current
    val bannerPreview = if (inspection) painterResource(R.drawable.img_workshop_banner) else null
    val coverPreview = if (inspection) painterResource(R.drawable.img_cover_default) else null
    val progressRatio = if (state.dailyGoal <= 0) 0f else (state.todayWords.toFloat() / state.dailyGoal).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Workshop Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_workshop_banner,
                    contentDescription = "Grandmaster Studio author workshop banner",
                    placeholder = bannerPreview,
                    error = bannerPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.58f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (state.cloudAiEnabled) "AI: Consent Mode" else "OFFLINE • PRIVATE",
                        containerColor = Color.Black.copy(alpha = 0.55f),
                        contentColor = if (state.cloudAiEnabled) MaterialTheme.colorScheme.primary else Color(0xFFDFD5C5)
                    )
                    IconButton(
                        onClick = { viewModel.toggleTheme() },
                        modifier = Modifier.testTag("toggle_theme_button")
                    ) {
                        Icon(
                            imageVector = if (state.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = "Toggle light or dark theme",
                            tint = Color(0xFFF3E9D8)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "BY VOIDQUILL",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "GRANDMASTER STUDIO",
                        style = MaterialTheme.typography.displayMedium,
                        color = Color(0xFFF4EDE0)
                    )
                    Text(
                        text = if (state.penName.isNotBlank()) "The Author's Workshop — ${state.penName}" else "The Author's Workshop",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD7CBB8)
                    )
                }
            }
        }

        // Daily Writing Progress + Stats
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        val trackColor = MaterialTheme.colorScheme.outlineVariant
                        val accentColor = MaterialTheme.colorScheme.primary
                        Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(trackColor, -90f, 360f, false, style = stroke)
                                drawArc(accentColor, -90f, progressRatio * 360f, false, style = stroke)
                            }
                            Text(
                                text = "${(progressRatio * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's Writing Target",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${state.todayWords} / ${state.dailyGoal} words logged",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progressRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatTile(label = "Total Words", value = formatCompact(state.totalWords), modifier = Modifier.weight(1f))
                    MetricStatTile(label = "Active Novels", value = "${state.totalNovels}", modifier = Modifier.weight(1f))
                    MetricStatTile(label = "Open Threads", value = "${state.pendingOutlines.size}", modifier = Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // Quick Actions Rail
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { QuickChip("New Novel", Icons.Outlined.Add, "quick_new_novel", onNavigateLibrary) }
                item { QuickChip("Write", Icons.Outlined.EditNote, "quick_write", onNavigateWriting) }
                item { QuickChip("Vault", Icons.AutoMirrored.Outlined.MenuBook, "quick_vault", onNavigateVault) }
                item { QuickChip("Intelligence", Icons.Outlined.Psychology, "quick_intel", onNavigateIntelligence) }
                item { QuickChip("Stats", Icons.Outlined.TrendingUp, "quick_stats", onNavigateProductivity) }
                item { QuickChip("Backup", Icons.Outlined.Backup, "quick_backup", onNavigateBackup) }
                item { QuickChip("AI Studio", Icons.Outlined.AutoAwesome, "quick_ai", onNavigateAi) }
            }
        }

        // Active Novel Card
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Active Novel", actionLabel = "Library", onAction = onNavigateLibrary)
                val active = state.activeNovel
                if (active == null) {
                    StudioCard(onClick = onNavigateLibrary) {
                        Text("Begin your first manuscript", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Create a novel in the Library to unlock chapters, Story Vault canon tracking, deterministic literary analysis, and verified ZIP backups.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onNavigateLibrary, modifier = Modifier.testTag("home_create_novel_btn")) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create Novel")
                        }
                    }
                } else {
                    val novel = active.novel
                    val coverModel: Any = if (novel.coverUri.isNotBlank() && File(novel.coverUri).exists()) {
                        File(novel.coverUri)
                    } else R.drawable.img_cover_default
                    val novelProgress = (active.totalWords.toFloat() / novel.targetWordCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                    StudioCard(
                        onClick = {
                            viewModel.openWorkspace(novel.id)
                            onNavigateWriting()
                        },
                        modifier = Modifier.testTag("home_active_novel_card")
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = coverModel,
                                contentDescription = "${novel.title} cover",
                                placeholder = coverPreview,
                                error = coverPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(74.dp)
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusPill(novel.genre)
                                Text(
                                    text = novel.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${active.chapterCount} chapters • ${active.totalWords} / ${novel.targetWordCount} words",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { novelProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recently Edited Chapters
        if (state.recentChapters.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Recently Edited", actionLabel = "Open Editor", onAction = onNavigateWriting)
                    state.recentChapters.forEach { chapter ->
                        StudioCard(
                            onClick = {
                                viewModel.openWorkspace(chapter.novelId, chapter.id)
                                onNavigateWriting()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(chapter.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${chapter.wordCount} words • ${chapter.status} • ${formatTime(chapter.updatedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(chapter.status)
                            }
                        }
                    }
                }
            }
        }

        // Pending Outlines & Tasks
        if (state.pendingOutlines.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Pending Outlines & Threads", actionLabel = "Vault", onAction = onNavigateVault)
                    state.pendingOutlines.forEach { item ->
                        StudioCard(onClick = onNavigateVault) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (item.description.isNotBlank()) {
                                        Text(
                                            item.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                StatusPill(item.category)
                            }
                        }
                    }
                }
            }
        }

        // Backup & Privacy Status Footer Card
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Safety & AI Status", actionLabel = "Backups", onAction = onNavigateBackup)
                StudioCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Local-First Storage Active", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            val lastBackup = state.recentBackups.firstOrNull()
                            Text(
                                text = if (lastBackup != null) {
                                    "Last backup: ${lastBackup.fileName} (${formatTime(lastBackup.createdAt)})"
                                } else {
                                    "No SAF ZIP backup recorded yet — protect your manuscripts early."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = onNavigateAi,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (state.cloudAiEnabled) "Cloud AI: Ready (consent per request)" else "Cloud AI: OFF (not transmitting)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text("Manage", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickChip(label: String, icon: ImageVector, tag: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            leadingIconContentColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.testTag(tag)
    )
}

private fun formatCompact(n: Int): String = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000f)
    n >= 1_000 -> "%.1fk".format(n / 1_000f)
    else -> "$n"
}

private fun formatTime(millis: Long): String {
    val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}
