package com.tkrx200.studyflow.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Int,
    val notes: String = ""
)

@Entity(
    tableName = "assignments",
    foreignKeys = [ForeignKey(
        entity = Subject::class,
        parentColumns = ["id"],
        childColumns = ["subjectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("subjectId")]
)
data class Assignment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val details: String = "",
    /** Due date as epoch day (local calendar date). */
    val dueDay: Long,
    /** 0 = low, 1 = medium, 2 = high */
    val priority: Int = 1,
    val done: Boolean = false,
    /** Epoch day on which it was completed; used for weekly activity. */
    val doneDay: Long? = null
)

@Entity(
    tableName = "exams",
    foreignKeys = [ForeignKey(
        entity = Subject::class,
        parentColumns = ["id"],
        childColumns = ["subjectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("subjectId")]
)
data class Exam(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String,
    val examDay: Long,
    /** Start time as minutes after midnight. */
    val examMinute: Int = 9 * 60
)

@Entity(
    tableName = "exam_topics",
    foreignKeys = [ForeignKey(
        entity = Exam::class,
        parentColumns = ["id"],
        childColumns = ["examId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("examId")]
)
data class ExamTopic(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val title: String,
    val done: Boolean = false
)

@Entity(
    tableName = "study_sessions",
    foreignKeys = [ForeignKey(
        entity = Subject::class,
        parentColumns = ["id"],
        childColumns = ["subjectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("subjectId")]
)
data class StudySession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    /** ISO day of week: 1 = Monday ... 7 = Sunday */
    val dayOfWeek: Int,
    val startMin: Int,
    val endMin: Int
)

@Entity(
    tableName = "session_logs",
    foreignKeys = [ForeignKey(
        entity = StudySession::class,
        parentColumns = ["id"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["sessionId", "day"], unique = true)]
)
data class SessionLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    /** Epoch day on which the session was completed. */
    val day: Long
)
