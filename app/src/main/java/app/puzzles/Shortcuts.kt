package app.puzzles

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import app.puzzles.core.engine.code.PuzzleCode
import app.puzzles.data.HubSnapshot
import app.puzzles.nav.GameTags
import app.puzzles.data.HubStore
import app.puzzles.feature.hub.HubGame
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** A request from outside to open a game, as launcher shortcuts make it. */
data class LaunchRequest(val gameId: String, val daily: Boolean, val code: String? = null) {
    fun toExtra() = if (daily) "$gameId$DAILY_SUFFIX" else gameId

    companion object {
        const val EXTRA = "app.puzzles.open"
        private const val DAILY_SUFFIX = ":daily"
        const val SCHEME = "tinta"

        /** `tinta://puzzle/<code>`; anything that is not a valid code is ignored. */
        private fun fromLink(intent: Intent?): LaunchRequest? {
            val uri = intent?.data?.takeIf { it.scheme == SCHEME && it.host == "puzzle" } ?: return null
            val code = PuzzleCode.decode(uri.lastPathSegment.orEmpty()) ?: return null
            val game = GameTags.gameOf(code.game) ?: return null
            return LaunchRequest(game, daily = false, code = code.encode())
        }

        fun from(intent: Intent?): LaunchRequest? {
            fromLink(intent)?.let { return it }
            val value = intent?.getStringExtra(EXTRA)?.takeIf { it.isNotBlank() } ?: return null
            return LaunchRequest(value.removeSuffix(DAILY_SUFFIX), value.endsWith(DAILY_SUFFIX))
        }
    }
}

/** What the long-press menu of the launcher icon offers: continue the last game and the dailies not yet done. */
internal data class ShortcutSpec(val id: String, val gameId: String, val daily: Boolean)

internal fun shortcutSpecs(snapshot: HubSnapshot, games: List<HubGame>, today: Long, max: Int): List<ShortcutSpec> {
    val known = games.map { it.id }.toSet()
    val specs = mutableListOf<ShortcutSpec>()
    snapshot.latest?.takeIf { it.gameId in known }?.let { specs += ShortcutSpec("continue", it.gameId, daily = false) }
    val done = snapshot.dailies.filter { it.epochDay == today && it.done }.map { it.gameId }.toSet()
    games.filter { it.id !in done }.forEach { specs += ShortcutSpec("daily-${it.id}", it.id, daily = true) }
    return specs.take(max)
}

/** Keeps the launcher shortcuts in step with `hub.json`. */
@Singleton
class ShortcutPublisher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val hubStore: HubStore,
    games: Set<@JvmSuppressWildcards HubGame>,
) {
    private val games = games.sortedBy { it.sortOrder }

    fun start(scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) { hubStore.changes.collect { publish() } }
    }

    private fun publish() {
        val max = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context).coerceAtMost(MAX_SHOWN)
        val snapshot = hubStore.read()
        DailyWidget.refresh(context, snapshot, games)
        val specs = shortcutSpecs(snapshot, games, LocalDate.now().toEpochDay(), max)
        val shortcuts = specs.mapIndexed { rank, spec ->
            val name = context.getString(games.first { it.id == spec.gameId }.nameRes)
            val label = context.getString(if (spec.daily) R.string.shortcut_daily else R.string.shortcut_continue, name)
            val intent = Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .putExtra(LaunchRequest.EXTRA, LaunchRequest(spec.gameId, spec.daily).toExtra())
            ShortcutInfoCompat.Builder(context, spec.id)
                .setShortLabel(label)
                .setLongLabel(label)
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(intent)
                .setRank(rank)
                .build()
        }
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts) }
    }

    private companion object {
        const val MAX_SHOWN = 4
    }
}
