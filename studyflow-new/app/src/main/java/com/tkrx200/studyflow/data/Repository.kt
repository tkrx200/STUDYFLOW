package com.tkrx200.studyflow.data

import android.content.Context
import androidx.room.withTransaction
import com.tkrx200.studyflow.notify.Reminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Single entry point for reading and writing student data. Keeps reminders in sync with the database. */
class Repository(private val context: Context, private val db: AppDatabase) {
    val subjects = db.subjects().observeAll()
    val assignments = db.assignments().observeAll()
    val exams = db.exams().observeAll()
    val topics = db.topics().observeAll()
    val sessions = db.sessions().observeAll()
    val logs = db.logs().observeAll()

    suspend fun syncReminders() = withContext(Dispatchers.IO) { Reminders.syncAll(context) }

    suspend fun saveSubject(s: Subject) {
        if (s.id == 0L) db.subjects().insert(s) else db.subjects().update(s)
        syncReminders()
    }

    suspend fun deleteSubject(id: Long) {
        db.subjects().delete(id)
        syncReminders()
    }

    suspend fun saveAssignment(a: Assignment) {
        if (a.id == 0L) db.assignments().insert(a) else db.assignments().update(a)
        syncReminders()
    }

    suspend fun setAssignmentDone(a: Assignment, done: Boolean, todayEpochDay: Long) {
        db.assignments().update(a.copy(done = done, doneDay = if (done) todayEpochDay else null))
        syncReminders()
    }

    suspend fun deleteAssignment(id: Long) {
        db.assignments().delete(id)
        syncReminders()
    }

    suspend fun saveExam(e: Exam, newTopics: List<String>) {
        val id = if (e.id == 0L) db.exams().insert(e) else { db.exams().update(e); e.id }
        newTopics.map { it.trim() }.filter { it.isNotEmpty() }.forEach {
            db.topics().insert(ExamTopic(examId = id, title = it))
        }
        syncReminders()
    }

    suspend fun deleteExam(id: Long) {
        db.exams().delete(id)
        syncReminders()
    }

    suspend fun addTopic(examId: Long, title: String) {
        db.topics().insert(ExamTopic(examId = examId, title = title.trim()))
    }

    suspend fun updateTopic(t: ExamTopic) = db.topics().update(t)
    suspend fun deleteTopic(id: Long) = db.topics().delete(id)

    suspend fun saveSession(s: StudySession) {
        if (s.id == 0L) db.sessions().insert(s) else db.sessions().update(s)
        syncReminders()
    }

    suspend fun deleteSession(id: Long) {
        db.sessions().delete(id)
        syncReminders()
    }

    suspend fun setSessionDone(sessionId: Long, epochDay: Long, done: Boolean) {
        if (done) db.logs().insert(SessionLog(sessionId = sessionId, day = epochDay))
        else db.logs().delete(sessionId, epochDay)
    }

    suspend fun snapshot(): BackupData = BackupData(
        db.subjects().getAll(), db.assignments().getAll(), db.exams().getAll(),
        db.topics().getAll(), db.sessions().getAll(), db.logs().getAll()
    )

    /** Replaces everything in one transaction: if anything fails, the old data stays untouched. */
    suspend fun restore(d: BackupData) {
        db.withTransaction {
            db.subjects().clear() // cascades to every other table
            db.subjects().insertAll(d.subjects)
            db.assignments().insertAll(d.assignments)
            db.exams().insertAll(d.exams)
            db.topics().insertAll(d.topics)
            db.sessions().insertAll(d.sessions)
            db.logs().insertAll(d.logs)
        }
        syncReminders()
    }
}
