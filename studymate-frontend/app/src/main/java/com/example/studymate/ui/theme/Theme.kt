package com.example.studymate.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val StudyMatePurplePrimary = Color(0xFF8A00FF)
val StudyMatePurpleDark = Color(0xFF6B00D7)
val StudyMatePurpleLight = Color(0xFFF3E8FF)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFB066FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A0099),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFFD0BCFF),
    onSecondary = Color(0xFF381E72),
    background = Color(0xFF121018),
    onBackground = Color(0xFFF4F0FA),
    surface = Color(0xFF1E1A26),
    onSurface = Color(0xFFF4F0FA),
    surfaceVariant = Color(0xFF2D2738),
    onSurfaceVariant = Color(0xFFD0C9DB),
    outline = Color(0xFF494354)
)

private val LightColorScheme = lightColorScheme(
    primary = StudyMatePurplePrimary,
    onPrimary = Color.White,
    primaryContainer = StudyMatePurpleLight,
    onPrimaryContainer = StudyMatePurpleDark,
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    background = Color(0xFFFCFAFF),
    onBackground = Color(0xFF14111A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14111A),
    surfaceVariant = Color(0xFFF2ECF8),
    onSurfaceVariant = Color(0xFF7A7587),
    outline = Color(0xFFEAE0FA)
)

@Composable
fun StudyMateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
