package app.puzzles.games.solitaire.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import app.puzzles.design.PuzzleColors
import app.puzzles.design.PuzzleFontFamily

/** Suits are 0 spades, 1 hearts, 2 clubs, 3 diamonds: odd suits are red. */
private const val SPADES = 0
private const val HEARTS = 1
private const val CLUBS = 2

private const val CORNER = 0.09f
private const val INK_SCALE = 0.34f
private const val PIP_SCALE = 0.24f
private const val CENTRE_SCALE = 0.5f
private const val PAD = 0.07f

/** The corner radius of a card of this width. */
internal fun cardCorner(cardW: Float) = CornerRadius(cardW * CORNER)

private fun heart(cx: Float, cy: Float, s: Float) = Path().apply {
    moveTo(cx, cy + 0.45f * s)
    cubicTo(cx - 0.75f * s, cy - 0.05f * s, cx - 0.5f * s, cy - 0.55f * s, cx, cy - 0.2f * s)
    cubicTo(cx + 0.5f * s, cy - 0.55f * s, cx + 0.75f * s, cy - 0.05f * s, cx, cy + 0.45f * s)
    close()
}

private fun stem(cx: Float, top: Float, s: Float) = Path().apply {
    moveTo(cx, top)
    lineTo(cx - 0.2f * s, top + 0.45f * s)
    lineTo(cx + 0.2f * s, top + 0.45f * s)
    close()
}

/** A suit symbol of height about [s] centred on ([cx], [cy]). Drawn as shapes, so no font has to carry the glyphs. */
internal fun DrawScope.drawSuit(suit: Int, cx: Float, cy: Float, s: Float, color: Color) {
    when (suit) {
        HEARTS -> drawPath(heart(cx, cy, s), color)
        SPADES -> {
            val body = Path().apply {
                moveTo(cx, cy - 0.45f * s)
                cubicTo(cx - 0.75f * s, cy + 0.05f * s, cx - 0.5f * s, cy + 0.55f * s, cx, cy + 0.2f * s)
                cubicTo(cx + 0.5f * s, cy + 0.55f * s, cx + 0.75f * s, cy + 0.05f * s, cx, cy - 0.45f * s)
                close()
            }
            drawPath(body, color)
            drawPath(stem(cx, cy + 0.05f * s, s), color)
        }
        CLUBS -> {
            val r = 0.25f * s
            drawCircle(color, r, Offset(cx, cy - 0.2f * s))
            drawCircle(color, r, Offset(cx - 0.23f * s, cy + 0.08f * s))
            drawCircle(color, r, Offset(cx + 0.23f * s, cy + 0.08f * s))
            drawCircle(color, r, Offset(cx, cy))
            drawPath(stem(cx, cy, s), color)
        }
        else -> drawPath(
            Path().apply {
                moveTo(cx, cy - 0.5f * s)
                lineTo(cx + 0.36f * s, cy)
                lineTo(cx, cy + 0.5f * s)
                lineTo(cx - 0.36f * s, cy)
                close()
            },
            color,
        )
    }
}

/** The ink of a suit: red suits in the error colour, black suits in the given-digit colour. Shape tells them apart too. */
internal fun ink(suit: Int, colors: PuzzleColors) = if (suit % 2 == 1) colors.stateError else colors.cellGiven

/**
 * A face-up card at [topLeft]. When cards overlap only the top strip is visible: the corner shows the rank and a small suit
 * symbol, and a card shown in full also gets a large symbol in the middle.
 */
internal fun DrawScope.drawFace(
    topLeft: Offset,
    cardW: Float,
    cardH: Float,
    card: Int,
    rankLabel: String,
    text: TextMeasurer,
    colors: PuzzleColors,
    selected: Boolean,
    full: Boolean,
) {
    val size = Size(cardW, cardH)
    drawRoundRect(if (selected) colors.cellSelected else colors.boardBg, topLeft, size, cardCorner(cardW))
    drawRoundRect(
        if (selected) colors.primary else colors.boardLineMajor,
        topLeft,
        size,
        cardCorner(cardW),
        Stroke(if (selected) cardW * 0.045f else cardW * 0.02f),
    )
    val suit = card / 13
    val color = ink(suit, colors)
    val style = TextStyle(color = color, fontSize = (cardW * INK_SCALE).toSp(), fontWeight = FontWeight.SemiBold, fontFamily = PuzzleFontFamily)
    val laid = text.measure(rankLabel, style)
    drawText(laid, topLeft = topLeft + Offset(cardW * PAD, cardW * 0.03f))
    val pip = cardW * PIP_SCALE
    drawSuit(suit, topLeft.x + cardW - cardW * PAD - pip * 0.5f, topLeft.y + cardW * 0.03f + laid.size.height * 0.5f, pip, color)
    if (full) drawSuit(suit, topLeft.x + cardW * 0.5f, topLeft.y + cardH * 0.66f, cardW * CENTRE_SCALE, color)
}

internal fun DrawScope.drawBack(topLeft: Offset, cardW: Float, cardH: Float, colors: PuzzleColors) {
    val size = Size(cardW, cardH)
    drawRoundRect(colors.cellHidden, topLeft, size, cardCorner(cardW))
    val inset = cardW * 0.1f
    drawRoundRect(
        colors.boardLineMinor,
        topLeft + Offset(inset, inset),
        Size(cardW - inset * 2, cardH - inset * 2),
        CornerRadius(cardW * 0.05f),
        Stroke(cardW * 0.025f),
    )
    drawRoundRect(colors.boardLineMajor, topLeft, size, cardCorner(cardW), Stroke(cardW * 0.015f))
}

internal fun DrawScope.drawSlot(topLeft: Offset, cardW: Float, cardH: Float, colors: PuzzleColors) {
    drawRoundRect(colors.boardLineMinor, topLeft, Size(cardW, cardH), cardCorner(cardW), Stroke(cardW * 0.03f))
}
