package app.puzzles.board

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PanZoomTest {
    private val fit = PanZoom(scale = 1f, offX = 0f, offY = 0f)

    @Test
    fun hitCellMapsRowMajor() {
        assertEquals(0, fit.hitCell(Offset(1f, 1f), cellPx = 10f, cols = 3, rows = 2))
        assertEquals(5, fit.hitCell(Offset(29f, 19f), cellPx = 10f, cols = 3, rows = 2))
        assertEquals(4, fit.hitCell(Offset(15f, 15f), cellPx = 10f, cols = 3, rows = 2))
    }

    @Test
    fun hitCellOutsideGridIsNull() {
        assertNull(fit.hitCell(Offset(-1f, 5f), 10f, 3, 2))
        assertNull(fit.hitCell(Offset(5f, -0.5f), 10f, 3, 2))
        assertNull(fit.hitCell(Offset(30f, 5f), 10f, 3, 2))
        assertNull(fit.hitCell(Offset(5f, 20f), 10f, 3, 2))
    }

    @Test
    fun hitCellAccountsForScaleAndOffset() {
        val pz = PanZoom(scale = 2f, offX = -20f, offY = 0f)
        // Screen x=25 -> board x=(25+20)/2=22.5 -> col 2.
        assertEquals(2, pz.hitCell(Offset(25f, 5f), 10f, 3, 2))
    }

    @Test
    fun hitCellBeforeFirstLayoutIsNull() {
        assertNull(PanZoom(0f, 0f, 0f).hitCell(Offset(1f, 1f), 10f, 3, 2))
    }

    @Test
    fun zoomKeepsCentroidFixed() {
        val out = fit.transformed(Offset(50f, 40f), Offset.Zero, zoom = 2f, minScale = 1f, maxScale = 4f)
        assertEquals(2f, out.scale)
        // Board point under the centroid before and after must match.
        assertEquals((50f - fit.offX) / fit.scale, (50f - out.offX) / out.scale)
        assertEquals((40f - fit.offY) / fit.scale, (40f - out.offY) / out.scale)
    }

    @Test
    fun zoomIsClampedToRange() {
        assertEquals(1f, fit.transformed(Offset.Zero, Offset.Zero, 0.1f, 1f, 4f).scale)
        assertEquals(4f, fit.transformed(Offset.Zero, Offset.Zero, 100f, 1f, 4f).scale)
    }

    @Test
    fun clampCentresSmallBoardHorizontallyAndTopAlignsVertically() {
        val out = PanZoom(1f, 99f, 99f).clamped(boardW = 100f, boardH = 50f, viewportW = 200f, viewportH = 300f)
        assertEquals(50f, out.offX)
        assertEquals(0f, out.offY)
    }

    @Test
    fun clampKeepsLargeBoardCoveringViewport() {
        val big = PanZoom(2f, 50f, -9999f).clamped(boardW = 100f, boardH = 100f, viewportW = 120f, viewportH = 120f)
        assertEquals(0f, big.offX) // would leave a gap on the left
        assertEquals(120f - 200f, big.offY) // would leave a gap at the bottom
    }

    @Test
    fun fitScaleGuardsZeroViewport() {
        assertEquals(1f, PanZoom.fitScale(100f, 0f))
        assertEquals(2f, PanZoom.fitScale(100f, 200f))
    }
}
