package com.example.studymate.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

data class TaskSummaryAnalyticsDto(
    val totalTasks: Int = 0,
    val completedTasks: Int = 0,
    val pendingTasks: Int = 0,
    val onTimeTasks: Int = 0,
    val lateTasks: Int = 0,
    val completionRate: Double = 0.0,
    val onTimeRate: Double = 0.0
)

data class SubjectAnalyticsDto(
    val subjectId: String,
    val subjectName: String,
    val colorHex: String,
    val totalTasks: Int,
    val completedTasks: Int,
    val pendingTasks: Int,
    val completionRate: Double
)

data class TaskAnalyticsResponseDto(
    val period: String,
    val fromDate: String?,
    val summary: TaskSummaryAnalyticsDto,
    val bySubject: List<SubjectAnalyticsDto>
)

object AnalyticsApiClient {
    private const val BASE_URL = "https://studymate-jwx2.onrender.com"

    suspend fun getTaskAnalytics(
        token: String,
        period: String = "all", // "week", "month", "semester", "all"
        localDate: String = LocalDate.now().toString()
    ): Result<TaskAnalyticsResponseDto> =
        withContext(Dispatchers.IO) {
            request(
                method = "GET",
                path = "/api/analytics/tasks?period=$period&localDate=$localDate",
                token = token,
                body = null
            ).mapCatching { raw ->
                val root = JSONObject(raw)
                val summaryObj = root.optJSONObject("summary") ?: JSONObject()
                val summary = TaskSummaryAnalyticsDto(
                    totalTasks = summaryObj.optInt("totalTasks", 0),
                    completedTasks = summaryObj.optInt("completedTasks", 0),
                    pendingTasks = summaryObj.optInt("pendingTasks", 0),
                    onTimeTasks = summaryObj.optInt("onTimeTasks", 0),
                    lateTasks = summaryObj.optInt("lateTasks", 0),
                    completionRate = summaryObj.optDouble("completionRate", 0.0),
                    onTimeRate = summaryObj.optDouble("onTimeRate", 0.0)
                )

                val subArr = root.optJSONArray("bySubject") ?: JSONArray()
                val bySubject = buildList {
                    for (i in 0 until subArr.length()) {
                        val obj = subArr.optJSONObject(i) ?: continue
                        add(
                            SubjectAnalyticsDto(
                                subjectId = obj.optString("subjectId", ""),
                                subjectName = obj.optString("subjectName", "Unknown"),
                                colorHex = obj.optString("colorHex", "#4F46E5"),
                                totalTasks = obj.optInt("totalTasks", 0),
                                completedTasks = obj.optInt("completedTasks", 0),
                                pendingTasks = obj.optInt("pendingTasks", 0),
                                completionRate = obj.optDouble("completionRate", 0.0)
                            )
                        )
                    }
                }

                TaskAnalyticsResponseDto(
                    period = root.optString("period", period),
                    fromDate = if (root.isNull("fromDate")) null else root.optString("fromDate"),
                    summary = summary,
                    bySubject = bySubject
                )
            }
        }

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
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val rawBody = stream?.let { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (code in 200..299) {
                Result.success(rawBody)
            } else {
                val cleanErr = try {
                    JSONObject(rawBody).optString("detail", rawBody)
                } catch (_: Exception) {
                    rawBody
                }
                Result.failure(Exception(cleanErr.ifBlank { "HTTP $code" }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}
