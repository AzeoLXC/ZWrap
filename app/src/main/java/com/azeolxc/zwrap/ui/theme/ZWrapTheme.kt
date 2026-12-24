package com.azeolxc.zwrap.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Color(0xFF6351C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3DEFF),
    onPrimaryContainer = Color(0xFF1D1445),
    secondary = Color(0xFFF3B85C),
    background = Color(0xFFF5F5F8),
    surface = Color(0xFFF5F5F8),
    surfaceContainer = Color(0xFFECEAF6),
    surfaceContainerLow = Color(0xFFF0EFF7),
    surfaceContainerHigh = Color(0xFFE6E3F4),
    surfaceContainerHighest = Color(0xFFDDD8F0),
    onSurface = Color(0xFF171A24),
    onSurfaceVariant = Color(0xFF5A6070),
    outline = Color(0xFF8A90A8),
    outlineVariant = Color(0xFFC9C4E4)
)

// 2026 redesign palette: deep navy surfaces, indigo actions,
// orange folders.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF8C85F2),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF342B5E),
    onPrimaryContainer = Color(0xFFE6E1FF),
    secondary = Color(0xFFF3B85C),
    background = Color(0xFF0B0F17),
    surface = Color(0xFF0B0F17),
    surfaceContainer = Color(0xFF1A2032),
    surfaceContainerLow = Color(0xFF141927),
    surfaceContainerHigh = Color(0xFF20273C),
    surfaceContainerHighest = Color(0xFF2A3250),
    onSurface = Color(0xFFF2F2F2),
    onSurfaceVariant = Color(0xFF9AA3B8),
    outline = Color(0xFF5A6480),
    outlineVariant = Color(0xFF2E3752)
)

@Composable
fun ZWrapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        content = content
    )
}
