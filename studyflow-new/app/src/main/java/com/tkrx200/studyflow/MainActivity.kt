package com.tkrx200.studyflow

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.tkrx200.studyflow.notify.Reminders
import com.tkrx200.studyflow.ui.AppRoot
import com.tkrx200.studyflow.ui.StudyFlowTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContext = applicationContext
        // Refresh upcoming reminders in the background (never blocks startup).
        lifecycleScope.launch(Dispatchers.IO) { Reminders.syncAll(appContext) }

        setContent {
            val themePref by vm.prefs.theme.collectAsStateWithLifecycle()
            val glassPref by vm.prefs.glass.collectAsStateWithLifecycle()
            val dark = when (themePref) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.argb(0xe6, 0xFF, 0xFF, 0xFF),
                        Color.argb(0x80, 0x1b, 0x1b, 0x1b)
                    ) { dark }
                )
                onDispose {}
            }
            StudyFlowTheme(dark = dark, solid = glassPref == "solid") {
                AppRoot(vm)
            }
        }
    }
}
