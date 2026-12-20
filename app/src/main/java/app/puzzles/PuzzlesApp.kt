package app.puzzles

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Inject

@HiltAndroidApp
class PuzzlesApp : Application() {
    @Inject lateinit var shortcuts: ShortcutPublisher

    override fun onCreate() {
        super.onCreate()
        shortcuts.start(CoroutineScope(SupervisorJob()))
    }
}
