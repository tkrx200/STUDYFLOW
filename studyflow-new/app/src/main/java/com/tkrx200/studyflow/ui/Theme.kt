package com.tkrx200.studyflow.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tkrx200.studyflow.R

@Immutable
class GlassColors(
    val bgTop: Color,
    val bgBottom: Color,
    val blobA: Color,
    val blobB: Color,
    val fill: Color,
    val fillStrong: Color,
    val solid: Color,
    val edgeTop: Color,
    val edgeBottom: Color,
    val highlight: Color,
    val muted: Color,
    val track: Color,
    val danger: Color,
    val warning: Color
)

private val LightGlass = GlassColors(
    bgTop = Color(0xFFFAF8F3), bgBottom = Color(0xFFEFEDE6),
    blobA = Color(0x66A8DDBB), blobB = Color(0x55F1E2BC),
    fill = Color(0xB8FFFFFF), fillStrong = Color(0xE0FFFFFF), solid = Color(0xFFFFFFFF),
    edgeTop = Color(0xFFFFFFFF), edgeBottom = Color(0x22000000), highlight = Color(0x66FFFFFF),
    muted = Color(0xFF6B6F68), track = Color(0x14000000),
    danger = Color(0xFFC4473D), warning = Color(0xFFB7791F)
)

private val DarkGlass = GlassColors(
    bgTop = Color(0xFF151816), bgBottom = Color(0xFF0E100F),
    blobA = Color(0x552F6B4A), blobB = Color(0x33504A2A),
    fill = Color(0x16FFFFFF), fillStrong = Color(0x26FFFFFF), solid = Color(0xFF1E211F),
    edgeTop = Color(0x38FFFFFF), edgeBottom = Color(0x0AFFFFFF), highlight = Color(0x12FFFFFF),
    muted = Color(0xFF9AA39C), track = Color(0x22FFFFFF),
    danger = Color(0xFFF28B82), warning = Color(0xFFE3B04B)
)

val LocalGlass = staticCompositionLocalOf { LightGlass }
val LocalSolid = staticCompositionLocalOf { false }

private val LightScheme = lightColorScheme(
    primary = Color(0xFF2F8A5B), onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EFDF), onPrimaryContainer = Color(0xFF0D3B23),
    secondary = Color(0xFF5B7A68), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9EBDF), onSecondaryContainer = Color(0xFF16301F),
    tertiary = Color(0xFF8A7A3F), onTertiary = Color.White,
    background = Color(0xFFFAF8F3), onBackground = Color(0xFF1B1D1A),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1B1D1A),
    surfaceVariant = Color(0xFFEFEDE8), onSurfaceVariant = Color(0xFF5F635C),
    outline = Color(0xFFC4C8BF), outlineVariant = Color(0xFFE3E4DD),
    error = Color(0xFFC4473D), onError = Color.White,
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF8F6F0),
    surfaceContainer = Color(0xFFF3F1EB), surfaceContainerHigh = Color(0xFFEEECE5),
    surfaceContainerHighest = Color(0xFFE8E6DF)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF74C99B), onPrimary = Color(0xFF06301B),
    primaryContainer = Color(0xFF1F4A33), onPrimaryContainer = Color(0xFFCDEEDA),
    secondary = Color(0xFF9CC2AC), onSecondary = Color(0xFF12301F),
    secondaryContainer = Color(0xFF28402F), onSecondaryContainer = Color(0xFFD3EBDC),
    tertiary = Color(0xFFD9C27A), onTertiary = Color(0xFF3A2F08),
    background = Color(0xFF121413), onBackground = Color(0xFFE6E8E4),
    surface = Color(0xFF1C1F1D), onSurface = Color(0xFFE6E8E4),
    surfaceVariant = Color(0xFF2A2E2B), onSurfaceVariant = Color(0xFFA5ADA6),
    outline = Color(0xFF4A504B), outlineVariant = Color(0xFF33373A),
    error = Color(0xFFF28B82), onError = Color(0xFF4A0E09),
    surfaceContainerLowest = Color(0xFF0E100F), surfaceContainerLow = Color(0xFF171A18),
    surfaceContainer = Color(0xFF1C1F1D), surfaceContainerHigh = Color(0xFF232624),
    surfaceContainerHighest = Color(0xFF2B2E2C)
)

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

private fun t(w: FontWeight, size: Int, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = Inter, fontWeight = w, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp
)

private val AppTypography = Typography(
    displayLarge = t(FontWeight.SemiBold, 34, 40, -0.4),
    headlineLarge = t(FontWeight.SemiBold, 28, 34, -0.3),
    headlineMedium = t(FontWeight.SemiBold, 24, 30, -0.2),
    headlineSmall = t(FontWeight.SemiBold, 20, 26, -0.1),
    titleLarge = t(FontWeight.SemiBold, 20, 26, -0.1),
    titleMedium = t(FontWeight.SemiBold, 16, 22),
    titleSmall = t(FontWeight.Medium, 14, 20),
    bodyLarge = t(FontWeight.Normal, 16, 24, 0.1),
    bodyMedium = t(FontWeight.Normal, 14, 20, 0.1),
    bodySmall = t(FontWeight.Normal, 12, 16, 0.2),
    labelLarge = t(FontWeight.Medium, 14, 20, 0.1),
    labelMedium = t(FontWeight.Medium, 12, 16, 0.3),
    labelSmall = t(FontWeight.Medium, 11, 14, 0.4)
)

@Composable
fun statStyle(size: Int = 28): TextStyle =
    MaterialTheme.typography.headlineLarge.copy(fontSize = size.sp, lineHeight = (size + 6).sp, fontWeight = FontWeight.Bold)

@Composable
fun StudyFlowTheme(dark: Boolean, solid: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalGlass provides (if (dark) DarkGlass else LightGlass),
        LocalSolid provides solid
    ) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, typography = AppTypography) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = content)
        }
    }
}
