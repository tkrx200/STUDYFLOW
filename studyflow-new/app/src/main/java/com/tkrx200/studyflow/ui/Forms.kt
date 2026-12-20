@file:OptIn(ExperimentalMaterial3Api::class)

package com.tkrx200.studyflow.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.tkrx200.studyflow.AppViewModel
import com.tkrx200.studyflow.data.*
import java.time.LocalDate

val SubjectPalette: List<Int> = listOf(
    0xFF5BB381, 0xFF4DB6AC, 0xFF5FA8D3, 0xFF9B8AE0,
    0xFFE58AA8, 0xFFEF8A6B, 0xFFE3B04B, 0xFF8A9A9E
).map { it.toInt() }

@Composable
fun FormSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
fun FormField(value: String, onChange: (String) -> Unit, label: String, singleLine: Boolean = true, minLines: Int = 1) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    )
}

@Composable
fun SubjectPicker(subjects: List<Subject>, selectedId: Long?, onSelect: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Subject", style = MaterialTheme.typography.labelLarge, color = LocalGlass.current.muted)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            subjects.forEach { s ->
                FilterChip(
                    selected = s.id == selectedId,
                    onClick = { onSelect(s.id) },
                    label = { Text(s.name) },
                    leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(s.color))) }
                )
            }
        }
    }
}

@Composable
fun DateField(label: String, day: Long, onChange: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Icon(Icons.Rounded.Event, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("$label: ${fullDate(LocalDate.ofEpochDay(day))}")
    }
    if (open) {
        val st = rememberDatePickerState(initialSelectedDateMillis = day * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { onChange(Math.floorDiv(it, 86_400_000L)) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
        ) { DatePicker(state = st) }
    }
}

@Composable
fun TimeField(label: String, minutes: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    OutlinedButton(onClick = { open = true }, modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Icon(Icons.Rounded.Schedule, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("$label ${timeText(minutes)}")
    }
    if (open) {
        val st = rememberTimePickerState(
            initialHour = (minutes / 60).coerceIn(0, 23),
            initialMinute = minutes % 60,
            is24Hour = DateFormat.is24HourFormat(ctx)
        )
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = { TextButton(onClick = { onChange(st.hour * 60 + st.minute); open = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
            text = { TimePicker(state = st) }
        )
    }
}

@Composable
private fun FormButtons(saveEnabled: Boolean, onSave: () -> Unit, onDelete: (() -> Unit)?, deleteWhat: String) {
    var confirm by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (onDelete != null) {
            TextButton(onClick = { confirm = true }) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        }
        Button(onClick = onSave, enabled = saveEnabled, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
            Text("Save")
        }
    }
    if (confirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Delete $deleteWhat?") },
            text = { Text("This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { confirm = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SubjectFormSheet(initial: Subject?, onDismiss: () -> Unit, onSave: (Subject) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var notes by rememberSaveable { mutableStateOf(initial?.notes ?: "") }
    var color by rememberSaveable { mutableIntStateOf(initial?.color ?: SubjectPalette.first()) }
    FormSheet(if (initial == null) "New subject" else "Edit subject", onDismiss) {
        FormField(name, { name = it }, "Subject name")
        Text("Colour", style = MaterialTheme.typography.labelLarge, color = LocalGlass.current.muted)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SubjectPalette.forEach { c ->
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(Color(c)).clickable { color = c },
                    contentAlignment = Alignment.Center
                ) {
                    if (c == color) Icon(Icons.Rounded.Check, "Selected", Modifier.size(20.dp), tint = Color.White)
                }
            }
        }
        FormField(notes, { notes = it }, "Notes (optional)", singleLine = false, minLines = 3)
        Button(
            onClick = {
                onSave((initial ?: Subject(name = "", color = color)).copy(name = name.trim(), color = color, notes = notes.trim()))
            },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Save") }
    }
}

@Composable
fun AssignmentFormSheet(
    initial: Assignment?,
    subjects: List<Subject>,
    presetSubjectId: Long?,
    onDismiss: () -> Unit,
    onSave: (Assignment) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by rememberSaveable { mutableStateOf(initial?.title ?: "") }
    var details by rememberSaveable { mutableStateOf(initial?.details ?: "") }
    var subjectId by rememberSaveable { mutableStateOf<Long?>(initial?.subjectId ?: presetSubjectId ?: subjects.firstOrNull()?.id) }
    var due by rememberSaveable { mutableLongStateOf(initial?.dueDay ?: LocalDate.now().plusDays(1).toEpochDay()) }
    var priority by rememberSaveable { mutableIntStateOf(initial?.priority ?: 1) }
    FormSheet(if (initial == null) "New assignment" else "Edit assignment", onDismiss) {
        FormField(title, { title = it }, "Title")
        SubjectPicker(subjects, subjectId) { subjectId = it }
        DateField("Due", due) { due = it }
        Text("Priority", style = MaterialTheme.typography.labelLarge, color = LocalGlass.current.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Low", "Medium", "High").forEachIndexed { i, label ->
                FilterChip(selected = priority == i, onClick = { priority = i }, label = { Text(label) })
            }
        }
        FormField(details, { details = it }, "Notes (optional)", singleLine = false, minLines = 2)
        FormButtons(
            saveEnabled = title.isNotBlank() && subjectId != null,
            onSave = {
                val sid = subjectId ?: return@FormButtons
                onSave(
                    (initial ?: Assignment(subjectId = sid, title = "", dueDay = due)).copy(
                        subjectId = sid, title = title.trim(), details = details.trim(), dueDay = due, priority = priority
                    )
                )
            },
            onDelete = onDelete,
            deleteWhat = "this assignment"
        )
    }
}

@Composable
fun ExamFormSheet(
    initial: Exam?,
    subjects: List<Subject>,
    presetSubjectId: Long?,
    onDismiss: () -> Unit,
    onSave: (Exam, List<String>) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by rememberSaveable { mutableStateOf(initial?.title ?: "") }
    var subjectId by rememberSaveable { mutableStateOf<Long?>(initial?.subjectId ?: presetSubjectId ?: subjects.firstOrNull()?.id) }
    var day by rememberSaveable { mutableLongStateOf(initial?.examDay ?: LocalDate.now().plusDays(14).toEpochDay()) }
    var minute by rememberSaveable { mutableIntStateOf(initial?.examMinute ?: 9 * 60) }
    var topics by rememberSaveable { mutableStateOf("") }
    FormSheet(if (initial == null) "New examination" else "Edit examination", onDismiss) {
        FormField(title, { title = it }, "Exam title")
        SubjectPicker(subjects, subjectId) { subjectId = it }
        DateField("Date", day) { day = it }
        TimeField("Starts", minute, { minute = it }, Modifier.fillMaxWidth())
        if (initial == null) {
            FormField(topics, { topics = it }, "Revision topics (one per line)", singleLine = false, minLines = 3)
        }
        FormButtons(
            saveEnabled = title.isNotBlank() && subjectId != null,
            onSave = {
                val sid = subjectId ?: return@FormButtons
                onSave(
                    (initial ?: Exam(subjectId = sid, title = "", examDay = day)).copy(
                        subjectId = sid, title = title.trim(), examDay = day, examMinute = minute
                    ),
                    topics.lines()
                )
            },
            onDelete = onDelete,
            deleteWhat = "this examination"
        )
    }
}

@Composable
fun SessionFormSheet(
    initial: StudySession?,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (StudySession) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var subjectId by rememberSaveable { mutableStateOf<Long?>(initial?.subjectId ?: subjects.firstOrNull()?.id) }
    var dow by rememberSaveable { mutableIntStateOf(initial?.dayOfWeek ?: LocalDate.now().dayOfWeek.value) }
    var start by rememberSaveable { mutableIntStateOf(initial?.startMin ?: 16 * 60) }
    var end by rememberSaveable { mutableIntStateOf(initial?.endMin ?: 17 * 60) }
    FormSheet(if (initial == null) "New study session" else "Edit study session", onDismiss) {
        SubjectPicker(subjects, subjectId) { subjectId = it }
        Text("Day", style = MaterialTheme.typography.labelLarge, color = LocalGlass.current.muted)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..7).forEach { d -> FilterChip(selected = dow == d, onClick = { dow = d }, label = { Text(dayShort(d)) }) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeField("From", start, { start = it }, Modifier.weight(1f))
            TimeField("To", end, { end = it }, Modifier.weight(1f))
        }
        if (end <= start) {
            Text("The end time must be after the start time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        FormButtons(
            saveEnabled = subjectId != null && end > start,
            onSave = {
                val sid = subjectId ?: return@FormButtons
                onSave(
                    (initial ?: StudySession(subjectId = sid, dayOfWeek = dow, startMin = start, endMin = end)).copy(
                        subjectId = sid, dayOfWeek = dow, startMin = start, endMin = end
                    )
                )
            },
            onDelete = onDelete,
            deleteWhat = "this session"
        )
    }
}

/**
 * Homework, exams and study sessions all need a subject. Wrap "add" actions with the returned function:
 * it runs the action when a subject exists, otherwise guides the student to create one first.
 */
@Composable
fun rememberSubjectGate(vm: AppViewModel, hasSubjects: Boolean): (() -> Unit) -> Unit {
    var ask by remember { mutableStateOf(false) }
    var create by remember { mutableStateOf(false) }
    if (ask) {
        AlertDialog(
            onDismissRequest = { ask = false },
            title = { Text("Add a subject first") },
            text = { Text("Homework, exams and study sessions belong to a subject.") },
            confirmButton = { TextButton(onClick = { ask = false; create = true }) { Text("Add subject") } },
            dismissButton = { TextButton(onClick = { ask = false }) { Text("Cancel") } }
        )
    }
    if (create) {
        SubjectFormSheet(null, onDismiss = { create = false }) { vm.saveSubject(it); create = false }
    }
    return fun(action: () -> Unit) {
        if (hasSubjects) action() else ask = true
    }
}

/** Asks for the notification permission only when a reminder-producing item is saved (or a switch is turned on). */
@Composable
fun rememberNotificationAsker(vm: AppViewModel): (Boolean) -> Unit {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    return fun(force: Boolean) {
        if (Build.VERSION.SDK_INT >= 33 &&
            vm.prefs.anyNotificationOn() &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            (force || !vm.prefs.askedNotifications)
        ) {
            vm.prefs.askedNotifications = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
