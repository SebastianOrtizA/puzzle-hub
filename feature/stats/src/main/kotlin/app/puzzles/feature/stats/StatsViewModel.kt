package app.puzzles.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.puzzles.data.stats.DifficultySummary
import app.puzzles.data.stats.StatsRepository
import app.puzzles.data.stats.Streaks
import app.puzzles.data.stats.computeStreaks
import app.puzzles.feature.hub.HubGame
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

/** What the screen shows for one game. */
data class GameStats(
    val levels: List<DifficultySummary>,
    /** Epoch days on which the daily was won. */
    val dailyWins: Set<Long>,
    val streaks: Streaks,
)

private const val STOP_TIMEOUT_MS = 5_000L

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel @Inject constructor(
    private val stats: StatsRepository,
    games: Set<@JvmSuppressWildcards HubGame>,
) : ViewModel() {
    val games: List<HubGame> = games.sortedBy { it.sortOrder }
    private val _selected = MutableStateFlow(this.games.firstOrNull()?.id.orEmpty())
    val selected: StateFlow<String> = _selected

    val data: StateFlow<GameStats?> = _selected.flatMapLatest { id ->
        combine(stats.byDifficulty(id), stats.dailyWinDays(id)) { levels, days ->
            GameStats(levels, days.toSet(), computeStreaks(days, LocalDate.now().toEpochDay()))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun select(gameId: String) {
        if (games.any { it.id == gameId }) _selected.value = gameId
    }
}
