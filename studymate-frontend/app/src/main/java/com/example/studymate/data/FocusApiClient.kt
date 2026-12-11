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

data class FocusSessionDto(
    val sessionId: String,
    val targetType: String,
    val targetId: String?,
    val targetTitle: String,
    val subjectId: String?,
    val subjectName: String?,
    val plannedMinutes: Int,
    val actualSeconds: Int,
    val backgroundSound: String,
    val status: String,
    val localDate: String?,
    val completedAt: String?
)

data class SubjectFocusSummaryDto(
    val subjectId: String?,
    val subjectName: String,
    val totalSeconds: Int,
    val totalMinutes: Int,
    val sessionCount: Int
)

data class FocusHistoryResponseDto(
    val totalSessions: Int,
    val totalSeconds: Int,
    val totalMinutes: Int,
    val bySubject: List<SubjectFocusSummaryDto>,
    val sessions: List<FocusSessionDto>
)

object FocusApiClient {
    private const val BASE_URL = "https://studymate-jwx2.onrender.com"

    suspend fun saveSession(
        token: String,
        targetType: String,
        targetId: String?,
        targetTitle: String,
        plannedMinutes: Int,
        actualSeconds: Int,
        backgroundSound: String,
        status: String = "COMPLETED",
        localDate: String = LocalDate.now().toString(),
        subjectId: String? = null,
        subjectName: String? = null
    ): Result<FocusSessionDto> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("targetType", targetType.lowercase())
            if (!targetId.isNullOrBlank()) put("targetId", targetId)
            put("targetTitle", targetTitle.trim())
            if (!subjectId.isNullOrBlank()) put("subjectId", subjectId)
            if (!subjectName.isNullOrBlank()) put("subjectName", subjectName.trim())
            put("plannedMinutes", plannedMinutes)
            put("actualSeconds", actualSeconds)
            put("backgroundSound", backgroundSound)
            put("status", status)
            put("localDate", localDate)
        }
        request(
            method = "POST",
            path = "/api/focus/sessions",
            token = token,
            body = payload.toString()
        ).mapCatching { raw ->
            val obj = JSONObject(raw).optJSONObject("session") ?: JSONObject(raw)
            parseSession(obj)
        }
    }

    suspend fun listSessions(token: String, limit: Int = 20): Result<FocusHistoryResponseDto> =
        withContext(Dispatchers.IO) {
            request(
                method = "GET",
                path = "/api/focus/sessions?limit=$limit",
                token = token,
                body = null
            ).mapCatching { raw ->
                val root = JSONObject(raw)
                val arr = root.optJSONArray("sessions") ?: JSONArray()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(parseSession(obj))
                    }
                }
                val bySubjectArr = root.optJSONArray("bySubject") ?: JSONArray()
                val subjectSummaries = buildList {
                    for (i in 0 until bySubjectArr.length()) {
                        val obj = bySubjectArr.optJSONObject(i) ?: continue
                        add(
                            SubjectFocusSummaryDto(
                                subjectId = if (obj.isNull("subjectId")) null else obj.optString("subjectId"),
                                subjectName = obj.optString("subjectName", ""),
                                totalSeconds = obj.optInt("totalSeconds", 0),
                                totalMinutes = obj.optInt("totalMinutes", 0),
                                sessionCount = obj.optInt("sessionCount", 0)
                            )
                        )
                    }
                }
                FocusHistoryResponseDto(
                    totalSessions = root.optInt("totalSessions", items.size),
                    totalSeconds = root.optInt("totalSeconds", 0),
                    totalMinutes = root.optInt("totalMinutes", 0),
                    bySubject = subjectSummaries,
                    sessions = items
                )
            }
        }

    private fun parseSession(obj: JSONObject): FocusSessionDto = FocusSessionDto(
        sessionId = obj.optString("sessionId", ""),
        targetType = obj.optString("targetType", "subject"),
        targetId = if (obj.isNull("targetId")) null else obj.optString("targetId"),
        targetTitle = obj.optString("targetTitle", ""),
        subjectId = if (obj.isNull("subjectId")) null else obj.optString("subjectId"),
        subjectName = if (obj.isNull("subjectName")) null else obj.optString("subjectName"),
        plannedMinutes = obj.optInt("plannedMinutes", 25),
        actualSeconds = obj.optInt("actualSeconds", 0),
        backgroundSound = obj.optString("backgroundSound", "None"),
        status = obj.optString("status", "COMPLETED"),
        localDate = if (obj.isNull("localDate")) null else obj.optString("localDate"),
        completedAt = if (obj.isNull("completedAt")) null else obj.optString("completedAt")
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