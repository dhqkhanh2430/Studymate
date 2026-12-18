package com.example.studymate.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

data class TaskDto(
    val taskId: String,
    val subjectId: String,
    val subjectName: String,
    val colorHex: String,
    val title: String,
    val dueDate: String,
    val note: String?,
    val priority: String,
    val isCompleted: Boolean,
    val completedAt: String?,
    val daysRemaining: Int? = null
)

data class TaskCountsDto(
    val overdue: Int = 0,
    val within1Week: Int = 0,
    val within2Weeks: Int = 0,
    val moreThan2Weeks: Int = 0
)

data class UpcomingTasksResponseDto(
    val localDate: String,
    val counts: TaskCountsDto,
    val overdue: List<TaskDto>,
    val within1Week: List<TaskDto>,
    val within2Weeks: List<TaskDto>,
    val moreThan2Weeks: List<TaskDto>
)

object TaskApiClient {
    private val BASE_URL = ApiConfig.BASE_URL

    suspend fun listTasks(token: String, subjectId: String? = null): Result<List<TaskDto>> =
        withContext(Dispatchers.IO) {
            val query = if (!subjectId.isNullOrBlank()) "?subjectId=$subjectId" else ""
            request(method = "GET", path = "/api/tasks$query", token = token, body = null)
                .mapCatching { raw ->
                    val root = JSONObject(raw)
                    val arr = root.optJSONArray("tasks") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(parseTask(obj))
                        }
                    }
                }
        }

    suspend fun getUpcomingTasks(
        token: String,
        localDate: String = LocalDate.now().toString()
    ): Result<UpcomingTasksResponseDto> = withContext(Dispatchers.IO) {
        request(method = "GET", path = "/api/tasks/upcoming?localDate=$localDate", token = token, body = null)
            .mapCatching { raw ->
                val root = JSONObject(raw)
                val countsObj = root.optJSONObject("counts") ?: JSONObject()
                val counts = TaskCountsDto(
                    overdue = countsObj.optInt("overdue", 0),
                    within1Week = countsObj.optInt("within1Week", 0),
                    within2Weeks = countsObj.optInt("within2Weeks", 0),
                    moreThan2Weeks = countsObj.optInt("moreThan2Weeks", 0)
                )

                fun parseTaskList(key: String): List<TaskDto> {
                    val arr = root.optJSONArray(key) ?: JSONArray()
                    return buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(parseTask(obj))
                        }
                    }
                }

                UpcomingTasksResponseDto(
                    localDate = root.optString("localDate", localDate),
                    counts = counts,
                    overdue = parseTaskList("overdue"),
                    within1Week = parseTaskList("within1Week"),
                    within2Weeks = parseTaskList("within2Weeks"),
                    moreThan2Weeks = parseTaskList("moreThan2Weeks")
                )
            }
    }

    suspend fun createTask(
        token: String,
        subjectId: String,
        title: String,
        dueDate: String,
        dueAt: String? = null,
        note: String? = null,
        priority: String = "medium"
    ): Result<TaskDto> = withContext(Dispatchers.IO) {
        val cleanDueDate = dueDate.trim().split(" ", "T").firstOrNull()?.trim() ?: dueDate.trim()
        val payload = JSONObject().apply {
            put("subjectId", subjectId)
            put("title", title.trim())
            put("dueDate", cleanDueDate)
            if (!dueAt.isNullOrBlank()) put("dueAt", dueAt.trim())
            if (!note.isNullOrBlank()) put("note", note.trim())
            put("priority", priority.lowercase())
        }
        request(method = "POST", path = "/api/tasks", token = token, body = payload.toString())
            .mapCatching { raw ->
                val taskObj = JSONObject(raw).optJSONObject("task") ?: JSONObject(raw)
                parseTask(taskObj)
            }
    }

    suspend fun updateTask(
        token: String,
        taskId: String,
        title: String? = null,
        subjectId: String? = null,
        dueDate: String? = null,
        dueAt: String? = null,
        note: String? = null,
        priority: String? = null,
        isCompleted: Boolean? = null
    ): Result<TaskDto> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            if (title != null) put("title", title.trim())
            if (subjectId != null) put("subjectId", subjectId)
            if (dueDate != null) put("dueDate", dueDate.trim())
            if (!dueAt.isNullOrBlank()) put("dueAt", dueAt.trim())
            if (note != null) put("note", note.trim())
            if (priority != null) put("priority", priority.lowercase())
            if (isCompleted != null) put("isCompleted", isCompleted)
        }
        request(method = "PATCH", path = "/api/tasks/$taskId", token = token, body = payload.toString())
            .mapCatching { raw ->
                val taskObj = JSONObject(raw).optJSONObject("task") ?: JSONObject(raw)
                parseTask(taskObj)
            }
    }

    suspend fun toggleTask(token: String, taskId: String): Result<TaskDto> =
        withContext(Dispatchers.IO) {
            request(method = "PATCH", path = "/api/tasks/$taskId/toggle", token = token, body = null)
                .mapCatching { raw ->
                    val taskObj = JSONObject(raw).optJSONObject("task") ?: JSONObject(raw)
                    parseTask(taskObj)
                }
        }

    suspend fun deleteTask(token: String, taskId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            request(method = "DELETE", path = "/api/tasks/$taskId", token = token, body = null)
                .mapCatching { }
        }

    private fun parseTask(obj: JSONObject): TaskDto = TaskDto(
        taskId = obj.optString("taskId", ""),
        subjectId = obj.optString("subjectId", ""),
        subjectName = obj.optString("subjectName", ""),
        colorHex = obj.optString("colorHex", "#4F46E5"),
        title = obj.optString("title", ""),
        dueDate = obj.optString("dueDate", ""),
        note = if (obj.isNull("note")) null else obj.optString("note"),
        priority = obj.optString("priority", "medium"),
        isCompleted = obj.optBoolean("isCompleted", false),
        completedAt = if (obj.isNull("completedAt")) null else obj.optString("completedAt"),
        daysRemaining = if (obj.has("daysRemaining")) obj.optInt("daysRemaining") else null
    )

    private fun request(
        method: String,
        path: String,
        token: String,
        body: String?
    ): Result<String> {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(BASE_URL + path)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 25_000
                readTimeout = 25_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/json")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
            }

            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body)
                    writer.flush()
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val rawBody = stream?.let { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (code in 200..299) {
                Result.success(rawBody)
            } else {
                Result.failure(Exception("HTTP $code: $rawBody"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}
