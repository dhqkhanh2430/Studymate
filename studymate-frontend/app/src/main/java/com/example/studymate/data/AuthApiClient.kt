package com.example.studymate.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

object AuthApiClient {
    private const val BASE_URL = "https://studymate-jwx2.onrender.com"
///https://studymate-jwx2.onrender.com

    suspend fun register(
        email: String,
        username: String,
        password: String,
        fullName: String = username,
        localDate: String = LocalDate.now().toString()
    ): Result<String> {
        val payload = JSONObject().apply {
            put("email", email)
            put("username", username)
            put("password", password)
            put("fullName", fullName.ifBlank { username })
            put("localDate", localDate)
        }
        return postJson("/api/auth/register", payload)
    }

    suspend fun login(
        identifier: String,
        password: String,
        localDate: String = LocalDate.now().toString()
    ): Result<String> {
        val payload = JSONObject().apply {
            put("identifier", identifier)
            put("password", password)
            put("localDate", localDate)
        }
        return postJson("/api/auth/login", payload)
    }

    suspend fun validateSession(token: String): Result<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL("$BASE_URL/api/auth/session")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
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

            val prettyBody = try {
                JSONObject(rawBody).toString(2)
            } catch (_: Exception) {
                rawBody
            }

            if (code in 200..299) {
                Result.success(prettyBody)
            } else {
                Result.failure(Exception("HTTP $code: $prettyBody"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private suspend fun postJson(path: String, payload: JSONObject): Result<String> =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(BASE_URL + path)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 25_000
                    readTimeout = 25_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                }

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val rawBody = stream?.let { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
                }.orEmpty()

                val prettyBody = try {
                    JSONObject(rawBody).toString(2)
                } catch (_: Exception) {
                    rawBody
                }

                if (code in 200..299) {
                    Result.success(prettyBody)
                } else if (code == 401) {
                    Result.failure(Exception("Wrong password, please try again!"))
                } else {
                    Result.failure(Exception("HTTP $code: $prettyBody"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }

    suspend fun logout(token: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL("$BASE_URL/api/auth/logout")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("HTTP $code"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }
}
