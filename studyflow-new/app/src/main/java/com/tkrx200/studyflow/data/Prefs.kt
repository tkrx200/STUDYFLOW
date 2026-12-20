package com.tkrx200.studyflow.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

/** Small local settings store (theme, name, notification switches). */
class Prefs private constructor(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("studyflow_prefs", Context.MODE_PRIVATE)

    val theme = MutableStateFlow(sp.getString("theme", "system") ?: "system")
    val glass = MutableStateFlow(sp.getString("glass", "glass") ?: "glass")
    val userName = MutableStateFlow(sp.getString("name", "") ?: "")
    val notifyAssignments = MutableStateFlow(sp.getBoolean("n_assign", true))
    val notifyExams = MutableStateFlow(sp.getBoolean("n_exams", true))
    val notifySessions = MutableStateFlow(sp.getBoolean("n_sessions", true))

    fun setTheme(v: String) { sp.edit().putString("theme", v).apply(); theme.value = v }
    fun setGlass(v: String) { sp.edit().putString("glass", v).apply(); glass.value = v }
    fun setUserName(v: String) { sp.edit().putString("name", v).apply(); userName.value = v }
    fun setNotifyAssignments(v: Boolean) { sp.edit().putBoolean("n_assign", v).apply(); notifyAssignments.value = v }
    fun setNotifyExams(v: Boolean) { sp.edit().putBoolean("n_exams", v).apply(); notifyExams.value = v }
    fun setNotifySessions(v: Boolean) { sp.edit().putBoolean("n_sessions", v).apply(); notifySessions.value = v }

    fun anyNotificationOn() = notifyAssignments.value || notifyExams.value || notifySessions.value

    var askedNotifications: Boolean
        get() = sp.getBoolean("asked_notif", false)
        set(v) { sp.edit().putBoolean("asked_notif", v).apply() }

    fun scheduledCodes(): Set<Int> =
        (sp.getStringSet("alarm_codes", emptySet()) ?: emptySet()).mapNotNull { it.toIntOrNull() }.toSet()

    fun saveScheduledCodes(codes: Collection<Int>) {
        sp.edit().putStringSet("alarm_codes", codes.map { it.toString() }.toSet()).apply()
    }

    companion object {
        @Volatile
        private var instance: Prefs? = null

        fun get(context: Context): Prefs =
            instance ?: synchronized(this) {
                instance ?: Prefs(context).also { instance = it }
            }
    }
}
