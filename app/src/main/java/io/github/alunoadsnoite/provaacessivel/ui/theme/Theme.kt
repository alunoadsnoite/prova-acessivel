package io.github.alunoadsnoite.provaacessivel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Identidade da família TEA aplicada ao Prova Acessível.
 *
 * Referências reais dos apps do Valdenor:
 * - ícones TEA: fundo azul-marinho profundo e infinito em gradiente arco-íris;
 * - TEA Autonomia: superfícies calmas, cartões arredondados, ações grandes de
 *   largura total, espaçamento generoso e uma ação principal por vez;
 * - TEA Sensorial: canvas claro esverdeado / canvas escuro profundo, destaque
 *   verde-azulado e texto sempre sobre superfície sólida;
 * - TEA Fala: Material 3 e cartões bem arredondados.
 *
 * O gradiente é apenas decorativo (faixas e detalhes sem texto). Todo texto
 * fica sobre cor sólida com contraste WCAG AA ou superior.
 */
object TeaFamilyBrand {
    val Navy = Color(0xFF00026C)
    val NavyDeep = Color(0xFF01033E)
    val OnNavy = Color.White
    val OnNavyMuted = Color(0xFFDDE8FF)
    val NavIndicator = Color(0xFF2F6B5F)

    val RainbowBrush: Brush = Brush.horizontalGradient(
        listOf(
            Color(0xFFFFD60A),
            Color(0xFF35D07F),
            Color(0xFF00B7EB),
            Color(0xFF315CFF),
            Color(0xFF8B3DFF),
            Color(0xFFFF3FA4)
        )
    )
}

// Claro: canvas do TEA Sensorial + navy/violeta da família nos destaques.
private val LightColors = lightColorScheme(
    primary = Color(0xFF123B7A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF071B3D),
    secondary = Color(0xFF2F6B5F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EFEA),
    onSecondaryContainer = Color(0xFF12362E),
    tertiary = Color(0xFF5B4BC4),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE7E2FF),
    onTertiaryContainer = Color(0xFF24165F),
    error = Color(0xFF9B2C2C),
    onError = Color.White,
    errorContainer = Color(0xFFFBE3E0),
    onErrorContainer = Color(0xFF5F1712),
    background = Color(0xFFF5F8F7),
    onBackground = Color(0xFF1B2A33),
    surface = Color(0xFFF5F8F7),
    onSurface = Color(0xFF1B2A33),
    surfaceVariant = Color(0xFFE3EFEA),
    onSurfaceVariant = Color(0xFF334A52),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEFF5F2),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEAF1EE),
    surfaceContainerHighest = Color(0xFFE0EAE6),
    outline = Color(0xFF5C7470),
    outlineVariant = Color(0xFFC6D5D0)
)

// Escuro: profundidade do TEA Autonomia/Sensorial, sem preto puro e sem
// cores agressivas. O navy aparece nos cabeçalhos e na navegação.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF9FC2FF),
    onPrimary = Color(0xFF071B3D),
    primaryContainer = Color(0xFF173F7D),
    onPrimaryContainer = Color(0xFFE3EDFF),
    secondary = Color(0xFF8FD3C1),
    onSecondary = Color(0xFF10231E),
    secondaryContainer = Color(0xFF1D4A40),
    onSecondaryContainer = Color(0xFFD8F3EA),
    tertiary = Color(0xFFC9BFFF),
    onTertiary = Color(0xFF2A1B69),
    tertiaryContainer = Color(0xFF46348F),
    onTertiaryContainer = Color(0xFFECE7FF),
    error = Color(0xFFFFB4A8),
    onError = Color(0xFF5F1712),
    errorContainer = Color(0xFF7A2A22),
    onErrorContainer = Color(0xFFFFE3DE),
    background = Color(0xFF10141F),
    onBackground = Color(0xFFF0F3F8),
    surface = Color(0xFF10141F),
    onSurface = Color(0xFFF0F3F8),
    surfaceVariant = Color(0xFF26324A),
    onSurfaceVariant = Color(0xFFD7E1F2),
    surfaceContainerLowest = Color(0xFF0B0F18),
    surfaceContainerLow = Color(0xFF171D2B),
    surfaceContainer = Color(0xFF1D2536),
    surfaceContainerHigh = Color(0xFF252F45),
    surfaceContainerHighest = Color(0xFF2E3A55),
    outline = Color(0xFF93A4C4),
    outlineVariant = Color(0xFF3A4763)
)

// Cartões e botões grandes e arredondados, como nos apps TEA.
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
    titleMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
)

@Composable
fun ProvaAcessivelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
