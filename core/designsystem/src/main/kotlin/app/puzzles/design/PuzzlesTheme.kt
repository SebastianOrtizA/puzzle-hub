package app.puzzles.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalPuzzleColors = staticCompositionLocalOf { LightPuzzleColors }

/** Material 3 theme fed only from generated tokens (no hard-coded colours). */
@Composable
fun PuzzlesTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPuzzleColors provides if (dark) DarkPuzzleColors else LightPuzzleColors) {
        MaterialTheme(colorScheme = colorScheme(dark), shapes = PuzzleShapes, typography = PuzzleTypography, content = content)
    }
}

/**
 * Every role that components use is set, so no default Material colour shows through. Material picks a
 * component's text colour by matching its background against these roles, so `errorContainer` and
 * `surfaceVariant` must not equal a surface colour.
 */
internal fun colorScheme(dark: Boolean): ColorScheme {
    val t = if (dark) DarkPuzzleColors else LightPuzzleColors
    val other = if (dark) LightPuzzleColors else DarkPuzzleColors
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = t.primary,
        onPrimary = t.onPrimary,
        primaryContainer = t.cellSelected,
        onPrimaryContainer = t.onSurface,
        inversePrimary = other.primary,
        secondary = t.primary,
        onSecondary = t.onPrimary,
        secondaryContainer = t.cellSelected,
        onSecondaryContainer = t.onSurface,
        tertiary = t.primary,
        onTertiary = t.onPrimary,
        tertiaryContainer = t.cellSelected,
        onTertiaryContainer = t.onSurface,
        background = t.surface,
        onBackground = t.onSurface,
        surface = t.surface,
        onSurface = t.onSurface,
        surfaceVariant = t.cellPeer,
        onSurfaceVariant = t.onSurfaceVariant,
        surfaceTint = t.primary,
        inverseSurface = t.onSurface,
        inverseOnSurface = t.surface,
        error = t.stateError,
        onError = t.surface,
        errorContainer = t.stateErrorContainer,
        onErrorContainer = t.onSurface,
        outline = t.outline,
        outlineVariant = t.boardLineMinor,
        surfaceBright = t.surface,
        surfaceDim = t.surface,
        surfaceContainerLowest = t.boardBg,
        surfaceContainerLow = t.surfaceContainer,
        surfaceContainer = t.surfaceContainer,
        surfaceContainerHigh = t.surfaceContainerHigh,
        surfaceContainerHighest = t.surfaceContainerHigh,
    )
}
