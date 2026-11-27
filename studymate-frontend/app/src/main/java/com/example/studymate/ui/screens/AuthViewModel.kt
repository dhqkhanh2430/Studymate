package com.example.studymate.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studymate.data.AuthApiClient
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AuthViewModel : ViewModel() {
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    private fun today() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            loading = true
            error = null
            val result = AuthApiClient.login(email, password, today())
            loading = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                val rawError = result.exceptionOrNull()?.message.orEmpty()
                error = if (rawError.contains("401", ignoreCase = true) ||
                    rawError.contains("Unauthorized", ignoreCase = true) ||
                    rawError.contains("Invalid email", ignoreCase = true)
                ) {
                    "Wrong password, please try again!"
                } else {
                    rawError.ifBlank { "Login failed" }
                }
            }
        }
    }

    fun register(
        email: String, username: String, password: String, fullName: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            loading = true
            error = null
            val result = AuthApiClient.register(email, username, password, fullName, today())
            loading = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                error = result.exceptionOrNull()?.message ?: "Registration failed"
            }
        }
    }
}