package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.repository.RestoreConflictStrategy
import com.example.domain.TextMetrics
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.viewmodel.BackupViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    viewModel: BackupViewModel,
    onBack: () -> Unit
) {
    val novels by viewModel.novels.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val status by viewModel.statusMessage.collectAsStateWithLifecycle()
    val error by viewModel.errorMessage.collectAsStateWithLifecycle()
    val preview by viewModel.restorePreview.collectAsStateWithLifecycle()

    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectiveMode by remember { mutableStateOf(false) }
    var pendingFileName by remember { mutableStateOf("grandmaster_backup_${TextMetrics.todayKey()}.zip") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            val ids = if (selectiveMode && selectedIds.isNotEmpty()) selectedIds else null
            viewModel.exportBackup(uri, pendingFileName, ids)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupFromUri(uri, uri.lastPathSegment ?: "imported_backup.zip")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup, Restore & Security") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Export Card
            item {
                StudioCard {
                    Text("Export Verified ZIP Backup", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Saved via Android Storage Access Framework directly to your phone or SD card. Bundles JSON data, covers, and SHA-256 checksum manifest.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    if (novels.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = selectiveMode, onCheckedChange = { selectiveMode = it })
                            Text("Selective backup (choose specific novels)", style = MaterialTheme.typography.bodySmall)
                        }
                        if (selectiveMode) {
                            novels.forEach { n ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = n.id in selectedIds,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) selectedIds + n.id else selectedIds - n.id
                                        }
                                    )
                                    Text(n.title, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                pendingFileName = "grandmaster_${if (selectiveMode) "selected" else "full"}_${TextMetrics.todayKey()}.zip"
                                exportLauncher.launch(pendingFileName)
                            },
                            enabled = !busy && (!selectiveMode || selectedIds.isNotEmpty()),
                            modifier = Modifier.testTag("export_zip_backup_btn")
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Export ZIP")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                            enabled = !busy,
                            modifier = Modifier.testTag("restore_zip_backup_btn")
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Restore")
                        }
                    }
                    if (busy) {
                        Spacer(Modifier.height(8.dp))
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                }
            }

            if (status != null) {
                item {
                    StudioCard(borderColor = MaterialTheme.colorScheme.tertiary) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Text(status!!, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (error != null) {
                item {
                    StudioCard(borderColor = MaterialTheme.colorScheme.error) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // History
            item { SectionHeader(title = "Backup & Restore History") }
            if (history.isEmpty()) {
                item {
                    StudioCard {
                        Text("No exports or restores recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                val fmt = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())
                items(history, key = { it.id }) { h ->
                    StudioCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(h.fileName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            StatusPill("${h.direction} • ${h.status}")
                        }
                        Text("${h.scope} • ${h.includedNovels} • ${h.itemCount} items • ${h.sizeBytes / 1024} KB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("SHA-256: ${h.sha256Checksum.take(20)}… • ${fmt.format(Date(h.createdAt))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Privacy & App Version / Update Safety Info
            item {
                SectionHeader(title = "Privacy & Version Info")
                Spacer(Modifier.height(6.dp))
                StudioCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("GRANDMASTER STUDIO v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "• All novels, chapters, Story Vault entries, and author profiles are stored locally in SQLite (Room).\n" +
                            "• Zero analytics, zero ads, zero mandatory accounts.\n" +
                            "• OS auto-backup is disabled so you own every backup file.\n" +
                            "• Safe Updates: Export a verified ZIP backup before installing any future signed APK update matching package com.aistudio.grandmaster.vqstdo. Android's package installer verifies signing continuity automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Restore Preview & Conflict Handling Dialog
    preview?.let { p ->
        var strategy by remember { mutableStateOf(RestoreConflictStrategy.KEEP_BOTH) }
        AlertDialog(
            onDismissRequest = { viewModel.dismissPreview() },
            title = { Text("Restore Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(if (p.sha256Valid) "SHA-256 VERIFIED" else "CHECKSUM MISMATCH")
                    Text("Schema v${p.schemaVersion} • Scope: ${p.scope}", style = MaterialTheme.typography.bodySmall)
                    Text("Novels (${p.novelTitles.size}): ${p.novelTitles.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    Text("${p.chapterCount} chapters • ${p.characterCount} chars • ${p.worldEntryCount} world • ${p.outlineCount} outlines", style = MaterialTheme.typography.bodySmall)
                    if (p.warningMessage != null) {
                        Text(p.warningMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    if (p.conflictingTitles.isNotEmpty()) {
                        Text("Matching title(s) detected: ${p.conflictingTitles.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Conflict Handling:", style = MaterialTheme.typography.labelLarge)
                    RestoreConflictStrategy.entries.forEach { st ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = strategy == st, onClick = { strategy = st })
                            Column {
                                Text(st.label, style = MaterialTheme.typography.bodySmall)
                                Text(st.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmRestore(strategy) },
                    enabled = p.sha256Valid,
                    modifier = Modifier.testTag("confirm_restore_btn")
                ) { Text("Restore Archive") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPreview() }) { Text("Cancel") }
            }
        )
    }
}
