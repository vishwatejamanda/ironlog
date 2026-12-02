package com.ironlog.notebook.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Grounded, realistic athletic notebook palette (warm graphite + burnt copper + muted steel)
val BgBlack = Color(0xFF141518)
val SurfaceDark = Color(0xFF1C1E22)
val SurfaceElevated = Color(0xFF25282E)
val BorderSubtle = Color(0xFF333740)

val AccentPrimary = Color(0xFFD97742)
val AccentSteel = Color(0xFF6B9AC4)
val AccentOchre = Color(0xFFD4A14A)
val DangerRed = Color(0xFFD65A5A)

val TextPrimary = Color(0xFFECE9E2)
val TextSecondary = Color(0xFF9BA1AC)

private val NotebookDarkColorScheme = darkColorScheme(
    primary = AccentPrimary,
    onPrimary = Color(0xFF14110F),
    secondary = AccentSteel,
    onSecondary = Color(0xFF10161C),
    tertiary = AccentOchre,
    background = BgBlack,
    surface = SurfaceDark,
    surfaceVariant = SurfaceElevated,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = DangerRed
)

val MinimalTypography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
)

@Composable
fun IronLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NotebookDarkColorScheme,
        typography = MinimalTypography,
        content = content
    )
}
