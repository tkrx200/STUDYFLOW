package com.tkrx200.studyflow.ui

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import com.tkrx200.studyflow.data.Exam

fun shortDate(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()))
fun longDate(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
fun fullDate(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault()))

fun timeText(minute: Int): String =
    LocalTime.of((minute / 60).coerceIn(0, 23), minute % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

fun endTimeText(minute: Int): String = if (minute >= 1440) timeText(1439) else timeText(minute)

fun relativeDay(d: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, d)) {
    0L -> "Today"
    1L -> "Tomorrow"
    -1L -> "Yesterday"
    else -> shortDate(d)
}

fun dayName(dow: Int): String = DayOfWeek.of(dow).getDisplayName(TextStyle.FULL, Locale.getDefault())
fun dayShort(dow: Int): String = DayOfWeek.of(dow).getDisplayName(TextStyle.SHORT, Locale.getDefault())
fun dayNarrow(d: LocalDate): String = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())

fun examTarget(e: Exam): LocalDateTime =
    LocalDate.ofEpochDay(e.examDay).atTime((e.examMinute / 60).coerceIn(0, 23), e.examMinute % 60)

/** Countdown based on the device's local date and time. */
fun countdown(e: Exam, now: LocalDateTime): String {
    val target = examTarget(e)
    if (now.isAfter(target)) {
        return if (target.toLocalDate() == now.toLocalDate()) "Finished today" else "Finished"
    }
    val days = ChronoUnit.DAYS.between(now.toLocalDate(), target.toLocalDate())
    val mins = ChronoUnit.MINUTES.between(now, target)
    return when {
        days >= 2 -> "In $days days"
        days == 1L -> "Tomorrow"
        mins >= 60 -> "In ${mins / 60}h ${mins % 60}m"
        else -> "In ${mins}m"
    }
}

fun greeting(hour: Int): String = when {
    hour < 5 -> "Good evening"
    hour < 12 -> "Good morning"
    hour < 18 -> "Good afternoon"
    else -> "Good evening"
}
