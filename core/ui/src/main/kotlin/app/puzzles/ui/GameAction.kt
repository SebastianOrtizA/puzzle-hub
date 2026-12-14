package app.puzzles.ui

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.puzzles.core.designsystem.R as DesignR
import app.puzzles.core.ui.R

/** An entry of the bottom bar. A non-null [checked] makes it a switch, such as notes mode. */
class GameAction(
    val label: String,
    @param:DrawableRes val icon: Int,
    val enabled: Boolean = true,
    val checked: Boolean? = null,
    val onClick: () -> Unit,
)

@Composable
fun undoAction(enabled: Boolean, onClick: () -> Unit) =
    GameAction(stringResource(R.string.game_undo), DesignR.drawable.ic_undo, enabled, onClick = onClick)

@Composable
fun redoAction(enabled: Boolean, onClick: () -> Unit) =
    GameAction(stringResource(R.string.game_redo), DesignR.drawable.ic_redo, enabled, onClick = onClick)

@Composable
fun hintAction(enabled: Boolean, onClick: () -> Unit) =
    GameAction(stringResource(R.string.game_hint), DesignR.drawable.ic_lightbulb, enabled, onClick = onClick)
