package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SillyDroidColorScheme = darkColorScheme(
    primary = TextPrimarySnow,
    onPrimary = StageDeepNight,
    primaryContainer = Color(0xFF262A35),
    onPrimaryContainer = TextPrimarySnow,
    secondary = CyberCyan,
    onSecondary = StageDeepNight,
    secondaryContainer = Color(0xFF1F232C),
    onSecondaryContainer = TextPrimarySnow,
    tertiary = StarlightGold,
    onTertiary = StageDeepNight,
    tertiaryContainer = Color(0xFF222630),
    onTertiaryContainer = TextPrimarySnow,
    background = StageDeepNight,
    onBackground = TextPrimarySnow,
    surface = StageMidnightSurface,
    onSurface = TextPrimarySnow,
    surfaceVariant = StageElevatedCard,
    onSurfaceVariant = TextSecondaryMist,
    outline = Color(0xFF353A47),
    outlineVariant = DialogueBorderGlow,
    error = CrimsonAlert,
    onError = StageDeepNight
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SillyDroidColorScheme,
        typography = Typography,
        content = content
    )
}
