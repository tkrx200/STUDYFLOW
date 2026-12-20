package com.tkrx200.studyflow.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class BackupData(
    val subjects: List<Subject>,
    val assignments: List<Assignment>,
    val exams: List<Exam>,
    val topics: List<ExamTopic>,
    val sessions: List<StudySession>,
    val logs: List<SessionLog>
)

/** Reads and writes the JSON backup format, validating files before they can touch the database. */
object Backup {
    const val FORMAT = "studyflow-backup"
    const val VERSION = 1

    sealed class Parsed {
        class Ok(val data: BackupData) : Parsed()
        class Error(val message: String) : Parsed()
    }

    fun toJson(d: BackupData): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("subjects", JSONArray().also { arr ->
            d.subjects.forEach {
                arr.put(JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).put("notes", it.notes))
            }
        })
        root.put("assignments", JSONArray().also { arr ->
            d.assignments.forEach {
                arr.put(
                    JSONObject().put("id", it.id).put("subjectId", it.subjectId).put("title", it.title)
                        .put("details", it.details).put("dueDay", it.dueDay).put("priority", it.priority)
                        .put("done", it.done).put("doneDay", it.doneDay ?: JSONObject.NULL)
                )
            }
        })
        root.put("exams", JSONArray().also { arr ->
            d.exams.forEach {
                arr.put(
                    JSONObject().put("id", it.id).put("subjectId", it.subjectId).put("title", it.title)
                        .put("examDay", it.examDay).put("examMinute", it.examMinute)
                )
            }
        })
        root.put("topics", JSONArray().also { arr ->
            d.topics.forEach {
                arr.put(JSONObject().put("id", it.id).put("examId", it.examId).put("title", it.title).put("done", it.done))
            }
        })
        root.put("sessions", JSONArray().also { arr ->
            d.sessions.forEach {
                arr.put(
                    JSONObject().put("id", it.id).put("subjectId", it.subjectId).put("dayOfWeek", it.dayOfWeek)
                        .put("startMin", it.startMin).put("endMin", it.endMin)
                )
            }
        })
        root.put("logs", JSONArray().also { arr ->
            d.logs.forEach {
                arr.put(JSONObject().put("id", it.id).put("sessionId", it.sessionId).put("day", it.day))
            }
        })
        return root.toString(2)
    }

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

    fun parse(text: String): Parsed {
        val root = try {
            JSONObject(text)
        } catch (e: JSONException) {
            return Parsed.Error("This file is not a valid STUDYFLOW backup.")
        }
        if (root.optString("format") != FORMAT) return Parsed.Error("This file is not a STUDYFLOW backup.")
        val version = root.optInt("version", -1)
        if (version < 1) return Parsed.Error("The backup file is damaged (no version number).")
        if (version > VERSION) {
            return Parsed.Error("This backup was made by a newer version of STUDYFLOW. Please update the app and try again.")
        }
        return try {
            val data = BackupData(
                subjects = root.getJSONArray("subjects").objects().map {
                    Subject(it.getLong("id"), it.getString("name"), it.getInt("color"), it.optString("notes", ""))
                },
                assignments = root.getJSONArray("assignments").objects().map {
                    Assignment(
                        id = it.getLong("id"),
                        subjectId = it.getLong("subjectId"),
                        title = it.getString("title"),
                        details = it.optString("details", ""),
                        dueDay = it.getLong("dueDay"),
                        priority = it.getInt("priority"),
                        done = it.getBoolean("done"),
                        doneDay = if (it.isNull("doneDay")) null else it.getLong("doneDay")
                    )
                },
                exams = root.getJSONArray("exams").objects().map {
                    Exam(it.getLong("id"), it.getLong("subjectId"), it.getString("title"), it.getLong("examDay"), it.getInt("examMinute"))
                },
                topics = root.getJSONArray("topics").objects().map {
                    ExamTopic(it.getLong("id"), it.getLong("examId"), it.getString("title"), it.getBoolean("done"))
                },
                sessions = root.getJSONArray("sessions").objects().map {
                    StudySession(it.getLong("id"), it.getLong("subjectId"), it.getInt("dayOfWeek"), it.getInt("startMin"), it.getInt("endMin"))
                },
                logs = root.getJSONArray("logs").objects().map {
                    SessionLog(it.getLong("id"), it.getLong("sessionId"), it.getLong("day"))
                }
            )
            val problem = validate(data)
            if (problem != null) Parsed.Error(problem) else Parsed.Ok(data)
        } catch (e: JSONException) {
            Parsed.Error("The backup file is damaged or incomplete.")
        }
    }

    private fun validate(d: BackupData): String? {
        fun bad(ids: List<Long>) = ids.any { it <= 0 } || ids.size != ids.toSet().size
        if (bad(d.subjects.map { it.id }) || bad(d.assignments.map { it.id }) || bad(d.exams.map { it.id }) ||
            bad(d.topics.map { it.id }) || bad(d.sessions.map { it.id }) || bad(d.logs.map { it.id })
        ) return "The backup contains duplicate or invalid records."

        val subjectIds = d.subjects.map { it.id }.toSet()
        val examIds = d.exams.map { it.id }.toSet()
        val sessionIds = d.sessions.map { it.id }.toSet()

        if (d.subjects.any { it.name.isBlank() }) return "The backup contains a subject without a name."
        if (d.assignments.any { it.subjectId !in subjectIds || it.title.isBlank() || it.priority !in 0..2 }) {
            return "The backup contains invalid assignments."
        }
        if (d.exams.any { it.subjectId !in subjectIds || it.title.isBlank() || it.examMinute !in 0..1439 }) {
            return "The backup contains invalid exams."
        }
        if (d.topics.any { it.examId !in examIds || it.title.isBlank() }) return "The backup contains invalid revision topics."
        if (d.sessions.any {
                it.subjectId !in subjectIds || it.dayOfWeek !in 1..7 ||
                    it.startMin !in 0..1439 || it.endMin !in 1..1440 || it.endMin <= it.startMin
            }
        ) return "The backup contains invalid study sessions."
        if (d.logs.any { it.sessionId !in sessionIds }) return "The backup contains invalid session records."
        return null
    }
}
