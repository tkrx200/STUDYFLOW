package com.tkrx200.studyflow.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tkrx200.studyflow.AppViewModel

@Composable
fun ProgressScreen(vm: AppViewModel) {
    val now by rememberNow()
    val today = now.toLocalDate()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val topics by vm.topics.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val g = LocalGlass.current
    val stats = remember(today, subjects, assignments, topics, logs) { computeStats(today, subjects, assignments, topics, logs) }
    val nothingYet = assignments.isEmpty() && logs.isEmpty() && topics.isEmpty()

    ScreenColumn {
        item { ScreenHeader("Progress", "Based on your own data") }
        if (nothingYet) {
            item {
                EmptyState(
                    Icons.Rounded.BarChart, "No statistics yet",
                    "Complete assignments and study sessions and your progress will appear here."
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                StatTile("${stats.completed}", "Assignments completed", Modifier.weight(1f))
                StatTile("${stats.pending}", "Assignments pending", Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                StatTile("${stats.sessionsTotal}", "Sessions completed", Modifier.weight(1f))
                StatTile("${stats.sessionsThisWeek}", "Sessions this week", Modifier.weight(1f))
            }
        }
        if (stats.overdue > 0) {
            item {
                GlassCard {
                    Text(
                        "${stats.overdue} overdue ${if (stats.overdue == 1) "assignment" else "assignments"}",
                        style = MaterialTheme.typography.titleSmall, color = g.danger
                    )
                }
            }
        }
        item {
            GlassCard {
                SectionTitle("Last 7 days")
                Text("Assignments and study sessions completed each day", style = MaterialTheme.typography.bodySmall, color = g.muted)
                Spacer(Modifier.height(14.dp))
                WeeklyChart(stats.weekly, today, 110.dp)
            }
        }
        if (stats.perSubject.isNotEmpty()) {
            item {
                GlassCard {
                    SectionTitle("Subject progress")
                    stats.perSubject.forEachIndexed { i, sp ->
                        if (i > 0) Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(sp.subject.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text(
                                if (sp.total == 0) "No assignments" else "${sp.done}/${sp.total}",
                                style = MaterialTheme.typography.labelMedium, color = g.muted
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        ProgressBar(sp.fraction, color = Color(sp.subject.color))
                    }
                }
            }
        }
        if (stats.topicsTotal > 0) {
            item {
                GlassCard {
                    SectionTitle("Exam revision")
                    Text("${stats.topicsDone} of ${stats.topicsTotal} topics revised", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                    Spacer(Modifier.height(10.dp))
                    ProgressBar(stats.topicsDone / stats.topicsTotal.toFloat())
                }
            }
        }
    }
}
