package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val NothingRed = Color(0xFFD71921)
val NothingRedSoft = Color(0xFFFF4D55)
val StatusEmerald = Color(0xFF22C55E)
val StatusAmber = Color(0xFFF59E0B)

val ObsidianBg = Color(0xFF0B0B0D)
val ObsidianSurface = Color(0xFF141418)
val ObsidianSurfaceHigh = Color(0xFF1E1E25)
val ObsidianOutline = Color(0xFF2E2E38)
val ChalkWhite = Color(0xFFF5F5F7)
val MutedGraphite = Color(0xFF9A9AA6)

val PaperBg = Color(0xFFF3F3F0)
val PaperSurface = Color(0xFFFFFFFF)
val PaperSurfaceHigh = Color(0xFFE9E9E4)
val PaperOutline = Color(0xFFD0D0C8)
val InkBlack = Color(0xFF101014)
val SlateMuted = Color(0xFF5A5A64)

val DotoFontFamily = FontFamily(
    Font(R.font.doto, FontWeight.Normal),
    Font(R.font.doto, FontWeight.Medium),
    Font(R.font.doto, FontWeight.Bold)
)

val GeistMonoFontFamily = FontFamily(
    Font(R.font.geist_mono, FontWeight.Normal),
    Font(R.font.geist_mono, FontWeight.Medium),
    Font(R.font.geist_mono, FontWeight.SemiBold),
    Font(R.font.geist_mono, FontWeight.Bold)
)

private val ButtonooDarkColorScheme = darkColorScheme(
    primary = NothingRed,
    onPrimary = ChalkWhite,
    primaryContainer = Color(0xFF3E1014),
    onPrimaryContainer = Color(0xFFFFDAD9),
    secondary = ChalkWhite,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = ChalkWhite,
    tertiary = StatusEmerald,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = ChalkWhite,
    surface = ObsidianSurface,
    onSurface = ChalkWhite,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MutedGraphite,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF23232B),
    error = NothingRedSoft,
    onError = ObsidianBg
)

private val ButtonooLightColorScheme = lightColorScheme(
    primary = NothingRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E6),
    onPrimaryContainer = Color(0xFF4A070B),
    secondary = InkBlack,
    onSecondary = Color.White,
    secondaryContainer = PaperSurfaceHigh,
    onSecondaryContainer = InkBlack,
    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,
    background = PaperBg,
    onBackground = InkBlack,
    surface = PaperSurface,
    onSurface = InkBlack,
    surfaceVariant = PaperSurfaceHigh,
    onSurfaceVariant = SlateMuted,
    outline = PaperOutline,
    outlineVariant = Color(0xFFE0E0D9),
    error = NothingRed,
    onError = Color.White
)

val ButtonooTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DotoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = 1.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DotoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.8.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DotoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.6.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DotoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    titleMedium = TextStyle(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    titleSmall = TextStyle(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DotoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = GeistMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

val ButtonooShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ButtonooTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ButtonooDarkColorScheme else ButtonooLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ButtonooTypography,
        shapes = ButtonooShapes,
        content = content
    )
}
