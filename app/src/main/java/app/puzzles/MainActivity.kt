package app.puzzles

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.puzzles.data.SettingsRepository
import app.puzzles.data.ThemeMode
import app.puzzles.design.PuzzlesTheme
import app.puzzles.nav.AppNavigation
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository
    private var ready = false
    private var launch by mutableStateOf<LaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) launch = LaunchRequest.from(intent)
        enableEdgeToEdge()
        val settingsFlow = settingsRepository.settings
        holdSplashUntil { ready }
        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
            // Nothing is composed until the theme is known, so a forced light/dark choice never flashes the other one.
            val current = settings ?: return@setContent
            ready = true
            val dark = when (current.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // System bar icons must follow the app theme, not only the system one.
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            PuzzlesTheme(dark, current.highContrast) { AppNavigation(
                    launch = launch,
                    onLaunchHandled = { launch = null },
                    haptics = current.haptics,
                    sounds = current.sounds,
                    flagWarnings = current.flagWarnings,
                    largeCells = current.largeCells,
                    showTimer = current.showTimer,
                    showTips = current.showTips,
                    zen = current.zen,
                    leftHanded = current.leftHanded,
                    helpSeen = current.helpSeen,
                    onHelpSeen = { id -> lifecycleScope.launch { settingsRepository.markHelpSeen(id) } },
                ) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launch = LaunchRequest.from(intent)
    }

    /** The system splash stays up while drawing is held back, instead of showing an empty window. */
    private fun holdSplashUntil(isReady: () -> Boolean) {
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (!isReady()) return false
                    content.viewTreeObserver.removeOnPreDrawListener(this)
                    return true
                }
            },
        )
    }
}
