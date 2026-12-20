package app.puzzles.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import app.puzzles.core.designsystem.R as DesignR
import app.puzzles.core.ui.R

private const val MAX_ACTIONS = 4
private const val DISABLED_ALPHA = 0.38f
private const val BUSY_ALPHA = 0.7f
private const val TICK_MS = 500L
private val SPACING = 12.dp
private val WIDE_AT = 600.dp
private val CONTENT_MAX = 560.dp
private val CONTENT_MAX_HEIGHT = 820.dp
private const val LANDSCAPE_BELOW_DP = 500

/**
 * The frame every game shares: title bar with timer and menu, [status] above the board, the [board] with
 * its input controls, a [message] under them and the bottom bar.
 *
 * With [scrolls] the whole middle scrolls; without it the board must take the height left (`weight(1f)`).
 * The bottom bar has four fixed slots: Undo, Redo, the game's own action and [hint].
 */
@Composable
@Suppress("LongParameterList")
fun GameScaffold(
    title: String,
    level: String,
    chrome: GameChrome,
    newGame: List<NewGameOption>,
    actions: List<GameAction>,
    modifier: Modifier = Modifier,
    hint: GameAction? = null,
    over: Boolean = false,
    /** With [over]: the game ended without being solved. */
    lost: Boolean = false,
    /** Points reached, for the results sheet of a game ranked by score. */
    score: Long? = null,
    /** Takes the end of the game back, offered first on the results sheet; null where that makes no sense. */
    onUndoEnd: (() -> Unit)? = null,
    howTo: HowToPlay? = null,
    /** How far the puzzle is solved, 0 to 1, for the bar above the board; null shows no bar. */
    progress: Float? = null,
    /** Short technique tips; one is shown above the board when there is room and the player has not turned tips off. */
    tips: List<String> = emptyList(),
    /** Picks the tip: give a number that comes from the puzzle (such as the hash of its start state), so that a new game shows another tip. */
    tipSeed: Int = 0,
    scrolls: Boolean = true,
    status: @Composable ColumnScope.() -> Unit = {},
    message: @Composable ColumnScope.() -> Unit = {},
    /** Input controls under the board; in phone landscape they sit beside it instead. */
    controls: @Composable ColumnScope.() -> Unit = {},
    board: @Composable ColumnScope.() -> Unit,
) {
    var menu by rememberSaveable { mutableStateOf(false) }
    require(actions.size < MAX_ACTIONS) { "The bottom bar holds Undo, Redo, one game action and Hint" }
    // Fixed slots: Undo, Redo, the game's own action, Hint. An unused slot stays empty so nothing moves between games.
    val shown = listOf(actions.getOrNull(0), actions.getOrNull(1), actions.getOrNull(2), hint)
    val config = LocalConfiguration.current
    // A phone turned sideways is short: the board takes the height and everything else moves to a column beside it.
    val landscape = config.screenWidthDp > config.screenHeightDp && config.screenHeightDp < LANDSCAPE_BELOW_DP
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column {
                TopBar(title, level, chrome, onMenu = { menu = true })
                AccentBar(chrome.accent)
            }
        },
        bottomBar = { if (!landscape) BottomBar(shown, enabled = !chrome.busy) },
        snackbarHost = chrome.snackbars,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { insets ->
        // A screen reader reads the top bar first, then the game, then the bottom bar (Scaffold places the content first).
        BoxWithConstraints(Modifier.padding(insets).fillMaxSize().semantics { isTraversalGroup = true }) {
            if (landscape) {
                LandscapeBody(shown, !chrome.busy, status, controls, message, board)
                if (chrome.busy) Busy()
                return@BoxWithConstraints
            }
            // On a tablet the game keeps a phone-sized column in the middle; a stretched board only leaves empty bands.
            val wide = maxWidth >= WIDE_AT
            Column(
                (if (wide) Modifier.align(Alignment.Center).widthIn(max = CONTENT_MAX).heightIn(max = CONTENT_MAX_HEIGHT) else Modifier)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(SPACING),
            ) {
                if (!wide) Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, content = status)
                if (scrolls) {
                    // Short content sits at the bottom, within thumb reach; tall content scrolls.
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        if (wide) {
                            Column(
                                Modifier.heightIn(min = maxHeight).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(SPACING, Alignment.CenterVertically),
                            ) {
                                Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, content = status)
                                board()
                                controls()
                                Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, content = message)
                            }
                        } else {
                            val tip = pickTip(tips, tipSeed)?.takeIf { chrome.showTips }
                            val viewportHeight = maxHeight
                            Column(Modifier.verticalScroll(rememberScrollState())) {
                                // The height the board leaves is filled with the message, the records and a tip (see BoardWithBand).
                                BoardWithBand(
                                    viewportHeight = viewportHeight,
                                    spacing = SPACING,
                                    message = message,
                                    records = { RecordsPanel(progress, chrome) },
                                    tip = { tip?.let { TipCard(it) } },
                                    controls = controls,
                                    board = board,
                                )
                            }
                        }
                    }
                } else {
                    if (wide) Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, content = status)
                    board()
                    controls()
                    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, content = message)
                }
            }
            if (chrome.busy) Busy()
        }
    }
    var help by rememberSaveable { mutableStateOf(false) }
    // The first time a game is opened its rules come up by themselves.
    LaunchedEffect(howTo != null, chrome.helpSeen) {
        if (howTo != null && !chrome.helpSeen) help = true
    }
    var archive by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf(false) }
    if (menu) {
        GameMenuSheet(
            chrome,
            newGame,
            level,
            onHowTo = howTo?.let { { help = true } },
            onArchive = chrome.archive?.let { { archive = true } },
            onCode = chrome.onPlayCode?.let { { code = true } },
            onDismiss = { menu = false },
        )
    }
    if (code) PuzzleCodeDialog(title, chrome.puzzleCode?.invoke(), chrome.onPlayCode, onDismiss = { code = false })
    val days = chrome.archive
    if (archive && days != null) ArchiveSheet(remember { days() }, chrome.onArchive, onDismiss = { archive = false })
    if (help && howTo != null) {
        HowToPlaySheet(title, howTo, onDismiss = {
            help = false
            chrome.onHelpSeen()
        })
    }

    // The sheet is for a game that ends while it is watched, not for one that was already over when it opened.
    var watched by rememberSaveable { mutableStateOf(!over) }
    var dismissed by rememberSaveable(over) { mutableStateOf(false) }
    if (!over) watched = true
    if (over && watched && !dismissed && !chrome.busy && !help) {
        val next = newGame.firstOrNull { it.label == level } ?: newGame.singleOrNull()
        ResultSheet(
            won = !lost,
            facts = chrome.facts.copy(score = score ?: chrome.facts.score),
            share = ShareContext(title, if (chrome.daily || chrome.archiveDay != null) "" else level),
            actions = ResultActions(
                onNext = { if (next != null) next.start() else menu = true },
                onBack = chrome.onBack,
                onUndo = onUndoEnd.takeIf { lost },
            ),
            onDismiss = { dismissed = true },
        )
    }
}

/** Covers the board and takes its touches. */
@Composable
private fun Busy() {
    Box(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = BUSY_ALPHA))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

/** A thin line in the game's own colour: the name and the title say which game it is, the colour only helps the eye. */
@Composable
private fun AccentBar(accent: Color) {
    val color = accent.takeOrElse { MaterialTheme.colorScheme.primary }
    Box(Modifier.fillMaxWidth().height(3.dp).background(color))
}

@Composable
private fun TopBar(title: String, level: String, chrome: GameChrome, onMenu: () -> Unit) {
    val sides = WindowInsetsSides.Horizontal + WindowInsetsSides.Top
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(sides)).padding(horizontal = 4.dp)
            .semantics { isTraversalGroup = true; traversalIndex = -1f },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = chrome.onBack) {
            Icon(painterResource(DesignR.drawable.ic_arrow_back), stringResource(R.string.game_back))
        }
        Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            val daily = when {
                chrome.archiveDay != null -> stringResource(R.string.result_daily_on, archiveLabel(chrome.archiveDay))
                chrome.daily -> stringResource(R.string.game_daily_puzzle)
                else -> null
            }
            Text(
                listOfNotNull(level, daily).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        chrome.elapsed?.let { Timer(it) }
        IconButton(onClick = onMenu) {
            Icon(painterResource(DesignR.drawable.ic_more_vert), stringResource(R.string.game_menu))
        }
    }
}

@Composable
private fun Timer(elapsed: () -> Long) {
    var ms by remember { mutableLongStateOf(elapsed()) }
    LaunchedEffect(elapsed) {
        while (true) {
            ms = elapsed()
            delay(TICK_MS)
        }
    }
    Text(formatDuration(ms), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
}

@Composable
private fun BottomBar(actions: List<GameAction?>, enabled: Boolean, padInsets: Boolean = true) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        val sides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
        Row(
            Modifier.fillMaxWidth().then(if (padInsets) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(sides)) else Modifier)
                .semantics { isTraversalGroup = true; traversalIndex = 1f },
        ) {
            for (action in actions) {
                if (action == null) Spacer(Modifier.weight(1f)) else BarItem(action, enabled && action.enabled, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BarItem(action: GameAction, enabled: Boolean, modifier: Modifier = Modifier) {
    val checked = action.checked
    val press = if (checked == null) {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = action.onClick)
    } else {
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch) { action.onClick() }
    }
    val on = checked == true
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.then(press).heightIn(min = 64.dp).padding(vertical = 8.dp).alpha(if (enabled) 1f else DISABLED_ALPHA),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val pill = if (on) colors.primary else colors.surfaceContainer
        Box(Modifier.background(pill, MaterialTheme.shapes.large).padding(horizontal = 16.dp, vertical = 4.dp)) {
            // The label names the item.
            Icon(painterResource(action.icon), contentDescription = null, tint = if (on) colors.onPrimary else colors.onSurface)
        }
        Text(action.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

/** Phone landscape: the board is a square as tall as the screen, the rest stacks in a column to its right. */
@Composable
@Suppress("LongParameterList")
private fun LandscapeBody(
    actions: List<GameAction?>,
    enabled: Boolean,
    status: @Composable ColumnScope.() -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
    message: @Composable ColumnScope.() -> Unit,
    board: @Composable ColumnScope.() -> Unit,
) {
    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(SPACING)) {
        Column(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true), verticalArrangement = Arrangement.Bottom, content = board)
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(SPACING)) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SPACING),
            ) {
                Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, content = status)
                controls()
                Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, content = message)
            }
            BottomBar(actions, enabled, padInsets = false)
        }
    }
}

private fun archiveLabel(epochDay: Long): String =
    java.time.LocalDate.ofEpochDay(epochDay).format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.getDefault()))
