package it.casachiara.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SpesaFissaColorScheme = lightColorScheme(
    primary = Color(0xFF2F6F64),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7F0ED),
    onPrimaryContainer = Color(0xFF25574F),
    secondary = Color(0xFF6F5E7C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7F0ED),
    onSecondaryContainer = Color(0xFF25574F),
    tertiary = Color(0xFFA87532),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF7F0DF),
    onTertiaryContainer = Color(0xFF806128),
    background = Color(0xFFF6F7F4),
    onBackground = Color(0xFF24313A),
    surface = Color.White,
    onSurface = Color(0xFF24313A),
    surfaceVariant = Color(0xFFF2F6F3),
    onSurfaceVariant = Color(0xFF5F6F66),
    outline = Color(0xFFE6EAE4),
    outlineVariant = Color(0xFFD8DED7),
    error = Color(0xFFA94F47),
    onError = Color.White,
    errorContainer = Color(0xFFF8EAE5),
    onErrorContainer = Color(0xFF93413B)
)

private val SpesaFissaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF9BD4C5),
    onPrimary = Color(0xFF10251F),
    primaryContainer = Color(0xFF244A40),
    onPrimaryContainer = Color(0xFFD7F2E8),
    secondary = Color(0xFFD0BDE0),
    onSecondary = Color(0xFF2B2133),
    secondaryContainer = Color(0xFF45384F),
    onSecondaryContainer = Color(0xFFEADDF2),
    tertiary = Color(0xFFE7C88F),
    onTertiary = Color(0xFF352611),
    tertiaryContainer = Color(0xFF4A3B24),
    onTertiaryContainer = Color(0xFFF5E7C8),
    background = Color(0xFF121916),
    onBackground = Color(0xFFE1EAE3),
    surface = Color(0xFF1B2520),
    onSurface = Color(0xFFE1EAE3),
    surfaceVariant = Color(0xFF26342D),
    onSurfaceVariant = Color(0xFFB7C8BC),
    outline = Color(0xFF3B4A41),
    outlineVariant = Color(0xFF334139),
    error = Color(0xFFF2B8B0),
    onError = Color(0xFF4A1F1A),
    errorContainer = Color(0xFF532D28),
    onErrorContainer = Color(0xFFF9DEDA)
)

private val SpesaFissaTypography = Typography(
    headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
)

private val SpesaFissaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

internal val LocalSpesaFissaDarkTheme = staticCompositionLocalOf { false }

@Composable
fun SpesaFissaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalSpesaFissaDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) SpesaFissaDarkColorScheme else SpesaFissaColorScheme,
            typography = SpesaFissaTypography,
            shapes = SpesaFissaShapes,
            content = content
        )
    }
}
