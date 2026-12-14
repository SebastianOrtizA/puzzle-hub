package app.puzzles.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

internal val PuzzleShapes = Shapes(
    extraSmall = RoundedCornerShape(RadiusTokens.cell),
    small = RoundedCornerShape(RadiusTokens.key),
    medium = RoundedCornerShape(RadiusTokens.card),
    large = RoundedCornerShape(RadiusTokens.card),
    extraLarge = RoundedCornerShape(RadiusTokens.sheet),
)
