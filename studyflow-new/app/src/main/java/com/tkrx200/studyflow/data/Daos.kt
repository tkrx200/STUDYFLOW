package com.tkrx200.studyflow.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Subject>>

    @Query("SELECT * FROM subjects ORDER BY id")
    suspend fun getAll(): List<Subject>

    @Insert suspend fun insert(item: Subject): Long
    @Insert suspend fun insertAll(items: List<Subject>)
    @Update suspend fun update(item: Subject)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM subjects")
    suspend fun clear()
}

@Dao
interface AssignmentDao {
    @Query("SELECT * FROM assignments ORDER BY dueDay, id")
    fun observeAll(): Flow<List<Assignment>>

    @Query("SELECT * FROM assignments ORDER BY id")
    suspend fun getAll(): List<Assignment>

    @Insert suspend fun insert(item: Assignment): Long
    @Insert suspend fun insertAll(items: List<Assignment>)
    @Update suspend fun update(item: Assignment)

    @Query("DELETE FROM assignments WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY examDay, examMinute, id")
    fun observeAll(): Flow<List<Exam>>

    @Query("SELECT * FROM exams ORDER BY id")
    suspend fun getAll(): List<Exam>

    @Insert suspend fun insert(item: Exam): Long
    @Insert suspend fun insertAll(items: List<Exam>)
    @Update suspend fun update(item: Exam)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface TopicDao {
    @Query("SELECT * FROM exam_topics ORDER BY id")
    fun observeAll(): Flow<List<ExamTopic>>

    @Query("SELECT * FROM exam_topics ORDER BY id")
    suspend fun getAll(): List<ExamTopic>

    @Insert suspend fun insert(item: ExamTopic): Long
    @Insert suspend fun insertAll(items: List<ExamTopic>)
    @Update suspend fun update(item: ExamTopic)

    @Query("DELETE FROM exam_topics WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM study_sessions ORDER BY dayOfWeek, startMin, id")
    fun observeAll(): Flow<List<StudySession>>

    @Query("SELECT * FROM study_sessions ORDER BY id")
    suspend fun getAll(): List<StudySession>

    @Insert suspend fun insert(item: StudySession): Long
    @Insert suspend fun insertAll(items: List<StudySession>)
    @Update suspend fun update(item: StudySession)

    @Query("DELETE FROM study_sessions WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LogDao {
    @Query("SELECT * FROM session_logs ORDER BY id")
    fun observeAll(): Flow<List<SessionLog>>

    @Query("SELECT * FROM session_logs ORDER BY id")
    suspend fun getAll(): List<SessionLog>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: SessionLog): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<SessionLog>)

    @Query("DELETE FROM session_logs WHERE sessionId = :sessionId AND day = :day")
    suspend fun delete(sessionId: Long, day: Long)
}
