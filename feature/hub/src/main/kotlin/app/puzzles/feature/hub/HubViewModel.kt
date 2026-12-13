package app.puzzles.feature.hub

import androidx.lifecycle.ViewModel
import app.puzzles.data.HubEntry
import app.puzzles.data.HubStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class HubUiState(val games: List<HubGame>, val continueEntry: HubEntry?, val continueGame: HubGame?)

@HiltViewModel
class HubViewModel @Inject constructor(
    private val hubStore: HubStore,
    games: Set<@JvmSuppressWildcards HubGame>,
) : ViewModel() {
    private val sorted = games.sortedBy { it.sortOrder }
    private val _state = MutableStateFlow(compute())
    val state: StateFlow<HubUiState> = _state.asStateFlow()

    /** Re-reads `hub.json`; call when the Hub comes back on screen after a game. */
    fun refresh() {
        _state.value = compute()
    }

    private fun compute(): HubUiState {
        val entry = hubStore.read().latest
        return HubUiState(sorted, entry, entry?.let { e -> sorted.firstOrNull { it.id == e.gameId } })
    }
}
