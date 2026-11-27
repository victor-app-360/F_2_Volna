package dev.viktoryarmarkin.volna

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import dev.viktoryarmarkin.volna.views.VolnaScreen

class MainActivity : AppCompatActivity() {
    private val app get() = application as VolnaApplication
    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(app.library.state.value.language))
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by app.library.state.collectAsStateWithLifecycle()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = settings.light
                    isAppearanceLightNavigationBars = settings.light
                }
            }
            VolnaScreen(app.controller)
        }
    }
    override fun onStart() { super.onStart(); app.playback.connect() }
    // Detaching the screen does not stop the service's background audio.
    override fun onStop() { app.playback.disconnect(); super.onStop() }
}

