package com.example.studymate.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.PersonOutline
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SignUpPurplePrimary = Color(0xFF8A00FF)
private val SignUpPurpleDark = Color(0xFF6800D6)
private val SignUpPurpleSoft = Color(0xFFF3E8FF)
private val SignUpBgTop = Color(0xFFFCF9FF)
private val SignUpBgBottom = Color(0xFFF6EEFF)
private val SignUpTextPrimary = Color(0xFF14121A)
private val SignUpTextSecondary = Color(0xFF6E6A7C)
private val SignUpPlaceholderColor = Color(0xFF9C97AA)
private val SignUpFieldBg = Color(0xFFFFFFFF)
private val SignUpFieldBorder = Color(0xFFE7E1F0)

@Composable
fun SignUpScreen(
    isLoading: Boolean = false,
    serverError: String? = null,
    onSignUpClick: (email: String, username: String, password: String, fullName: String) -> Unit =
        { _, _, _, _ -> },
    onSignInClick: () -> Unit = {},
    onTermsClick: () -> Unit = {},
    onPrivacyClick: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var agreedToTerms by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Ưu tiên lỗi validate trên form, nếu không có thì hiện lỗi từ server
    val shownError = errorMessage ?: serverError

    val isDark = isSystemInDarkTheme()
    val signUpBgTop = if (isDark) Color(0xFF121018) else SignUpBgTop
    val signUpBgBottom = if (isDark) Color(0xFF1E1A26) else SignUpBgBottom
    val signUpTextPrimary = MaterialTheme.colorScheme.onBackground
    val signUpTextSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val signUpFieldBg = MaterialTheme.colorScheme.surface
    val signUpFieldBorder = MaterialTheme.colorScheme.outline

    Scaffold(
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(signUpBgTop, signUpBgBottom)
                    )
                )
                .padding(innerPadding)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = SignUpPurpleSoft.copy(alpha = 0.65f),
                    radius = 95.dp.toPx(),
                    center = Offset(x = size.width * 0.96f, y = size.height * 0.20f),
                    style = Stroke(width = 34.dp.toPx())
                )
                drawCircle(
                    color = SignUpPurpleSoft.copy(alpha = 0.55f),
                    radius = 120.dp.toPx(),
                    center = Offset(x = size.width * 0.08f, y = size.height * 0.96f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Brand Header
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
                                    colors = listOf(SignUpPurplePrimary, SignUpPurpleDark)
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
                        color = SignUpPurplePrimary
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Person-Plus Badge
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SignUpPurpleSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAddAlt,
                        contentDescription = null,
                        tint = SignUpPurplePrimary,
                        modifier = Modifier.size(25.dp)
                    )
                }

                // Title & Subtitle
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Create your account",
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = signUpTextPrimary
                    )
                    Text(
                        text = "Join StudyMate and make every study session count.",
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = signUpTextSecondary
                    )
                }

                // Email address
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Email address",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = signUpTextPrimary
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
                                color = SignUpPlaceholderColor
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                tint = SignUpPlaceholderColor,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = signUpFieldBg,
                            unfocusedContainerColor = signUpFieldBg,
                            focusedBorderColor = SignUpPurplePrimary,
                            unfocusedBorderColor = signUpFieldBorder,
                            focusedTextColor = signUpTextPrimary,
                            unfocusedTextColor = signUpTextPrimary,
                            cursorColor = SignUpPurplePrimary
                        )
                    )
                }

                // Full name
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Full name",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = signUpTextPrimary
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            errorMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Your full name",
                                fontSize = 14.sp,
                                color = SignUpPlaceholderColor
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.PersonOutline,
                                contentDescription = null,
                                tint = SignUpPlaceholderColor,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = signUpFieldBg,
                            unfocusedContainerColor = signUpFieldBg,
                            focusedBorderColor = SignUpPurplePrimary,
                            unfocusedBorderColor = signUpFieldBorder,
                            focusedTextColor = signUpTextPrimary,
                            unfocusedTextColor = signUpTextPrimary,
                            cursorColor = SignUpPurplePrimary
                        )
                    )
                }

                // Username
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Username",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = signUpTextPrimary
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            errorMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Choose a username",
                                fontSize = 14.sp,
                                color = SignUpPlaceholderColor
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.PersonOutline,
                                contentDescription = null,
                                tint = SignUpPlaceholderColor,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = signUpFieldBg,
                            unfocusedContainerColor = signUpFieldBg,
                            focusedBorderColor = SignUpPurplePrimary,
                            unfocusedBorderColor = signUpFieldBorder,
                            focusedTextColor = signUpTextPrimary,
                            unfocusedTextColor = signUpTextPrimary,
                            cursorColor = SignUpPurplePrimary
                        )
                    )
                }

                // Password
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Password",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = signUpTextPrimary
                    )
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
                                text = "Create a strong password",
                                fontSize = 14.sp,
                                color = SignUpPlaceholderColor
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = SignUpPlaceholderColor,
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
                                    tint = SignUpPlaceholderColor,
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
                            focusedContainerColor = signUpFieldBg,
                            unfocusedContainerColor = signUpFieldBg,
                            focusedBorderColor = SignUpPurplePrimary,
                            unfocusedBorderColor = signUpFieldBorder,
                            focusedTextColor = signUpTextPrimary,
                            unfocusedTextColor = signUpTextPrimary,
                            cursorColor = SignUpPurplePrimary
                        )
                    )
                    Text(
                        text = "Use at least 8 characters",
                        fontSize = 12.sp,
                        color = signUpTextSecondary
                    )
                }

                // Terms and Privacy Policy Checkbox
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = agreedToTerms,
                        onCheckedChange = {
                            agreedToTerms = it
                            errorMessage = null
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = SignUpPurplePrimary,
                            uncheckedColor = SignUpPlaceholderColor,
                            checkmarkColor = Color.White
                        )
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 2.dp)
                    ) {
                        Text(
                            text = "I agree to the ",
                            fontSize = 13.sp,
                            color = signUpTextSecondary
                        )
                        Text(
                            text = "Terms",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SignUpPurplePrimary,
                            modifier = Modifier.clickable(onClick = onTermsClick)
                        )
                        Text(
                            text = " and ",
                            fontSize = 13.sp,
                            color = SignUpTextSecondary
                        )
                        Text(
                            text = "Privacy Policy",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SignUpPurplePrimary,
                            modifier = Modifier.clickable(onClick = onPrivacyClick)
                        )
                    }
                }

                if (shownError != null) {
                    Text(
                        text = shownError,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFD93025)
                    )
                }

                // Sign up CTA Button
                Button(
                    onClick = {
                        when {
                            email.isBlank() -> errorMessage = "Please enter your email address."
                            fullName.isBlank() -> errorMessage = "Please enter your full name."
                            username.isBlank() -> errorMessage = "Please choose a username."
                            password.length < 8 -> errorMessage = "Password must be at least 8 characters."
                            !agreedToTerms -> errorMessage = "Please agree to the Terms and Privacy Policy."
                            else -> onSignUpClick(email.trim(), username.trim(), password, fullName.trim())
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignUpPurplePrimary,
                        contentColor = Color.White,
                        disabledContainerColor = SignUpPurplePrimary.copy(alpha = 0.6f),
                        disabledContentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Text(
                        text = if (isLoading) "Creating account..." else "Sign up",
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

                // Already have an account? Sign in
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = signUpTextSecondary)) {
                                append("Already have an account? ")
                            }
                            withStyle(
                                SpanStyle(
                                    color = SignUpPurplePrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("Sign in")
                            }
                        },
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onSignInClick)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                // Security Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircleOutline,
                        contentDescription = null,
                        tint = SignUpPurplePrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Your data is private and securely protected",
                        fontSize = 12.sp,
                        color = SignUpTextSecondary
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SignUpScreenPreview() {
    MaterialTheme {
        SignUpScreen()
    }
}