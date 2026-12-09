package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DownloaderDarkColorScheme = darkColorScheme(
    primary = DownloaderOrange,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = DownloaderOrangeMuted,
    onPrimaryContainer = DownloaderOrangeBright,
    secondary = HeartCrimson,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = HeartCrimsonContainer,
    onSecondaryContainer = Color(0xFFFFB3C1),
    tertiary = CopySuccessGreen,
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = CopySuccessContainer,
    onTertiaryContainer = Color(0xFF86EFAC),
    background = ObsidianBackground,
    onBackground = CrispWhite,
    surface = CharcoalSurface,
    onSurface = CrispWhite,
    surfaceVariant = CharcoalSurfaceElevated,
    onSurfaceVariant = CoolSilver,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = Color(0xFF13171D),
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalSurfaceElevated,
    surfaceContainerHighest = CharcoalSurfaceHighest,
    outline = SlateBorder,
    outlineVariant = SlateBorderHighlight,
    error = DangerRed,
    onError = Color(0xFFFFFFFF),
    errorContainer = DangerRedContainer,
    onErrorContainer = Color(0xFFFFB4AB),
)

val DownloaderShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun DownloaderComunitarioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DownloaderDarkColorScheme,
        typography = Typography,
        shapes = DownloaderShapes,
        content = content,
    )
}
