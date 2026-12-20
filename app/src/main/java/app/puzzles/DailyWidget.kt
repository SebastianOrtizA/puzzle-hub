package app.puzzles

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.puzzles.data.HubSnapshot
import app.puzzles.data.HubStore
import app.puzzles.feature.hub.HubGame
import app.puzzles.feature.hub.R as HubR
import app.puzzles.ui.formatDuration
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import javax.inject.Inject

/** One line of the widget: a game and how far today's daily has got (null: not played, false: started, true: done). */
internal data class WidgetRow(val gameId: String, val done: Boolean?, val timeMs: Long?)

/** The games in Hub order with today's state, at most [max]. Marks from other days read as not played. */
internal fun widgetRows(snapshot: HubSnapshot, games: List<HubGame>, today: Long, max: Int): List<WidgetRow> {
    val marks = snapshot.dailies.filter { it.epochDay == today }.associateBy { it.gameId }
    return games.sortedBy { it.sortOrder }.take(max).map { game ->
        val mark = marks[game.id]
        WidgetRow(game.id, mark?.done, mark?.elapsedMs?.takeIf { mark.done && game.timed })
    }
}

/** Home-screen widget: today's dailies, one tap to open each. Reads `hub.json`, which the games keep up to date. */
@AndroidEntryPoint
class DailyWidget : AppWidgetProvider() {
    @Inject lateinit var hubStore: HubStore

    @Inject lateinit var games: Set<@JvmSuppressWildcards HubGame>

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { manager.updateAppWidget(it, build(context, hubStore.read(), games.toList())) }
    }

    companion object {
        private const val MAX_ROWS = 4
        private val ROW_IDS = intArrayOf(R.id.widget_row0, R.id.widget_row1, R.id.widget_row2, R.id.widget_row3)

        /** Redraws every placed widget; cheap when there is none. */
        fun refresh(context: Context, snapshot: HubSnapshot, games: List<HubGame>) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DailyWidget::class.java))
            if (ids.isEmpty()) return
            val views = build(context, snapshot, games)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun build(context: Context, snapshot: HubSnapshot, games: List<HubGame>): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_daily)
            views.setOnClickPendingIntent(R.id.widget_title, open(context, null, 0))
            val rows = widgetRows(snapshot, games, LocalDate.now().toEpochDay(), MAX_ROWS)
            ROW_IDS.forEachIndexed { slot, viewId ->
                val row = rows.getOrNull(slot)
                val game = row?.let { r -> games.first { it.id == r.gameId } }
                if (row == null || game == null) {
                    views.setViewVisibility(viewId, android.view.View.GONE)
                    return@forEachIndexed
                }
                val name = context.getString(game.nameRes)
                // Shape tells the state apart without colour: empty ring, half ring, filled disc.
                val mark = when (row.done) {
                    null -> "○"
                    false -> "◐"
                    true -> "●"
                }
                val time = row.timeMs?.let { "  ${formatDuration(it)}" }.orEmpty()
                val status = context.getString(
                    when (row.done) {
                        null -> HubR.string.hub_daily_new
                        false -> HubR.string.hub_daily_started
                        true -> HubR.string.hub_daily_done
                    },
                )
                views.setViewVisibility(viewId, android.view.View.VISIBLE)
                views.setTextViewText(viewId, "$mark  $name$time")
                views.setContentDescription(viewId, context.getString(HubR.string.hub_today_chip, name, status) + time)
                views.setOnClickPendingIntent(viewId, open(context, LaunchRequest(game.id, daily = true), slot + 1))
            }
            return views
        }

        private fun open(context: Context, request: LaunchRequest?, code: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW)
            request?.let { intent.putExtra(LaunchRequest.EXTRA, it.toExtra()) }
            return PendingIntent.getActivity(context, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
    }
}
