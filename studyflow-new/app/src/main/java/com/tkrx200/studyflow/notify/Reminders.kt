package com.tkrx200.studyflow.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.tkrx200.studyflow.MainActivity
import com.tkrx200.studyflow.R
import com.tkrx200.studyflow.data.AppDatabase
import com.tkrx200.studyflow.data.Prefs
import kotlinx.coroutines.runBlocking
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAdjusters
import kotlin.concurrent.thread

/**
 * Local-only reminders using inexact alarms (no special permission needed).
 * syncAll() rebuilds the wanted alarm set from the database, cancels stale ones and schedules the rest.
 */
object Reminders {
    const val CHANNEL_ID = "studyflow_reminders"
    private const val ASSIGN = 100_000_000
    private const val EXAM = 300_000_000
    private const val SESSION = 500_000_000
    private const val HORIZON_MS = 60L * 24 * 3600 * 1000
    private const val MAX_ALARMS = 400

    private class Planned(val at: Long, val title: String, val text: String)

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(CHANNEL_ID, "Study reminders", NotificationManager.IMPORTANCE_DEFAULT)
            ch.description = "Assignment deadlines, exams and study sessions"
            nm.createNotificationChannel(ch)
        }
    }

    private fun millis(day: LocalDate, minute: Int): Long =
        day.atTime(minute / 60, minute % 60).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun timeText(minute: Int): String =
        LocalTime.of(minute / 60, minute % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

    private fun pending(ctx: Context, code: Int, title: String, text: String): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
            .putExtra("title", title).putExtra("text", text).putExtra("code", code)
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun cancel(ctx: Context, am: AlarmManager, code: Int) {
        val i = Intent(ctx, ReminderReceiver::class.java)
        val p = PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (p != null) {
            am.cancel(p)
            p.cancel()
        }
    }

    @Synchronized
    fun syncAll(ctx: Context) {
        val app = ctx.applicationContext
        val prefs = Prefs.get(app)
        val db = AppDatabase.get(app)
        val am = app.getSystemService(AlarmManager::class.java)
        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        val wanted = LinkedHashMap<Int, Planned>()

        runBlocking {
            val subjects = db.subjects().getAll().associateBy { it.id }
            if (prefs.notifyAssignments.value) {
                for (a in db.assignments().getAll()) {
                    if (a.done) continue
                    val sn = subjects[a.subjectId]?.name ?: "Homework"
                    val due = LocalDate.ofEpochDay(a.dueDay)
                    val base = ASSIGN + (a.id * 4).toInt()
                    wanted[base] = Planned(millis(due, 8 * 60), "Due today: ${a.title}", sn)
                    wanted[base + 1] = Planned(millis(due.minusDays(1), 18 * 60), "Due tomorrow: ${a.title}", sn)
                }
            }
            if (prefs.notifyExams.value) {
                for (e in db.exams().getAll()) {
                    val sn = subjects[e.subjectId]?.name ?: "Exam"
                    val day = LocalDate.ofEpochDay(e.examDay)
                    val base = EXAM + (e.id * 4).toInt()
                    wanted[base] = Planned(millis(day.minusDays(1), 18 * 60), "Exam tomorrow: ${e.title}", "$sn · ${timeText(e.examMinute)}")
                    wanted[base + 1] = Planned(millis(day, e.examMinute) - 3_600_000L, "Exam in 1 hour: ${e.title}", sn)
                }
            }
            if (prefs.notifySessions.value) {
                for (s in db.sessions().getAll()) {
                    val sn = subjects[s.subjectId]?.name ?: "Study"
                    var date = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(s.dayOfWeek)))
                    var at = millis(date, s.startMin) - 600_000L
                    if (at <= now) {
                        date = date.plusWeeks(1)
                        at = millis(date, s.startMin) - 600_000L
                    }
                    wanted[SESSION + (s.id * 4).toInt()] =
                        Planned(at, "Study session: $sn", "Starts at ${timeText(s.startMin)}")
                }
            }
        }

        val chosen = wanted.entries
            .filter { it.value.at > now && it.value.at < now + HORIZON_MS }
            .sortedBy { it.value.at }
            .take(MAX_ALARMS)

        val keep = chosen.map { it.key }.toSet()
        for (code in prefs.scheduledCodes()) if (code !in keep) cancel(app, am, code)
        for ((code, p) in chosen) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, p.at, pending(app, code, p.title, p.text))
        }
        prefs.saveScheduledCodes(keep)
    }

    fun show(ctx: Context, code: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(code, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: return
        val text = intent.getStringExtra("text") ?: ""
        val code = intent.getIntExtra("code", 0)
        Reminders.show(context, code, title, text)
        // Re-plan (this schedules next week's study session reminder).
        val result = goAsync()
        thread {
            try {
                Reminders.syncAll(context.applicationContext)
            } finally {
                result.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        thread {
            try {
                Reminders.syncAll(context.applicationContext)
            } finally {
                result.finish()
            }
        }
    }
}
