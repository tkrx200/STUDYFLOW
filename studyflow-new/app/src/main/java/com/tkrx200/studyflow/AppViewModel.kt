package com.tkrx200.studyflow

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tkrx200.studyflow.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as StudyFlowApp).repo
    val prefs: Prefs = Prefs.get(app)

    private val _subjects = MutableStateFlow<List<Subject>>(emptyList())
    private val _assignments = MutableStateFlow<List<Assignment>>(emptyList())
    private val _exams = MutableStateFlow<List<Exam>>(emptyList())
    private val _topics = MutableStateFlow<List<ExamTopic>>(emptyList())
    private val _sessions = MutableStateFlow<List<StudySession>>(emptyList())
    private val _logs = MutableStateFlow<List<SessionLog>>(emptyList())
    val subjects: StateFlow<List<Subject>> = _subjects
    val assignments: StateFlow<List<Assignment>> = _assignments
    val exams: StateFlow<List<Exam>> = _exams
    val topics: StateFlow<List<ExamTopic>> = _topics
    val sessions: StateFlow<List<StudySession>> = _sessions
    val logs: StateFlow<List<SessionLog>> = _logs

    private val loaded = MutableStateFlow(0)
    val ready: StateFlow<Boolean> = loaded.map { it == 63 }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val undoFile = File(app.filesDir, "pre-restore-backup.json")
    val undoAvailable = MutableStateFlow(undoFile.exists())

    init {
        collectInto(repo.subjects, _subjects, 1)
        collectInto(repo.assignments, _assignments, 2)
        collectInto(repo.exams, _exams, 4)
        collectInto(repo.topics, _topics, 8)
        collectInto(repo.sessions, _sessions, 16)
        collectInto(repo.logs, _logs, 32)
    }

    private fun <T> collectInto(flow: Flow<List<T>>, target: MutableStateFlow<List<T>>, bit: Int) {
        viewModelScope.launch {
            flow.collect {
                target.value = it
                loaded.update { m -> m or bit }
            }
        }
    }

    fun saveSubject(s: Subject) { viewModelScope.launch { repo.saveSubject(s) } }
    fun deleteSubject(id: Long) { viewModelScope.launch { repo.deleteSubject(id) } }
    fun saveAssignment(a: Assignment) { viewModelScope.launch { repo.saveAssignment(a) } }
    fun deleteAssignment(id: Long) { viewModelScope.launch { repo.deleteAssignment(id) } }
    fun setAssignmentDone(a: Assignment, done: Boolean, today: LocalDate) {
        viewModelScope.launch { repo.setAssignmentDone(a, done, today.toEpochDay()) }
    }
    fun saveExam(e: Exam, newTopics: List<String> = emptyList()) { viewModelScope.launch { repo.saveExam(e, newTopics) } }
    fun deleteExam(id: Long) { viewModelScope.launch { repo.deleteExam(id) } }
    fun addTopic(examId: Long, title: String) { viewModelScope.launch { repo.addTopic(examId, title) } }
    fun toggleTopic(t: ExamTopic) { viewModelScope.launch { repo.updateTopic(t.copy(done = !t.done)) } }
    fun deleteTopic(id: Long) { viewModelScope.launch { repo.deleteTopic(id) } }
    fun saveSession(s: StudySession) { viewModelScope.launch { repo.saveSession(s) } }
    fun deleteSession(id: Long) { viewModelScope.launch { repo.deleteSession(id) } }
    fun setSessionDone(sessionId: Long, day: LocalDate, done: Boolean) {
        viewModelScope.launch { repo.setSessionDone(sessionId, day.toEpochDay(), done) }
    }
    fun syncReminders() { viewModelScope.launch { repo.syncReminders() } }

    // ---- Backup & restore ----

    suspend fun exportTo(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val json = Backup.toJson(repo.snapshot())
            val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt") ?: return@withContext false
            out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun readBackup(uri: Uri): Backup.Parsed = withContext(Dispatchers.IO) {
        try {
            val input = getApplication<Application>().contentResolver.openInputStream(uri)
                ?: return@withContext Backup.Parsed.Error("Could not open that file.")
            val buffer = ByteArrayOutputStream()
            input.use { s ->
                val chunk = ByteArray(8192)
                var total = 0
                while (true) {
                    val n = s.read(chunk)
                    if (n < 0) break
                    total += n
                    if (total > 20_000_000) return@withContext Backup.Parsed.Error("That file is too large to be a STUDYFLOW backup.")
                    buffer.write(chunk, 0, n)
                }
            }
            Backup.parse(String(buffer.toByteArray(), Charsets.UTF_8))
        } catch (e: Exception) {
            Backup.Parsed.Error("Could not read that file.")
        }
    }

    /** Saves a safety copy of the current data, then replaces everything. */
    suspend fun restore(data: BackupData): Boolean = withContext(Dispatchers.IO) {
        try {
            undoFile.writeText(Backup.toJson(repo.snapshot()), Charsets.UTF_8)
            undoAvailable.value = true
            repo.restore(data)
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun undoRestore(): Boolean = withContext(Dispatchers.IO) {
        try {
            val parsed = Backup.parse(undoFile.readText(Charsets.UTF_8))
            if (parsed !is Backup.Parsed.Ok) return@withContext false
            repo.restore(parsed.data)
            undoFile.delete()
            undoAvailable.value = false
            true
        } catch (e: Exception) {
            false
        }
    }
}
