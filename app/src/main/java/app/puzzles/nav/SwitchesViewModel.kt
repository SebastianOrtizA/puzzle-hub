package app.puzzles.nav

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.puzzles.core.engine.game.History
import app.puzzles.data.HubEntry
import app.puzzles.data.HubStore
import app.puzzles.data.SaveStore
import app.puzzles.data.SaveWriter
import app.puzzles.games.switches.SwitchesAction
import app.puzzles.games.switches.SwitchesConfig
import app.puzzles.games.switches.SwitchesEngine
import app.puzzles.games.switches.SwitchesState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Owns the Switches [History]: loads the save (or starts a game), then saves and updates `hub.json` on every change. */
@HiltViewModel
class SwitchesViewModel @Inject constructor(
    store: SaveStore,
    private val writer: SaveWriter,
    private val hubStore: HubStore,
) : ViewModel() {
    var history by mutableStateOf(store.load(SwitchesEngine)?.history ?: newGame())
        private set

    fun onHistoryChange(next: History<SwitchesState, SwitchesAction>) {
        history = next
        writer.submit(SwitchesEngine, next)
        val solved = SwitchesEngine.isSolved(next.current)
        viewModelScope.launch(Dispatchers.IO) {
            hubStore.update {
                if (solved) it.without(ID) else it.with(HubEntry(ID, "${next.current.size}×${next.current.size}", System.currentTimeMillis()))
            }
        }
    }

    fun onNewGame() = onHistoryChange(newGame())

    suspend fun flush() = writer.flush()

    private fun newGame() =
        History.start<SwitchesState, SwitchesAction>(SwitchesEngine.newGame(SwitchesConfig(SIZE), System.nanoTime()))

    private companion object {
        const val ID = "switches"
        const val SIZE = 5
    }
}
