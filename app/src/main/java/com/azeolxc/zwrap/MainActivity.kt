package com.azeolxc.zwrap

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.azeolxc.zwrap.data.Prefs
import com.azeolxc.zwrap.ui.ZWrapApp
import com.azeolxc.zwrap.ui.theme.ZWrapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestHighestRefreshRate()
        setContent {
            val prefs = remember { Prefs(this@MainActivity) }
            val systemDark = isSystemInDarkTheme()
            var darkThemeOverride by remember {
                mutableStateOf(prefs.darkTheme)
            }
            val darkTheme = darkThemeOverride ?: systemDark
            SideEffect {
                // Status bar icons must follow the in-app theme, not
                // only the system theme enableEdgeToEdge saw at start.
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }
            ZWrapTheme(darkTheme = darkTheme) {
                ZWrapApp(
                    darkTheme = darkTheme,
                    onDarkThemeChange = { dark ->
                        darkThemeOverride = dark
                        prefs.darkTheme = dark
                    }
                )
            }
        }
    }

    // Many OEMs keep apps at 60 Hz unless the window asks for the
    // panel's fastest mode. Vote for the highest refresh rate the
    // display offers at its current resolution; the system still
    // decides, and 60 Hz panels simply stay at 60.
    private fun requestHighestRefreshRate() {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return
        val current = display.mode
        val fastest = display.supportedModes
            .filter {
                it.physicalWidth == current.physicalWidth &&
                    it.physicalHeight == current.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return
        if (fastest.refreshRate <= current.refreshRate) return
        val attributes = window.attributes
        attributes.preferredRefreshRate = fastest.refreshRate
        window.attributes = attributes
    }
}
