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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiRole
import com.example.ai.AiRunState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.viewmodel.AiViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStudioScreen(
    viewModel: AiViewModel,
    onBack: () -> Unit
) {
    val cloudEnabled by viewModel.cloudAiEnabled.collectAsStateWithLifecycle()
    val role by viewModel.selectedRole.collectAsStateWithLifecycle()
    val prompt by viewModel.promptText.collectAsStateWithLifecycle()
    val excerpt by viewModel.excerptText.collectAsStateWithLifecycle()
    val runState by viewModel.runState.collectAsStateWithLifecycle()
    val consentPreview by viewModel.pendingConsentPreview.collectAsStateWithLifecycle()
    val novels by viewModel.novels.collectAsStateWithLifecycle()
    val selectedNovelId by viewModel.selectedNovelId.collectAsStateWithLifecycle()
    val chapters by viewModel.chaptersForNovel.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Assistant Studio") },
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
            // Privacy & Consent Gate
            item {
                StudioCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = if (cloudEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary)
                            Column {
                                Text("Optional Cloud AI", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (cloudEnabled) "Enabled • Per-request consent required" else "OFF • Zero transmissions, 100% offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = cloudEnabled,
                            onCheckedChange = { viewModel.setCloudAiEnabled(it) },
                            modifier = Modifier.testTag("cloud_ai_master_switch")
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Provider: ${viewModel.modelLabel} via Firebase AI Logic (no API key stored on device). Manuscripts are never uploaded automatically.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 8 Specialized Author Assistant Roles
            item {
                SectionHeader(title = "Specialist Roles", subtitle = "Shared architecture — pick your editorial focus")
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AiRole.entries) { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { viewModel.selectedRole.value = r },
                            label = { Text(r.title) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(role.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            // Optional Excerpt Picker (explicit selection only)
            item {
                if (novels.isNotEmpty()) {
                    Text("Attach a specific chapter excerpt (optional):", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(novels, key = { it.id }) { n ->
                            FilterChip(selected = n.id == selectedNovelId, onClick = { viewModel.selectNovel(n.id) }, label = { Text(n.title) })
                        }
                    }
                    if (chapters.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(chapters, key = { it.id }) { ch ->
                                AssistChip(onClick = { viewModel.attachChapterExcerpt(ch) }, label = { Text("Attach: ${ch.title}") })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = excerpt,
                    onValueChange = { viewModel.excerptText.value = it },
                    label = { Text("Selected Excerpt (only this text is sent)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { viewModel.promptText.value = it },
                    label = { Text("Ask the ${role.title}…") },
                    placeholder = { Text("e.g. Check pacing and subtext in this scene without rewriting it.") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { viewModel.prepareConsentRequest() },
                        enabled = cloudEnabled && runState !is AiRunState.Thinking && runState !is AiRunState.Streaming,
                        modifier = Modifier.testTag("ai_review_send_btn")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Review & Send")
                    }
                    if (runState is AiRunState.Thinking || runState is AiRunState.Streaming) {
                        OutlinedButton(onClick = { viewModel.stopGeneration() }) {
                            Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Stop")
                        }
                    }
                }
                if (!cloudEnabled) {
                    Spacer(Modifier.height(4.dp))
                    Text("Enable Optional Cloud AI above to review and transmit a prompt.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Response Panel
            item {
                when (val s = runState) {
                    AiRunState.Idle -> {}
                    AiRunState.Thinking -> {
                        StudioCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Deep reasoning active (Thinking: HIGH)…", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    is AiRunState.Streaming -> {
                        StudioCard {
                            StatusPill("${s.role.title} • Streaming")
                            Spacer(Modifier.height(8.dp))
                            Text(s.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is AiRunState.Success -> {
                        StudioCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(s.role.title)
                                Text(s.modelLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(s.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is AiRunState.Error -> {
                        StudioCard(borderColor = MaterialTheme.colorScheme.error) {
                            Text("Request Failed", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(s.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }

    consentPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelConsentDialog() },
            title = { Text("Confirm Transmission") },
            text = { Text(preview, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmConsentAndRun() },
                    modifier = Modifier.testTag("ai_confirm_consent_btn")
                ) { Text("Consent & Send") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelConsentDialog() }) { Text("Cancel") }
            }
        )
    }
}
