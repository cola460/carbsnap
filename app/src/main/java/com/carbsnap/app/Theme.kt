package com.carbsnap.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class CarbColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val text: Color,
    val muted: Color,
    val outline: Color,
    val blue: Color,
    val blueStrong: Color,
    val purple: Color,
    val pink: Color,
    val yellow: Color,
    val button: Color,
    val onButton: Color
)

private val DarkCarbColors = CarbColors(
    isDark = true,
    background = Color(0xFF131314),
    surface = Color(0xFF1E1F20),
    surfaceVariant = Color(0xFF2A2B2D),
    text = Color(0xFFE3E3E3),
    muted = Color(0xFFA8A8A8),
    outline = Color(0xFF444746),
    blue = Color(0xFF8AB4F8),
    blueStrong = Color(0xFF4285F4),
    purple = Color(0xFF9B72CB),
    pink = Color(0xFFD96570),
    yellow = Color(0xFFF2A600),
    button = Color(0xFF1A3A5C),
    onButton = Color(0xFFD3E3FD)
)

private val LightCarbColors = CarbColors(
    isDark = false,
    background = Color(0xFFF7F8FC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEF1F8),
    text = Color(0xFF1B1C1E),
    muted = Color(0xFF5F6368),
    outline = Color(0xFFDADCE0),
    blue = Color(0xFF0B57D0),
    blueStrong = Color(0xFF1A73E8),
    purple = Color(0xFF6B4FBB),
    pink = Color(0xFFB3265E),
    yellow = Color(0xFFB26A00),
    button = Color(0xFFD3E3FD),
    onButton = Color(0xFF0B57D0)
)

val LocalCarbColors = staticCompositionLocalOf { DarkCarbColors }

val GeminiBackground: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.background

val GeminiSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.surface

val GeminiSurfaceVariant: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.surfaceVariant

val GeminiText: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.text

val GeminiMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.muted

val GeminiOutline: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.outline

val GeminiBlue: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.blue

val GeminiBlueStrong: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.blueStrong

val GeminiPurple: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.purple

val GeminiPink: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.pink

val GeminiYellow: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.yellow

val GeminiButton: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.button

val OnGeminiButton: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalCarbColors.current.onButton

val GeminiRangeGradient: Brush
    @Composable
    @ReadOnlyComposable
    get() = with(LocalCarbColors.current) {
        Brush.horizontalGradient(listOf(blueStrong, purple, pink))
    }

private val DarkColors = darkColorScheme(
    primary = DarkCarbColors.blue,
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF1F3A5F),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = DarkCarbColors.purple,
    onSecondary = Color.White,
    secondaryContainer = DarkCarbColors.surfaceVariant,
    onSecondaryContainer = DarkCarbColors.text,
    tertiary = DarkCarbColors.yellow,
    onTertiary = Color(0xFF3F2E00),
    background = DarkCarbColors.background,
    onBackground = DarkCarbColors.text,
    surface = DarkCarbColors.surface,
    onSurface = DarkCarbColors.text,
    surfaceVariant = DarkCarbColors.surfaceVariant,
    onSurfaceVariant = DarkCarbColors.muted,
    outline = DarkCarbColors.outline,
    outlineVariant = Color(0xFF2F3033),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

private val LightColors = lightColorScheme(
    primary = LightCarbColors.blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = LightCarbColors.purple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE7F6),
    onSecondaryContainer = Color(0xFF2A1A4A),
    tertiary = LightCarbColors.yellow,
    onTertiary = Color.White,
    background = LightCarbColors.background,
    onBackground = LightCarbColors.text,
    surface = LightCarbColors.surface,
    onSurface = LightCarbColors.text,
    surfaceVariant = LightCarbColors.surfaceVariant,
    onSurfaceVariant = LightCarbColors.muted,
    outline = LightCarbColors.outline,
    outlineVariant = Color(0xFFE8EAED),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF8C1D18)
)

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 88.sp,
        lineHeight = 92.sp,
        letterSpacing = (-2).sp
    ),
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun CarbSnapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkCarbColors else LightCarbColors
    val colorScheme = if (darkTheme) DarkColors else LightColors

    CompositionLocalProvider(LocalCarbColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
