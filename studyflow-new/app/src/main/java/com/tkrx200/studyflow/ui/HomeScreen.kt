package com.tkrx200.studyflow.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tkrx200.studyflow.AppViewModel
import com.tkrx200.studyflow.data.Assignment

@Composable
fun HomeScreen(vm: AppViewModel, nav: NavController) {
    val now by rememberNow()
    val today = now.toLocalDate()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val exams by vm.exams.collectAsStateWithLifecycle()
    val topics by vm.topics.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val name by vm.prefs.userName.collectAsStateWithLifecycle()
    val g = LocalGlass.current

    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val stats = remember(today, subjects, assignments, topics, logs) { computeStats(today, subjects, assignments, topics, logs) }
    var editing by remember { mutableStateOf<Assignment?>(null) }
    var askName by remember { mutableStateOf(false) }
    val askNotif = rememberNotificationAsker(vm)

    val todayEpoch = today.toEpochDay()
    val dueToday = assignments.filter { !it.done && it.dueDay == todayEpoch }
    val upcomingExams = exams.filter { examTarget(it).isAfter(now) }.take(3)
    val nextPending = assignments.filter { !it.done && it.dueDay != todayEpoch }
        .sortedWith(compareBy<Assignment>({ it.dueDay }, { -it.priority })).take(4)
    val todaySessions = sessions.filter { it.dayOfWeek == today.dayOfWeek.value }.sortedBy { it.startMin }

    ScreenColumn {
        item {
            ScreenHeader(
                title = greeting(now.hour) + if (name.isNotBlank()) ", ${name.trim()}" else "",
                subtitle = longDate(today),
                trailing = { GlassIconButton(Icons.Rounded.Settings, "Settings", { nav.navigate("settings") }) }
            )
        }

        if (subjects.isEmpty()) {
            item {
                EmptyState(
                    Icons.Rounded.MenuBook,
                    "Welcome to STUDYFLOW",
                    "Start by adding your subjects. Homework, exams and study sessions all build on them.",
                    "Add your subjects"
                ) { nav.navigate("subjects") }
            }
        }
        if (name.isBlank()) {
            item {
                GlassCard(onClick = { askName = true }) {
                    Text("What should we call you?", style = MaterialTheme.typography.titleSmall)
                    Text("Add your name for a personal greeting.", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                }
            }
        }

        item {
            GlassCard {
                SectionTitle("Today")
                if (dueToday.isEmpty() && stats.overdue == 0 && todaySessions.isEmpty()) {
                    Text("Nothing due and no study sessions planned today.", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                }
                if (stats.overdue > 0) {
                    Text(
                        "${stats.overdue} overdue ${if (stats.overdue == 1) "assignment" else "assignments"}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = g.danger,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                dueToday.forEach { a ->
                    AssignmentRow(a, subjectMap[a.subjectId], today, { vm.setAssignmentDone(a, !a.done, today) }, { editing = a })
                }
                todaySessions.forEach { s ->
                    val done = logs.any { it.sessionId == s.id && it.day == todayEpoch }
                    SessionRow(s, subjectMap[s.subjectId], done, true, { vm.setSessionDone(s.id, today, !done) }, { nav.navigate("planner") })
                }
            }
        }

        item {
            GlassCard {
                SectionTitle("Upcoming examinations", if (exams.isNotEmpty()) "See all" else null) { nav.navigate("tasks") }
                if (upcomingExams.isEmpty()) {
                    Text("No upcoming exams. Add one from the Tasks tab.", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                }
                upcomingExams.forEach { e ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                            subjectMap[e.subjectId]?.let { SubjectTag(it) }
                        }
                        Text(countdown(e, now), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            GlassCard {
                SectionTitle("Pending tasks", if (stats.pending > 0) "See all" else null) { nav.navigate("tasks") }
                if (stats.pending == 0) {
                    Text("You're all caught up.", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                } else {
                    Text("${stats.pending}", style = statStyle(30))
                    Spacer(Modifier.height(4.dp))
                }
                nextPending.forEach { a ->
                    AssignmentRow(a, subjectMap[a.subjectId], today, { vm.setAssignmentDone(a, !a.done, today) }, { editing = a })
                }
            }
        }

        item {
            GlassCard {
                SectionTitle("Study activity", "Planner") { nav.navigate("planner") }
                if (sessions.isEmpty() && stats.sessionsTotal == 0 && stats.weekly.all { it.total == 0 }) {
                    Text("Plan a study session and tick it off to see your activity here.", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                } else {
                    Text(
                        "${stats.sessionsThisWeek} ${if (stats.sessionsThisWeek == 1) "session" else "sessions"} completed this week",
                        style = MaterialTheme.typography.bodyMedium,
                        color = g.muted
                    )
                    Spacer(Modifier.height(12.dp))
                    WeeklyChart(stats.weekly, today, 64.dp)
                }
            }
        }

        item {
            GlassCard(onClick = { nav.navigate("progress") }) {
                SectionTitle("Academic progress")
                if (stats.total == 0) {
                    Text("Add assignments to start tracking your progress.", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                } else {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                        Text("${(stats.completionFraction * 100).toInt()}%", style = statStyle(30))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${stats.completed} of ${stats.total} assignments completed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = g.muted,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    ProgressBar(stats.completionFraction)
                }
            }
        }
    }

    editing?.let { a ->
        AssignmentFormSheet(
            initial = a, subjects = subjects, presetSubjectId = null,
            onDismiss = { editing = null },
            onSave = { vm.saveAssignment(it); askNotif(false); editing = null },
            onDelete = { vm.deleteAssignment(a.id); editing = null }
        )
    }
    if (askName) {
        var text by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { askName = false },
            title = { Text("Your name") },
            text = {
                OutlinedTextField(text, { text = it }, singleLine = true, shape = RoundedCornerShape(16.dp), label = { Text("Name") })
            },
            confirmButton = { TextButton(onClick = { vm.prefs.setUserName(text.trim()); askName = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { askName = false }) { Text("Cancel") } }
        )
    }
}
