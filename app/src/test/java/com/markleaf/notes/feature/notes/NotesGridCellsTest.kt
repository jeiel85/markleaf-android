package com.markleaf.notes.feature.notes

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The notes grid's columns (#262): two on a 320dp phone, where the 156dp
 * minimum alone gave one wide column, and still one in a pane too narrow for
 * two readable tiles. Sizes in dp at density 1, inside the 12dp side padding.
 */
class NotesGridCellsTest {

    private fun sizes(available: Int) = notesGridCellSizes(available, spacing = 8, minTile = 156, narrowTile = 128)

    @Test
    fun aSmallPhoneGetsTwoColumns() {
        // 320dp wide, 24dp of padding.
        assertEquals(listOf(144, 144), sizes(296))
    }

    @Test
    fun aCommonPhoneKeepsItsTwoColumns() {
        // 360dp wide: what #641 asked for, unchanged.
        assertEquals(listOf(164, 164), sizes(336))
    }

    @Test
    fun aPaneTooNarrowForTwoReadableTilesKeepsOneColumn() {
        assertEquals(listOf(256), sizes(256))
        assertEquals(listOf(263), sizes(263))
    }

    @Test
    fun aTabletListPaneBesideAnOpenNoteGetsTwoColumns() {
        // #757: about 304dp wide on a 1024dp tablet with the tag pane shown,
        // 24dp of padding. The v2.78.0 notes said this pane keeps one column.
        assertEquals(listOf(136, 136), sizes(280))
    }

    @Test
    fun theNarrowTileIsTheSmallestASecondColumnGets() {
        assertEquals(listOf(128, 128), sizes(264))
    }

    @Test
    fun wideScreensFitAsManyMinimumTilesAsBefore() {
        // 800dp: (776 + 8) / (156 + 8) = 4 columns, as GridCells.Adaptive gave.
        assertEquals(4, sizes(776).size)
    }

    @Test
    fun theRemainderGoesAPixelEachFromTheLeft() {
        // 297 - 8 = 289 over two columns.
        assertEquals(listOf(145, 144), sizes(297))
    }
}
