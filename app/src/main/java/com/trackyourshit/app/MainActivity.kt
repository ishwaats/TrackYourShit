package com.trackyourshit.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.trackyourshit.app.data.Graph
import com.trackyourshit.app.ui.AppRoot
import com.trackyourshit.app.ui.AppTheme
import com.trackyourshit.app.ui.isDark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mode by Graph.prefs.themeMode.collectAsState()
            val palette by Graph.prefs.palette.collectAsState()
            val dark = isDark(mode)
            // Status/nav bar icons follow the app's chosen theme, not the phone's.
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            AppTheme(mode, palette) { AppRoot() }
        }
    }
}
