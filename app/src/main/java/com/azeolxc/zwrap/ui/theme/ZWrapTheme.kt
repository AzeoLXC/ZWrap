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
    primary = Color(0xFF5B67B8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE1F7),
    onPrimaryContainer = Color(0xFF141A3D),
    secondary = Color(0xFFFFA726),
    background = Color(0xFFF4F4F6),
    surface = Color(0xFFF4F4F6),
    surfaceContainer = Color(0xFF252D42),
    surfaceContainerLow = Color(0xFF1B2133),
    surfaceContainerHigh = Color(0xFF252D42),
    surfaceContainerHighest = Color(0xFF2E3852),
    onSurface = Color(0xFF171A24),
    onSurfaceVariant = Color(0xFF5A6070)
)

// Familiar archive-manager palette: near-black list, navy bars,
// periwinkle actions, orange folders.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF8B96D9),
    onPrimary = Color(0xFF11162E),
    primaryContainer = Color(0xFF39406B),
    onPrimaryContainer = Color(0xFFE1E5FA),
    secondary = Color(0xFFFFA726),
    background = Color(0xFF121212),
    surface = Color(0xFF121212),
    surfaceContainer = Color(0xFF252D42),
    surfaceContainerLow = Color(0xFF1B2133),
    surfaceContainerHigh = Color(0xFF252D42),
    surfaceContainerHighest = Color(0xFF2E3852),
    onSurface = Color(0xFFF2F2F2),
    onSurfaceVariant = Color(0xFFA7ACBA)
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
