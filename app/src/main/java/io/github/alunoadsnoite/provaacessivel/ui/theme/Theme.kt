package io.github.alunoadsnoite.provaacessivel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Azul escuro sobre branco: contraste acima de WCAG AA para texto normal.
private val LightColors = lightColorScheme(
    primary = Color(0xFF0B4F8A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EAF8),
    onPrimaryContainer = Color(0xFF062F52),
    secondary = Color(0xFF1B6B3A),
    onSecondary = Color.White,
    error = Color(0xFFB3261E),
    onError = Color.White,
    background = Color.White,
    onBackground = Color(0xFF111111),
    surface = Color.White,
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFE8EEF4),
    onSurfaceVariant = Color(0xFF24313D)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FC7F2),
    onPrimary = Color(0xFF062F52),
    primaryContainer = Color(0xFF0B4F8A),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF8FD6A8),
    onSecondary = Color(0xFF0B3520),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    background = Color(0xFF101418),
    onBackground = Color(0xFFF2F5F8),
    surface = Color(0xFF101418),
    onSurface = Color(0xFFF2F5F8),
    surfaceVariant = Color(0xFF24313D),
    onSurfaceVariant = Color(0xFFD6EAF8)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
    titleMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
)

@Composable
fun ProvaAcessivelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
