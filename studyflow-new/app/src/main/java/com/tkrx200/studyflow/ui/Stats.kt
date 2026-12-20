package com.tkrx200.studyflow.ui

import com.tkrx200.studyflow.data.Assignment
import com.tkrx200.studyflow.data.ExamTopic
import com.tkrx200.studyflow.data.SessionLog
import com.tkrx200.studyflow.data.Subject
import java.time.DayOfWeek
import java.time.LocalDate

data class DayActivity(val day: LocalDate, val assignmentsDone: Int, val sessionsDone: Int) {
    val total: Int get() = assignmentsDone + sessionsDone
}

data class SubjectProgress(val subject: Subject, val total: Int, val done: Int) {
    val fraction: Float get() = if (total == 0) 0f else done / total.toFloat()
}

data class Stats(
    val completed: Int,
    val pending: Int,
    val overdue: Int,
    val sessionsTotal: Int,
    val sessionsThisWeek: Int,
    val weekly: List<DayActivity>,
    val perSubject: List<SubjectProgress>,
    val topicsDone: Int,
    val topicsTotal: Int
) {
    val total: Int get() = completed + pending
    val completionFraction: Float get() = if (total == 0) 0f else completed / total.toFloat()
}

/** Every number comes from the locally stored records; nothing is estimated or made up. */
fun computeStats(
    today: LocalDate,
    subjects: List<Subject>,
    assignments: List<Assignment>,
    topics: List<ExamTopic>,
    logs: List<SessionLog>
): Stats {
    val todayEpoch = today.toEpochDay()
    val completed = assignments.count { it.done }
    val weekStart = today.with(DayOfWeek.MONDAY).toEpochDay()
    val weekly = (6 downTo 0).map { off ->
        val d = today.minusDays(off.toLong())
        val e = d.toEpochDay()
        DayActivity(d, assignments.count { it.done && it.doneDay == e }, logs.count { it.day == e })
    }
    return Stats(
        completed = completed,
        pending = assignments.size - completed,
        overdue = assignments.count { !it.done && it.dueDay < todayEpoch },
        sessionsTotal = logs.size,
        sessionsThisWeek = logs.count { it.day in weekStart..(weekStart + 6) },
        weekly = weekly,
        perSubject = subjects.map { s ->
            val mine = assignments.filter { it.subjectId == s.id }
            SubjectProgress(s, mine.size, mine.count { it.done })
        },
        topicsDone = topics.count { it.done },
        topicsTotal = topics.size
    )
}
