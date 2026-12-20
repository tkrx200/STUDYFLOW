package com.tkrx200.studyflow.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tkrx200.studyflow.AppViewModel
import com.tkrx200.studyflow.data.Assignment
import com.tkrx200.studyflow.data.Exam
import com.tkrx200.studyflow.data.ExamTopic
import com.tkrx200.studyflow.data.Subject
import java.time.LocalDate
import java.time.LocalDateTime

enum class TaskFilter(val label: String) {
    ALL("All"), TODAY("Today"), UPCOMING("Upcoming"), OVERDUE("Overdue"), DONE("Done")
}

@Composable
fun TasksScreen(vm: AppViewModel, nav: NavController) {
    val now by rememberNow()
    val today = now.toLocalDate()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val exams by vm.exams.collectAsStateWithLifecycle()
    val topics by vm.topics.collectAsStateWithLifecycle()
    val g = LocalGlass.current

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filterIdx by rememberSaveable { mutableIntStateOf(0) }
    var subjFilter by rememberSaveable { mutableLongStateOf(-1L) }
    var editing by remember { mutableStateOf<Assignment?>(null) }
    var addingA by remember { mutableStateOf(false) }
    var addingE by remember { mutableStateOf(false) }
    val gate = rememberSubjectGate(vm, subjects.isNotEmpty())
    val askNotif = rememberNotificationAsker(vm)

    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val todayEpoch = today.toEpochDay()
    val filter = TaskFilter.entries[filterIdx]

    val visible = remember(assignments, filter, subjFilter, todayEpoch) {
        assignments.filter { a ->
            (subjFilter < 0 || a.subjectId == subjFilter) && when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.TODAY -> !a.done && a.dueDay == todayEpoch
                TaskFilter.UPCOMING -> !a.done && a.dueDay > todayEpoch
                TaskFilter.OVERDUE -> !a.done && a.dueDay < todayEpoch
                TaskFilter.DONE -> a.done
            }
        }.sortedWith(compareBy<Assignment>({ it.done }, { it.dueDay }, { -it.priority }))
    }
    val upcomingExams = exams.filter { examTarget(it).isAfter(now) }
    val pastExams = exams.filter { !examTarget(it).isAfter(now) }.reversed()

    Box(Modifier.fillMaxSize()) {
        ScreenColumn {
            item(key = "header") { ScreenHeader("Tasks") }
            item(key = "tabs") { Segmented(listOf("Assignments", "Examinations"), tab, { tab = it }) }

            if (tab == 0) {
                item(key = "filters") {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskFilter.entries.forEachIndexed { i, f ->
                            FilterChip(selected = filterIdx == i, onClick = { filterIdx = i }, label = { Text(f.label) })
                        }
                    }
                }
                if (subjects.size > 1) {
                    item(key = "subjfilters") {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = subjFilter < 0, onClick = { subjFilter = -1L }, label = { Text("All subjects") })
                            subjects.forEach { s ->
                                FilterChip(selected = subjFilter == s.id, onClick = { subjFilter = s.id }, label = { Text(s.name) })
                            }
                        }
                    }
                }
                if (assignments.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            Icons.Rounded.TaskAlt, "No assignments yet",
                            "Add homework with a due date and priority to keep track of it.", "Add assignment"
                        ) { gate { addingA = true } }
                    }
                } else if (visible.isEmpty()) {
                    item(key = "nomatch") {
                        GlassCard { Text("Nothing matches this filter.", style = MaterialTheme.typography.bodyMedium, color = g.muted) }
                    }
                }
                items(visible, key = { "a${it.id}" }) { a ->
                    GlassCard(padding = 8.dp) {
                        AssignmentRow(a, subjectMap[a.subjectId], today, { vm.setAssignmentDone(a, !a.done, today) }, { editing = a })
                    }
                }
            } else {
                if (exams.isEmpty()) {
                    item(key = "emptyexams") {
                        EmptyState(
                            Icons.Rounded.Event, "No examinations yet",
                            "Add an exam to see a countdown and track your revision topics.", "Add examination"
                        ) { gate { addingE = true } }
                    }
                }
                items(upcomingExams, key = { "e${it.id}" }) { e ->
                    ExamCard(e, subjectMap[e.subjectId], topics.filter { it.examId == e.id }, now) { nav.navigate("exam/${e.id}") }
                }
                if (pastExams.isNotEmpty()) {
                    item(key = "pasthdr") { SectionTitle("Past examinations") }
                    items(pastExams, key = { "p${it.id}" }) { e ->
                        ExamCard(e, subjectMap[e.subjectId], topics.filter { it.examId == e.id }, now) { nav.navigate("exam/${e.id}") }
                    }
                }
            }
        }
        AddFab { gate { if (tab == 0) addingA = true else addingE = true } }
    }

    if (addingA) {
        AssignmentFormSheet(
            initial = null, subjects = subjects, presetSubjectId = if (subjFilter >= 0) subjFilter else null,
            onDismiss = { addingA = false },
            onSave = { vm.saveAssignment(it); askNotif(false); addingA = false }
        )
    }
    editing?.let { a ->
        AssignmentFormSheet(
            initial = a, subjects = subjects, presetSubjectId = null,
            onDismiss = { editing = null },
            onSave = { vm.saveAssignment(it); askNotif(false); editing = null },
            onDelete = { vm.deleteAssignment(a.id); editing = null }
        )
    }
    if (addingE) {
        ExamFormSheet(
            initial = null, subjects = subjects, presetSubjectId = null,
            onDismiss = { addingE = false },
            onSave = { e, t -> vm.saveExam(e, t); askNotif(false); addingE = false }
        )
    }
}

@Composable
private fun ExamCard(e: Exam, subject: Subject?, topics: List<ExamTopic>, now: LocalDateTime, onClick: () -> Unit) {
    val g = LocalGlass.current
    val past = !examTarget(e).isAfter(now)
    GlassCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    e.title, style = MaterialTheme.typography.titleMedium,
                    color = if (past) g.muted else MaterialTheme.colorScheme.onSurface
                )
                if (subject != null) SubjectTag(subject)
                Text(
                    "${shortDate(LocalDate.ofEpochDay(e.examDay))} · ${timeText(e.examMinute)}",
                    style = MaterialTheme.typography.labelMedium, color = g.muted
                )
            }
            Text(
                countdown(e, now),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (past) g.muted else MaterialTheme.colorScheme.primary
            )
        }
        if (topics.isNotEmpty()) {
            val done = topics.count { it.done }
            Spacer(Modifier.height(12.dp))
            ProgressBar(done / topics.size.toFloat())
            Spacer(Modifier.height(4.dp))
            Text("$done of ${topics.size} topics revised", style = MaterialTheme.typography.labelSmall, color = g.muted)
        }
    }
}

@Composable
fun ExamDetailScreen(vm: AppViewModel, nav: NavController, id: Long) {
    val now by rememberNow()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val exams by vm.exams.collectAsStateWithLifecycle()
    val allTopics by vm.topics.collectAsStateWithLifecycle()
    val g = LocalGlass.current
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var newTopic by rememberSaveable { mutableStateOf("") }
    val askNotif = rememberNotificationAsker(vm)

    val exam = exams.firstOrNull { it.id == id }
    if (exam == null) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }
    val subject = subjects.firstOrNull { it.id == exam.subjectId }
    val topics = allTopics.filter { it.examId == id }
    val done = topics.count { it.done }
    val past = !examTarget(exam).isAfter(now)

    ScreenColumn(bottomPadding = 60.dp) {
        item {
            DetailTopBar(onBack = { nav.popBackStack() }) {
                GlassIconButton(Icons.Rounded.Edit, "Edit examination", { editing = true })
                GlassIconButton(Icons.Rounded.Delete, "Delete examination", { confirmDelete = true }, tint = g.danger)
            }
        }
        item {
            Column {
                Text(exam.title, style = MaterialTheme.typography.headlineMedium)
                if (subject != null) SubjectTag(subject)
            }
        }
        item {
            GlassCard {
                Text(
                    countdown(exam, now), style = statStyle(30),
                    color = if (past) g.muted else MaterialTheme.colorScheme.primary
                )
                Text(
                    "${fullDate(LocalDate.ofEpochDay(exam.examDay))} · ${timeText(exam.examMinute)}",
                    style = MaterialTheme.typography.bodyMedium, color = g.muted
                )
            }
        }
        item {
            GlassCard {
                SectionTitle("Revision topics")
                if (topics.isEmpty()) {
                    Text("Add the topics you need to revise and tick them off.", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                } else {
                    Text("$done of ${topics.size} revised", style = MaterialTheme.typography.labelLarge, color = g.muted)
                    Spacer(Modifier.height(8.dp))
                    ProgressBar(done / topics.size.toFloat())
                    Spacer(Modifier.height(6.dp))
                }
                topics.forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.toggleTopic(t) }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                if (t.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                if (t.done) "Mark topic as not revised" else "Mark topic as revised",
                                tint = if (t.done) MaterialTheme.colorScheme.primary else g.muted
                            )
                        }
                        Text(
                            t.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (t.done) g.muted else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (t.done) TextDecoration.LineThrough else null,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { vm.deleteTopic(t.id) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Close, "Remove topic", Modifier.size(18.dp), tint = g.muted)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        newTopic, { newTopic = it },
                        Modifier.weight(1f),
                        label = { Text("New topic") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledIconButton(
                        onClick = {
                            if (newTopic.isNotBlank()) {
                                vm.addTopic(id, newTopic)
                                newTopic = ""
                            }
                        },
                        enabled = newTopic.isNotBlank()
                    ) { Icon(Icons.Rounded.Add, "Add topic") }
                }
            }
        }
    }

    if (editing) {
        ExamFormSheet(
            initial = exam, subjects = subjects, presetSubjectId = null,
            onDismiss = { editing = false },
            onSave = { e, _ -> vm.saveExam(e); askNotif(false); editing = false }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this examination?") },
            text = { Text("Its revision topics will be deleted too. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.deleteExam(id) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}
