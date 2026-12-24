package com.azeolxc.zwrap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.azeolxc.zwrap.ui.ZWrapApp
import com.azeolxc.zwrap.ui.theme.ZWrapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZWrapTheme {
                ZWrapApp()
            }
        }
    }
}
