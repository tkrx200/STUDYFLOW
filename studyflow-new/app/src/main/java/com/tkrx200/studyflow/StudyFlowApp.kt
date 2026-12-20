package com.tkrx200.studyflow

import android.app.Application
import com.tkrx200.studyflow.data.AppDatabase
import com.tkrx200.studyflow.data.Repository
import com.tkrx200.studyflow.notify.Reminders

class StudyFlowApp : Application() {
    lateinit var repo: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        repo = Repository(this, AppDatabase.get(this))
        Reminders.ensureChannel(this)
    }
}
