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

data class ClassDto(
    val classId: String,
    val subjectId: String,
    val subjectName: String,
    val colorHex: String,
    val className: String,
    val time: String,
    val daysOfWeek: List<Int>,
    val repeatWeekly: Boolean,
    val createdAt: String? = null
)

object ClassApiClient {
    private const val BASE_URL = "https://studymate-jwx2.onrender.com"

    suspend fun listClasses(token: String, subjectId: String? = null): Result<List<ClassDto>> =
        withContext(Dispatchers.IO) {
            val query = if (!subjectId.isNullOrBlank()) "?subjectId=$subjectId" else ""
            request(method = "GET", path = "/api/classes$query", token = token, body = null)
                .mapCatching { raw ->
                    val root = JSONObject(raw)
                    val arr = root.optJSONArray("classes") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(parseClass(obj))
                        }
                    }
                }
        }

    suspend fun createClass(
        token: String,
        subjectId: String,
        className: String,
        time: String,
        daysOfWeek: List<Int>,
        repeatWeekly: Boolean = true
    ): Result<ClassDto> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("subjectId", subjectId)
            put("className", className.trim())
            put("time", time.trim())
            put("daysOfWeek", JSONArray(daysOfWeek.sorted()))
            put("repeatWeekly", repeatWeekly)
        }
        request(method = "POST", path = "/api/classes", token = token, body = payload.toString())
            .mapCatching { raw ->
                val classObj = JSONObject(raw).optJSONObject("class") ?: JSONObject(raw)
                parseClass(classObj)
            }
    }

    suspend fun deleteClass(token: String, classId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            request(method = "DELETE", path = "/api/classes/$classId", token = token, body = null)
                .mapCatching { }
        }

    private fun parseClass(obj: JSONObject): ClassDto {
        val daysArr = obj.optJSONArray("daysOfWeek") ?: JSONArray()
        val days = buildList {
            for (i in 0 until daysArr.length()) {
                add(daysArr.optInt(i))
            }
        }
        return ClassDto(
            classId = obj.optString("classId", ""),
            subjectId = obj.optString("subjectId", ""),
            subjectName = obj.optString("subjectName", ""),
            colorHex = obj.optString("colorHex", "#4F46E5"),
            className = obj.optString("className", ""),
            time = obj.optString("time", ""),
            daysOfWeek = days,
            repeatWeekly = obj.optBoolean("repeatWeekly", true),
            createdAt = if (obj.isNull("createdAt")) null else obj.optString("createdAt")
        )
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
