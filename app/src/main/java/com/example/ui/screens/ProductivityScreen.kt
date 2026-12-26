package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.MetricStatTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.viewmodel.AuthorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductivityScreen(
    viewModel: AuthorViewModel,
    onBack: () -> Unit
) {
    val summary by viewModel.productivity.collectAsStateWithLifecycle()
    val running by viewModel.timerRunning.collectAsStateWithLifecycle()
    val seconds by viewModel.timerSeconds.collectAsStateWithLifecycle()
    var logWords by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Productivity & Stats") },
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
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricStatTile("Today", "${summary.todayWords}", Modifier.weight(1f))
                    MetricStatTile("This Week", "${summary.weekWords}", Modifier.weight(1f))
                    MetricStatTile("30 Days", "${summary.monthWords}", Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricStatTile("Streak", "${summary.currentStreakDays}d", Modifier.weight(1f))
                    MetricStatTile("Avg/Active Day", "${summary.averageDailyWords}", Modifier.weight(1f))
                    MetricStatTile("Sessions", "${summary.totalSessions}", Modifier.weight(1f))
                }
            }

            // 7-Day Bar Chart rendered on Compose Canvas
            item {
                SectionHeader(title = "Last 7 Days", subtitle = "Calculated from real saved writing sessions")
                Spacer(Modifier.height(6.dp))
                val barColor = MaterialTheme.colorScheme.primary
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                val points = summary.last7Days
                val maxVal = maxOf(100, points.maxOfOrNull { it.words } ?: 100)
                StudioCard {
                    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                        if (points.isNotEmpty()) {
                            val slotW = size.width / points.size
                            val barW = slotW * 0.56f
                            points.forEachIndexed { idx, pt ->
                                val x = idx * slotW + (slotW - barW) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barW, size.height),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                                val h = (pt.words.toFloat() / maxVal) * size.height
                                if (h > 0f) {
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(x, size.height - h),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(6.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        points.forEach { pt ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(pt.dayLabel, style = MaterialTheme.typography.labelSmall)
                                Text("${pt.words}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Live Focus Session Timer
            item {
                SectionHeader(title = "Focus Session Timer")
                Spacer(Modifier.height(6.dp))
                val mins = seconds / 60
                val secs = seconds % 60
                StudioCard {
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = logWords,
                        onValueChange = { logWords = it.filter(Char::isDigit) },
                        label = { Text("Words written this sprint (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.startStopTimer() }) {
                            Text(if (running) "Pause" else "Start Sprint")
                        }
                        OutlinedButton(onClick = {
                            viewModel.resetAndLogTimer(logWords.toIntOrNull() ?: 0)
                            logWords = ""
                        }) {
                            Text("Save & Reset")
                        }
                    }
                }
            }

            // Personal Milestones
            item {
                SectionHeader(title = "Personal Milestones", subtitle = "${summary.totalWordsLogged} logged words • ${summary.totalDurationMinutes} min total")
                Spacer(Modifier.height(6.dp))
                StudioCard {
                    if (summary.milestonesUnlocked.isEmpty()) {
                        Text("Write 100 words in the Writing Workshop to unlock your first milestone.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            summary.milestonesUnlocked.forEach { m ->
                                StatusPill("★ $m")
                            }
                        }
                    }
                }
            }
        }
    }
}
