package com.tkrx200.studyflow.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tkrx200.studyflow.AppViewModel
import com.tkrx200.studyflow.data.Assignment

@Composable
fun SubjectsScreen(vm: AppViewModel, nav: NavController) {
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val g = LocalGlass.current
    var showForm by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        ScreenColumn {
            item {
                ScreenHeader("Subjects", if (subjects.isEmpty()) null else "${subjects.size} ${if (subjects.size == 1) "subject" else "subjects"}")
            }
            if (subjects.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Rounded.MenuBook, "No subjects yet",
                        "Add your subjects to organise homework, exams and revision.", "Add subject"
                    ) { showForm = true }
                }
            }
            items(subjects, key = { it.id }) { s ->
                val mine = assignments.filter { it.subjectId == s.id }
                val done = mine.count { it.done }
                GlassCard(onClick = { nav.navigate("subject/${s.id}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ColorBadge(s.color)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (mine.isEmpty()) "No assignments yet" else "${mine.size - done} pending · $done done",
                                style = MaterialTheme.typography.labelMedium, color = g.muted
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = g.muted)
                    }
                    if (mine.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        ProgressBar(done / mine.size.toFloat(), color = Color(s.color))
                    }
                }
            }
        }
        AddFab { showForm = true }
    }

    if (showForm) {
        SubjectFormSheet(null, onDismiss = { showForm = false }) { vm.saveSubject(it); showForm = false }
    }
}

@Composable
fun SubjectDetailScreen(vm: AppViewModel, nav: NavController, id: Long) {
    val now by rememberNow()
    val today = now.toLocalDate()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val g = LocalGlass.current
    var editSubject by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Assignment?>(null) }
    var adding by remember { mutableStateOf(false) }
    val askNotif = rememberNotificationAsker(vm)

    val subject = subjects.firstOrNull { it.id == id }
    if (subject == null) {
        // The subject was deleted: leave this screen.
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }
    val mine = assignments.filter { it.subjectId == id }
        .sortedWith(compareBy<Assignment>({ it.done }, { it.dueDay }, { -it.priority }))
    val done = mine.count { it.done }

    ScreenColumn(bottomPadding = 60.dp) {
        item {
            DetailTopBar(onBack = { nav.popBackStack() }) {
                GlassIconButton(Icons.Rounded.Edit, "Edit subject", { editSubject = true })
                GlassIconButton(Icons.Rounded.Delete, "Delete subject", { confirmDelete = true }, tint = g.danger)
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorBadge(subject.color, 56.dp)
                Spacer(Modifier.width(14.dp))
                Text(subject.name, style = MaterialTheme.typography.headlineMedium)
            }
        }
        item {
            GlassCard {
                SectionTitle("Progress")
                if (mine.isEmpty()) {
                    Text("No assignments for this subject yet.", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                } else {
                    Text("${(done * 100 / mine.size)}%", style = statStyle(28))
                    Text("$done of ${mine.size} assignments completed", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                    Spacer(Modifier.height(10.dp))
                    ProgressBar(done / mine.size.toFloat(), color = Color(subject.color))
                }
            }
        }
        item {
            GlassCard(onClick = { editSubject = true }) {
                SectionTitle("Notes")
                Text(
                    subject.notes.ifBlank { "No notes yet. Tap to add some." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (subject.notes.isBlank()) g.muted else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        item {
            GlassCard {
                SectionTitle("Assignments", "Add") { adding = true }
                if (mine.isEmpty()) {
                    Text("Nothing here yet.", style = MaterialTheme.typography.bodyMedium, color = g.muted)
                }
                mine.forEach { a ->
                    AssignmentRow(a, null, today, { vm.setAssignmentDone(a, !a.done, today) }, { editing = a })
                }
            }
        }
    }

    if (editSubject) {
        SubjectFormSheet(subject, onDismiss = { editSubject = false }) { vm.saveSubject(it); editSubject = false }
    }
    if (adding) {
        AssignmentFormSheet(
            initial = null, subjects = subjects, presetSubjectId = id,
            onDismiss = { adding = false },
            onSave = { vm.saveAssignment(it); askNotif(false); adding = false }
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
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${subject.name}?") },
            text = { Text("Its assignments, exams and study sessions will be deleted too. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.deleteSubject(id) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}
