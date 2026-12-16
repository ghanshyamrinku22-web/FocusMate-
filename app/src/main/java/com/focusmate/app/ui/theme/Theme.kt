package com.focusmate.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FocusMateLightColorScheme = lightColorScheme(
    primary = Color(0xFF15803D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF052E16),
    secondary = Color(0xFF166534),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F9F7),
    onBackground = Color(0xFF111B16),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111B16),
    surfaceVariant = Color(0xFFECF2EE),
    onSurfaceVariant = Color(0xFF475850),
    outline = Color(0xFFD5E0DA)
)

private val FocusMateDarkColorScheme = darkColorScheme(
    primary = Color(0xFF22C55E),
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF052E16),
    background = Color(0xFF0A110E),
    onBackground = Color(0xFFEDF4F0),
    surface = Color(0xFF121C17),
    onSurface = Color(0xFFEDF4F0),
    surfaceVariant = Color(0xFF1A2821),
    onSurfaceVariant = Color(0xFFA3B8AD),
    outline = Color(0xFF26382F)
)

@Composable
fun FocusMateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FocusMateDarkColorScheme else FocusMateLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
