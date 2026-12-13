package app.puzzles.board

import androidx.compose.ui.geometry.Offset

/**
 * Pan/zoom transform of a rectangular grid board, in pixels. Pure maths so it is unit-testable:
 * a screen point `p` maps to board space as `(p - offset) / scale`.
 */
data class PanZoom(val scale: Float, val offX: Float, val offY: Float) {
    /** Zoom by [zoom] keeping [centroid] fixed, then pan; [scale] is clamped to [minScale]..[maxScale]. Not yet [clamped]. */
    fun transformed(centroid: Offset, pan: Offset, zoom: Float, minScale: Float, maxScale: Float): PanZoom {
        val newScale = (scale * zoom).coerceIn(minScale, maxScale)
        val k = newScale / scale
        return PanZoom(
            scale = newScale,
            offX = centroid.x - (centroid.x - offX) * k + pan.x,
            offY = centroid.y - (centroid.y - offY) * k + pan.y,
        )
    }

    /** Keeps the board inside the viewport: centred horizontally and top-aligned vertically when smaller than it. */
    fun clamped(boardW: Float, boardH: Float, viewportW: Float, viewportH: Float): PanZoom {
        val w = boardW * scale
        val h = boardH * scale
        return copy(
            offX = if (w <= viewportW) (viewportW - w) / 2 else offX.coerceIn(viewportW - w, 0f),
            offY = if (h <= viewportH) 0f else offY.coerceIn(viewportH - h, 0f),
        )
    }

    /** Row-major cell index under the screen point [p], or null outside the grid. */
    fun hitCell(p: Offset, cellPx: Float, cols: Int, rows: Int): Int? {
        if (scale <= 0f) return null
        val x = (p.x - offX) / scale / cellPx
        val y = (p.y - offY) / scale / cellPx
        // Negative values must not truncate towards zero into cell 0.
        if (x < 0f || y < 0f) return null
        val c = x.toInt()
        val r = y.toInt()
        return if (c < cols && r < rows) r * cols + c else null
    }

    companion object {
        /** Scale at which a board [boardW] px wide exactly fills a viewport [viewportW] px wide. */
        fun fitScale(boardW: Float, viewportW: Float): Float = if (viewportW <= 0f) 1f else viewportW / boardW
    }
}
