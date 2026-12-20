package app.puzzles.feature.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.puzzles.data.HubEntry
import app.puzzles.data.HubStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HubUiState(
    val games: List<HubGame>,
    val continueEntry: HubEntry?,
    val continueGame: HubGame?,
    val today: LocalDate,
    /** Today's dailies that have been played, by game id: true once done. */
    val dailies: Map<String, Boolean> = emptyMap(),
    /** Time of each daily that is done, by game id. */
    val dailyTimes: Map<String, Long> = emptyMap(),
)

@HiltViewModel
class HubViewModel @Inject constructor(
    private val hubStore: HubStore,
    games: Set<@JvmSuppressWildcards HubGame>,
) : ViewModel() {
    private val sorted = games.sortedBy { it.sortOrder }
    private val _state = MutableStateFlow(compute())
    val state: StateFlow<HubUiState> = _state.asStateFlow()

    init {
        // The last write of a game can land after the Hub is already back on screen.
        viewModelScope.launch { hubStore.changes.collect { refresh() } }
    }

    /** Re-reads `hub.json`; call when the Hub comes back on screen after a game. */
    fun refresh() {
        _state.value = compute()
    }

    private fun compute(): HubUiState {
        val snapshot = hubStore.read()
        val entry = snapshot.latest
        val today = LocalDate.now()
        val dailies = snapshot.dailies.filter { it.epochDay == today.toEpochDay() }.associate { it.gameId to it.done }
        val times = snapshot.dailies.filter { it.epochDay == today.toEpochDay() }.mapNotNull { m -> m.elapsedMs?.let { m.gameId to it } }.toMap()
        return HubUiState(sorted, entry, entry?.let { e -> sorted.firstOrNull { it.id == e.gameId } }, today, dailies, times)
    }
}
