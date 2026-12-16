package com.example.studymate.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SignInPurplePrimary = Color(0xFF8A00FF)
private val SignInPurpleDark = Color(0xFF6800D6)
private val SignInPurpleSoft = Color(0xFFF3E8FF)
private val SignInPurpleBorder = Color(0xFFDDC6FF)
private val SignInBgTop = Color(0xFFFCF9FF)
private val SignInBgBottom = Color(0xFFF6EEFF)
private val SignInTextPrimary = Color(0xFF14121A)
private val SignInTextSecondary = Color(0xFF6E6A7C)
private val SignInPlaceholderColor = Color(0xFF9C97AA)
private val SignInFieldBg = Color(0xFFFFFFFF)
private val SignInFieldBorder = Color(0xFFE7E1F0)

@Composable
fun SignInScreen(
    isLoading: Boolean = false,
    serverError: String? = null,
    onSignInClick: (email: String, password: String, keepSignedIn: Boolean) -> Unit = { _, _, _ -> },
    onCreateAccountClick: () -> Unit = {},
    onForgotPasswordClick: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var keepSignedIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Ưu tiên lỗi validate trên form, nếu không có thì hiện lỗi từ server (đã được format thân thiện)
    val formattedServerError = remember(serverError) {
        when {
            serverError == null -> null
            serverError.contains("401", ignoreCase = true) ||
            serverError.contains("Unauthorized", ignoreCase = true) ||
            serverError.contains("Invalid email", ignoreCase = true) -> "Wrong password, please try again!"
            else -> serverError
        }
    }
    val shownError = errorMessage ?: formattedServerError

    val isDark = isSystemInDarkTheme()
    val signInBgTop = if (isDark) Color(0xFF121018) else SignInBgTop
    val signInBgBottom = if (isDark) Color(0xFF1E1A26) else SignInBgBottom
    val signInTextPrimary = MaterialTheme.colorScheme.onBackground
    val signInTextSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val signInFieldBg = MaterialTheme.colorScheme.surface
    val signInFieldBorder = MaterialTheme.colorScheme.outline

    Scaffold(
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(signInBgTop, signInBgBottom)
                    )
                )
                .padding(innerPadding)
        ) {
            // Vòng tròn trang trí mờ giống nền trong ảnh
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = SignInPurpleSoft.copy(alpha = 0.65f),
                    radius = 95.dp.toPx(),
                    center = Offset(x = size.width * 0.96f, y = size.height * 0.20f),
                    style = Stroke(width = 34.dp.toPx())
                )
                drawCircle(
                    color = SignInPurpleSoft.copy(alpha = 0.55f),
                    radius = 120.dp.toPx(),
                    center = Offset(x = size.width * 0.08f, y = size.height * 0.96f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Brand Header: Logo StudyMate
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(SignInPurplePrimary, SignInPurpleDark)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = "StudyMate Logo",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "StudyMate",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SignInPurplePrimary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Soft Book Badge
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SignInPurpleSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = null,
                        tint = SignInPurplePrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Welcome Title & Subtitle
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Welcome back",
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = signInTextPrimary
                    )
                    Text(
                        text = "Sign in to continue building better study habits.",
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = signInTextSecondary
                    )
                }

                // Email Field
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Email address",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = signInTextPrimary
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            errorMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "you@example.com",
                                fontSize = 14.sp,
                                color = SignInPlaceholderColor
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                tint = SignInPlaceholderColor,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = signInFieldBg,
                            unfocusedContainerColor = signInFieldBg,
                            focusedBorderColor = SignInPurplePrimary,
                            unfocusedBorderColor = signInFieldBorder,
                            focusedTextColor = signInTextPrimary,
                            unfocusedTextColor = signInTextPrimary,
                            cursorColor = SignInPurplePrimary
                        )
                    )
                }

                // Password Field + Forgot password
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Password",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = signInTextPrimary
                        )
                        Text(
                            text = "Forgot password?",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SignInPurplePrimary,
                            modifier = Modifier.clickable(onClick = onForgotPasswordClick)
                        )
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Enter your password",
                                fontSize = 14.sp,
                                color = SignInPlaceholderColor
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = SignInPlaceholderColor,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = SignInPlaceholderColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = signInFieldBg,
                            unfocusedContainerColor = signInFieldBg,
                            focusedBorderColor = SignInPurplePrimary,
                            unfocusedBorderColor = signInFieldBorder,
                            focusedTextColor = signInTextPrimary,
                            unfocusedTextColor = signInTextPrimary,
                            cursorColor = SignInPurplePrimary
                        )
                    )
                }

                // Keep me signed in
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { keepSignedIn = !keepSignedIn },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = keepSignedIn,
                        onCheckedChange = { keepSignedIn = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = SignInPurplePrimary,
                            uncheckedColor = SignInPlaceholderColor,
                            checkmarkColor = Color.White
                        )
                    )
                    Text(
                        text = "Keep me signed in",
                        fontSize = 14.sp,
                        color = signInTextSecondary
                    )
                }

                if (shownError != null) {
                    Text(
                        text = shownError,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFD93025)
                    )
                }

                // Primary Button: Sign In
                Button(
                    onClick = {
                        when {
                            email.isBlank() -> errorMessage = "Please enter your email address."
                            password.isBlank() -> errorMessage = "Please enter your password."
                            else -> onSignInClick(email.trim(), password, keepSignedIn)
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignInPurplePrimary,
                        contentColor = Color.White,
                        disabledContainerColor = SignInPurplePrimary.copy(alpha = 0.6f),
                        disabledContentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Text(
                        text = if (isLoading) "Signing in..." else "Sign In",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Secondary Button: Create an account
                OutlinedButton(
                    onClick = onCreateAccountClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, SignInPurpleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = signInFieldBg,
                        contentColor = SignInPurplePrimary
                    )
                ) {
                    Text(
                        text = "Create an account",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Privacy Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircleOutline,
                        contentDescription = null,
                        tint = SignInPurplePrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Your data is private and securely protected",
                        fontSize = 12.sp,
                        color = SignInTextSecondary
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SignInScreenPreview() {
    MaterialTheme {
        SignInScreen()
    }
}