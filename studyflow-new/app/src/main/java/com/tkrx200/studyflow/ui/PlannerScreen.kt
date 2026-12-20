package com.tkrx200.studyflow.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tkrx200.studyflow.AppViewModel
import com.tkrx200.studyflow.data.StudySession
import java.time.DayOfWeek

@Composable
fun PlannerScreen(vm: AppViewModel) {
    val now by rememberNow()
    val today = now.toLocalDate()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val g = LocalGlass.current
    var editing by remember { mutableStateOf<StudySession?>(null) }
    var adding by remember { mutableStateOf(false) }
    val gate = rememberSubjectGate(vm, subjects.isNotEmpty())
    val askNotif = rememberNotificationAsker(vm)
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val weekStart = today.with(DayOfWeek.MONDAY)

    Box(Modifier.fillMaxSize()) {
        ScreenColumn {
            item(key = "header") { ScreenHeader("Planner", "Week of ${shortDate(weekStart)}") }
            if (sessions.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        Icons.Rounded.CalendarMonth, "No study sessions yet",
                        "Block out time for each subject and tick sessions off as you complete them.", "Add session"
                    ) { gate { adding = true } }
                }
            }
            for (dow in 1..7) {
                val date = weekStart.plusDays((dow - 1).toLong())
                val list = sessions.filter { it.dayOfWeek == dow }.sortedBy { it.startMin }
                val isToday = date == today
                item(key = "day$dow") {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(dayName(dow), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                if (isToday) "Today" else shortDate(date),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium),
                                color = if (isToday) MaterialTheme.colorScheme.primary else g.muted
                            )
                        }
                        if (list.isEmpty()) {
                            Text("Free day", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                        }
                        list.forEach { s ->
                            val done = logs.any { it.sessionId == s.id && it.day == date.toEpochDay() }
                            SessionRow(
                                s, subjectMap[s.subjectId], done, !date.isAfter(today),
                                { vm.setSessionDone(s.id, date, !done) },
                                { editing = s }
                            )
                        }
                    }
                }
            }
        }
        AddFab { gate { adding = true } }
    }

    if (adding) {
        SessionFormSheet(
            initial = null, subjects = subjects,
            onDismiss = { adding = false },
            onSave = { vm.saveSession(it); askNotif(false); adding = false }
        )
    }
    editing?.let { s ->
        SessionFormSheet(
            initial = s, subjects = subjects,
            onDismiss = { editing = null },
            onSave = { vm.saveSession(it); askNotif(false); editing = null },
            onDelete = { vm.deleteSession(s.id); editing = null }
        )
    }
}
