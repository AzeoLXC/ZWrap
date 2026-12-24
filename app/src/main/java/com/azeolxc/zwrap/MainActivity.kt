package com.azeolxc.zwrap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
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
        setContent {
            val prefs = remember { Prefs(this@MainActivity) }
            val systemDark = isSystemInDarkTheme()
            var darkTheme by remember { mutableStateOf(prefs.darkTheme ?: systemDark) }
            ZWrapTheme(darkTheme = darkTheme) {
                ZWrapApp(
                    darkTheme = darkTheme,
                    onDarkThemeChange = { dark ->
                        darkTheme = dark
                        prefs.darkTheme = dark
                    }
                )
            }
        }
    }
}
