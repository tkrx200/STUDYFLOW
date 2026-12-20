package com.tkrx200.studyflow.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tkrx200.studyflow.data.Assignment
import com.tkrx200.studyflow.data.StudySession
import com.tkrx200.studyflow.data.Subject
import java.time.LocalDate

@Composable
fun AssignmentRow(
    a: Assignment,
    subject: Subject?,
    today: LocalDate,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val g = LocalGlass.current
    val due = LocalDate.ofEpochDay(a.dueDay)
    val overdue = !a.done && due.isBefore(today)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggle, modifier = Modifier.size(44.dp)) {
            Icon(
                if (a.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                if (a.done) "Mark as not done" else "Mark as done",
                tint = if (a.done) MaterialTheme.colorScheme.primary else g.muted
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                a.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (a.done) g.muted else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (a.done) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (subject != null) Box(Modifier.weight(1f, fill = false)) { SubjectTag(subject) }
                Text(
                    relativeDay(due, today),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (overdue) g.danger else g.muted
                )
                if (overdue) {
                    Text("Overdue", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = g.danger)
                }
            }
        }
        if (!a.done && a.priority != 1) {
            Icon(
                Icons.Rounded.Flag,
                if (a.priority == 2) "High priority" else "Low priority",
                Modifier.padding(horizontal = 8.dp).size(18.dp),
                tint = if (a.priority == 2) g.danger else g.muted
            )
        }
    }
}

@Composable
fun SessionRow(
    s: StudySession,
    subject: Subject?,
    done: Boolean,
    canToggle: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(4.dp).height(38.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(subject?.color ?: 0xFF8A9A9E.toInt())))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                subject?.name ?: "Study",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (done) g.muted else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (done) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text("${timeText(s.startMin)} – ${endTimeText(s.endMin)}", style = MaterialTheme.typography.labelMedium, color = g.muted)
        }
        if (canToggle) {
            IconButton(onClick = onToggle, modifier = Modifier.size(44.dp)) {
                Icon(
                    if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    if (done) "Mark session as not done" else "Mark session as done",
                    tint = if (done) MaterialTheme.colorScheme.primary else g.muted
                )
            }
        }
    }
}

@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    GlassCard(modifier) {
        Text(value, style = statStyle(30))
        Text(label, style = MaterialTheme.typography.labelMedium, color = LocalGlass.current.muted)
    }
}

@Composable
fun WeeklyChart(days: List<DayActivity>, today: LocalDate, chartHeight: androidx.compose.ui.unit.Dp = 100.dp) {
    val g = LocalGlass.current
    val max = (days.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().animateContentSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEach { d ->
            val h by animateDpAsState(targetValue = chartHeight * (d.total / max.toFloat()), animationSpec = tween(400), label = "bar")
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Text(if (d.total > 0) "${d.total}" else " ", style = MaterialTheme.typography.labelSmall, color = g.muted)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.width(18.dp).height(h.coerceAtLeast(4.dp)).clip(RoundedCornerShape(8.dp))
                        .background(if (d.total > 0) MaterialTheme.colorScheme.primary else g.track)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    dayNarrow(d.day),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (d.day == today) MaterialTheme.colorScheme.primary else g.muted
                )
            }
        }
    }
}
