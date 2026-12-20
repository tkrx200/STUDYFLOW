package com.tkrx200.studyflow.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Subject::class, Assignment::class, Exam::class,
        ExamTopic::class, StudySession::class, SessionLog::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjects(): SubjectDao
    abstract fun assignments(): AssignmentDao
    abstract fun exams(): ExamDao
    abstract fun topics(): TopicDao
    abstract fun sessions(): SessionDao
    abstract fun logs(): LogDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        // NOTE: never use fallbackToDestructiveMigration. When the schema changes, bump
        // `version` and add a Migration here so student data survives app updates.
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "studyflow.db"
                ).build().also { instance = it }
            }
    }
}
