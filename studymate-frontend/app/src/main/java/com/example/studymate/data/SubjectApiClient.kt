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

data class SubjectDto(
    val subjectId: String,
    val name: String,
    val colorHex: String,
    val description: String?,
    val pendingCount: Int,
    val totalCount: Int
)

object SubjectApiClient {
    private const val BASE_URL = "https://studymate-jwx2.onrender.com"
   

    suspend fun listSubjects(token: String): Result<List<SubjectDto>> =
        withContext(Dispatchers.IO) {
            request(method = "GET", path = "/api/subjects", token = token, body = null)
                .mapCatching { raw ->
                    val root = JSONObject(raw)
                    val arr = root.optJSONArray("subjects") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(parseSubject(obj))
                        }
                    }
                }
        }

    suspend fun createSubject(
        token: String,
        name: String,
        colorHex: String = "#4F46E5",
        description: String? = null
    ): Result<SubjectDto> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("name", name.trim())
            put("colorHex", colorHex.uppercase())
            if (!description.isNullOrBlank()) {
                put("description", description.trim())
            }
        }
        request(method = "POST", path = "/api/subjects", token = token, body = payload.toString())
            .mapCatching { raw ->
                val subObj = JSONObject(raw).optJSONObject("subject") ?: JSONObject(raw)
                parseSubject(subObj)
            }
    }

    suspend fun updateSubject(
        token: String,
        subjectId: String,
        name: String? = null,
        colorHex: String? = null,
        description: String? = null
    ): Result<SubjectDto> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            if (name != null) put("name", name.trim())
            if (colorHex != null) put("colorHex", colorHex.uppercase())
            if (description != null) put("description", description.trim())
        }
        request(
            method = "PATCH",
            path = "/api/subjects/$subjectId",
            token = token,
            body = payload.toString()
        ).mapCatching { raw ->
            val subObj = JSONObject(raw).optJSONObject("subject") ?: JSONObject(raw)
            parseSubject(subObj)
        }
    }

    suspend fun deleteSubject(token: String, subjectId: String): Result<Int> =
        withContext(Dispatchers.IO) {
            request(method = "DELETE", path = "/api/subjects/$subjectId", token = token, body = null)
                .mapCatching { raw ->
                    JSONObject(raw).optInt("deletedTasksCount", 0)
                }
        }

    private fun parseSubject(obj: JSONObject): SubjectDto = SubjectDto(
        subjectId = obj.optString("subjectId", ""),
        name = obj.optString("name", ""),
        colorHex = obj.optString("colorHex", "#4F46E5"),
        description = if (obj.isNull("description")) null else obj.optString("description"),
        pendingCount = obj.optInt("pendingCount", 0),
        totalCount = obj.optInt("totalCount", 0)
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