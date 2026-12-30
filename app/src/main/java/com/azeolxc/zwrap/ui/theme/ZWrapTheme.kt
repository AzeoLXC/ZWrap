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
    surfaceContainer = Color(0xFFEEEFF4),
    surfaceContainerLow = Color(0xFFF1F2F6),
    surfaceContainerHigh = Color(0xFFE8EAF1),
    surfaceContainerHighest = Color(0xFFDEE1EB),
    onSurface = Color(0xFF171A24),
    onSurfaceVariant = Color(0xFF5A6070),
    outline = Color(0xFF8A90A8),
    outlineVariant = Color(0xFFD4D7E2)
)

// Surfaces step gently from the main background so popups,
// menus, sheets, and the drawer share one navy family.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF8C85F2),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF342B5E),
    onPrimaryContainer = Color(0xFFE6E1FF),
    secondary = Color(0xFFF3B85C),
    background = Color(0xFF0B0F17),
    surface = Color(0xFF0B0F17),
    surfaceContainer = Color(0xFF121826),
    surfaceContainerLow = Color(0xFF0F141F),
    surfaceContainerHigh = Color(0xFF161D2E),
    surfaceContainerHighest = Color(0xFF1C2438),
    onSurface = Color(0xFFF2F2F2),
    onSurfaceVariant = Color(0xFF9AA3B8),
    outline = Color(0xFF5A6480),
    outlineVariant = Color(0xFF232C42)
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
